package com.netrecon.app.engine

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class UpdateServerCheckResult(
    val reachable: Boolean,
    val baseUrl: String,
    val serverVersion: String = "",
    val apkPath: String = "/download/NetRecon-latest.apk",
    val sizeMb: String = "",
    val errorDetail: String = ""
)

class AppUpdaterEngine(private val context: Context) {

    private val prefs = context.getSharedPreferences("netrecon_prefs", Context.MODE_PRIVATE)
    private val versionRegex = Regex("\"version\"\\s*:\\s*\"([^\"]+)\"")
    private val apkUrlRegex = Regex("\"apkUrl\"\\s*:\\s*\"([^\"]+)\"")
    private val sizeRegex = Regex("\"sizeMb\"\\s*:\\s*\"([^\"]+)\"")

    fun getSavedServerAddress(): String {
        return prefs.getString("update_server_addr", "192.168.1.100:8080") ?: "192.168.1.100:8080"
    }

    fun saveServerAddress(addr: String) {
        prefs.edit().putString("update_server_addr", addr.trim()).apply()
    }

    fun normalizeBaseUrl(rawInput: String): String {
        var s = rawInput.trim().removeSuffix("/")
        if (!s.startsWith("http://") && !s.startsWith("https://")) {
            s = "http://$s"
        }
        // If user entered only an IP without port, default to :8080
        val withoutScheme = s.substringAfter("://")
        if (!withoutScheme.contains(":") && !withoutScheme.contains("/")) {
            s = "$s:8080"
        }
        return s
    }

    suspend fun checkServer(rawInput: String): UpdateServerCheckResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeBaseUrl(rawInput)
        saveServerAddress(rawInput.trim())

        try {
            // 1. Try /version.json first
            val versionUrl = "$baseUrl/version.json"
            val conn = (URL(versionUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code in 200..299) {
                val body = BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
                conn.disconnect()
                val ver = versionRegex.find(body)?.groupValues?.get(1) ?: "nova versão"
                val apkPath = apkUrlRegex.find(body)?.groupValues?.get(1) ?: "/download/NetRecon-latest.apk"
                val sizeMb = sizeRegex.find(body)?.groupValues?.get(1) ?: ""
                return@withContext UpdateServerCheckResult(
                    reachable = true,
                    baseUrl = baseUrl,
                    serverVersion = ver,
                    apkPath = apkPath,
                    sizeMb = sizeMb
                )
            }
            conn.disconnect()

            // 2. Fallback: check root page /
            val rootConn = (URL("$baseUrl/").openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                requestMethod = "HEAD"
            }
            val rootCode = rootConn.responseCode
            rootConn.disconnect()
            if (rootCode in 200..399) {
                UpdateServerCheckResult(
                    reachable = true,
                    baseUrl = baseUrl,
                    serverVersion = "Servidor ativo",
                    apkPath = "/download/NetRecon-latest.apk"
                )
            } else {
                UpdateServerCheckResult(
                    reachable = false,
                    baseUrl = baseUrl,
                    errorDetail = "Servidor respondeu HTTP $rootCode. Verifique se o servidor NetRecon está ativo no notebook."
                )
            }
        } catch (e: Exception) {
            UpdateServerCheckResult(
                reachable = false,
                baseUrl = baseUrl,
                errorDetail = "Não foi possível alcançar $baseUrl (${e.javaClass.simpleName}). " +
                    "Verifique se o servidor local está ligado no notebook, se o IP está certo (DHCP muda) e se o celular e o notebook estão na mesma rede/VLAN."
            )
        }
    }

    suspend fun downloadAndInstallApk(
        baseUrl: String,
        apkPath: String,
        onProgress: (Float) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val fullUrl = if (apkPath.startsWith("http")) apkPath else "$baseUrl$apkPath"
            val conn = (URL(fullUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 15000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return@withContext Result.failure(Exception("Download falhou (HTTP $code)"))
            }

            val total = conn.contentLengthLong.coerceAtLeast(1L)
            val dir = File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }
            val outFile = File(dir, "NetRecon-update.apk")

            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    var downloaded = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        output.write(buf, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            conn.disconnect()

            // Launch Android package installer via FileProvider
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
