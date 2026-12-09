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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netrecon.app.data.FeatureHelp
import com.netrecon.app.data.HelpContent
import com.netrecon.app.ui.components.HackerOutlineButton
import com.netrecon.app.ui.components.HackerPrimaryButton
import com.netrecon.app.ui.components.HelpQuestionButton
import com.netrecon.app.ui.components.HudCard
import com.netrecon.app.ui.components.SparklineGraph
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.viewmodel.NetReconUiState

@Composable
fun NetToolsScreen(
    state: NetReconUiState,
    onTargetChange: (String) -> Unit,
    onRunPing: () -> Unit,
    onStopPing: () -> Unit,
    onRunTraceroute: () -> Unit,
    onRunDnsHttp: () -> Unit,
    onRunSpeedTest: () -> Unit,
    onShowHelp: (FeatureHelp) -> Unit
) {
    val scroll = rememberScrollState()
    val ping = state.pingStats

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HudCard(
            title = "ALVO DE DIAGNÓSTICO",
            accent = HackerColors.NeonCyan,
            help = HelpContent.featureHelps["tools_ping"],
            onShowHelp = onShowHelp
        ) {
            OutlinedTextField(
                value = state.toolTarget,
                onValueChange = onTargetChange,
                placeholder = { Text("IP ou domínio (ex: 8.8.8.8)", fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = HackerColors.NeonCyan,
                    unfocusedBorderColor = HackerColors.BorderDim,
                    focusedTextColor = HackerColors.TextPrimary,
                    unfocusedTextColor = HackerColors.TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val gw = state.activeWifi.gatewayIp.takeIf { it != "-" } ?: "192.168.0.1"
                HackerOutlineButton(text = "GW", onClick = { onTargetChange(gw) }, modifier = Modifier.weight(1f))
                HackerOutlineButton(text = "8.8.8.8", onClick = { onTargetChange("8.8.8.8") }, modifier = Modifier.weight(1f))
                HackerOutlineButton(text = "1.1.1.1", onClick = { onTargetChange("1.1.1.1") }, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HackerPrimaryButton(
                    text = if (ping.isRunning) "PARAR PING" else "PING (10x)",
                    onClick = if (ping.isRunning) onStopPing else onRunPing,
                    accent = if (ping.isRunning) HackerColors.RedAlert else HackerColors.NeonGreen,
                    modifier = Modifier.weight(1f)
                )
                HelpContent.featureHelps["tools_ping"]?.let { HelpQuestionButton(onClick = { onShowHelp(it) }) }
                HackerPrimaryButton(
                    text = if (state.isTracing) "TRACING..." else "TRACEROUTE",
                    onClick = onRunTraceroute,
                    enabled = !state.isTracing,
                    accent = HackerColors.NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                HelpContent.featureHelps["tools_trace"]?.let { HelpQuestionButton(onClick = { onShowHelp(it) }) }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HackerOutlineButton(
                    text = "DNS + HTTP",
                    onClick = onRunDnsHttp,
                    accent = HackerColors.NeonCyan,
                    modifier = Modifier.weight(1f)
                )
                HackerOutlineButton(
                    text = if (state.isSpeedTesting) "MEDINDO..." else "SPEEDTEST",
                    onClick = onRunSpeedTest,
                    enabled = !state.isSpeedTesting,
                    accent = HackerColors.NeonGreen,
                    modifier = Modifier.weight(1f)
                )
                HelpContent.featureHelps["tools_dns_speed"]?.let { HelpQuestionButton(onClick = { onShowHelp(it) }) }
            }
        }

        // Ping Live Chart & Metrics
        HudCard(
            title = "PING // LATÊNCIA & JITTER",
            accent = HackerColors.NeonGreen,
            help = HelpContent.featureHelps["tools_ping"],
            onShowHelp = onShowHelp
        ) {
            val latencyValues = ping.samples.mapNotNull { it.latencyMs }
            val maxBound = (latencyValues.maxOrNull() ?: 50f).coerceAtLeast(20f) * 1.2f
            SparklineGraph(
                values = latencyValues,
                minBound = 0f,
                maxBound = maxBound,
                lineColor = HackerColors.NeonGreen
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("AVG: ${"%.1f".format(ping.avgMs)}ms", color = HackerColors.NeonGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("JIT: ${"%.1f".format(ping.jitterMs)}ms", color = HackerColors.NeonCyan, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                Text(
                    "PERDA: ${"%.0f".format(ping.lossPercent)}%",
                    color = if (ping.lossPercent > 0f) HackerColors.RedAlert else HackerColors.NeonGreen,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Min: ${"%.1f".format(ping.minMs)}ms | Max: ${"%.1f".format(ping.maxMs)}ms | Pacotes: ${ping.received}/${ping.sent}${if (ping.duplicateCount > 0) " | DUP!: ${ping.duplicateCount}" else ""}",
                color = if (ping.duplicateCount > 0) HackerColors.RedAlert else HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        }

        // SpeedTest & HTTP/DNS
        if (state.isSpeedTesting || state.speedResult != null || state.httpResult != null || state.dnsResults.isNotEmpty()) {
            HudCard(
                title = "VAZÃO, DNS & HTTP",
                accent = HackerColors.NeonCyan,
                help = HelpContent.featureHelps["tools_dns_speed"],
                onShowHelp = onShowHelp
            ) {
                if (state.isSpeedTesting) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = HackerColors.NeonGreen)
                }
                state.speedResult?.let { sr ->
                    if (sr.error != null) {
                        Text("SpeedTest erro: ${sr.error}", color = HackerColors.RedAlert, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    } else {
                        Text(
                            "Download: ${"%.2f".format(sr.downloadMbps)} Mbps (${sr.durationMs}ms)",
                            color = HackerColors.NeonGreen,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
                if (state.dnsResults.isNotEmpty()) {
                    Text("DNS: ${state.dnsResults.joinToString(", ")}", color = HackerColors.NeonCyan, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                state.httpResult?.let { hr ->
                    Text(
                        hr.message,
                        color = if (hr.ok) HackerColors.NeonGreen else HackerColors.AmberWarn,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Traceroute Hops
        if (state.traceHops.isNotEmpty() || state.isTracing) {
            HudCard(
                title = "TRACEROUTE (${state.traceHops.size} SALTOS)",
                accent = if (state.routingLoopAlert != null) HackerColors.RedAlert else HackerColors.NeonCyan,
                help = HelpContent.featureHelps["tools_trace"],
                onShowHelp = onShowHelp
            ) {
                state.routingLoopAlert?.let { alert ->
                    Text(
                        text = "[!] $alert",
                        color = HackerColors.RedAlert,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                if (state.isTracing) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = HackerColors.NeonCyan)
                    Spacer(modifier = Modifier.height(6.dp))
                }
                state.traceHops.forEach { hop ->
                    val ms = hop.latencyMs?.let { "${"%.1f".format(it)}ms" } ?: "*"
                    Text(
                        text = "${hop.ttl.toString().padStart(2, '0')}  ${hop.ip.padEnd(16)} $ms",
                        color = if (hop.reachedTarget) HackerColors.NeonGreen else if (hop.ip == "*") HackerColors.TextMuted else HackerColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
