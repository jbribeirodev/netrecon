package com.netrecon.app.engine

import android.content.Context
import com.netrecon.app.data.ActiveWifiState
import com.netrecon.app.data.LanHost
import com.netrecon.app.data.OuiLookup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

class LanScannerEngine(context: Context) {

    private val classifier = DeviceClassifierEngine(context)
    private val quickPorts = listOf(80, 443, 22, 445, 9100, 554, 8008, 8009, 62078, 8291, 53, 23)

    suspend fun scanSubnet(
        wifiState: ActiveWifiState,
        onProgress: (Int, Int) -> Unit,
        onHostFound: (LanHost) -> Unit
    ): List<LanHost> = withContext(Dispatchers.IO) {
        val baseIp = wifiState.localIp.takeIf { it.count { c -> c == '.' } == 3 }
            ?: wifiState.gatewayIp.takeIf { it.count { c -> c == '.' } == 3 }
            ?: return@withContext emptyList()

        val prefix24 = baseIp.substringBeforeLast(".")
        val targets = (1..254).map { "$prefix24.$it" }
        val semaphore = Semaphore(48)
        var scanned = 0
        val found = mutableListOf<LanHost>()

        // Run SSDP/UPnP + mDNS/Bonjour discovery first to catch Smart TVs, Printers, Cast, Apple/Android
        val passiveHits = classifier.runPassiveLanDiscovery(durationMs = 1500L)
        val arpBefore = readArpTable()

        coroutineScope {
            val jobs = targets.map { ip ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val result = probeHost(ip, wifiState, arpBefore, passiveHits[ip])
                        synchronized(found) {
                            scanned++
                            onProgress(scanned, targets.size)
                            if (result != null) {
                                found.add(result)
                                onHostFound(result)
                            }
                        }
                    }
                }
            }
            jobs.awaitAll()
        }

        val arpAfter = readArpTable()
        found.map { host ->
            val mac = if (host.mac.startsWith("--")) arpAfter[host.ip] ?: host.mac else host.mac
            host.copy(mac = mac, vendor = OuiLookup.lookup(mac))
        }.sortedBy { ipToInt(it.ip) }
    }

    private fun probeHost(
        ip: String,
        wifiState: ActiveWifiState,
        arpMap: Map<String, String>,
        passiveHit: PassiveDiscoveryHit?
    ): LanHost? {
        val isLocal = ip == wifiState.localIp
        val isGateway = ip == wifiState.gatewayIp

        val start = System.nanoTime()
        val reachable = try {
            InetAddress.getByName(ip).isReachable(260)
        } catch (_: Exception) {
            false
        }

        var hasTcpHit = false
        if (!reachable && !isGateway && !isLocal && passiveHit == null) {
            for (p in quickPorts) {
                if (isTcpOpen(ip, p, 120)) {
                    hasTcpHit = true
                    break
                }
            }
        }

        if (!reachable && !hasTcpHit && passiveHit == null && !isLocal && !isGateway) {
            return null
        }

        val latencyMs = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
        val dnsHost = try {
            val addr = InetAddress.getByName(ip)
            val resolved = addr.canonicalHostName
            if (resolved == ip) "" else resolved
        } catch (_: Exception) {
            ""
        }

        val initialMac = when {
            isGateway && wifiState.bssid != "--:--:--:--:--:--" && arpMap[ip] == null -> wifiState.bssid
            else -> arpMap[ip] ?: "--:--:--:--:--:--"
        }

        // Deep multi-protocol classification (NetBIOS + SSDP + mDNS + HTTP title + signature ports)
        val fp = classifier.classifyHost(
            ip = ip,
            isGateway = isGateway,
            isLocalDevice = isLocal,
            knownMac = initialMac,
            hostname = dnsHost,
            passiveHit = passiveHit
        )

        val finalMac = fp.macFromNetBios ?: initialMac
        val finalHostname = fp.friendlyName?.takeIf { it.isNotBlank() }
            ?: dnsHost.takeIf { it.isNotBlank() }
            ?: when {
                isGateway -> "gateway-router"
                isLocal -> "este-dispositivo"
                else -> "host-${ip.substringAfterLast('.')}"
            }

        return LanHost(
            ip = ip,
            mac = finalMac,
            vendor = OuiLookup.lookup(finalMac),
            hostname = finalHostname,
            latencyMs = latencyMs,
            isGateway = isGateway,
            isLocalDevice = isLocal,
            openHints = fp.openPorts,
            deviceType = fp.deviceType,
            deviceSummary = fp.summary
        )
    }

    private fun isTcpOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun readArpTable(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        try {
            val file = File("/proc/net/arp")
            if (!file.exists() || !file.canRead()) return map
            file.readLines().drop(1).forEach { line ->
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size >= 4) {
                    val ip = parts[0]
                    val mac = parts[3].uppercase()
                    if (mac != "00:00:00:00:00:00" && mac.length == 17) {
                        map[ip] = mac
                    }
                }
            }
        } catch (_: Exception) {
        }
        return map
    }

    private fun ipToInt(ip: String): Int {
        return ip.split(".").fold(0) { acc, oct -> (acc shl 8) or (oct.toIntOrNull() ?: 0) }
    }
}
