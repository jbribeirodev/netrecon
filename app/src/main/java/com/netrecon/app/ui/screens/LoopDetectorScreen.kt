package com.netrecon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.netrecon.app.ui.components.SeverityBadge
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.viewmodel.NetReconUiState

@Composable
fun LoopDetectorScreen(
    state: NetReconUiState,
    onRunBroadcastCheck: () -> Unit,
    onSwitchTargetsChange: (String) -> Unit,
    onSnmpCommunityChange: (String) -> Unit,
    onRunSnmpStpScan: () -> Unit,
    onRunL3LoopTrace: () -> Unit,
    onShowHelp: (FeatureHelp) -> Unit
) {
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Broadcast Storm & L2 Symptoms
        HudCard(
            title = "DETECTOR DE LOOP L2 / BROADCAST STORM",
            accent = HackerColors.RedAlert,
            help = HelpContent.featureHelps["loop_broadcast"],
            onShowHelp = onShowHelp
        ) {
            Text(
                text = "Analisa rajadas de broadcast/multicast UDP (5s) + pacotes DUP! no Gateway e cruza com a qualidade do Wi-Fi.",
                color = HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            HackerPrimaryButton(
                text = if (state.isBroadcastChecking) "MONITORANDO LAN (5s)..." else "▶ DETECTAR BROADCAST STORM",
                onClick = onRunBroadcastCheck,
                enabled = !state.isBroadcastChecking,
                accent = HackerColors.RedAlert,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.isBroadcastChecking) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = HackerColors.RedAlert,
                    trackColor = HackerColors.SurfaceElevated
                )
            }
            state.broadcastResult?.let { br ->
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = br.verdict,
                        color = when (br.severity) {
                            AuditSeverity.CRITICAL, AuditSeverity.HIGH -> HackerColors.RedAlert
                            AuditSeverity.MEDIUM -> HackerColors.AmberWarn
                            else -> HackerColors.NeonGreen
                        },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    SeverityBadge(severity = br.severity)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = br.detail,
                    color = HackerColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "UDP: ${br.packetsCaptured} pkts (${"%.1f".format(br.packetsPerSecond)}/s) | GW: ${"%.1f".format(br.gatewayAvgMs)}ms | Perda: ${"%.0f".format(br.gatewayLossPct)}% | DUP!: ${br.duplicatePings}",
                    color = HackerColors.NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }

        // 2. Managed Switch STP Port Tracker via SNMP v2c
        HudCard(
            title = "RASTREADOR STP DE SWITCHES (SNMP)",
            accent = HackerColors.AmberWarn,
            help = HelpContent.featureHelps["loop_snmp_stp"],
            onShowHelp = onShowHelp
        ) {
            Text(
                text = "Informe 1 IP, vários separados por vírgula ou faixa (ex: 10.10.0.1-30) para achar qual switch e porta o Spanning Tree bloqueou:",
                color = HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.switchTargetsInput,
                onValueChange = onSwitchTargetsChange,
                label = { Text("IPs / Faixa dos Switches", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                placeholder = { Text("Ex: 192.168.1.1-20", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HackerColors.AmberWarn,
                    unfocusedBorderColor = HackerColors.BorderDim,
                    focusedTextColor = HackerColors.TextPrimary,
                    unfocusedTextColor = HackerColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = state.snmpCommunity,
                onValueChange = onSnmpCommunityChange,
                label = { Text("SNMP v2c Community (Read-Only)", fontFamily = FontFamily.Monospace, fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HackerColors.AmberWarn,
                    unfocusedBorderColor = HackerColors.BorderDim,
                    focusedTextColor = HackerColors.TextPrimary,
                    unfocusedTextColor = HackerColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            HackerPrimaryButton(
                text = if (state.isSnmpScanning) "CONSULTANDO SWITCHES (UDP 161)..." else "▶ RASTREAR PORTAS BLOQUEADAS STP",
                onClick = onRunSnmpStpScan,
                enabled = !state.isSnmpScanning,
                accent = HackerColors.AmberWarn,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.isSnmpScanning) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { state.snmpScanProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = HackerColors.AmberWarn,
                    trackColor = HackerColors.SurfaceElevated
                )
            }
        }

        // Switch STP Results
        if (state.switchStpReports.isNotEmpty()) {
            Text(
                text = "// RESULTADO DOS SWITCHES (${state.switchStpReports.size})",
                color = HackerColors.NeonGreen,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            state.switchStpReports.forEach { sw ->
                val hasBlock = sw.blockedOrErrorPorts.isNotEmpty()
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = HackerColors.SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        when {
                            hasBlock -> HackerColors.RedAlert
                            sw.reachable -> HackerColors.NeonGreen
                            else -> HackerColors.BorderDim
                        }
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${sw.sysName} (${sw.ip})",
                                color = if (hasBlock) HackerColors.RedAlert else if (sw.reachable) HackerColors.NeonGreen else HackerColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            SeverityBadge(
                                severity = when {
                                    hasBlock -> AuditSeverity.CRITICAL
                                    sw.reachable -> AuditSeverity.OK
                                    else -> AuditSeverity.INFO
                                }
                            )
                        }
                        if (!sw.reachable) {
                            Text(
                                text = sw.error ?: "Sem resposta SNMP",
                                color = HackerColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        } else {
                            val topChangeTxt = sw.timeSinceTopChangeSec?.let { "há ${it}s" } ?: "-"
                            Text(
                                text = "STP Portas: ${sw.totalStpPorts} | TopChanges: ${sw.topChanges} (última: $topChangeTxt)",
                                color = HackerColors.NeonCyan,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                            if (sw.blockedOrErrorPorts.isEmpty()) {
                                Text(
                                    text = "✓ Nenhuma porta bloqueada pelo STP ou err-disabled.",
                                    color = HackerColors.NeonGreen,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp
                                )
                            } else {
                                sw.blockedOrErrorPorts.forEach { port ->
                                    val aliasTxt = if (port.portAlias.isNotBlank()) " (\"${port.portAlias}\")" else ""
                                    Text(
                                        text = "[!] ${port.portName}$aliasTxt -> ${port.stpStateLabel}",
                                        color = if (port.adminUpOperDown) HackerColors.AmberWarn else HackerColors.RedAlert,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Layer-3 Routing Loop Status
        HudCard(
            title = "LOOP DE ROTEAMENTO (CAMADA 3 / TRACEROUTE)",
            accent = HackerColors.NeonCyan,
            help = HelpContent.featureHelps["tools_trace"],
            onShowHelp = onShowHelp
        ) {
            val l3Alert = state.routingLoopAlert
            Text(
                text = l3Alert ?: "Nenhum ciclo de roteamento detectado no último Traceroute.",
                color = if (l3Alert != null) HackerColors.RedAlert else HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (l3Alert != null) FontWeight.Bold else FontWeight.Normal,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            HackerOutlineButton(
                text = "VERIFICAR ROTA VIA TRACEROUTE",
                onClick = onRunL3LoopTrace,
                accent = HackerColors.NeonCyan,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
