package com.netrecon.app.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.netrecon.app.data.ActiveWifiState
import com.netrecon.app.data.AuditFinding
import com.netrecon.app.data.AuditSeverity
import com.netrecon.app.data.BroadcastCheckResult
import com.netrecon.app.data.FeatureHelp
import com.netrecon.app.data.FieldReport
import com.netrecon.app.data.HttpCheckResult
import com.netrecon.app.data.LanHost
import com.netrecon.app.data.PingSample
import com.netrecon.app.data.PingStats
import com.netrecon.app.data.PortResult
import com.netrecon.app.data.RoamingEvent
import com.netrecon.app.data.SpeedTestResult
import com.netrecon.app.data.SwitchStpReport
import com.netrecon.app.data.TerminalLevel
import com.netrecon.app.data.TerminalLine
import com.netrecon.app.data.TlsCertInfo
import com.netrecon.app.data.ToolActionId
import com.netrecon.app.data.TraceHop
import com.netrecon.app.data.WifiApInfo
import com.netrecon.app.engine.AppUpdaterEngine
import com.netrecon.app.engine.LanScannerEngine
import com.netrecon.app.engine.LoopDetectorEngine
import com.netrecon.app.engine.NetToolsEngine
import com.netrecon.app.engine.ReportExporter
import com.netrecon.app.engine.SecAuditEngine
import com.netrecon.app.engine.UpdateServerCheckResult
import com.netrecon.app.engine.WifiRadarEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class NavTab(val label: String, val cmd: String) {
    DASHBOARD("HUD", "hud"),
    WIFI("WI-FI", "radar"),
    LAN("LAN", "lan"),
    TOOLS("NET", "net"),
    LOOP("LOOP", "stp"),
    AUDIT("SEC", "sec"),
    REPORTS("LOGS", "rpt")
}

data class NetReconUiState(
    val selectedTab: NavTab = NavTab.DASHBOARD,
    val showHelpCenter: Boolean = false,
    val showUpdateDialog: Boolean = false,
    val updateServerInput: String = "192.168.1.100:8080",
    val isCheckingUpdate: Boolean = false,
    val updateCheckResult: UpdateServerCheckResult? = null,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateDownloadError: String? = null,
    val activeHelpDialog: FeatureHelp? = null,
    val permissionsGranted: Boolean = false,
    val activeWifi: ActiveWifiState = ActiveWifiState(),
    val rssiHistory: List<Float> = emptyList(),
    val wifiAps: List<WifiApInfo> = emptyList(),
    val roamingEvents: List<RoamingEvent> = emptyList(),
    val isWalkingMode: Boolean = false,
    val isWifiScanning: Boolean = false,
    val lanHosts: List<LanHost> = emptyList(),
    val isLanScanning: Boolean = false,
    val lanScanProgress: Float = 0f,
    val toolTarget: String = "8.8.8.8",
    val pingStats: PingStats = PingStats(),
    val traceHops: List<TraceHop> = emptyList(),
    val isTracing: Boolean = false,
    val routingLoopAlert: String? = null,
    val dnsResults: List<String> = emptyList(),
    val httpResult: HttpCheckResult? = null,
    val speedResult: SpeedTestResult? = null,
    val isSpeedTesting: Boolean = false,
    val broadcastResult: BroadcastCheckResult? = null,
    val isBroadcastChecking: Boolean = false,
    val switchTargetsInput: String = "",
    val snmpCommunity: String = "public",
    val switchStpReports: List<SwitchStpReport> = emptyList(),
    val isSnmpScanning: Boolean = false,
    val snmpScanProgress: Float = 0f,
    val auditTarget: String = "",
    val lastAuditedTarget: String = "",
    val portsScannedCount: Int = 0,
    val openPorts: List<PortResult> = emptyList(),
    val tlsCert: TlsCertInfo? = null,
    val auditFindings: List<AuditFinding> = emptyList(),
    val isAuditing: Boolean = false,
    val portScanProgress: Float = 0f,
    val reports: List<FieldReport> = emptyList(),
    val isFullTestRunning: Boolean = false,
    val terminalExpanded: Boolean = false,
    val terminalLines: List<TerminalLine> = emptyList()
)

class NetReconViewModel(application: Application) : AndroidViewModel(application) {

    private val wifiEngine = WifiRadarEngine(application)
    private val lanEngine = LanScannerEngine(application)
    private val netTools = NetToolsEngine()
    private val loopEngine = LoopDetectorEngine(application)
    private val secAudit = SecAuditEngine()
    private val reportExporter = ReportExporter(application)
    private val appUpdater = AppUpdaterEngine(application)

    private val _uiState = MutableStateFlow(NetReconUiState())
    val uiState: StateFlow<NetReconUiState> = _uiState.asStateFlow()

    private var lastBssid: String? = null
    private var pingJob: Job? = null
    private var traceJob: Job? = null
    private var lanJob: Job? = null
    private var auditJob: Job? = null
    private var snmpJob: Job? = null
    private var receiverRegistered = false

    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val fullDateFmt = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())

    private val wifiScanReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshWifiResults()
        }
    }

    init {
        log(TerminalLevel.OK, "NETRECON v2.2 // VER AGORA + CACHE ZERO + UPDATE OTA")
        log(TerminalLevel.INFO, "Toque em [?] em qualquer card ou em [? AJUDA] no topo")
        _uiState.update { it.copy(updateServerInput = appUpdater.getSavedServerAddress()) }
        try {
            @Suppress("DEPRECATION")
            val filter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
            ContextCompat.registerReceiver(
                application,
                wifiScanReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        } catch (_: Exception) {
        }
        startTelemetryLoop()
    }

    override fun onCleared() {
        super.onCleared()
        if (receiverRegistered) {
            try {
                getApplication<Application>().unregisterReceiver(wifiScanReceiver)
            } catch (_: Exception) {
            }
        }
    }

    fun onPermissionsUpdated(granted: Boolean) {
        _uiState.update { it.copy(permissionsGranted = granted) }
        if (granted) {
            log(TerminalLevel.OK, "Permissões Wi-Fi/Localização concedidas")
            refreshActiveWifi()
            scanWifi()
        } else {
            log(TerminalLevel.WARN, "Conceda permissão de Localização para ler BSSID e antenas")
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(selectedTab = tab, showHelpCenter = false) }
    }

    fun openHelpCenter() {
        _uiState.update { it.copy(showHelpCenter = !it.showHelpCenter) }
    }

    fun closeHelpCenter() {
        _uiState.update { it.copy(showHelpCenter = false) }
    }

    fun showFeatureHelp(help: FeatureHelp) {
        _uiState.update { it.copy(activeHelpDialog = help) }
    }

    fun dismissFeatureHelp() {
        _uiState.update { it.copy(activeHelpDialog = null) }
    }

    fun openUpdateDialog() {
        _uiState.update {
            it.copy(
                showUpdateDialog = true,
                updateCheckResult = null,
                updateDownloadError = null,
                updateDownloadProgress = 0f
            )
        }
    }

    fun closeUpdateDialog() {
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun updateServerAddressInput(addr: String) {
        _uiState.update { it.copy(updateServerInput = addr) }
    }

    fun checkUpdateServer() {
        val raw = _uiState.value.updateServerInput.trim()
        if (raw.isBlank()) {
            _uiState.update {
                it.copy(
                    updateCheckResult = UpdateServerCheckResult(
                        reachable = false,
                        baseUrl = "",
                        errorDetail = "Digite o IP (e porta, ex.: 192.168.1.100:8080) do servidor local no seu computador."
                    )
                )
            }
            return
        }
        log(TerminalLevel.CMD, "update --check $raw")
        _uiState.update {
            it.copy(isCheckingUpdate = true, updateCheckResult = null, updateDownloadError = null)
        }
        viewModelScope.launch {
            val res = appUpdater.checkServer(raw)
            _uiState.update { it.copy(isCheckingUpdate = false, updateCheckResult = res) }
            if (res.reachable) {
                log(TerminalLevel.OK, "Servidor de atualização online: ${res.baseUrl} (${res.serverVersion})")
            } else {
                log(TerminalLevel.ERR, "Servidor inacessível: ${res.baseUrl}")
            }
        }
    }

    fun downloadAndInstallUpdate() {
        val check = _uiState.value.updateCheckResult ?: return
        if (!check.reachable || _uiState.value.isDownloadingUpdate) return
        log(TerminalLevel.CMD, "update --download ${check.baseUrl}${check.apkPath}")
        _uiState.update {
            it.copy(isDownloadingUpdate = true, updateDownloadProgress = 0f, updateDownloadError = null)
        }
        viewModelScope.launch {
            val result = appUpdater.downloadAndInstallApk(check.baseUrl, check.apkPath) { pct ->
                _uiState.update { it.copy(updateDownloadProgress = pct) }
            }
            _uiState.update { it.copy(isDownloadingUpdate = false) }
            result.onSuccess {
                log(TerminalLevel.OK, "APK baixado! Abrindo instalador do Android...")
            }.onFailure { err ->
                val msg = err.message ?: "Erro ao baixar APK"
                _uiState.update { it.copy(updateDownloadError = msg) }
                log(TerminalLevel.ERR, "Falha no update: $msg")
            }
        }
    }

    fun executeToolLink(action: ToolActionId) {
        _uiState.update { it.copy(showHelpCenter = false) }
        when (action) {
            ToolActionId.OPEN_HUD -> selectTab(NavTab.DASHBOARD)
            ToolActionId.OPEN_WIFI -> selectTab(NavTab.WIFI)
            ToolActionId.START_WIFI_SCAN -> {
                selectTab(NavTab.WIFI)
                scanWifi()
            }
            ToolActionId.TOGGLE_WALKING -> {
                selectTab(NavTab.WIFI)
                if (!_uiState.value.isWalkingMode) toggleWalkingMode()
            }
            ToolActionId.OPEN_LAN -> selectTab(NavTab.LAN)
            ToolActionId.START_LAN_SCAN -> {
                selectTab(NavTab.LAN)
                scanLan()
            }
            ToolActionId.OPEN_TOOLS -> selectTab(NavTab.TOOLS)
            ToolActionId.START_PING_GW -> {
                val gw = _uiState.value.activeWifi.gatewayIp.takeIf { it != "-" } ?: "8.8.8.8"
                selectTab(NavTab.TOOLS)
                runPing(gw)
            }
            ToolActionId.START_TRACEROUTE -> {
                selectTab(NavTab.TOOLS)
                runTraceroute("8.8.8.8")
            }
            ToolActionId.START_DNS_HTTP -> {
                selectTab(NavTab.TOOLS)
                runDnsAndHttpCheck("google.com")
            }
            ToolActionId.START_SPEEDTEST -> {
                selectTab(NavTab.TOOLS)
                runSpeedTest()
            }
            ToolActionId.OPEN_LOOP -> selectTab(NavTab.LOOP)
            ToolActionId.START_BROADCAST_CHECK -> {
                selectTab(NavTab.LOOP)
                runBroadcastCheck()
            }
            ToolActionId.START_SNMP_STP -> {
                selectTab(NavTab.LOOP)
                runSnmpStpScan()
            }
            ToolActionId.OPEN_AUDIT -> selectTab(NavTab.AUDIT)
            ToolActionId.START_AUDIT_GW -> {
                val gw = _uiState.value.activeWifi.gatewayIp.takeIf { it != "-" }
                selectTab(NavTab.AUDIT)
                if (gw != null) runSecurityAudit(gw)
            }
            ToolActionId.OPEN_REPORTS -> selectTab(NavTab.REPORTS)
        }
    }

    fun toggleTerminalExpanded() {
        _uiState.update { it.copy(terminalExpanded = !it.terminalExpanded) }
    }

    fun clearTerminal() {
        _uiState.update { it.copy(terminalLines = emptyList()) }
        log(TerminalLevel.CMD, "clear")
    }

    fun updateToolTarget(target: String) {
        _uiState.update { it.copy(toolTarget = target) }
    }

    fun updateAuditTarget(target: String) {
        _uiState.update { it.copy(auditTarget = target) }
    }

    fun updateSwitchTargetsInput(input: String) {
        _uiState.update { it.copy(switchTargetsInput = input) }
    }

    fun updateSnmpCommunity(community: String) {
        _uiState.update { it.copy(snmpCommunity = community) }
    }

    fun inspectHostInTools(ip: String) {
        _uiState.update { it.copy(toolTarget = ip, selectedTab = NavTab.TOOLS, showHelpCenter = false) }
        runPing(ip)
    }

    fun inspectHostInAudit(ip: String) {
        _uiState.update { it.copy(auditTarget = ip, selectedTab = NavTab.AUDIT, showHelpCenter = false) }
        runSecurityAudit(ip)
    }

    fun toggleWalkingMode() {
        val next = !_uiState.value.isWalkingMode
        _uiState.update { it.copy(isWalkingMode = next) }
        if (next) {
            log(TerminalLevel.CMD, "roaming-watch --start --interval 3s")
            log(TerminalLevel.OK, "Modo Caminhada ATIVO: registrando trocas de antena")
        } else {
            log(TerminalLevel.INFO, "Modo Caminhada pausado")
        }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            var tick = 0
            while (isActive) {
                refreshActiveWifi()
                if (_uiState.value.isWalkingMode && tick % 2 == 0) {
                    wifiEngine.triggerScan()
                    refreshWifiResults(silent = true)
                }
                tick++
                delay(2000L)
            }
        }
    }

    fun refreshActiveWifi() {
        val state = wifiEngine.getActiveWifiState()
        val prevBssid = lastBssid
        if (state.isConnected && state.bssid != "--:--:--:--:--:--") {
            if (prevBssid != null && !prevBssid.equals(state.bssid, ignoreCase = true)) {
                val event = RoamingEvent(
                    timestamp = nowTime(),
                    fromBssid = prevBssid,
                    toBssid = state.bssid,
                    ssid = state.ssid,
                    rssiDbm = state.rssiDbm
                )
                _uiState.update { it.copy(roamingEvents = (listOf(event) + it.roamingEvents).take(50)) }
                log(
                    TerminalLevel.WARN,
                    "ROAMING: $prevBssid -> ${state.bssid} (${state.rssiDbm} dBm)"
                )
            }
            lastBssid = state.bssid
        }

        _uiState.update { current ->
            val newHistory = if (state.isConnected && state.rssiDbm > -100) {
                (current.rssiHistory + state.rssiDbm.toFloat()).takeLast(32)
            } else current.rssiHistory

            val defaultAudit = if (current.auditTarget.isBlank() && state.gatewayIp != "-") {
                state.gatewayIp
            } else current.auditTarget

            val defaultSwitches = if (current.switchTargetsInput.isBlank() && state.gatewayIp != "-") {
                state.gatewayIp
            } else current.switchTargetsInput

            current.copy(
                activeWifi = state,
                rssiHistory = newHistory,
                auditTarget = defaultAudit,
                switchTargetsInput = defaultSwitches
            )
        }
    }

    fun scanWifi() {
        log(TerminalLevel.CMD, "wifi-radar --scan --oui")
        _uiState.update { it.copy(isWifiScanning = true) }
        val triggered = wifiEngine.triggerScan()
        if (!triggered) {
            log(TerminalLevel.WARN, "Scan limitado pelo Android (desative throttling no Modo Dev)")
        }
        viewModelScope.launch {
            delay(600L)
            refreshWifiResults()
            _uiState.update { it.copy(isWifiScanning = false) }
        }
    }

    private fun refreshWifiResults(silent: Boolean = false) {
        val active = wifiEngine.getActiveWifiState()
        val aps = wifiEngine.getScannedAps(active.bssid.takeIf { active.isConnected })
        val wifiFindings = wifiEngine.analyzeWifiSecurity(aps, active)

        _uiState.update { current ->
            val mergedFindings = (wifiFindings + current.auditFindings.filter {
                it.category != "WI-FI" && it.category != "RF / WI-FI" && it.category != "COBERTURA"
            }).sortedBy { it.severity.ordinal }
            current.copy(
                activeWifi = active,
                wifiAps = aps,
                auditFindings = mergedFindings
            )
        }
        if (!silent) {
            log(TerminalLevel.OK, "Radar Wi-Fi: ${aps.size} antena(s) detectada(s)")
        }
    }

    fun scanLan() {
        lanJob?.cancel()
        val wifi = wifiEngine.getActiveWifiState()
        _uiState.update { it.copy(activeWifi = wifi) }
        if (!wifi.isConnected || wifi.localIp == "-") {
            log(TerminalLevel.ERR, "Conecte-se a uma rede Wi-Fi para mapear IPs da LAN")
            return
        }

        val subnet = "${wifi.localIp.substringBeforeLast('.')}.0/24"
        log(TerminalLevel.CMD, "lan-scan --subnet $subnet --gw ${wifi.gatewayIp}")
        _uiState.update { it.copy(isLanScanning = true, lanHosts = emptyList(), lanScanProgress = 0f) }

        lanJob = viewModelScope.launch {
            val hosts = lanEngine.scanSubnet(
                wifiState = wifi,
                onProgress = { done, total ->
                    _uiState.update { it.copy(lanScanProgress = done.toFloat() / total.coerceAtLeast(1)) }
                },
                onHostFound = { host ->
                    _uiState.update { current ->
                        val updated = (current.lanHosts + host).distinctBy { it.ip }
                        current.copy(lanHosts = updated)
                    }
                    val tag = "[${host.deviceType.badge}]"
                    log(TerminalLevel.OK, "[+] ${host.ip} $tag ${host.hostname} (${host.latencyMs}ms)")
                }
            )
            _uiState.update {
                it.copy(
                    lanHosts = hosts,
                    isLanScanning = false,
                    lanScanProgress = 1f
                )
            }
            log(TerminalLevel.INFO, "Scan LAN concluído: ${hosts.size} host(s) ativo(s)")
        }
    }

    fun runBroadcastCheck() {
        if (_uiState.value.isBroadcastChecking) return
        val wifi = wifiEngine.getActiveWifiState()
        _uiState.update { it.copy(activeWifi = wifi, isBroadcastChecking = true) }
        log(TerminalLevel.CMD, "loop-watch --broadcast 5s --gw ${wifi.gatewayIp}")

        viewModelScope.launch {
            val result = loopEngine.runBroadcastAndSymptomCheck(wifiState = wifi, durationSec = 5) { msg ->
                log(TerminalLevel.INFO, msg)
            }
            _uiState.update { it.copy(isBroadcastChecking = false, broadcastResult = result) }
            val lvl = when (result.severity) {
                AuditSeverity.CRITICAL, AuditSeverity.HIGH -> TerminalLevel.ERR
                AuditSeverity.MEDIUM -> TerminalLevel.WARN
                else -> TerminalLevel.OK
            }
            log(lvl, result.verdict)
        }
    }

    fun runSnmpStpScan() {
        snmpJob?.cancel()
        val input = _uiState.value.switchTargetsInput.trim().ifBlank {
            _uiState.value.activeWifi.gatewayIp.takeIf { it != "-" } ?: ""
        }
        val targets = loopEngine.expandSwitchTargets(input)
        if (targets.isEmpty()) {
            log(TerminalLevel.ERR, "Informe ao menos um IP de switch (ex: 10.10.0.10 ou 10.10.0.1-20)")
            return
        }
        val community = _uiState.value.snmpCommunity.trim().ifBlank { "public" }
        log(TerminalLevel.CMD, "snmp-stp --targets ${targets.size} --comm $community --udp 161")
        _uiState.update {
            it.copy(
                switchTargetsInput = input,
                isSnmpScanning = true,
                snmpScanProgress = 0f,
                switchStpReports = emptyList()
            )
        }

        snmpJob = viewModelScope.launch {
            val reports = loopEngine.scanSwitchesStpSnmp(
                targets = targets,
                community = community,
                onProgress = { done, total ->
                    _uiState.update { it.copy(snmpScanProgress = done.toFloat() / total.coerceAtLeast(1)) }
                },
                onSwitchResult = { rep ->
                    if (rep.reachable) {
                        if (rep.blockedOrErrorPorts.isNotEmpty()) {
                            log(
                                TerminalLevel.ERR,
                                "[!] ${rep.sysName} (${rep.ip}): ${rep.blockedOrErrorPorts.size} porta(s) STP/ERR!"
                            )
                            rep.blockedOrErrorPorts.forEach { p ->
                                log(TerminalLevel.WARN, "    -> ${p.portName} ${p.portAlias} [${p.stpStateLabel}]")
                            }
                        } else {
                            log(TerminalLevel.OK, "[OK] ${rep.sysName} (${rep.ip}): sem bloqueio STP")
                        }
                    }
                }
            )
            _uiState.update {
                it.copy(
                    switchStpReports = reports,
                    isSnmpScanning = false,
                    snmpScanProgress = 1f
                )
            }
            val reachable = reports.count { it.reachable }
            val blocked = reports.sumOf { it.blockedOrErrorPorts.size }
            log(TerminalLevel.INFO, "SNMP STP finalizado: $reachable/${reports.size} switch(es) OK, $blocked alerta(s) de porta")
        }
    }

    fun runPing(customTarget: String? = null, count: Int = 10) {
        pingJob?.cancel()
        val target = (customTarget ?: _uiState.value.toolTarget).trim().ifBlank {
            _uiState.value.activeWifi.gatewayIp.takeIf { it != "-" } ?: "8.8.8.8"
        }
        log(TerminalLevel.CMD, "ping -c $count $target")
        _uiState.update {
            it.copy(
                toolTarget = target,
                pingStats = PingStats(target = target, isRunning = true)
            )
        }

        pingJob = viewModelScope.launch {
            val samples = mutableListOf<PingSample>()
            netTools.runPingSequence(target = target, count = count) { sample, raw ->
                samples.add(sample)
                val stats = computePingStats(target, samples, isRunning = true)
                _uiState.update { it.copy(pingStats = stats) }
                log(
                    if (sample.success) TerminalLevel.OK else TerminalLevel.ERR,
                    "[#${sample.seq}] $raw"
                )
            }
            val finalStats = computePingStats(target, samples, isRunning = false)
            _uiState.update { it.copy(pingStats = finalStats) }
            log(
                TerminalLevel.INFO,
                "PING $target: avg=${"%.1f".format(finalStats.avgMs)}ms jitter=${"%.1f".format(finalStats.jitterMs)}ms loss=${"%.0f".format(finalStats.lossPercent)}%"
            )
        }
    }

    fun stopPing() {
        pingJob?.cancel()
        _uiState.update { it.copy(pingStats = it.pingStats.copy(isRunning = false)) }
        log(TerminalLevel.WARN, "Ping interrompido")
    }

    fun runTraceroute(customTarget: String? = null) {
        traceJob?.cancel()
        val target = (customTarget ?: _uiState.value.toolTarget).trim().ifBlank { "8.8.8.8" }
        log(TerminalLevel.CMD, "traceroute -m 18 $target")
        _uiState.update {
            it.copy(
                toolTarget = target,
                traceHops = emptyList(),
                isTracing = true,
                routingLoopAlert = null
            )
        }

        traceJob = viewModelScope.launch {
            val hops = netTools.runTraceroute(target) { hop ->
                _uiState.update { it.copy(traceHops = it.traceHops + hop) }
                val msText = hop.latencyMs?.let { "${"%.1f".format(it)}ms" } ?: "*"
                log(
                    if (hop.ip != "*") TerminalLevel.OK else TerminalLevel.WARN,
                    "hop ${hop.ttl.toString().padStart(2, '0')} -> ${hop.ip} ($msText)"
                )
            }
            val loopAlert = loopEngine.detectRoutingLoop(hops)
            _uiState.update { it.copy(isTracing = false, routingLoopAlert = loopAlert) }
            if (loopAlert != null) {
                log(TerminalLevel.ERR, loopAlert)
            } else {
                log(TerminalLevel.INFO, "Traceroute finalizado (sem loop L3)")
            }
        }
    }

    fun runDnsAndHttpCheck(customTarget: String? = null) {
        val target = (customTarget ?: _uiState.value.toolTarget).trim().ifBlank { "google.com" }
        log(TerminalLevel.CMD, "dns+http --target $target")
        viewModelScope.launch {
            val ips = netTools.dnsLookup(target)
            _uiState.update { it.copy(dnsResults = ips) }
            log(TerminalLevel.INFO, "DNS $target -> ${ips.joinToString(", ")}")

            val http = netTools.httpCheck(target)
            _uiState.update { it.copy(httpResult = http) }
            log(if (http.ok) TerminalLevel.OK else TerminalLevel.WARN, http.message)
        }
    }

    fun runSpeedTest() {
        if (_uiState.value.isSpeedTesting) return
        log(TerminalLevel.CMD, "speedtest --down 5MB")
        _uiState.update { it.copy(isSpeedTesting = true, speedResult = null) }
        viewModelScope.launch {
            val result = netTools.runDownloadSpeedTest()
            _uiState.update { it.copy(isSpeedTesting = false, speedResult = result) }
            if (result.error != null) {
                log(TerminalLevel.ERR, "SpeedTest falhou: ${result.error}")
            } else {
                log(
                    TerminalLevel.OK,
                    "Download: ${"%.2f".format(result.downloadMbps)} Mbps (${result.durationMs}ms)"
                )
            }
        }
    }

    fun runSecurityAudit(customTarget: String? = null) {
        auditJob?.cancel()
        val target = (customTarget ?: _uiState.value.auditTarget).trim().ifBlank {
            _uiState.value.activeWifi.gatewayIp.takeIf { it != "-" } ?: ""
        }
        if (target.isBlank()) {
            log(TerminalLevel.ERR, "Informe um IP alvo (ou conecte ao Wi-Fi para auditar o Gateway)")
            return
        }

        log(TerminalLevel.CMD, "audit --target $target --ports ${secAudit.totalPortCount} --tls --wifi")
        _uiState.update {
            it.copy(
                auditTarget = target,
                isAuditing = true,
                openPorts = emptyList(),
                tlsCert = null,
                portScanProgress = 0f,
                portsScannedCount = 0
            )
        }

        auditJob = viewModelScope.launch {
            val openPorts = secAudit.scanPorts(target) { done, total, open ->
                _uiState.update {
                    it.copy(
                        portScanProgress = done.toFloat() / total.coerceAtLeast(1),
                        portsScannedCount = done,
                        openPorts = if (open != null) (it.openPorts + open).sortedBy { p -> p.port } else it.openPorts
                    )
                }
                if (open != null) {
                    val lvl = if (open.risk == AuditSeverity.CRITICAL || open.risk == AuditSeverity.HIGH) {
                        TerminalLevel.WARN
                    } else TerminalLevel.OK
                    log(lvl, "OPEN ${open.port}/${open.service} [${open.risk}] ${open.banner}")
                }
            }

            val tls = if (openPorts.any { it.port == 443 || it.port == 8443 }) {
                val tlsPort = if (openPorts.any { it.port == 443 }) 443 else 8443
                secAudit.inspectTlsCertificate(target, tlsPort)
            } else null

            val active = wifiEngine.getActiveWifiState()
            val aps = wifiEngine.getScannedAps(active.bssid.takeIf { active.isConnected })
            val wifiFindings = wifiEngine.analyzeWifiSecurity(aps, active)
            val portFindings = secAudit.evaluatePortFindings(target, openPorts, tls)
            val allFindings = (portFindings + wifiFindings).sortedBy { it.severity.ordinal }

            _uiState.update {
                it.copy(
                    lastAuditedTarget = target,
                    portsScannedCount = secAudit.totalPortCount,
                    openPorts = openPorts,
                    tlsCert = tls,
                    auditFindings = allFindings,
                    isAuditing = false,
                    portScanProgress = 1f
                )
            }
            log(
                TerminalLevel.INFO,
                "Auditoria em $target concluída: ${secAudit.totalPortCount} portas testadas, ${openPorts.size} aberta(s)"
            )
        }
    }

    fun runFullPointTest(pointNameInput: String) {
        if (_uiState.value.isFullTestRunning) return
        val pointName = pointNameInput.trim().ifBlank {
            "Ponto-${_uiState.value.reports.size + 1}"
        }
        // Cancel any lingering test jobs and clear in-memory test cache before starting fresh
        pingJob?.cancel()
        traceJob?.cancel()
        auditJob?.cancel()
        _uiState.update {
            it.copy(
                isFullTestRunning = true,
                pingStats = PingStats(),
                traceHops = emptyList(),
                routingLoopAlert = null,
                openPorts = emptyList(),
                tlsCert = null,
                auditFindings = emptyList(),
                lastAuditedTarget = "",
                portsScannedCount = 0
            )
        }
        log(TerminalLevel.CMD, "field-check --clear-cache --point \"$pointName\" --all")
        log(TerminalLevel.INFO, "[0/4] Cache de memória zerado — iniciando coleta 100% limpa")

        viewModelScope.launch {
            wifiEngine.triggerScan()
            delay(500L)
            val active = wifiEngine.getActiveWifiState()
            val aps = wifiEngine.getScannedAps(active.bssid.takeIf { active.isConnected })
            val wifiFindings = wifiEngine.analyzeWifiSecurity(aps, active)
            log(TerminalLevel.OK, "[1/4] Wi-Fi: ${active.ssid} (${active.rssiDbm} dBm) | ${aps.size} APs")

            val pingTarget = active.gatewayIp.takeIf { it != "-" } ?: "8.8.8.8"
            val pingSamples = mutableListOf<PingSample>()
            netTools.runPingSequence(pingTarget, count = 5, intervalMs = 250L) { sample, _ ->
                pingSamples.add(sample)
                _uiState.update { it.copy(pingStats = computePingStats(pingTarget, pingSamples, true)) }
            }
            val finalPing = computePingStats(pingTarget, pingSamples, false)
            log(
                TerminalLevel.OK,
                "[2/4] Ping $pingTarget: avg=${"%.1f".format(finalPing.avgMs)}ms loss=${"%.0f".format(finalPing.lossPercent)}%"
            )

            val openPorts = if (active.gatewayIp != "-") {
                secAudit.scanPorts(active.gatewayIp) { _, _, _ -> }
            } else emptyList()
            val tls = if (active.gatewayIp != "-" && openPorts.any { it.port == 443 }) {
                secAudit.inspectTlsCertificate(active.gatewayIp, 443)
            } else null
            val portFindings = if (active.gatewayIp != "-") {
                secAudit.evaluatePortFindings(active.gatewayIp, openPorts, tls)
            } else emptyList()
            log(TerminalLevel.OK, "[3/4] Auditoria GW (${active.gatewayIp}): ${secAudit.totalPortCount} portas testadas, ${openPorts.size} aberta(s)")

            val allFindings = (portFindings + wifiFindings).sortedBy { it.severity.ordinal }
            val report = FieldReport(
                id = System.currentTimeMillis().toString().takeLast(6),
                pointName = pointName,
                timestamp = fullDateFmt.format(Date()),
                wifiState = active,
                visibleApsCount = aps.size,
                lanHostsCount = _uiState.value.lanHosts.size,
                pingStats = finalPing,
                traceHops = emptyList(),
                openPorts = openPorts,
                findings = allFindings
            )
            _uiState.update {
                it.copy(
                    activeWifi = active,
                    wifiAps = aps,
                    pingStats = finalPing,
                    lastAuditedTarget = active.gatewayIp.takeIf { gw -> gw != "-" } ?: "",
                    portsScannedCount = if (active.gatewayIp != "-") secAudit.totalPortCount else 0,
                    openPorts = openPorts,
                    tlsCert = tls,
                    auditFindings = allFindings,
                    reports = listOf(report) + it.reports,
                    isFullTestRunning = false
                )
            }
            log(TerminalLevel.OK, "[4/4] Relatório '$pointName' salvo! Abra na aba LOGS > VER AGORA.")
        }
    }

    fun exportAndShare(report: FieldReport, format: String) {
        viewModelScope.launch {
            try {
                when (format.uppercase()) {
                    "PDF" -> {
                        val f = reportExporter.exportPdf(report)
                        log(TerminalLevel.OK, "Exportado PDF: ${f.name}")
                        reportExporter.shareFile(f, "application/pdf")
                    }
                    "JSON" -> {
                        val f = reportExporter.exportJson(report)
                        log(TerminalLevel.OK, "Exportado JSON: ${f.name}")
                        reportExporter.shareFile(f, "application/json")
                    }
                    "CSV" -> {
                        val f = reportExporter.exportCsv(report)
                        log(TerminalLevel.OK, "Exportado CSV: ${f.name}")
                        reportExporter.shareFile(f, "text/csv")
                    }
                }
            } catch (e: Exception) {
                log(TerminalLevel.ERR, "Falha ao exportar $format: ${e.message}")
            }
        }
    }

    private fun computePingStats(
        target: String,
        samples: List<PingSample>,
        isRunning: Boolean
    ): PingStats {
        val sent = samples.size
        val okVals = samples.mapNotNull { it.latencyMs }
        val received = okVals.size
        val dups = samples.count { it.isDuplicate }
        val loss = if (sent > 0) ((sent - received).toFloat() / sent) * 100f else 0f
        val min = okVals.minOrNull() ?: 0f
        val max = okVals.maxOrNull() ?: 0f
        val avg = if (okVals.isNotEmpty()) okVals.average().toFloat() else 0f
        val jitter = if (okVals.size >= 2) {
            okVals.zipWithNext { a, b -> abs(b - a) }.average().toFloat()
        } else 0f
        return PingStats(
            target = target,
            sent = sent,
            received = received,
            duplicateCount = dups,
            lossPercent = loss,
            minMs = min,
            avgMs = avg,
            maxMs = max,
            jitterMs = jitter,
            samples = samples.toList(),
            isRunning = isRunning
        )
    }

    private fun log(level: TerminalLevel, text: String) {
        val line = TerminalLine(timestamp = nowTime(), level = level, text = text)
        _uiState.update { it.copy(terminalLines = (it.terminalLines + line).takeLast(120)) }
    }

    private fun nowTime(): String = timeFmt.format(Date())
}
