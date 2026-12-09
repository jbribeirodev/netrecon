package com.netrecon.app.engine

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import com.netrecon.app.data.ActiveWifiState
import com.netrecon.app.data.AuditFinding
import com.netrecon.app.data.AuditSeverity
import com.netrecon.app.data.OuiLookup
import com.netrecon.app.data.WifiApInfo
import java.net.Inet4Address

class WifiRadarEngine(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    @Suppress("DEPRECATION")
    fun triggerScan(): Boolean {
        return try {
            wifiManager.startScan()
        } catch (_: Exception) {
            false
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun getScannedAps(connectedBssid: String?): List<WifiApInfo> {
        val raw: List<ScanResult> = try {
            wifiManager.scanResults ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }

        return raw.map { sr ->
            val rawSsid = sr.SSID ?: ""
            val ssid = if (rawSsid.isBlank()) "<Oculta>" else rawSsid
            val bssid = sr.BSSID?.uppercase() ?: "--:--:--:--:--:--"
            val freq = sr.frequency
            val ch = frequencyToChannel(freq)
            val band = frequencyToBand(freq)
            val caps = sr.capabilities ?: ""
            val security = parseSecurity(caps)
            val hasWps = caps.contains("WPS", ignoreCase = true)
            WifiApInfo(
                ssid = ssid,
                bssid = bssid,
                vendor = OuiLookup.lookup(bssid),
                rssiDbm = sr.level,
                frequencyMhz = freq,
                channel = ch,
                band = band,
                security = security,
                hasWps = hasWps,
                isConnected = connectedBssid != null && bssid.equals(connectedBssid, ignoreCase = true)
            )
        }.sortedByDescending { it.rssiDbm }
            .distinctBy { "${it.bssid}_${it.frequencyMhz}" }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun getActiveWifiState(): ActiveWifiState {
        val activeNetwork = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork)
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (!isWifi) {
            return ActiveWifiState(isConnected = false)
        }

        val info = try {
            wifiManager.connectionInfo
        } catch (_: Exception) {
            null
        }

        val ssid = info?.ssid?.trim('"')?.takeIf { it.isNotBlank() && it != "<unknown ssid>" }
            ?: "<Wi-Fi ativo>"
        val bssid = info?.bssid?.uppercase() ?: "--:--:--:--:--:--"
        val rssi = info?.rssi ?: -100
        val speed = info?.linkSpeed ?: 0
        val freq = info?.frequency ?: 0

        val linkProps = connectivityManager.getLinkProperties(activeNetwork)
        var localIp = "-"
        var prefix = 24
        linkProps?.linkAddresses?.firstOrNull { it.address is Inet4Address }?.let { addr ->
            localIp = addr.address.hostAddress ?: "-"
            prefix = addr.prefixLength
        }

        val gateway = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress
            ?: linkProps?.routes?.firstOrNull { it.gateway is Inet4Address }?.gateway?.hostAddress
            ?: intToIp(wifiManager.dhcpInfo?.gateway ?: 0)

        val dnsList = linkProps?.dnsServers
            ?.filterIsInstance<Inet4Address>()
            ?.mapNotNull { it.hostAddress }
            ?: emptyList()

        return ActiveWifiState(
            isConnected = true,
            ssid = ssid,
            bssid = bssid,
            vendor = OuiLookup.lookup(bssid),
            rssiDbm = rssi,
            linkSpeedMbps = speed,
            frequencyMhz = freq,
            channel = frequencyToChannel(freq),
            band = frequencyToBand(freq),
            localIp = localIp,
            subnetMask = prefixToMask(prefix),
            cidrPrefix = prefix,
            gatewayIp = gateway,
            dnsServers = dnsList
        )
    }

    fun analyzeWifiSecurity(aps: List<WifiApInfo>, active: ActiveWifiState): List<AuditFinding> {
        val findings = mutableListOf<AuditFinding>()

        // 1. Rogue AP / Evil Twin heuristic: same SSID broadcasting mixed security modes
        val bySsid = aps.filter { it.ssid != "<Oculta>" }.groupBy { it.ssid }
        for ((ssid, group) in bySsid) {
            val secModes = group.map { it.security }.distinct()
            if (secModes.size > 1 && secModes.contains("ABERTA")) {
                findings.add(
                    AuditFinding(
                        title = "Possível Rogue AP / Evil Twin: $ssid",
                        detail = "O SSID '$ssid' aparece simultaneamente com segurança ${secModes.joinToString(" e ")} (${group.size} BSSIDs).",
                        severity = AuditSeverity.CRITICAL,
                        category = "WI-FI"
                    )
                )
            }
        }

        // 2. Weak security on visible APs
        val openAps = aps.filter { it.security == "ABERTA" }
        if (openAps.isNotEmpty()) {
            findings.add(
                AuditFinding(
                    title = "${openAps.size} antena(s) sem criptografia (ABERTA)",
                    detail = openAps.take(4).joinToString(", ") { "${it.ssid} (${it.bssid})" },
                    severity = AuditSeverity.HIGH,
                    category = "WI-FI"
                )
            )
        }

        val wepOrWpa1 = aps.filter { it.security == "WEP" || it.security == "WPA" }
        if (wepOrWpa1.isNotEmpty()) {
            findings.add(
                AuditFinding(
                    title = "${wepOrWpa1.size} antena(s) com criptografia legada (WEP/WPA)",
                    detail = wepOrWpa1.take(4).joinToString(", ") { "${it.ssid} [${it.security}]" },
                    severity = AuditSeverity.HIGH,
                    category = "WI-FI"
                )
            )
        }

        val wpsAps = aps.filter { it.hasWps }
        if (wpsAps.isNotEmpty()) {
            findings.add(
                AuditFinding(
                    title = "${wpsAps.size} AP(s) com WPS ativo",
                    detail = "Recomenda-se desativar WPS em redes corporativas: ${wpsAps.take(3).joinToString { it.ssid }}",
                    severity = AuditSeverity.MEDIUM,
                    category = "WI-FI"
                )
            )
        }

        // 3. 2.4 GHz channel overlap check
        val nonStandard24 = aps.filter { it.band == "2.4 GHz" && it.channel !in listOf(1, 6, 11) }
        if (nonStandard24.isNotEmpty()) {
            findings.add(
                AuditFinding(
                    title = "Interferência de canal 2.4 GHz (${nonStandard24.size} APs)",
                    detail = "APs fora dos canais 1, 6 e 11 detectados: canais ${nonStandard24.map { it.channel }.distinct().sorted().joinToString()}.",
                    severity = AuditSeverity.INFO,
                    category = "RF / WI-FI"
                )
            )
        }

        // 4. Current signal coverage health
        if (active.isConnected && active.rssiDbm < -76) {
            findings.add(
                AuditFinding(
                    title = "Sinal fraco no ponto atual (${active.rssiDbm} dBm)",
                    detail = "Antena ${active.bssid} (${active.vendor}) no canal ${active.channel} está abaixo do ideal (-67 dBm).",
                    severity = AuditSeverity.MEDIUM,
                    category = "COBERTURA"
                )
            )
        }

        if (findings.isEmpty()) {
            findings.add(
                AuditFinding(
                    title = "Ambiente Wi-Fi dentro dos padrões",
                    detail = "Nenhuma anomalia crítica de criptografia ou Rogue AP detectada nesta varredura.",
                    severity = AuditSeverity.OK,
                    category = "WI-FI"
                )
            )
        }

        return findings
    }

    companion object {
        fun frequencyToChannel(freqMhz: Int): Int {
            return when {
                freqMhz == 2484 -> 14
                freqMhz in 2412..2472 -> (freqMhz - 2407) / 5
                freqMhz in 5170..5825 -> (freqMhz - 5000) / 5
                freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
                else -> 0
            }
        }

        fun frequencyToBand(freqMhz: Int): String {
            return when {
                freqMhz in 2400..2500 -> "2.4 GHz"
                freqMhz in 4900..5900 -> "5 GHz"
                freqMhz >= 5925 -> "6 GHz"
                else -> "-"
            }
        }

        fun parseSecurity(capabilities: String): String {
            val u = capabilities.uppercase()
            return when {
                u.contains("SAE") || u.contains("WPA3") -> "WPA3"
                u.contains("WPA2") || u.contains("RSN") -> "WPA2"
                u.contains("WPA") -> "WPA"
                u.contains("WEP") -> "WEP"
                else -> "ABERTA"
            }
        }

        fun prefixToMask(prefix: Int): String {
            val clamped = prefix.coerceIn(0, 32)
            val mask = if (clamped == 0) 0 else (-1 shl (32 - clamped))
            return "${(mask ushr 24) and 0xFF}.${(mask ushr 16) and 0xFF}.${(mask ushr 8) and 0xFF}.${mask and 0xFF}"
        }

        fun intToIp(ip: Int): String {
            if (ip == 0) return "-"
            return "${ip and 0xFF}.${(ip shr 8) and 0xFF}.${(ip shr 16) and 0xFF}.${(ip shr 24) and 0xFF}"
        }
    }
}
