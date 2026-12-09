package com.netrecon.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netrecon.app.data.HelpContent
import com.netrecon.app.data.HelpPlaybook
import com.netrecon.app.data.HelpSegment
import com.netrecon.app.data.ToolActionId
import com.netrecon.app.ui.components.HackerOutlineButton
import com.netrecon.app.ui.components.HudCard
import com.netrecon.app.ui.components.SeverityBadge
import com.netrecon.app.ui.theme.HackerColors

@Composable
fun HelpScreen(
    onExecuteToolLink: (ToolActionId) -> Unit,
    onCloseHelp: () -> Unit
) {
    var selectedPlaybook by remember { mutableStateOf<HelpPlaybook?>(null) }

    val playbook = selectedPlaybook
    if (playbook != null) {
        PlaybookDetailView(
            playbook = playbook,
            onBack = { selectedPlaybook = null },
            onExecuteToolLink = onExecuteToolLink
        )
    } else {
        HelpOverviewAndIndex(
            onSelectPlaybook = { selectedPlaybook = it },
            onExecuteToolLink = onExecuteToolLink,
            onCloseHelp = onCloseHelp
        )
    }
}

@Composable
private fun HelpOverviewAndIndex(
    onSelectPlaybook: (HelpPlaybook) -> Unit,
    onExecuteToolLink: (ToolActionId) -> Unit,
    onCloseHelp: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "// CENTRAL DE AJUDA & PLAYBOOKS",
                    color = HackerColors.NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                HackerOutlineButton(
                    text = "FECHAR",
                    onClick = onCloseHelp,
                    accent = HackerColors.TextMuted
                )
            }
        }

        item {
            HudCard(title = "COMO O NETRECON v2.0 FUNCIONA", accent = HackerColors.NeonGreen) {
                Text(
                    text = "O NetRecon reúne em um só APK nativo tudo o que você precisa em campo sem carregar notebook e sem Termux:",
                    color = HackerColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                val introLinks = buildAnnotatedString {
                    append("• ")
                    withLink(toolLink(ToolActionId.OPEN_HUD, onExecuteToolLink)) { append("HUD") }
                    append(": sinal Wi-Fi ao vivo e botão 1-toque de vistoria.\n• ")
                    withLink(toolLink(ToolActionId.OPEN_WIFI, onExecuteToolLink)) { append("WI-FI") }
                    append(": radar de antenas (BSSID/MAC), canais e Modo Caminhada.\n• ")
                    withLink(toolLink(ToolActionId.OPEN_LAN, onExecuteToolLink)) { append("LAN") }
                    append(": descobre IPs/MACs de APs e equipamentos na rede conectada.\n• ")
                    withLink(toolLink(ToolActionId.OPEN_TOOLS, onExecuteToolLink)) { append("TOOLS") }
                    append(": Ping com gráfico, Traceroute, DNS/HTTP e SpeedTest.\n• ")
                    withLink(toolLink(ToolActionId.OPEN_LOOP, onExecuteToolLink)) { append("LOOP") }
                    append(": detecta Broadcast Storm e rastreia porta bloqueada por STP via SNMP.\n• ")
                    withLink(toolLink(ToolActionId.OPEN_AUDIT, onExecuteToolLink)) { append("AUDIT") }
                    append(": portas abertas, banners, TLS e alerta de Rogue AP.\n• ")
                    withLink(toolLink(ToolActionId.OPEN_REPORTS, onExecuteToolLink)) { append("LOGS") }
                    append(": exportação dos testes em PDF, JSON ou CSV.")
                }
                Text(
                    text = introLinks,
                    color = HackerColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dica: toque no ícone [?] em qualquer card do app para ver um pop-up rápido explicando aquele teste.",
                    color = HackerColors.AmberWarn,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                )
            }
        }

        item {
            Text(
                text = "// PROBLEMAS FREQUENTES — TOQUE PARA VER O PASSO A PASSO",
                color = HackerColors.NeonGreen,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }

        items(HelpContent.playbooks, key = { it.id }) { pb ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectPlaybook(pb) },
                shape = RoundedCornerShape(8.dp),
                color = HackerColors.SurfaceCard,
                border = BorderStroke(1.dp, HackerColors.BorderDim)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${pb.tag}]",
                            color = HackerColors.NeonCyan,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        SeverityBadge(severity = pb.severity)
                    }
                    Text(
                        text = pb.title,
                        color = HackerColors.TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                    Text(
                        text = pb.symptomSummary,
                        color = HackerColors.TextMuted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 14.sp
                    )
                    Text(
                        text = "▸ Abrir guia interativo com links diretos",
                        color = HackerColors.NeonGreen,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaybookDetailView(
    playbook: HelpPlaybook,
    onBack: () -> Unit,
    onExecuteToolLink: (ToolActionId) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HackerOutlineButton(
                text = "← TODOS OS PROBLEMAS",
                onClick = onBack,
                accent = HackerColors.NeonCyan
            )
            SeverityBadge(severity = playbook.severity)
        }

        HudCard(title = "${playbook.tag} // GUIA DE AÇÃO", accent = HackerColors.NeonGreen) {
            Text(
                text = playbook.title,
                color = HackerColors.NeonGreen,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = playbook.symptomSummary,
                color = HackerColors.TextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Toque nas palavras destacadas em CIANO abaixo para abrir direto a ferramenta:",
                color = HackerColors.AmberWarn,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        }

        playbook.steps.forEach { step ->
            HudCard(title = step.stepTitle, accent = HackerColors.NeonCyan) {
                val annotated = buildAnnotatedString {
                    step.segments.forEach { seg ->
                        when (seg) {
                            is HelpSegment.Plain -> append(seg.text)
                            is HelpSegment.ToolLink -> {
                                withLink(toolLink(seg.action, onExecuteToolLink)) {
                                    append(seg.label)
                                }
                            }
                        }
                    }
                }
                Text(
                    text = annotated,
                    color = HackerColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 19.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HackerColors.AmberWarn.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                .border(1.dp, HackerColors.AmberWarn.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "// DICA DE CAMPO",
                    color = HackerColors.AmberWarn,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
                Text(
                    text = playbook.quickTip,
                    color = HackerColors.TextPrimary,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

private fun toolLink(
    action: ToolActionId,
    onExecute: (ToolActionId) -> Unit
): LinkAnnotation.Clickable {
    return LinkAnnotation.Clickable(
        tag = action.name,
        styles = TextLinkStyles(
            style = SpanStyle(
                color = HackerColors.NeonCyan,
                fontWeight = FontWeight.Bold,
                textDecoration = TextDecoration.Underline
            )
        ),
        linkInteractionListener = { onExecute(action) }
    )
}
