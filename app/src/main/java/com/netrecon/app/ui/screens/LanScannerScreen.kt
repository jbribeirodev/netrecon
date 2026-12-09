package com.netrecon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netrecon.app.data.DeviceType
import com.netrecon.app.data.FeatureHelp
import com.netrecon.app.data.HelpContent
import com.netrecon.app.ui.components.HackerOutlineButton
import com.netrecon.app.ui.components.HackerPrimaryButton
import com.netrecon.app.ui.components.HudCard
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.viewmodel.NetReconUiState

@Composable
fun LanScannerScreen(
    state: NetReconUiState,
    onScanLan: () -> Unit,
    onPingHost: (String) -> Unit,
    onAuditHost: (String) -> Unit,
    onShowHelp: (FeatureHelp) -> Unit
) {
    val w = state.activeWifi

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HudCard(
            title = "INFORMAÇÕES DA SUB-REDE // LAN SCAN",
            accent = HackerColors.NeonCyan,
            help = HelpContent.featureHelps["lan_scanner"],
            onShowHelp = onShowHelp
        ) {
            Text("IP Local : ${w.localIp}/${w.cidrPrefix} (${w.subnetMask})", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            Text("Gateway  : ${w.gatewayIp}", color = HackerColors.NeonGreen, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            Text(
                "DNS      : ${w.dnsServers.ifEmpty { listOf("-") }.joinToString(", ")}",
                color = HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Identificação ativa: NetBIOS + SSDP/UPnP + mDNS + HTTP + Portas (TV, Impressora, Câmera, PC, Mobile).",
                color = HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            HackerPrimaryButton(
                text = if (state.isLanScanning) "MAPEANDO & IDENTIFICANDO..." else "MAPEAR HOSTS & APs NA LAN",
                onClick = onScanLan,
                enabled = !state.isLanScanning,
                accent = HackerColors.NeonCyan,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.isLanScanning) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { state.lanScanProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = HackerColors.NeonCyan,
                    trackColor = HackerColors.SurfaceElevated
                )
            }
        }

        Text(
            text = "// DISPOSITIVOS ATIVOS (${state.lanHosts.size})",
            color = HackerColors.NeonGreen,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.lanHosts, key = { it.ip }) { host ->
                val typeColor = deviceTypeColor(host.deviceType)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(6.dp),
                    color = HackerColors.SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (host.isGateway) HackerColors.NeonGreen else typeColor.copy(alpha = 0.45f)
                    )
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(typeColor.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                        .border(1.dp, typeColor, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = host.deviceType.badge,
                                        color = typeColor,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                                Text(
                                    text = host.ip + when {
                                        host.isGateway -> " [GW]"
                                        host.isLocalDevice -> " [ESTE CEL]"
                                        else -> ""
                                    },
                                    color = if (host.isGateway) HackerColors.NeonGreen else HackerColors.NeonCyan,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                text = "${host.latencyMs}ms",
                                color = HackerColors.NeonGreen,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = "Tipo : ${host.deviceType.label}",
                            color = typeColor,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        if (host.deviceSummary.isNotBlank()) {
                            Text(
                                text = "Det. : ${host.deviceSummary}",
                                color = HackerColors.TextPrimary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                        Text(
                            text = "Host : ${host.hostname}",
                            color = HackerColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        Text(
                            text = "MAC  : ${host.mac} (${host.vendor})",
                            color = HackerColors.TextMuted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        if (host.openHints.isNotEmpty()) {
                            Text(
                                text = "Portas: ${host.openHints.joinToString(", ")}",
                                color = HackerColors.AmberWarn,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HackerOutlineButton(
                                text = "PING",
                                onClick = { onPingHost(host.ip) },
                                accent = HackerColors.NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            HackerOutlineButton(
                                text = "SCAN PORTAS / SEC",
                                onClick = { onAuditHost(host.ip) },
                                accent = HackerColors.AmberWarn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun deviceTypeColor(type: DeviceType): Color {
    return when (type) {
        DeviceType.ROUTER_AP -> HackerColors.NeonGreen
        DeviceType.SMART_TV -> Color(0xFFB388FF)
        DeviceType.PRINTER -> HackerColors.AmberWarn
        DeviceType.CAMERA_DVR -> HackerColors.RedAlert
        DeviceType.PC_NOTEBOOK -> HackerColors.NeonCyan
        DeviceType.MOBILE -> HackerColors.NeonGreen
        DeviceType.IOT -> HackerColors.AmberWarn
        DeviceType.UNKNOWN -> HackerColors.TextMuted
    }
}
