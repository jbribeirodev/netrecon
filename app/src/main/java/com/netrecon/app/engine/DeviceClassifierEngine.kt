package com.netrecon.app.engine

import android.content.Context
import android.net.wifi.WifiManager
import com.netrecon.app.data.DeviceType
import com.netrecon.app.data.OuiLookup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.URL

data class DeviceFingerprint(
    val deviceType: DeviceType,
    val friendlyName: String?,
    val macFromNetBios: String?,
    val summary: String,
    val openPorts: List<Int>
)

data class PassiveDiscoveryHit(
    val ip: String,
    val label: String,
    val serviceHint: String
)

class DeviceClassifierEngine(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val titleRegex = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val friendlyNameRegex = Regex("<friendlyName>(.*?)</friendlyName>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val manufacturerRegex = Regex("<manufacturer>(.*?)</manufacturer>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val deviceTypeXmlRegex = Regex("<deviceType>(.*?)</deviceType>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    /**
     * Broadcasts SSDP M-SEARCH (UPnP) + mDNS PTR queries for ~1.5s to discover Smart TVs,
     * Chromecast, Printers, Routers, Apple/Android devices, and Cameras on the LAN without root.
     */
    suspend fun runPassiveLanDiscovery(durationMs: Long = 1600L): Map<String, PassiveDiscoveryHit> =
        withContext(Dispatchers.IO) {
            val hits = mutableMapOf<String, PassiveDiscoveryHit>()
            val lock = try {
                wifiManager.createMulticastLock("netrecon_discovery").apply {
                    setReferenceCounted(false)
                    acquire()
                }
            } catch (_: Exception) {
                null
            }

            try {
                // 1. SSDP / UPnP M-SEARCH
                discoverSsdp(durationMs / 2, hits)
                // 2. mDNS / Bonjour PTR
                discoverMdns(durationMs / 2, hits)
            } finally {
                try {
                    lock?.release()
                } catch (_: Exception) {
                }
            }
            hits
        }

    private fun discoverSsdp(timeoutMs: Long, hits: MutableMap<String, PassiveDiscoveryHit>) {
        var socket: DatagramSocket? = null
        try {
            socket = DatagramSocket().apply { soTimeout = 300 }
            val msearch = (
                "M-SEARCH * HTTP/1.1\r\n" +
                    "HOST: 239.255.255.250:1900\r\n" +
                    "MAN: \"ssdp:discover\"\r\n" +
                    "MX: 1\r\n" +
                    "ST: ssdp:all\r\n\r\n"
                ).toByteArray(Charsets.UTF_8)
            val group = InetAddress.getByName("239.255.255.250")
            socket.send(DatagramPacket(msearch, msearch.size, group, 1900))

            val endAt = System.currentTimeMillis() + timeoutMs
            val buf = ByteArray(2048)
            val seenLocations = mutableSetOf<String>()

            while (System.currentTimeMillis() < endAt) {
                try {
                    val pkt = DatagramPacket(buf, buf.size)
                    socket.receive(pkt)
                    val ip = pkt.address?.hostAddress ?: continue
                    val text = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                    val lines = text.lines()
                    val server = lines.firstOrNull { it.startsWith("SERVER:", true) }
                        ?.substringAfter(":")?.trim().orEmpty()
                    val st = lines.firstOrNull { it.startsWith("ST:", true) }
                        ?.substringAfter(":")?.trim().orEmpty()
                    val location = lines.firstOrNull { it.startsWith("LOCATION:", true) }
                        ?.substringAfter(":")?.trim().orEmpty()

                    var friendly = ""
                    var xmlHint = ""
                    if (location.startsWith("http") && seenLocations.add(location) && seenLocations.size <= 12) {
                        val xml = fetchShortText(location, timeoutMs = 450)
                        if (xml != null) {
                            val fn = friendlyNameRegex.find(xml)?.groupValues?.get(1)?.trim().orEmpty()
                            val mfg = manufacturerRegex.find(xml)?.groupValues?.get(1)?.trim().orEmpty()
                            val dt = deviceTypeXmlRegex.find(xml)?.groupValues?.get(1)?.trim().orEmpty()
                            friendly = listOf(fn, mfg).filter { it.isNotBlank() }.distinct().joinToString(" - ")
                            xmlHint = dt
                        }
                    }

                    val combinedHint = "$st $server $xmlHint $friendly".trim()
                    val existing = hits[ip]
                    if (existing == null || friendly.length > existing.label.length) {
                        hits[ip] = PassiveDiscoveryHit(
                            ip = ip,
                            label = friendly.ifBlank { server.take(40) },
                            serviceHint = combinedHint
                        )
                    }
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

    private fun discoverMdns(timeoutMs: Long, hits: MutableMap<String, PassiveDiscoveryHit>) {
        var socket: MulticastSocket? = null
        try {
            socket = MulticastSocket().apply { soTimeout = 250 }
            val group = InetAddress.getByName("224.0.0.251")
            val queries = listOf(
                "_googlecast._tcp.local",
                "_ipp._tcp.local",
                "_printer._tcp.local",
                "_airplay._tcp.local",
                "_smb._tcp.local",
                "_http._tcp.local",
                "_workstation._tcp.local"
            )
            for (q in queries) {
                val pktBytes = buildMdnsPtrQuery(q)
                socket.send(DatagramPacket(pktBytes, pktBytes.size, group, 5353))
            }

            val endAt = System.currentTimeMillis() + timeoutMs
            val buf = ByteArray(2048)
            while (System.currentTimeMillis() < endAt) {
                try {
                    val pkt = DatagramPacket(buf, buf.size)
                    socket.receive(pkt)
                    val ip = pkt.address?.hostAddress ?: continue
                    val ascii = extractPrintableAscii(pkt.data, pkt.length)
                    val existing = hits[ip]
                    val mergedHint = "${existing?.serviceHint.orEmpty()} $ascii".trim()
                    val label = existing?.label?.takeIf { it.isNotBlank() } ?: extractMdnsFriendlyName(ascii)
                    hits[ip] = PassiveDiscoveryHit(ip = ip, label = label, serviceHint = mergedHint)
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

    /**
     * Queries a single host using:
     * - NetBIOS NBSTAT (UDP 137) -> Windows computer name + real MAC address!
     * - Device-signature TCP ports (TV, Printer, Camera, PC, Mobile, Router)
     * - HTTP <title> / Server header probe
     * - SSDP / mDNS hits from passive discovery
     */
    fun classifyHost(
        ip: String,
        isGateway: Boolean,
        isLocalDevice: Boolean,
        knownMac: String,
        hostname: String,
        passiveHit: PassiveDiscoveryHit?
    ): DeviceFingerprint {
        if (isLocalDevice) {
            return DeviceFingerprint(
                deviceType = DeviceType.MOBILE,
                friendlyName = "Este Celular (NetRecon)",
                macFromNetBios = null,
                summary = "Seu smartphone Android",
                openPorts = emptyList()
            )
        }

        // 1. NetBIOS NBSTAT query (UDP 137) -> catches Windows PCs, Samba, NAS, Printers + real MAC!
        val nbResult = queryNetBios(ip, timeoutMs = 260)

        // 2. Signature ports for device types
        val signaturePorts = listOf(
            80, 443, 22, 23, 53, 8291,     // Router / AP / Switch / Linux
            445, 3389, 135, 139, 5900,     // PC / Notebook Windows / VNC
            9100, 631, 515,                // Impressora (JetDirect / IPP / LPD)
            554, 37777, 8000, 34567,       // Câmera IP / DVR / NVR
            8008, 8009, 8001, 3000, 8060, 7000, // Smart TV (Chromecast, Samsung, LG, Roku, AirPlay)
            62078, 5555,                   // Mobile (iPhone lockdownd, Android ADB)
            1883                           // IoT MQTT
        )
        val openPorts = signaturePorts.filter { isTcpOpen(ip, it, timeoutMs = 150) }

        // 3. HTTP title/server grab if web port open
        var httpHint = ""
        if (80 in openPorts) {
            httpHint = grabHttpTitleAndServer("http://$ip/")
        } else if (8080 in openPorts) {
            httpHint = grabHttpTitleAndServer("http://$ip:8080/")
        } else if (8008 in openPorts) {
            httpHint = grabHttpTitleAndServer("http://$ip:8008/ssdp/device-desc.xml")
        }

        val resolvedMac = nbResult?.second ?: knownMac
        val vendor = OuiLookup.lookup(resolvedMac)
        val combinedText = listOf(
            hostname,
            nbResult?.first.orEmpty(),
            passiveHit?.label.orEmpty(),
            passiveHit?.serviceHint.orEmpty(),
            httpHint,
            vendor
        ).joinToString(" ").lowercase()

        val (type, reason) = decideDeviceType(
            isGateway = isGateway,
            openPorts = openPorts,
            text = combinedText,
            hasNetBios = nbResult != null
        )

        val friendly = listOfNotNull(
            nbResult?.first?.takeIf { it.isNotBlank() },
            passiveHit?.label?.takeIf { it.isNotBlank() },
            httpHint.substringBefore(" | ").takeIf { it.isNotBlank() && it.length <= 36 }
        ).firstOrNull()

        return DeviceFingerprint(
            deviceType = type,
            friendlyName = friendly,
            macFromNetBios = nbResult?.second,
            summary = reason,
            openPorts = openPorts
        )
    }

    private fun decideDeviceType(
        isGateway: Boolean,
        openPorts: List<Int>,
        text: String,
        hasNetBios: Boolean
    ): Pair<DeviceType, String> {
        if (isGateway) {
            return DeviceType.ROUTER_AP to "Gateway padrão da rede"
        }

        // 1. Impressora
        val printerKeywords = listOf("printer", "impressora", "laserjet", "deskjet", "officejet", "epson", "brother", "canon", "ricoh", "kyocera", "lexmark", "xerox", "_ipp", "_printer", "jetdirect", "hp ")
        if (9100 in openPorts || 631 in openPorts || 515 in openPorts || printerKeywords.any { text.contains(it) }) {
            val detail = buildString {
                append("Impressora detectada")
                val p = openPorts.filter { it in listOf(9100, 631, 515) }
                if (p.isNotEmpty()) append(" (portas ${p.joinToString()})")
            }
            return DeviceType.PRINTER to detail
        }

        // 2. Câmera IP / DVR / NVR
        val camKeywords = listOf("hikvision", "dahua", "onvif", "ipcam", "camera", "câmera", "dvr", "nvr", "axis", "xmeye", "mibo", "rtsp", "netvideo")
        if (554 in openPorts || 37777 in openPorts || 34567 in openPorts || camKeywords.any { text.contains(it) }) {
            val detail = buildString {
                append("Câmera IP / DVR")
                val p = openPorts.filter { it in listOf(554, 37777, 8000, 34567) }
                if (p.isNotEmpty()) append(" (portas ${p.joinToString()})")
            }
            return DeviceType.CAMERA_DVR to detail
        }

        // 3. Smart TV / Streaming
        val tvKeywords = listOf("bravia", "webos", "tizen", "smarttv", "smart tv", "samsung tv", "lg tv", "chromecast", "googlecast", "roku", "firetv", "android tv", "mediarenderer", "dlna", "airplay", "apple tv", "philips tv", "tcl")
        if (8008 in openPorts || 8009 in openPorts || 8001 in openPorts || 8060 in openPorts || 3000 in openPorts || 7000 in openPorts || tvKeywords.any { text.contains(it) }) {
            val detail = when {
                8008 in openPorts || 8009 in openPorts || text.contains("googlecast") || text.contains("chromecast") ->
                    "Smart TV / Chromecast (Cast ativo)"
                8001 in openPorts || text.contains("tizen") -> "Smart TV Samsung"
                3000 in openPorts || text.contains("webos") -> "Smart TV LG (webOS)"
                8060 in openPorts || text.contains("roku") -> "Smart TV / Roku"
                7000 in openPorts || text.contains("airplay") -> "Apple TV / AirPlay"
                else -> "Smart TV / Dispositivo de Mídia (UPnP/DLNA)"
            }
            return DeviceType.SMART_TV to detail
        }

        // 4. Roteador / AP / Switch
        val netKeywords = listOf("ubiquiti", "unifi", "mikrotik", "routeros", "cisco", "aruba", "fortinet", "tp-link", "intelbras", "switch", "access point", "router", "internetgatewaydevice", "openwrt", "huawei")
        if (8291 in openPorts || 53 in openPorts || netKeywords.any { text.contains(it) }) {
            return DeviceType.ROUTER_AP to "Equipamento de rede (AP / Switch / Roteador)"
        }

        // 5. Notebook / PC / Servidor
        val pcKeywords = listOf("desktop-", "laptop-", "notebook", "workstation", "windows", "macbook", "imac", "_smb", "dell", "lenovo", "asus", "acer", "ubuntu", "debian")
        if (445 in openPorts || 3389 in openPorts || 135 in openPorts || 139 in openPorts || 5900 in openPorts || hasNetBios || pcKeywords.any { text.contains(it) }) {
            val detail = when {
                hasNetBios -> "Computador / Notebook (NetBIOS ativo)"
                3389 in openPorts || 445 in openPorts -> "PC / Notebook Windows (SMB/RDP)"
                else -> "Computador / Notebook / Servidor"
            }
            return DeviceType.PC_NOTEBOOK to detail
        }

        // 6. Celular / Tablet
        val mobKeywords = listOf("iphone", "ipad", "android", "galaxy", "xiaomi", "motorola", "pixel", "redmi", "poco", "oneplus", "apple-mobdev")
        if (62078 in openPorts || 5555 in openPorts || mobKeywords.any { text.contains(it) }) {
            return DeviceType.MOBILE to if (62078 in openPorts) "iPhone / iPad (iOS)" else "Smartphone / Tablet"
        }

        // 7. IoT
        val iotKeywords = listOf("espressif", "esp32", "esp8266", "tuya", "shelly", "sonoff", "alexa", "echo", "smart plug", "lamp")
        if (1883 in openPorts || iotKeywords.any { text.contains(it) }) {
            return DeviceType.IOT to "Dispositivo IoT / Automação"
        }

        // 8. Fallback with clear explanation
        return if (openPorts.isEmpty()) {
            DeviceType.UNKNOWN to "Sem portas abertas (provável Celular ou Notebook com firewall fechado)"
        } else {
            DeviceType.UNKNOWN to "Serviços ativos nas portas ${openPorts.joinToString()}"
        }
    }

    /**
     * Sends a standard NetBIOS Node Status (NBSTAT) UDP request to port 137.
     * Returns Pair(netbiosName, macAddress) when supported (Windows, Samba, NAS, Printers).
     */
    private fun queryNetBios(ip: String, timeoutMs: Int): Pair<String, String?>? {
        val request = byteArrayOf(
            0x13, 0x37, 0x00, 0x00, 0x00, 0x01, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x20,
            0x43, 0x4B, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
            0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
            0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
            0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
            0x00, 0x00, 0x21, 0x00, 0x01
        )
        return try {
            DatagramSocket().use { socket ->
                socket.soTimeout = timeoutMs
                val addr = InetAddress.getByName(ip)
                socket.send(DatagramPacket(request, request.size, addr, 137))
                val buf = ByteArray(1024)
                val pkt = DatagramPacket(buf, buf.size)
                socket.receive(pkt)
                if (pkt.length < 57) return null

                val numNames = buf[56].toInt() and 0xFF
                var hostName = ""
                var offset = 57
                for (i in 0 until numNames) {
                    if (offset + 18 > pkt.length) break
                    val name = String(buf, offset, 15, Charsets.US_ASCII).trim()
                    val type = buf[offset + 15].toInt() and 0xFF
                    val flags = buf[offset + 16].toInt() and 0xFF
                    val isGroup = (flags and 0x80) != 0
                    if (!isGroup && (type == 0x00 || type == 0x20) && hostName.isBlank()) {
                        hostName = name
                    }
                    offset += 18
                }
                var mac: String? = null
                if (offset + 6 <= pkt.length) {
                    val m = (0 until 6).joinToString(":") { idx ->
                        "%02X".format(buf[offset + idx].toInt() and 0xFF)
                    }
                    if (m != "00:00:00:00:00:00") mac = m
                }
                if (hostName.isNotBlank() || mac != null) Pair(hostName, mac) else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun grabHttpTitleAndServer(urlStr: String): String {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 350
                readTimeout = 450
                instanceFollowRedirects = true
                requestMethod = "GET"
            }
            val server = conn.getHeaderField("Server").orEmpty()
            val body = try {
                BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                    val chars = CharArray(3072)
                    val read = reader.read(chars)
                    if (read > 0) String(chars, 0, read) else ""
                }
            } catch (_: Exception) {
                ""
            }
            conn.disconnect()
            val title = titleRegex.find(body)?.groupValues?.get(1)
                ?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
            val fn = friendlyNameRegex.find(body)?.groupValues?.get(1)?.trim().orEmpty()
            listOf(fn, title, server).filter { it.isNotBlank() }.distinct().joinToString(" | ").take(90)
        } catch (_: Exception) {
            ""
        }
    }

    private fun fetchShortText(urlStr: String, timeoutMs: Int): String? {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                requestMethod = "GET"
            }
            val text = BufferedReader(InputStreamReader(conn.inputStream)).use { reader ->
                val chars = CharArray(4096)
                val read = reader.read(chars)
                if (read > 0) String(chars, 0, read) else ""
            }
            conn.disconnect()
            text
        } catch (_: Exception) {
            null
        }
    }

    private fun isTcpOpen(ip: String, port: Int, timeoutMs: Int): Boolean {
        return try {
            Socket().use { s ->
                s.connect(InetSocketAddress(ip, port), timeoutMs)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun buildMdnsPtrQuery(name: String): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        // Header: ID=0, Flags=0, QDCOUNT=1
        out.write(byteArrayOf(0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0))
        name.split(".").forEach { label ->
            val b = label.toByteArray(Charsets.UTF_8)
            out.write(b.size)
            out.write(b)
        }
        out.write(0)
        // QTYPE=PTR (12), QCLASS=IN (1)
        out.write(byteArrayOf(0, 12, 0, 1))
        return out.toByteArray()
    }

    private fun extractPrintableAscii(data: ByteArray, length: Int): String {
        val sb = StringBuilder()
        var lastWasSpace = true
        for (i in 0 until length) {
            val c = data[i].toInt() and 0xFF
            if (c in 32..126) {
                sb.append(c.toChar())
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        return sb.toString().trim()
    }

    private fun extractMdnsFriendlyName(ascii: String): String {
        val tokens = ascii.split(" ").filter {
            it.length in 3..32 && !it.startsWith("_") && !it.equals("local", true) && !it.equals("tcp", true)
        }
        return tokens.firstOrNull().orEmpty()
    }
}
