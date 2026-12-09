package com.netrecon.app.data

enum class AuditSeverity {
    CRITICAL, HIGH, MEDIUM, INFO, OK
}

enum class TerminalLevel {
    CMD, OK, INFO, WARN, ERR
}

data class TerminalLine(
    val timestamp: String,
    val level: TerminalLevel,
    val text: String
)

data class WifiApInfo(
    val ssid: String,
    val bssid: String,
    val vendor: String,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val channel: Int,
    val band: String,
    val security: String,
    val hasWps: Boolean,
    val isConnected: Boolean = false
)

data class ActiveWifiState(
    val isConnected: Boolean = false,
    val ssid: String = "<desconectado>",
    val bssid: String = "--:--:--:--:--:--",
    val vendor: String = "Desconhecido",
    val rssiDbm: Int = -100,
    val linkSpeedMbps: Int = 0,
    val frequencyMhz: Int = 0,
    val channel: Int = 0,
    val band: String = "-",
    val localIp: String = "-",
    val subnetMask: String = "-",
    val cidrPrefix: Int = 24,
    val gatewayIp: String = "-",
    val dnsServers: List<String> = emptyList()
)

data class RoamingEvent(
    val timestamp: String,
    val fromBssid: String,
    val toBssid: String,
    val ssid: String,
    val rssiDbm: Int
)

enum class DeviceType(val badge: String, val label: String) {
    ROUTER_AP("NET", "Roteador / AP / Switch"),
    PC_NOTEBOOK("PC", "Notebook / PC"),
    MOBILE("MOB", "Celular / Tablet"),
    SMART_TV("TV", "Smart TV / Streaming"),
    PRINTER("PRN", "Impressora"),
    CAMERA_DVR("CAM", "Câmera / DVR"),
    IOT("IOT", "Dispositivo IoT"),
    UNKNOWN("???", "Desconhecido / Firewall")
}

data class LanHost(
    val ip: String,
    val mac: String,
    val vendor: String,
    val hostname: String,
    val latencyMs: Long,
    val isGateway: Boolean = false,
    val isLocalDevice: Boolean = false,
    val openHints: List<Int> = emptyList(),
    val deviceType: DeviceType = DeviceType.UNKNOWN,
    val deviceSummary: String = ""
)

data class PingSample(
    val seq: Int,
    val latencyMs: Float?,
    val success: Boolean,
    val isDuplicate: Boolean = false
)

data class PingStats(
    val target: String = "",
    val sent: Int = 0,
    val received: Int = 0,
    val duplicateCount: Int = 0,
    val lossPercent: Float = 0f,
    val minMs: Float = 0f,
    val avgMs: Float = 0f,
    val maxMs: Float = 0f,
    val jitterMs: Float = 0f,
    val samples: List<PingSample> = emptyList(),
    val isRunning: Boolean = false
)

data class TraceHop(
    val ttl: Int,
    val ip: String,
    val hostname: String,
    val latencyMs: Float?,
    val reachedTarget: Boolean = false
)

data class HttpCheckResult(
    val url: String,
    val statusCode: Int,
    val latencyMs: Long,
    val serverHeader: String,
    val ok: Boolean,
    val message: String
)

data class SpeedTestResult(
    val downloadMbps: Float = 0f,
    val bytesTransferred: Long = 0L,
    val durationMs: Long = 0L,
    val endpoint: String = "",
    val error: String? = null
)

data class PortResult(
    val port: Int,
    val service: String,
    val isOpen: Boolean,
    val banner: String = "",
    val risk: AuditSeverity = AuditSeverity.INFO,
    val riskNote: String = ""
)

data class TlsCertInfo(
    val subject: String,
    val issuer: String,
    val validUntil: String,
    val isExpired: Boolean
)

data class AuditFinding(
    val title: String,
    val detail: String,
    val severity: AuditSeverity,
    val category: String
)

data class FieldReport(
    val id: String,
    val pointName: String,
    val timestamp: String,
    val wifiState: ActiveWifiState,
    val visibleApsCount: Int,
    val lanHostsCount: Int,
    val pingStats: PingStats,
    val traceHops: List<TraceHop>,
    val openPorts: List<PortResult>,
    val findings: List<AuditFinding>
)

// --- v2.0 Loop & STP/SNMP Models ---

data class BroadcastCheckResult(
    val durationSec: Int = 0,
    val packetsCaptured: Int = 0,
    val packetsPerSecond: Float = 0f,
    val gatewayAvgMs: Float = 0f,
    val gatewayLossPct: Float = 0f,
    val duplicatePings: Int = 0,
    val wifiRssiDbm: Int = -100,
    val severity: AuditSeverity = AuditSeverity.INFO,
    val verdict: String = "",
    val detail: String = ""
)

data class StpPortAlert(
    val bridgePort: Int,
    val ifIndex: Int,
    val portName: String,
    val portAlias: String,
    val stpStateCode: Int,
    val stpStateLabel: String,
    val adminUpOperDown: Boolean = false,
    val severity: AuditSeverity
)

data class SwitchStpReport(
    val ip: String,
    val sysName: String,
    val topChanges: Long,
    val timeSinceTopChangeSec: Long?,
    val blockedOrErrorPorts: List<StpPortAlert>,
    val totalStpPorts: Int,
    val reachable: Boolean,
    val error: String? = null
)

// --- v2.0 Contextual Help & Interactive Playbooks ---

enum class ToolActionId {
    OPEN_HUD,
    OPEN_WIFI,
    START_WIFI_SCAN,
    TOGGLE_WALKING,
    OPEN_LAN,
    START_LAN_SCAN,
    OPEN_TOOLS,
    START_PING_GW,
    START_TRACEROUTE,
    START_DNS_HTTP,
    START_SPEEDTEST,
    OPEN_LOOP,
    START_BROADCAST_CHECK,
    START_SNMP_STP,
    OPEN_AUDIT,
    START_AUDIT_GW,
    OPEN_REPORTS
}

data class FeatureHelp(
    val id: String,
    val title: String,
    val whatItIs: String,
    val whatItTests: String,
    val diagnostics: List<String>,
    val whenToUse: List<String>
)

sealed class HelpSegment {
    data class Plain(val text: String) : HelpSegment()
    data class ToolLink(val label: String, val action: ToolActionId) : HelpSegment()
}

data class HelpStep(
    val stepTitle: String,
    val segments: List<HelpSegment>
)

data class HelpPlaybook(
    val id: String,
    val tag: String,
    val title: String,
    val symptomSummary: String,
    val severity: AuditSeverity,
    val steps: List<HelpStep>,
    val quickTip: String
)
