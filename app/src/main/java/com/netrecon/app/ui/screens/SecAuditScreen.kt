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
import com.netrecon.app.ui.components.HackerPrimaryButton
import com.netrecon.app.ui.components.HudCard
import com.netrecon.app.ui.components.SeverityBadge
import com.netrecon.app.ui.theme.HackerColors
import com.netrecon.app.viewmodel.NetReconUiState

@Composable
fun SecAuditScreen(
    state: NetReconUiState,
    onTargetChange: (String) -> Unit,
    onRunAudit: () -> Unit,
    onShowHelp: (FeatureHelp) -> Unit
) {
    val scroll = rememberScrollState()
    val auditHelp = HelpContent.featureHelps["audit_security"]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HudCard(
            title = "AUDITORIA DEFENSIVA (PORTAS + TLS + WI-FI)",
            accent = HackerColors.AmberWarn,
            help = auditHelp,
            onShowHelp = onShowHelp
        ) {
            OutlinedTextField(
                value = state.auditTarget,
                onValueChange = onTargetChange,
                placeholder = { Text("IP do AP / Gateway / Host", fontFamily = FontFamily.Monospace, fontSize = 12.sp) },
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
                text = if (state.isAuditing) "AUDITANDO ALVO..." else "INICIAR AUDITORIA COMPLETA",
                onClick = onRunAudit,
                enabled = !state.isAuditing,
                accent = HackerColors.AmberWarn,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.isAuditing) {
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { state.portScanProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = HackerColors.AmberWarn,
                    trackColor = HackerColors.SurfaceElevated
                )
            }
        }

        HudCard(
            title = "PORTAS ABERTAS & BANNERS (${state.openPorts.size})",
            accent = HackerColors.NeonCyan,
            help = auditHelp,
            onShowHelp = onShowHelp
        ) {
            if (state.openPorts.isEmpty()) {
                val msg = when {
                    state.isAuditing -> "Varrendo portas em ${state.auditTarget} (${state.portsScannedCount} testadas)..."
                    state.lastAuditedTarget.isNotBlank() ->
                        "✓ Varredura concluída em ${state.lastAuditedTarget}: ${state.portsScannedCount} portas testadas — 0 abertas (dispositivo protegido por firewall ou sem serviços de entrada)."
                    else -> "Nenhuma auditoria executada ainda. Toque em 'Iniciar Auditoria Completa'."
                }
                Text(
                    text = msg,
                    color = if (state.lastAuditedTarget.isNotBlank() && !state.isAuditing) HackerColors.NeonGreen else HackerColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.openPorts.forEach { port ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${port.port}/tcp  ${port.service}",
                                    color = HackerColors.NeonCyan,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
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
        }

        state.tlsCert?.let { tls ->
            HudCard(
                title = "CERTIFICADO TLS / HTTPS",
                accent = if (tls.isExpired) HackerColors.RedAlert else HackerColors.NeonGreen
            ) {
                Text("Subject : ${tls.subject}", color = HackerColors.TextPrimary, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                Text("Issuer  : ${tls.issuer}", color = HackerColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                Text(
                    "Validade: ${tls.validUntil} ${if (tls.isExpired) "[EXPIRADO]" else "[VÁLIDO]"}",
                    color = if (tls.isExpired) HackerColors.RedAlert else HackerColors.NeonGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        HudCard(title = "ACHADOS DE SEGURANÇA & WI-FI (${state.auditFindings.size})", accent = HackerColors.NeonGreen) {
            if (state.auditFindings.isEmpty()) {
                Text("Sem achados registrados.", color = HackerColors.TextMuted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.auditFindings.forEach { f ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "[${f.category}] ${f.title}",
                                    color = HackerColors.TextPrimary,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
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
    }
}
