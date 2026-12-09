package com.netrecon.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.netrecon.app.ui.components.FeatureHelpDialog
import com.netrecon.app.ui.components.HackerPrimaryButton
import com.netrecon.app.ui.components.LiveTerminalDock
import com.netrecon.app.ui.components.SignalQualityColor
import com.netrecon.app.ui.screens.DashboardScreen
import com.netrecon.app.ui.screens.HelpScreen
import com.netrecon.app.ui.screens.LanScannerScreen
import com.netrecon.app.ui.screens.LoopDetectorScreen
import com.netrecon.app.ui.screens.NetToolsScreen
import com.netrecon.app.ui.screens.ReportsScreen
import com.netrecon.app.ui.screens.SecAuditScreen
import com.netrecon.app.ui.screens.WifiRadarScreen
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.ui.theme.NetReconTheme
import com.netrecon.app.viewmodel.NavTab
import com.netrecon.app.viewmodel.NetReconUiState
import com.netrecon.app.viewmodel.NetReconViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: NetReconViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NetReconTheme {
                NetReconApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun NetReconApp(viewModel: NetReconViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val requiredPermissions = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
    }.toTypedArray()

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val fineGranted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        viewModel.onPermissionsUpdated(fineGranted)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        viewModel.onPermissionsUpdated(granted)
        if (!granted) {
            permLauncher.launch(requiredPermissions)
        }
    }

    Scaffold(
        containerColor = HackerColors.BgDeep,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HackerColors.SurfaceCard)
                    .border(1.dp, HackerColors.BorderDim)
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "NETRECON v2.2",
                        color = HackerColors.NeonGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    // Appears right next to the title ONLY when Help Center is open
                    if (state.showHelpCenter) {
                        Box(
                            modifier = Modifier
                                .background(HackerColors.NeonGreen.copy(alpha = 0.16f), RoundedCornerShape(5.dp))
                                .border(1.dp, HackerColors.NeonGreen, RoundedCornerShape(5.dp))
                                .clickable { viewModel.openUpdateDialog() }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "UPDATE",
                                color = HackerColors.NeonGreen,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val badgeText = if (state.activeWifi.isConnected) {
                        "${state.activeWifi.rssiDbm} dBm"
                    } else "NO WI-FI"
                    val badgeColor = if (state.activeWifi.isConnected) {
                        SignalQualityColor(state.activeWifi.rssiDbm)
                    } else HackerColors.RedAlert
                    Text(
                        text = "[$badgeText]",
                        color = badgeColor,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Box(
                        modifier = Modifier
                            .background(
                                if (state.showHelpCenter) HackerColors.NeonCyan else HackerColors.NeonCyan.copy(alpha = 0.14f),
                                RoundedCornerShape(5.dp)
                            )
                            .border(1.dp, HackerColors.NeonCyan, RoundedCornerShape(5.dp))
                            .clickable { viewModel.openHelpCenter() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "? AJUDA",
                            color = if (state.showHelpCenter) HackerColors.BgDeep else HackerColors.NeonCyan,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LiveTerminalDock(
                    lines = state.terminalLines,
                    expanded = state.terminalExpanded,
                    onToggleExpand = { viewModel.toggleTerminalExpanded() },
                    onClear = { viewModel.clearTerminal() }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(HackerColors.SurfaceCard)
                        .border(1.dp, HackerColors.BorderDim)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    NavTab.entries.forEach { tab ->
                        val selected = !state.showHelpCenter && tab == state.selectedTab
                        Box(
                            modifier = Modifier
                                .clickable { viewModel.selectTab(tab) }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (selected) "[${tab.label}]" else tab.label,
                                color = if (selected) HackerColors.NeonGreen else HackerColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.showHelpCenter) {
                HelpScreen(
                    onExecuteToolLink = { viewModel.executeToolLink(it) },
                    onCloseHelp = { viewModel.closeHelpCenter() }
                )
            } else {
                when (state.selectedTab) {
                    NavTab.DASHBOARD -> DashboardScreen(
                        state = state,
                        onRequestPermissions = { permLauncher.launch(requiredPermissions) },
                        onRunFullTest = { viewModel.runFullPointTest(it) },
                        onNavigate = { viewModel.selectTab(it) },
                        onScanWifi = { viewModel.scanWifi() },
                        onScanLan = { viewModel.scanLan() },
                        onOpenHelpCenter = { viewModel.openHelpCenter() },
                        onShowHelp = { viewModel.showFeatureHelp(it) }
                    )
                    NavTab.WIFI -> WifiRadarScreen(
                        state = state,
                        onScanWifi = { viewModel.scanWifi() },
                        onToggleWalking = { viewModel.toggleWalkingMode() },
                        onJumpToLan = {
                            viewModel.selectTab(NavTab.LAN)
                            viewModel.scanLan()
                        },
                        onAuditGateway = {
                            val gw = state.activeWifi.gatewayIp
                            if (gw != "-") viewModel.inspectHostInAudit(gw)
                            else viewModel.selectTab(NavTab.AUDIT)
                        },
                        onShowHelp = { viewModel.showFeatureHelp(it) }
                    )
                    NavTab.LAN -> LanScannerScreen(
                        state = state,
                        onScanLan = { viewModel.scanLan() },
                        onPingHost = { viewModel.inspectHostInTools(it) },
                        onAuditHost = { viewModel.inspectHostInAudit(it) },
                        onShowHelp = { viewModel.showFeatureHelp(it) }
                    )
                    NavTab.TOOLS -> NetToolsScreen(
                        state = state,
                        onTargetChange = { viewModel.updateToolTarget(it) },
                        onRunPing = { viewModel.runPing() },
                        onStopPing = { viewModel.stopPing() },
                        onRunTraceroute = { viewModel.runTraceroute() },
                        onRunDnsHttp = { viewModel.runDnsAndHttpCheck() },
                        onRunSpeedTest = { viewModel.runSpeedTest() },
                        onShowHelp = { viewModel.showFeatureHelp(it) }
                    )
                    NavTab.LOOP -> LoopDetectorScreen(
                        state = state,
                        onRunBroadcastCheck = { viewModel.runBroadcastCheck() },
                        onSwitchTargetsChange = { viewModel.updateSwitchTargetsInput(it) },
                        onSnmpCommunityChange = { viewModel.updateSnmpCommunity(it) },
                        onRunSnmpStpScan = { viewModel.runSnmpStpScan() },
                        onRunL3LoopTrace = {
                            viewModel.selectTab(NavTab.TOOLS)
                            viewModel.runTraceroute("8.8.8.8")
                        },
                        onShowHelp = { viewModel.showFeatureHelp(it) }
                    )
                    NavTab.AUDIT -> SecAuditScreen(
                        state = state,
                        onTargetChange = { viewModel.updateAuditTarget(it) },
                        onRunAudit = { viewModel.runSecurityAudit() },
                        onShowHelp = { viewModel.showFeatureHelp(it) }
                    )
                    NavTab.REPORTS -> ReportsScreen(
                        state = state,
                        onExport = { report, format -> viewModel.exportAndShare(report, format) },
                        onShowHelp = { viewModel.showFeatureHelp(it) }
                    )
                }
            }
        }
    }

    state.activeHelpDialog?.let { help ->
        FeatureHelpDialog(
            help = help,
            onDismiss = { viewModel.dismissFeatureHelp() }
        )
    }

    if (state.showUpdateDialog) {
        UpdateServerDialog(
            state = state,
            onAddressChange = { viewModel.updateServerAddressInput(it) },
            onCheckServer = { viewModel.checkUpdateServer() },
            onDownloadInstall = { viewModel.downloadAndInstallUpdate() },
            onDismiss = { viewModel.closeUpdateDialog() }
        )
    }
}

@Composable
private fun UpdateServerDialog(
    state: NetReconUiState,
    onAddressChange: (String) -> Unit,
    onCheckServer: () -> Unit,
    onDownloadInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HackerColors.BgDeep,
        title = {
            Text(
                text = "UPDATE // SERVIDOR LOCAL",
                color = HackerColors.NeonGreen,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Versão instalada: v2.2.0\nInforme o IP atual do seu notebook (DHCP) onde o servidor de atualização está rodando:",
                    color = HackerColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                OutlinedTextField(
                    value = state.updateServerInput,
                    onValueChange = onAddressChange,
                    label = { Text("IP:Porta do Notebook", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    placeholder = { Text("Ex: 192.168.1.100:8080", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = HackerColors.NeonGreen,
                        unfocusedBorderColor = HackerColors.BorderDim,
                        focusedTextColor = HackerColors.TextPrimary,
                        unfocusedTextColor = HackerColors.TextPrimary
                    )
                )
                HackerPrimaryButton(
                    text = if (state.isCheckingUpdate) "VERIFICANDO SERVIDOR..." else "▶ VERIFICAR SERVIDOR",
                    onClick = onCheckServer,
                    enabled = !state.isCheckingUpdate && !state.isDownloadingUpdate,
                    accent = HackerColors.NeonCyan,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.isCheckingUpdate) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = HackerColors.NeonCyan,
                        trackColor = HackerColors.SurfaceElevated
                    )
                }

                state.updateCheckResult?.let { res ->
                    Spacer(modifier = Modifier.height(2.dp))
                    if (res.reachable) {
                        Text(
                            text = "✓ Servidor online em ${res.baseUrl}",
                            color = HackerColors.NeonGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        val sizeTxt = if (res.sizeMb.isNotBlank()) " (${res.sizeMb} MB)" else ""
                        Text(
                            text = "Versão no servidor: v${res.serverVersion}$sizeTxt",
                            color = HackerColors.NeonCyan,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        HackerPrimaryButton(
                            text = if (state.isDownloadingUpdate) {
                                "BAIXANDO ${(state.updateDownloadProgress * 100).toInt()}%..."
                            } else "⬇ BAIXAR E INSTALAR APK",
                            onClick = onDownloadInstall,
                            enabled = !state.isDownloadingUpdate,
                            accent = HackerColors.NeonGreen,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (state.isDownloadingUpdate) {
                            LinearProgressIndicator(
                                progress = { state.updateDownloadProgress },
                                modifier = Modifier.fillMaxWidth(),
                                color = HackerColors.NeonGreen,
                                trackColor = HackerColors.SurfaceElevated
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(HackerColors.RedAlert.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                                .border(1.dp, HackerColors.RedAlert, RoundedCornerShape(6.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "[!] SERVIDOR NÃO ENCONTRADO\n${res.errorDetail}",
                                color = HackerColors.AmberWarn,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                state.updateDownloadError?.let { err ->
                    Text(
                        text = "[ERRO] $err",
                        color = HackerColors.RedAlert,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("FECHAR", color = HackerColors.TextMuted, fontFamily = FontFamily.Monospace)
            }
        }
    )
}
