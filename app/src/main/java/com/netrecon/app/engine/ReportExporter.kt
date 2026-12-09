package com.netrecon.app.engine

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.netrecon.app.data.FieldReport
import java.io.File
import java.io.FileOutputStream

class ReportExporter(private val context: Context) {

    private fun reportsDir(): File {
        val dir = File(context.cacheDir, "reports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun exportJson(report: FieldReport): File {
        val safeName = report.pointName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "ponto" }
        val file = File(reportsDir(), "netrecon_${safeName}_${report.id}.json")
        val json = buildString {
            appendLine("{")
            appendLine("  \"id\": \"${esc(report.id)}\",")
            appendLine("  \"ponto\": \"${esc(report.pointName)}\",")
            appendLine("  \"timestamp\": \"${esc(report.timestamp)}\",")
            appendLine("  \"wifi\": {")
            appendLine("    \"ssid\": \"${esc(report.wifiState.ssid)}\",")
            appendLine("    \"bssid\": \"${esc(report.wifiState.bssid)}\",")
            appendLine("    \"vendor\": \"${esc(report.wifiState.vendor)}\",")
            appendLine("    \"rssiDbm\": ${report.wifiState.rssiDbm},")
            appendLine("    \"channel\": ${report.wifiState.channel},")
            appendLine("    \"band\": \"${esc(report.wifiState.band)}\",")
            appendLine("    \"localIp\": \"${esc(report.wifiState.localIp)}\",")
            appendLine("    \"gatewayIp\": \"${esc(report.wifiState.gatewayIp)}\"")
            appendLine("  },")
            appendLine("  \"ping\": {")
            appendLine("    \"target\": \"${esc(report.pingStats.target)}\",")
            appendLine("    \"avgMs\": ${report.pingStats.avgMs},")
            appendLine("    \"jitterMs\": ${report.pingStats.jitterMs},")
            appendLine("    \"lossPercent\": ${report.pingStats.lossPercent}")
            appendLine("  },")
            appendLine("  \"openPorts\": [")
            report.openPorts.forEachIndexed { idx, p ->
                val comma = if (idx < report.openPorts.lastIndex) "," else ""
                appendLine("    {\"port\": ${p.port}, \"service\": \"${esc(p.service)}\", \"risk\": \"${p.risk}\"}$comma")
            }
            appendLine("  ],")
            appendLine("  \"findings\": [")
            report.findings.forEachIndexed { idx, f ->
                val comma = if (idx < report.findings.lastIndex) "," else ""
                appendLine("    {\"severity\": \"${f.severity}\", \"category\": \"${esc(f.category)}\", \"title\": \"${esc(f.title)}\", \"detail\": \"${esc(f.detail)}\"}$comma")
            }
            appendLine("  ]")
            appendLine("}")
        }
        file.writeText(json)
        return file
    }

    fun exportCsv(report: FieldReport): File {
        val safeName = report.pointName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "ponto" }
        val file = File(reportsDir(), "netrecon_${safeName}_${report.id}.csv")
        val csv = buildString {
            appendLine("Campo,Valor")
            appendLine("Ponto,\"${report.pointName}\"")
            appendLine("DataHora,\"${report.timestamp}\"")
            appendLine("SSID,\"${report.wifiState.ssid}\"")
            appendLine("BSSID,\"${report.wifiState.bssid}\"")
            appendLine("Fabricante,\"${report.wifiState.vendor}\"")
            appendLine("Sinal_dBm,${report.wifiState.rssiDbm}")
            appendLine("Canal,${report.wifiState.channel}")
            appendLine("Banda,\"${report.wifiState.band}\"")
            appendLine("IP_Local,\"${report.wifiState.localIp}\"")
            appendLine("Gateway,\"${report.wifiState.gatewayIp}\"")
            appendLine("APs_Visiveis,${report.visibleApsCount}")
            appendLine("Hosts_LAN,${report.lanHostsCount}")
            appendLine("Ping_Alvo,\"${report.pingStats.target}\"")
            appendLine("Ping_Media_ms,${"%.1f".format(report.pingStats.avgMs)}")
            appendLine("Ping_Jitter_ms,${"%.1f".format(report.pingStats.jitterMs)}")
            appendLine("Ping_Perda_pct,${"%.1f".format(report.pingStats.lossPercent)}")
            appendLine("")
            appendLine("Severidade,Categoria,Achado,Detalhe")
            report.findings.forEach { f ->
                appendLine("${f.severity},${f.category},\"${f.title.replace("\"", "'")}\",\"${f.detail.replace("\"", "'")}\"")
            }
        }
        file.writeText(csv)
        return file
    }

    fun exportPdf(report: FieldReport): File {
        val safeName = report.pointName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "ponto" }
        val file = File(reportsDir(), "netrecon_${safeName}_${report.id}.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val bgPaint = Paint().apply { color = Color.parseColor("#0A0E14") }
        canvas.drawRect(0f, 0f, 595f, 842f, bgPaint)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#00FF88")
            textSize = 18f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#00E5FF")
            textSize = 13f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#E2ECE9")
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        val warnPaint = Paint().apply {
            color = Color.parseColor("#FFB020")
            textSize = 10.5f
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }

        var y = 44f
        canvas.drawText("NETRECON // RELATORIO DE CAMPO", 32f, y, titlePaint)
        y += 22f
        canvas.drawText("PONTO: ${report.pointName}  |  DATA: ${report.timestamp}", 32f, y, bodyPaint)
        y += 28f

        canvas.drawText("[1] WI-FI & CONEXAO ATUAL", 32f, y, sectionPaint)
        y += 18f
        val w = report.wifiState
        listOf(
            "SSID / BSSID : ${w.ssid} (${w.bssid})",
            "Fabricante   : ${w.vendor}",
            "Sinal / RF   : ${w.rssiDbm} dBm | Canal ${w.channel} (${w.band}) | Link ${w.linkSpeedMbps} Mbps",
            "IP / Gateway : ${w.localIp}/${w.cidrPrefix} | GW: ${w.gatewayIp}",
            "APs Visiveis : ${report.visibleApsCount} | Hosts LAN: ${report.lanHostsCount}"
        ).forEach {
            canvas.drawText(it, 32f, y, bodyPaint)
            y += 16f
        }

        y += 14f
        canvas.drawText("[2] DIAGNOSTICO PING", 32f, y, sectionPaint)
        y += 18f
        val p = report.pingStats
        canvas.drawText(
            "Alvo: ${p.target} | Media: ${"%.1f".format(p.avgMs)}ms | Jitter: ${"%.1f".format(p.jitterMs)}ms | Perda: ${"%.0f".format(p.lossPercent)}%",
            32f, y, bodyPaint
        )
        y += 24f

        canvas.drawText("[3] PORTAS ABERTAS NO ALVO (${report.openPorts.size})", 32f, y, sectionPaint)
        y += 18f
        if (report.openPorts.isEmpty()) {
            canvas.drawText("Nenhuma porta aberta listada neste teste.", 32f, y, bodyPaint)
            y += 16f
        } else {
            report.openPorts.take(10).forEach { pr ->
                canvas.drawText(
                    "- ${pr.port}/${pr.service} [${pr.risk}] ${pr.riskNote}".take(76),
                    32f, y, bodyPaint
                )
                y += 15f
            }
        }

        y += 14f
        canvas.drawText("[4] AUDITORIA & ALERTAS (${report.findings.size})", 32f, y, sectionPaint)
        y += 18f
        report.findings.take(14).forEach { f ->
            if (y > 805f) return@forEach
            val paint = if (f.severity.name in listOf("CRITICAL", "HIGH", "MEDIUM")) warnPaint else bodyPaint
            canvas.drawText("[${f.severity}] ${f.title}".take(76), 32f, y, paint)
            y += 14f
            canvas.drawText("  ${f.detail}".take(78), 32f, y, bodyPaint)
            y += 16f
        }

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    fun shareFile(file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Exportar relatório NetRecon").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    private fun esc(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"")
}
