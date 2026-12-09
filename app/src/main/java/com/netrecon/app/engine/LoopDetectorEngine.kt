package com.netrecon.app.engine

import android.content.Context
import android.net.wifi.WifiManager
import com.netrecon.app.data.ActiveWifiState
import com.netrecon.app.data.AuditSeverity
import com.netrecon.app.data.BroadcastCheckResult
import com.netrecon.app.data.StpPortAlert
import com.netrecon.app.data.SwitchStpReport
import com.netrecon.app.data.TraceHop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.SocketTimeoutException

class LoopDetectorEngine(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val timeRegex = Regex("time=([0-9.]+)\\s*ms", RegexOption.IGNORE_CASE)

    /**
     * Checks Layer-3 routing loop from traceroute hops (repeating router IPs).
     */
    fun detectRoutingLoop(hops: List<TraceHop>): String? {
        val valid = hops.filter { it.ip != "*" && !it.reachedTarget }.map { it.ip }
        val counts = valid.groupingBy { it }.eachCount()
        val repeated = counts.filterValues { it >= 2 }.keys
        return if (repeated.isNotEmpty()) {
            "LOOP L3 DETECTADO! IP(s) repetindo em ciclo na rota: ${repeated.joinToString(", ")}"
        } else null
    }

    /**
     * Layer-2 Loop / Broadcast Storm heuristic (no root):
     * 1) Acquires MulticastLock and listens on mDNS/SSDP/NetBIOS/Discovery UDP ports to count broadcast/multicast bursts.
     * 2) Runs rapid pings to Gateway to check for DUP! packets, high jitter/latency, or loss while Wi-Fi RSSI is strong.
     */
    suspend fun runBroadcastAndSymptomCheck(
        wifiState: ActiveWifiState,
        durationSec: Int = 5,
        onLog: (String) -> Unit
    ): BroadcastCheckResult = withContext(Dispatchers.IO) {
        val lock = try {
            wifiManager.createMulticastLock("netrecon_loop_watch").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {
            null
        }

        val packetCounter = java.util.concurrent.atomic.AtomicInteger(0)
        val stopAt = System.currentTimeMillis() + durationSec * 1000L

        val listeners = coroutineScope {
            val mcastJob = async(Dispatchers.IO) {
                listenMulticastGroup("224.0.0.251", 5353, stopAt, packetCounter) // mDNS
            }
            val ssdpJob = async(Dispatchers.IO) {
                listenMulticastGroup("239.255.255.250", 1900, stopAt, packetCounter) // SSDP
            }
            val bcastJob = async(Dispatchers.IO) {
                listenBroadcastPort(138, stopAt, packetCounter) // NetBIOS / LAN broadcast
            }
            val gwPingJob = async(Dispatchers.IO) {
                val gw = wifiState.gatewayIp.takeIf { it != "-" } ?: "8.8.8.8"
                rapidGatewayCheck(gw, count = 8)
            }
            mcastJob.await()
            ssdpJob.await()
            bcastJob.await()
            gwPingJob.await()
        }

        try {
            lock?.release()
        } catch (_: Exception) {
        }

        val captured = packetCounter.get()
        val pps = captured.toFloat() / durationSec.coerceAtLeast(1)
        val (avgMs, lossPct, dupCount) = listeners

        val strongWifi = wifiState.isConnected && wifiState.rssiDbm >= -68
        val (severity, verdict, detail) = when {
            dupCount > 0 -> Triple(
                AuditSeverity.CRITICAL,
                "LOOP DETECTADO (PACOTES DUPLICADOS!)",
                "$dupCount pacote(s) DUP! no ping ao Gateway + ${"%.1f".format(pps)} pkt/s de broadcast. Forte indício de loop físico em switch/cabo."
            )
            pps >= 60f -> Triple(
                AuditSeverity.CRITICAL,
                "TEMPESTADE DE BROADCAST DETECTADA!",
                "Taxa altíssima de ${"%.1f".format(pps)} pkt/s ($captured pkts em ${durationSec}s). Gateway: ${"%.1f".format(avgMs)}ms / perda ${"%.0f".format(lossPct)}%."
            )
            strongWifi && (lossPct >= 25f || avgMs >= 120f) -> Triple(
                AuditSeverity.HIGH,
                "ALTA SUSPEITA DE LOOP / SATURAÇÃO NA LAN",
                "Sinal Wi-Fi forte (${wifiState.rssiDbm} dBm), porém Gateway com ${"%.1f".format(avgMs)}ms e ${"%.0f".format(lossPct)}% de perda (broadcast: ${"%.1f".format(pps)} pkt/s). Rode o Rastreador STP abaixo!"
            )
            pps >= 25f || lossPct >= 10f -> Triple(
                AuditSeverity.MEDIUM,
                "INSTABILIDADE / TRÁFEGO ELEVADO",
                "Broadcast ${"%.1f".format(pps)} pkt/s | Gateway ${"%.1f".format(avgMs)}ms | Perda ${"%.0f".format(lossPct)}%. Recomenda-se auditar STP nos switches."
            )
            else -> Triple(
                AuditSeverity.OK,
                "SEM SINAIS DE BROADCAST STORM",
                "Broadcast normal (${"%.1f".format(pps)} pkt/s) e Gateway estável (${"%.1f".format(avgMs)}ms, perda ${"%.0f".format(lossPct)}%)."
            )
        }

        onLog("Broadcast: $captured pkts (${"%.1f".format(pps)}/s) | GW: ${"%.1f".format(avgMs)}ms loss=${"%.0f".format(lossPct)}% DUP=$dupCount")

        BroadcastCheckResult(
            durationSec = durationSec,
            packetsCaptured = captured,
            packetsPerSecond = pps,
            gatewayAvgMs = avgMs,
            gatewayLossPct = lossPct,
            duplicatePings = dupCount,
            wifiRssiDbm = wifiState.rssiDbm,
            severity = severity,
            verdict = verdict,
            detail = detail
        )
    }

    private fun listenMulticastGroup(
        groupIp: String,
        port: Int,
        stopAtMs: Long,
        counter: java.util.concurrent.atomic.AtomicInteger
    ) {
        var socket: MulticastSocket? = null
        try {
            socket = MulticastSocket(null).apply {
                reuseAddress = true
                bind(InetSocketAddress(port))
                soTimeout = 350
            }
            val group = InetAddress.getByName(groupIp)
            @Suppress("DEPRECATION")
            socket.joinGroup(group)
            val buf = ByteArray(1500)
            val pkt = DatagramPacket(buf, buf.size)
            while (System.currentTimeMillis() < stopAtMs) {
                try {
                    socket.receive(pkt)
                    counter.incrementAndGet()
                } catch (_: SocketTimeoutException) {
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun listenBroadcastPort(
        port: Int,
        stopAtMs: Long,
        counter: java.util.concurrent.atomic.AtomicInteger
    ) {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                bind(InetSocketAddress(port))
                soTimeout = 350
            }
            val buf = ByteArray(1500)
            val pkt = DatagramPacket(buf, buf.size)
            while (System.currentTimeMillis() < stopAtMs) {
                try {
                    socket.receive(pkt)
                    counter.incrementAndGet()
                } catch (_: SocketTimeoutException) {
                }
            }
        } catch (_: Exception) {
        } finally {
            try {
                socket?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun rapidGatewayCheck(target: String, count: Int): Triple<Float, Float, Int> {
        var okCount = 0
        var dupCount = 0
        val times = mutableListOf<Float>()
        for (i in 1..count) {
            try {
                val proc = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "1", target)
                    .redirectErrorStream(true)
                    .start()
                val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
                proc.waitFor()
                if (out.contains("DUP!", ignoreCase = true)) dupCount++
                val ms = timeRegex.find(out)?.groupValues?.get(1)?.toFloatOrNull()
                if (ms != null) {
                    okCount++
                    times.add(ms)
                }
            } catch (_: Exception) {
            }
        }
        val avg = if (times.isNotEmpty()) times.average().toFloat() else 0f
        val loss = ((count - okCount).toFloat() / count.coerceAtLeast(1)) * 100f
        return Triple(avg, loss, dupCount)
    }

    /**
     * Parses target expressions like:
     * "10.10.0.10" or "10.10.0.10, 10.10.0.11" or "10.10.0.1-30"
     */
    fun expandSwitchTargets(input: String): List<String> {
        val result = mutableListOf<String>()
        input.split(",", ";", " ", "\n").map { it.trim() }.filter { it.isNotBlank() }.forEach { token ->
            if (token.contains("-") && token.count { it == '.' } == 3) {
                val base = token.substringBeforeLast(".")
                val rangePart = token.substringAfterLast(".")
                val parts = rangePart.split("-")
                val start = parts.getOrNull(0)?.toIntOrNull()
                val end = parts.getOrNull(1)?.toIntOrNull()
                if (start != null && end != null && start in 1..254 && end in start..254) {
                    for (host in start..end.coerceAtMost(start + 63)) {
                        result.add("$base.$host")
                    }
                }
            } else if (token.count { it == '.' } == 3) {
                result.add(token)
            }
        }
        return result.distinct()
    }

    /**
     * Queries managed switches in parallel via native SNMP v2c (UDP 161) to pinpoint
     * exact STP BLOCKING/BROKEN ports and Admin-UP/Oper-DOWN (err-disabled/flap) ports.
     */
    suspend fun scanSwitchesStpSnmp(
        targets: List<String>,
        community: String,
        onProgress: (Int, Int) -> Unit,
        onSwitchResult: (SwitchStpReport) -> Unit
    ): List<SwitchStpReport> = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(12)
        var done = 0
        val reports = mutableListOf<SwitchStpReport>()

        coroutineScope {
            val jobs = targets.map { ip ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val rep = querySingleSwitchStp(ip, community.ifBlank { "public" })
                        synchronized(reports) {
                            done++
                            onProgress(done, targets.size)
                            reports.add(rep)
                            onSwitchResult(rep)
                        }
                    }
                }
            }
            jobs.awaitAll()
        }

        reports.sortedWith(
            compareByDescending<SwitchStpReport> { it.blockedOrErrorPorts.isNotEmpty() }
                .thenByDescending { it.reachable }
                .thenBy { it.ip }
        )
    }

    private fun querySingleSwitchStp(ip: String, community: String): SwitchStpReport {
        val snmp = SimpleSnmpV2cClient(ip, community, timeoutMs = 1200)
        return try {
            val sysName = snmp.getString("1.3.6.1.2.1.1.5.0")
                ?: return SwitchStpReport(
                    ip = ip,
                    sysName = "-",
                    topChanges = 0,
                    timeSinceTopChangeSec = null,
                    blockedOrErrorPorts = emptyList(),
                    totalStpPorts = 0,
                    reachable = false,
                    error = "Sem resposta SNMP v2c (porta 161 ou community)"
                )

            val topChanges = snmp.getLong("1.3.6.1.2.1.17.2.4.0") ?: 0L
            val timeSinceTicks = snmp.getLong("1.3.6.1.2.1.17.2.3.0")
            val timeSinceSec = timeSinceTicks?.let { it / 100L }

            // Walk STP port states: 1.3.6.1.2.1.17.2.15.1.3.<bridgePort>
            val stpStates = snmp.walk("1.3.6.1.2.1.17.2.15.1.3", maxEntries = 64)
            // Walk bridgePort -> ifIndex mapping: 1.3.6.1.2.1.17.1.4.1.2.<bridgePort>
            val portToIfIndex = snmp.walk("1.3.6.1.2.1.17.1.4.1.2", maxEntries = 64)
                .mapNotNull { (oid, value) ->
                    val bPort = oid.substringAfterLast(".").toIntOrNull()
                    val ifIdx = value.asLong?.toInt()
                    if (bPort != null && ifIdx != null) bPort to ifIdx else null
                }.toMap()

            val alerts = mutableListOf<StpPortAlert>()

            for ((oid, value) in stpStates) {
                val bPort = oid.substringAfterLast(".").toIntOrNull() ?: continue
                val stateCode = value.asLong?.toInt() ?: continue
                // 2 = blocking, 6 = broken
                if (stateCode == 2 || stateCode == 6) {
                    val ifIdx = portToIfIndex[bPort] ?: bPort
                    val descr = snmp.getString("1.3.6.1.2.1.2.2.1.2.$ifIdx") ?: "Porta #$bPort"
                    val alias = snmp.getString("1.3.6.1.2.1.31.1.1.1.18.$ifIdx").orEmpty()
                    alerts.add(
                        StpPortAlert(
                            bridgePort = bPort,
                            ifIndex = ifIdx,
                            portName = descr,
                            portAlias = alias,
                            stpStateCode = stateCode,
                            stpStateLabel = if (stateCode == 2) "BLOCKING (STP)" else "BROKEN (STP)",
                            severity = if (stateCode == 6) AuditSeverity.CRITICAL else AuditSeverity.HIGH
                        )
                    )
                }
            }

            // Also check Admin UP (1) + Oper DOWN (2) on first 32 interfaces (err-disabled / cable fault)
            val adminMap = snmp.walk("1.3.6.1.2.1.2.2.1.7", maxEntries = 36)
            val operMap = snmp.walk("1.3.6.1.2.1.2.2.1.8", maxEntries = 36)
                .associate { it.first.substringAfterLast(".").toIntOrNull() to it.second.asLong?.toInt() }

            var errDownChecked = 0
            for ((oid, admVal) in adminMap) {
                val ifIdx = oid.substringAfterLast(".").toIntOrNull() ?: continue
                val adminStatus = admVal.asLong?.toInt() ?: continue
                val operStatus = operMap[ifIdx] ?: continue
                if (adminStatus == 1 && operStatus == 2 && alerts.none { it.ifIndex == ifIdx } && errDownChecked < 6) {
                    val alias = snmp.getString("1.3.6.1.2.1.31.1.1.1.18.$ifIdx").orEmpty()
                    // Highlight admin-up/oper-down ports that have a configured description (likely AP/uplink down or err-disabled!)
                    if (alias.isNotBlank()) {
                        errDownChecked++
                        val descr = snmp.getString("1.3.6.1.2.1.2.2.1.2.$ifIdx") ?: "ifIndex $ifIdx"
                        alerts.add(
                            StpPortAlert(
                                bridgePort = ifIdx,
                                ifIndex = ifIdx,
                                portName = descr,
                                portAlias = alias,
                                stpStateCode = 0,
                                stpStateLabel = "ADMIN UP / LINK DOWN (err-disabled?)",
                                adminUpOperDown = true,
                                severity = AuditSeverity.MEDIUM
                            )
                        )
                    }
                }
            }

            SwitchStpReport(
                ip = ip,
                sysName = sysName,
                topChanges = topChanges,
                timeSinceTopChangeSec = timeSinceSec,
                blockedOrErrorPorts = alerts,
                totalStpPorts = stpStates.size,
                reachable = true
            )
        } catch (e: Exception) {
            SwitchStpReport(
                ip = ip,
                sysName = "-",
                topChanges = 0,
                timeSinceTopChangeSec = null,
                blockedOrErrorPorts = emptyList(),
                totalStpPorts = 0,
                reachable = false,
                error = e.message ?: "Erro SNMP"
            )
        }
    }
}

/**
 * Pure-Kotlin minimal SNMP v2c (GET + GETNEXT) BER/ASN.1 client over UDP 161.
 * Zero external library dependencies, works on Android without root.
 */
private class SimpleSnmpV2cClient(
    private val host: String,
    private val community: String,
    private val timeoutMs: Int = 1200
) {
    data class SnmpValue(val tag: Int, val asString: String?, val asLong: Long?)

    private var reqIdCounter = (System.nanoTime() and 0x7FFF).toInt() + 1

    fun getString(oid: String): String? = get(oid)?.asString
    fun getLong(oid: String): Long? = get(oid)?.asLong

    fun get(oid: String): SnmpValue? {
        val resp = sendRequest(pduTag = 0xA0, oid = oid) ?: return null
        return resp.second
    }

    fun walk(baseOid: String, maxEntries: Int = 64): List<Pair<String, SnmpValue>> {
        val out = mutableListOf<Pair<String, SnmpValue>>()
        var currentOid = baseOid
        val prefix = "$baseOid."
        repeat(maxEntries) {
            val next = sendRequest(pduTag = 0xA1, oid = currentOid) ?: return out
            val (nextOid, value) = next
            if (!nextOid.startsWith(prefix) || nextOid == currentOid) return out
            if (value.tag == 0x80 || value.tag == 0x81 || value.tag == 0x82) return out
            out.add(nextOid to value)
            currentOid = nextOid
        }
        return out
    }

    private fun sendRequest(pduTag: Int, oid: String): Pair<String, SnmpValue>? {
        val reqId = ++reqIdCounter
        val packetBytes = encodeSnmpV2cRequest(community, reqId, pduTag, oid)
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val addr = InetAddress.getByName(host)
                socket.send(DatagramPacket(packetBytes, packetBytes.size, addr, 161))
                val recvBuf = ByteArray(2048)
                val recvPkt = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(recvPkt)
                decodeFirstVarbind(recvBuf, recvPkt.length)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeSnmpV2cRequest(community: String, reqId: Int, pduTag: Int, oid: String): ByteArray {
        val oidEncoded = encodeOid(oid)
        val varbind = wrapTlv(0x30, oidEncoded + byteArrayOf(0x05, 0x00))
        val varbindList = wrapTlv(0x30, varbind)

        val pduBody = ByteArrayOutputStream().apply {
            write(encodeInteger(reqId))
            write(encodeInteger(0)) // error-status
            write(encodeInteger(0)) // error-index
            write(varbindList)
        }.toByteArray()
        val pdu = wrapTlv(pduTag, pduBody)

        val msgBody = ByteArrayOutputStream().apply {
            write(encodeInteger(1)) // SNMP v2c = 1
            write(wrapTlv(0x04, community.toByteArray(Charsets.UTF_8)))
            write(pdu)
        }.toByteArray()
        return wrapTlv(0x30, msgBody)
    }

    private fun wrapTlv(tag: Int, content: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(tag)
        val len = content.size
        when {
            len < 128 -> out.write(len)
            len < 256 -> {
                out.write(0x81)
                out.write(len)
            }
            else -> {
                out.write(0x82)
                out.write((len shr 8) and 0xFF)
                out.write(len and 0xFF)
            }
        }
        out.write(content)
        return out.toByteArray()
    }

    private fun encodeInteger(value: Int): ByteArray {
        val bytes = mutableListOf<Byte>()
        var v = value
        do {
            bytes.add(0, (v and 0xFF).toByte())
            v = v shr 8
        } while (v != 0 && v != -1)
        if (value >= 0 && (bytes[0].toInt() and 0x80) != 0) bytes.add(0, 0)
        return wrapTlv(0x02, bytes.toByteArray())
    }

    private fun encodeOid(oid: String): ByteArray {
        val parts = oid.trim('.').split('.').map { it.toInt() }
        val out = ByteArrayOutputStream()
        out.write(parts[0] * 40 + parts[1])
        for (i in 2 until parts.size) {
            var v = parts[i]
            val stack = mutableListOf<Int>()
            stack.add(v and 0x7F)
            v = v ushr 7
            while (v > 0) {
                stack.add((v and 0x7F) or 0x80)
                v = v ushr 7
            }
            for (b in stack.reversed()) out.write(b)
        }
        return wrapTlv(0x06, out.toByteArray())
    }

    private fun decodeFirstVarbind(buf: ByteArray, length: Int): Pair<String, SnmpValue>? {
        var pos = 0
        fun readTlv(): Triple<Int, Int, Int>? {
            if (pos >= length) return null
            val tag = buf[pos++].toInt() and 0xFF
            if (pos >= length) return null
            val firstLen = buf[pos++].toInt() and 0xFF
            val len = if (firstLen < 128) {
                firstLen
            } else {
                val numBytes = firstLen and 0x7F
                var acc = 0
                repeat(numBytes) {
                    if (pos >= length) return null
                    acc = (acc shl 8) or (buf[pos++].toInt() and 0xFF)
                }
                acc
            }
            val start = pos
            return Triple(tag, start, len)
        }

        // Outer SEQUENCE
        readTlv() ?: return null
        // Version
        val ver = readTlv() ?: return null; pos = ver.second + ver.third
        // Community
        val comm = readTlv() ?: return null; pos = comm.second + comm.third
        // PDU (GetResponse 0xA2)
        val pdu = readTlv() ?: return null
        if (pdu.first != 0xA2) return null
        // reqId, errStatus, errIndex
        val rId = readTlv() ?: return null; pos = rId.second + rId.third
        val errSt = readTlv() ?: return null
        val errCode = decodeLong(buf, errSt.second, errSt.third)
        pos = errSt.second + errSt.third
        if (errCode != 0L) return null
        val errIdx = readTlv() ?: return null; pos = errIdx.second + errIdx.third
        // Varbind list SEQUENCE -> first varbind SEQUENCE
        readTlv() ?: return null
        readTlv() ?: return null
        // OID
        val oidTlv = readTlv() ?: return null
        if (oidTlv.first != 0x06) return null
        val oidStr = decodeOid(buf, oidTlv.second, oidTlv.third)
        pos = oidTlv.second + oidTlv.third
        // Value
        val valTlv = readTlv() ?: return null
        val tag = valTlv.first
        val value = when (tag) {
            0x04 -> SnmpValue(tag, String(buf, valTlv.second, valTlv.third, Charsets.UTF_8).trim(), null)
            0x02, 0x41, 0x42, 0x43, 0x46 -> {
                val n = decodeLong(buf, valTlv.second, valTlv.third)
                SnmpValue(tag, n.toString(), n)
            }
            else -> SnmpValue(tag, null, null)
        }
        return oidStr to value
    }

    private fun decodeLong(buf: ByteArray, start: Int, len: Int): Long {
        if (len <= 0) return 0L
        var res = 0L
        for (i in 0 until len) {
            res = (res shl 8) or (buf[start + i].toInt() and 0xFF).toLong()
        }
        return res
    }

    private fun decodeOid(buf: ByteArray, start: Int, len: Int): String {
        if (len <= 0) return ""
        val sb = StringBuilder()
        val first = buf[start].toInt() and 0xFF
        sb.append(first / 40).append('.').append(first % 40)
        var i = start + 1
        val end = start + len
        while (i < end) {
            var value = 0
            var b: Int
            do {
                b = buf[i++].toInt() and 0xFF
                value = (value shl 7) or (b and 0x7F)
            } while ((b and 0x80) != 0 && i < end)
            sb.append('.').append(value)
        }
        return sb.toString()
    }
}
