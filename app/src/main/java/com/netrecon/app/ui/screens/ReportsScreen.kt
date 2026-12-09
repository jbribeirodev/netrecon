package com.netrecon.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.netrecon.app.data.FeatureHelp
import com.netrecon.app.data.FieldReport
import com.netrecon.app.data.HelpContent
import com.netrecon.app.ui.components.HackerOutlineButton
import com.netrecon.app.ui.components.HackerPrimaryButton
import com.netrecon.app.ui.components.HelpQuestionButton
import com.netrecon.app.ui.components.HudCard
import com.netrecon.app.ui.components.SeverityBadge
import com.netrecon.app.ui.components.SignalQualityColor
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.viewmodel.NetReconUiState

@Composable
fun ReportsScreen(
    state: NetReconUiState,
    onExport: (FieldReport, String) -> Unit,
    onShowHelp: (FeatureHelp) -> Unit
) {
    val reportsHelp = HelpContent.featureHelps["reports_logs"]
    var viewingReport by remember { mutableStateOf<FieldReport?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "// RELATÓRIOS DE CAMPO (${state.reports.size})",
                color = HackerColors.NeonGreen,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            reportsHelp?.let { HelpQuestionButton(onClick = { onShowHelp(it) }) }
        }

        if (state.reports.isEmpty()) {
            HudCard(
                title = "NENHUM RELATÓRIO SALVO",
                accent = HackerColors.NeonCyan,
                help = reportsHelp,
                onShowHelp = onShowHelp
            ) {
                Text(
                    text = "Vá na aba HUD e toque em 'TESTAR PONTO & SALVAR LOG' para gerar um relatório completo. Depois você pode visualizar direto aqui com 'VER AGORA' ou exportar em PDF, JSON ou CSV.",
                    color = HackerColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.reports, key = { it.id }) { report ->
                    HudCard(
                        title = "${report.pointName}  [#${report.id}]",
                        accent = HackerColors.NeonGreen,
                        modifier = Modifier.clickable { viewingReport = report }
                    ) {
                        Text("Data   : ${report.timestamp}", color = HackerColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                        Text(
                            "Wi-Fi  : ${report.wifiState.ssid} (${report.wifiState.rssiDbm} dBm | CH ${report.wifiState.channel})",
                            color = HackerColors.NeonCyan,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                        Text(
                            "BSSID  : ${report.wifiState.bssid} (${report.wifiState.vendor})",
                            color = HackerColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        Text(
                            "Ping   : ${"%.1f".format(report.pingStats.avgMs)}ms | Perda ${"%.0f".format(report.pingStats.lossPercent)}% | Portas: ${report.openPorts.size} | Alertas: ${report.findings.size}",
                            color = HackerColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        HackerPrimaryButton(
                            text = "▶ VER AGORA (NA TELA)",
                            onClick = { viewingReport = report },
                            accent = HackerColors.NeonCyan,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HackerOutlineButton(
                                text = "PDF",
                                onClick = { onExport(report, "PDF") },
                                accent = HackerColors.NeonGreen,
                                modifier = Modifier.weight(1f)
                            )
                            HackerOutlineButton(
                                text = "JSON",
                                onClick = { onExport(report, "JSON") },
                                accent = HackerColors.NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            HackerOutlineButton(
                                text = "CSV",
                                onClick = { onExport(report, "CSV") },
                                accent = HackerColors.AmberWarn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    viewingReport?.let { report ->
        ReportDetailDialog(
            report = report,
            onExport = { fmt -> onExport(report, fmt) },
            onDismiss = { viewingReport = null }
        )
    }
}

@Composable
private fun ReportDetailDialog(
    report: FieldReport,
    onExport: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val w = report.wifiState
    val p = report.pingStats

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HackerColors.BgDeep,
        title = {
            Column {
                Text(
                    text = "LOG // ${report.pointName}",
                    color = HackerColors.NeonGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "${report.timestamp}  [#${report.id}]",
                    color = HackerColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Wi-Fi & Connection
                Text(
                    text = "[1] WI-FI & CONEXÃO ATUAL",
                    color = HackerColors.NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("SSID      : ${w.ssid}", color = HackerColors.NeonGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text("BSSID     : ${w.bssid}", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    Text("Fabricante: ${w.vendor}", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    Text(
                        "Sinal / RF: ${w.rssiDbm} dBm | CH ${w.channel} (${w.band}) | ${w.linkSpeedMbps} Mbps",
                        color = SignalQualityColor(w.rssiDbm),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                    Text("IP Local  : ${w.localIp}/${w.cidrPrefix}", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    Text("Gateway   : ${w.gatewayIp}", color = HackerColors.NeonCyan, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    Text("Ambiente  : ${report.visibleApsCount} APs visíveis | ${report.lanHostsCount} Hosts LAN", color = HackerColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }

                HorizontalDivider(color = HackerColors.BorderDim)

                // 2. Ping
                Text(
                    text = "[2] DIAGNÓSTICO PING",
                    color = HackerColors.NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Alvo   : ${p.target}", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    Text(
                        "Média  : ${"%.1f".format(p.avgMs)}ms | Jitter: ${"%.1f".format(p.jitterMs)}ms",
                        color = HackerColors.NeonGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                    Text(
                        "Min/Max: ${"%.1f".format(p.minMs)}ms / ${"%.1f".format(p.maxMs)}ms | Perda: ${"%.0f".format(p.lossPercent)}% (${p.received}/${p.sent})",
                        color = if (p.lossPercent > 0f) HackerColors.RedAlert else HackerColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }

                HorizontalDivider(color = HackerColors.BorderDim)

                // 3. Open Ports
                Text(
                    text = "[3] PORTAS ABERTAS NO ALVO (${report.openPorts.size})",
                    color = HackerColors.NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                if (report.openPorts.isEmpty()) {
                    Text(
                        text = "✓ Nenhuma porta aberta detectada no alvo.",
                        color = HackerColors.NeonGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        report.openPorts.forEach { port ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(
                                        text = "${port.port}/${port.service}",
                                        color = HackerColors.NeonCyan,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = port.riskNote + if (port.banner.isNotBlank()) " | ${port.banner}" else "",
                                        color = HackerColors.TextMuted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )
                                }
                                SeverityBadge(severity = port.risk)
                            }
                        }
                    }
                }

                HorizontalDivider(color = HackerColors.BorderDim)

                // 4. Audit Findings
                Text(
                    text = "[4] AUDITORIA & ALERTAS (${report.findings.size})",
                    color = HackerColors.NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                if (report.findings.isEmpty()) {
                    Text("Sem achados registrados.", color = HackerColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        report.findings.forEach { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(
                                        text = "[${f.category}] ${f.title}",
                                        color = HackerColors.TextPrimary,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = f.detail,
                                        color = HackerColors.TextMuted,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp
                                    )
                                }
                                SeverityBadge(severity = f.severity)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onExport("PDF") }) {
                    Text("PDF", color = HackerColors.NeonGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                TextButton(onClick = { onExport("JSON") }) {
                    Text("JSON", color = HackerColors.NeonCyan, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                TextButton(onClick = { onExport("CSV") }) {
                    Text("CSV", color = HackerColors.AmberWarn, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("FECHAR", color = HackerColors.NeonGreen, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
            }
        }
    )
}
