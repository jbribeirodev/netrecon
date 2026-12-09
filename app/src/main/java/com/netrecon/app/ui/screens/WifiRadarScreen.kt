package com.netrecon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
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
import com.netrecon.app.data.HelpContent
import com.netrecon.app.data.WifiApInfo
import com.netrecon.app.ui.components.HackerOutlineButton
import com.netrecon.app.ui.components.HackerPrimaryButton
import com.netrecon.app.ui.components.HelpQuestionButton
import com.netrecon.app.ui.components.HudCard
import com.netrecon.app.ui.components.SignalBars
import com.netrecon.app.ui.components.SignalQualityColor
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.viewmodel.NetReconUiState

@Composable
fun WifiRadarScreen(
    state: NetReconUiState,
    onScanWifi: () -> Unit,
    onToggleWalking: () -> Unit,
    onJumpToLan: () -> Unit,
    onAuditGateway: () -> Unit,
    onShowHelp: (FeatureHelp) -> Unit
) {
    var selectedAp by remember { mutableStateOf<WifiApInfo?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HackerPrimaryButton(
                text = if (state.isWifiScanning) "ESCANEANDO..." else "SCAN ANTENAS",
                onClick = onScanWifi,
                enabled = !state.isWifiScanning,
                modifier = Modifier.weight(1f)
            )
            HelpContent.featureHelps["wifi_radar"]?.let { help ->
                HelpQuestionButton(onClick = { onShowHelp(help) })
            }
            HackerOutlineButton(
                text = if (state.isWalkingMode) "CAMINHADA: ON" else "CAMINHADA",
                onClick = onToggleWalking,
                accent = if (state.isWalkingMode) HackerColors.NeonGreen else HackerColors.NeonCyan,
                modifier = Modifier.weight(1f)
            )
            HelpContent.featureHelps["wifi_walking"]?.let { help ->
                HelpQuestionButton(onClick = { onShowHelp(help) })
            }
        }

        val channelCounts = remember(state.wifiAps) {
            state.wifiAps.filter { it.channel > 0 }
                .groupingBy { "${it.channel} (${it.band.substringBefore(" ")})" }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(6)
        }

        if (channelCounts.isNotEmpty()) {
            HudCard(
                title = "CONGESTIONAMENTO DE CANAIS (TOP 6)",
                accent = HackerColors.NeonCyan,
                help = HelpContent.featureHelps["wifi_radar"],
                onShowHelp = onShowHelp
            ) {
                val maxVal = channelCounts.maxOf { it.value }.coerceAtLeast(1)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    channelCounts.forEach { (label, count) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "CH $label".padEnd(11),
                                color = HackerColors.TextMuted,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .background(HackerColors.BgDeep, RoundedCornerShape(3.dp))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(count.toFloat() / maxVal)
                                        .height(10.dp)
                                        .background(
                                            if (count >= 4) HackerColors.AmberWarn else HackerColors.NeonCyan,
                                            RoundedCornerShape(3.dp)
                                        )
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$count AP",
                                color = HackerColors.TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }

        if (state.roamingEvents.isNotEmpty()) {
            HudCard(
                title = "ROAMING DETECTADO (${state.roamingEvents.size})",
                accent = HackerColors.AmberWarn,
                help = HelpContent.featureHelps["wifi_walking"],
                onShowHelp = onShowHelp
            ) {
                state.roamingEvents.take(3).forEach { ev ->
                    Text(
                        text = "[${ev.timestamp}] ${ev.fromBssid.takeLast(8)} -> ${ev.toBssid.takeLast(8)} (${ev.rssiDbm} dBm)",
                        color = HackerColors.AmberWarn,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }

        Text(
            text = "// ANTENAS DETECTADAS (${state.wifiAps.size}) — toque para inspecionar",
            color = HackerColors.NeonGreen,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.wifiAps, key = { it.bssid + it.frequencyMhz }) { ap ->
                val secColor = when (ap.security) {
                    "ABERTA", "WEP" -> HackerColors.RedAlert
                    "WPA" -> HackerColors.AmberWarn
                    else -> HackerColors.NeonGreen
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedAp = ap },
                    shape = RoundedCornerShape(6.dp),
                    color = HackerColors.SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (ap.isConnected) HackerColors.NeonGreen else HackerColors.BorderDim
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = ap.ssid,
                                    color = if (ap.isConnected) HackerColors.NeonGreen else HackerColors.TextPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                if (ap.isConnected) {
                                    Text("[CONECTADO]", color = HackerColors.NeonGreen, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            Text(
                                text = "MAC: ${ap.bssid}  |  ${ap.vendor}",
                                color = HackerColors.NeonCyan,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "CH ${ap.channel} (${ap.band})  •  ${ap.security}${if (ap.hasWps) " + WPS" else ""}",
                                color = secColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            SignalBars(rssiDbm = ap.rssiDbm)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${ap.rssiDbm} dBm",
                                color = SignalQualityColor(ap.rssiDbm),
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

    selectedAp?.let { ap ->
        AlertDialog(
            onDismissRequest = { selectedAp = null },
            containerColor = HackerColors.SurfaceCard,
            title = {
                Text(
                    text = "AP // ${ap.ssid}",
                    color = HackerColors.NeonGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("BSSID (MAC) : ${ap.bssid}", color = HackerColors.NeonCyan, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text("Fabricante  : ${ap.vendor}", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text("Sinal       : ${ap.rssiDbm} dBm", color = SignalQualityColor(ap.rssiDbm), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text("Canal / RF  : CH ${ap.channel} • ${ap.frequencyMhz} MHz (${ap.band})", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Text("Segurança   : ${ap.security}${if (ap.hasWps) " (WPS ATIVO)" else ""}", color = HackerColors.AmberWarn, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (ap.isConnected) {
                        Text(
                            "IP Gateway  : ${state.activeWifi.gatewayIp}\nIP Local    : ${state.activeWifi.localIp}",
                            color = HackerColors.NeonGreen,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    } else {
                        Text(
                            "Nota: Conecte o celular neste Wi-Fi para mapear o IP interno do AP e dos hosts da LAN.",
                            color = HackerColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                    }
                }
            },
            confirmButton = {
                if (ap.isConnected) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            selectedAp = null
                            onJumpToLan()
                        }) {
                            Text("SCAN LAN", color = HackerColors.NeonCyan, fontFamily = FontFamily.Monospace)
                        }
                        TextButton(onClick = {
                            selectedAp = null
                            onAuditGateway()
                        }) {
                            Text("AUDITAR GW", color = HackerColors.NeonGreen, fontFamily = FontFamily.Monospace)
                        }
                    }
                } else {
                    TextButton(onClick = { selectedAp = null }) {
                        Text("FECHAR", color = HackerColors.NeonGreen, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        )
    }
}
