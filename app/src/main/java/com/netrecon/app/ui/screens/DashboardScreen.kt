package com.netrecon.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netrecon.app.data.AuditSeverity
import com.netrecon.app.data.FeatureHelp
import com.netrecon.app.data.HelpContent
import com.netrecon.app.ui.components.HackerOutlineButton
import com.netrecon.app.ui.components.HackerPrimaryButton
import com.netrecon.app.ui.components.HudCard
import com.netrecon.app.ui.components.SignalBars
import com.netrecon.app.ui.components.SignalQualityColor
import com.netrecon.app.ui.components.SparklineGraph
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.viewmodel.NavTab
import com.netrecon.app.viewmodel.NetReconUiState

@Composable
fun DashboardScreen(
    state: NetReconUiState,
    onRequestPermissions: () -> Unit,
    onRunFullTest: (String) -> Unit,
    onNavigate: (NavTab) -> Unit,
    onScanWifi: () -> Unit,
    onScanLan: () -> Unit,
    onOpenHelpCenter: () -> Unit,
    onShowHelp: (FeatureHelp) -> Unit
) {
    var pointName by remember { mutableStateOf("") }
    val w = state.activeWifi
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!state.permissionsGranted) {
            HudCard(title = "PERMISSÃO NECESSÁRIA", accent = HackerColors.AmberWarn) {
                Text(
                    text = "O Android exige permissão de Localização/Wi-Fi para ler BSSID (MAC das antenas) e listar redes próximas.",
                    color = HackerColors.TextPrimary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(modifier = Modifier.height(8.dp))
                HackerPrimaryButton(
                    text = "CONCEDER PERMISSÕES",
                    onClick = onRequestPermissions,
                    accent = HackerColors.AmberWarn,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Active AP HUD Card
        HudCard(
            title = "CONEXÃO ATUAL // TELEMETRIA",
            accent = if (w.isConnected) HackerColors.NeonGreen else HackerColors.RedAlert,
            help = HelpContent.featureHelps["hud_telemetry"],
            onShowHelp = onShowHelp,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SignalBars(rssiDbm = w.rssiDbm)
                    Text(
                        text = if (w.isConnected) "${w.rssiDbm} dBm" else "OFF",
                        color = if (w.isConnected) SignalQualityColor(w.rssiDbm) else HackerColors.RedAlert,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        ) {
            Text(
                text = "SSID : ${w.ssid}",
                color = HackerColors.NeonGreen,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Text(
                text = "BSSID: ${w.bssid} (${w.vendor})",
                color = HackerColors.NeonCyan,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Text(
                text = "RF   : CH ${w.channel} (${w.band}) | Link ${w.linkSpeedMbps} Mbps",
                color = HackerColors.TextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Text(
                text = "REDE : IP ${w.localIp}/${w.cidrPrefix} | GW ${w.gatewayIp}",
                color = HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            SparklineGraph(
                values = state.rssiHistory,
                minBound = -95f,
                maxBound = -35f,
                lineColor = SignalQualityColor(w.rssiDbm)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("APs: ${state.wifiAps.size}", color = HackerColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Text("LAN: ${state.lanHosts.size}", color = HackerColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                Text("Roam: ${state.roamingEvents.size}", color = HackerColors.TextMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                val alerts = state.auditFindings.count { it.severity == AuditSeverity.CRITICAL || it.severity == AuditSeverity.HIGH }
                Text(
                    "Alertas: $alerts",
                    color = if (alerts > 0) HackerColors.RedAlert else HackerColors.NeonGreen,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // One-Tap Full Field Point Test
        HudCard(
            title = "TESTE COMPLETO DE PONTO (1 TOQUE)",
            accent = HackerColors.NeonCyan,
            help = HelpContent.featureHelps["hud_full_test"],
            onShowHelp = onShowHelp
        ) {
            OutlinedTextField(
                value = pointName,
                onValueChange = { pointName = it },
                placeholder = {
                    Text("Ex: Galpão 2 - Antena 04", fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HackerColors.NeonCyan,
                    unfocusedBorderColor = HackerColors.BorderDim,
                    focusedTextColor = HackerColors.TextPrimary,
                    unfocusedTextColor = HackerColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (state.isFullTestRunning) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = HackerColors.NeonGreen,
                    trackColor = HackerColors.SurfaceElevated
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
            HackerPrimaryButton(
                text = if (state.isFullTestRunning) "EXECUTANDO BATERIA..." else "▶ TESTAR PONTO & SALVAR LOG",
                onClick = { onRunFullTest(pointName) },
                enabled = !state.isFullTestRunning,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Fast Thumb Actions
        HudCard(title = "AÇÕES RÁPIDAS DE CAMPO", accent = HackerColors.NeonGreen) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HackerOutlineButton(
                    text = "RADAR WI-FI",
                    onClick = {
                        onScanWifi()
                        onNavigate(NavTab.WIFI)
                    },
                    accent = HackerColors.NeonGreen,
                    modifier = Modifier.weight(1f)
                )
                HackerOutlineButton(
                    text = "SCAN LAN/IPs",
                    onClick = {
                        onScanLan()
                        onNavigate(NavTab.LAN)
                    },
                    accent = HackerColors.NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HackerOutlineButton(
                    text = "LOOP / STP",
                    onClick = { onNavigate(NavTab.LOOP) },
                    accent = HackerColors.RedAlert,
                    modifier = Modifier.weight(1f)
                )
                HackerOutlineButton(
                    text = "PING / TRACE",
                    onClick = { onNavigate(NavTab.TOOLS) },
                    accent = HackerColors.NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HackerOutlineButton(
                    text = "AUDITORIA SEC",
                    onClick = { onNavigate(NavTab.AUDIT) },
                    accent = HackerColors.AmberWarn,
                    modifier = Modifier.weight(1f)
                )
                HackerOutlineButton(
                    text = "? GUIA PROBLEMAS",
                    onClick = onOpenHelpCenter,
                    accent = HackerColors.NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
