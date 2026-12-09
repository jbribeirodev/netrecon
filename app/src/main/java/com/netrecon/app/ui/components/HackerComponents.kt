package com.netrecon.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.netrecon.app.data.AuditSeverity
import com.netrecon.app.data.FeatureHelp
import com.netrecon.app.data.TerminalLevel
import com.netrecon.app.data.TerminalLine
import com.netrecon.app.ui.theme.HackerColors

@Composable
fun HelpQuestionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = HackerColors.NeonCyan
) {
    Box(
        modifier = modifier
            .size(22.dp)
            .background(accent.copy(alpha = 0.14f), CircleShape)
            .border(1.dp, accent.copy(alpha = 0.75f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "?",
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

@Composable
fun FeatureHelpDialog(
    help: FeatureHelp,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HackerColors.SurfaceCard,
        title = {
            Text(
                text = "[?] ${help.title}",
                color = HackerColors.NeonCyan,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HelpPopupSection(
                    heading = "// O QUE É & PARA QUE SERVE",
                    accent = HackerColors.NeonGreen,
                    body = help.whatItIs
                )
                HelpPopupSection(
                    heading = "// QUE TESTE ELE FAZ",
                    accent = HackerColors.NeonCyan,
                    body = help.whatItTests
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "// DIAGNÓSTICOS QUE TRAZ",
                        color = HackerColors.AmberWarn,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    help.diagnostics.forEach { d ->
                        Text(
                            text = "• $d",
                            color = HackerColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "// CENÁRIOS DE USO EM CAMPO",
                        color = HackerColors.NeonGreen,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    help.whenToUse.forEach { u ->
                        Text(
                            text = "▸ $u",
                            color = HackerColors.TextPrimary,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "ENTENDI",
                    color = HackerColors.NeonGreen,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun HelpPopupSection(heading: String, accent: Color, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = heading,
            color = accent,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Text(
            text = body,
            color = HackerColors.TextPrimary,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
fun HudCard(
    title: String,
    modifier: Modifier = Modifier,
    accent: Color = HackerColors.NeonGreen,
    help: FeatureHelp? = null,
    onShowHelp: ((FeatureHelp) -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = HackerColors.SurfaceCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "// $title",
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    trailing?.invoke()
                    if (help != null && onShowHelp != null) {
                        HelpQuestionButton(onClick = { onShowHelp(help) })
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun HackerPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = HackerColors.NeonGreen,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = HackerColors.BgDeep,
            disabledContainerColor = HackerColors.SurfaceElevated,
            disabledContentColor = HackerColors.TextMuted
        )
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun HackerOutlineButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = HackerColors.NeonCyan,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, if (enabled) accent else HackerColors.BorderDim),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = accent,
            disabledContentColor = HackerColors.TextMuted
        )
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SeverityBadge(severity: AuditSeverity) {
    val (bg, fg, label) = when (severity) {
        AuditSeverity.CRITICAL -> Triple(HackerColors.RedAlert.copy(alpha = 0.22f), HackerColors.RedAlert, "CRIT")
        AuditSeverity.HIGH -> Triple(HackerColors.RedAlert.copy(alpha = 0.16f), HackerColors.RedAlert, "ALTO")
        AuditSeverity.MEDIUM -> Triple(HackerColors.AmberWarn.copy(alpha = 0.18f), HackerColors.AmberWarn, "MED")
        AuditSeverity.INFO -> Triple(HackerColors.NeonCyan.copy(alpha = 0.16f), HackerColors.NeonCyan, "INFO")
        AuditSeverity.OK -> Triple(HackerColors.NeonGreen.copy(alpha = 0.16f), HackerColors.NeonGreen, "OK")
    }
    Box(
        modifier = Modifier
            .background(bg, RoundedCornerShape(4.dp))
            .border(1.dp, fg.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
fun SignalQualityColor(rssiDbm: Int): Color {
    return when {
        rssiDbm >= -60 -> HackerColors.NeonGreen
        rssiDbm >= -72 -> HackerColors.NeonCyan
        rssiDbm >= -82 -> HackerColors.AmberWarn
        else -> HackerColors.RedAlert
    }
}

@Composable
fun SignalBars(rssiDbm: Int, modifier: Modifier = Modifier) {
    val level = when {
        rssiDbm >= -55 -> 4
        rssiDbm >= -67 -> 3
        rssiDbm >= -78 -> 2
        rssiDbm >= -90 -> 1
        else -> 0
    }
    val activeColor = SignalQualityColor(rssiDbm)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 1..4) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height((5 + i * 4).dp)
                    .background(
                        if (i <= level) activeColor else HackerColors.BorderDim,
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Composable
fun SparklineGraph(
    values: List<Float>,
    minBound: Float,
    maxBound: Float,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(HackerColors.BgDeep, RoundedCornerShape(6.dp))
            .border(1.dp, HackerColors.BorderDim, RoundedCornerShape(6.dp))
            .padding(6.dp)
    ) {
        val gridColor = HackerColors.BorderDim.copy(alpha = 0.55f)
        for (i in 1..2) {
            val y = size.height * (i / 3f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }

        if (values.size < 2) return@Canvas
        val range = (maxBound - minBound).coerceAtLeast(1f)
        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

        val path = Path()
        values.forEachIndexed { idx, v ->
            val clamped = v.coerceIn(minBound, maxBound)
            val norm = (clamped - minBound) / range
            val x = idx * stepX
            val y = size.height - (norm * size.height)
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 3f, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun LiveTerminalDock(
    lines: List<TerminalLine>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onClear: () -> Unit
) {
    val listState = rememberLazyListState()
    LaunchedEffect(lines.size) {
        if (lines.isNotEmpty()) {
            listState.scrollToItem(lines.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF06090D))
            .border(1.dp, HackerColors.NeonGreen.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "root@netrecon:~# console [${lines.size}]",
                color = HackerColors.NeonGreen,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "CLR",
                    color = HackerColors.TextMuted,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { onClear() }
                )
                Text(
                    text = if (expanded) "[v]" else "[^]",
                    color = HackerColors.NeonCyan,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (expanded) 170.dp else 66.dp)
                .padding(horizontal = 10.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            items(lines) { line ->
                val color = when (line.level) {
                    TerminalLevel.CMD -> HackerColors.NeonCyan
                    TerminalLevel.OK -> HackerColors.NeonGreen
                    TerminalLevel.INFO -> HackerColors.TextPrimary
                    TerminalLevel.WARN -> HackerColors.AmberWarn
                    TerminalLevel.ERR -> HackerColors.RedAlert
                }
                val prefix = if (line.level == TerminalLevel.CMD) "$ " else ""
                Text(
                    text = "[${line.timestamp}] $prefix${line.text}",
                    color = color,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
