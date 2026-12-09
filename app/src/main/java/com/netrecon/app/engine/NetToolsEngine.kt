package com.netrecon.app.engine

import com.netrecon.app.data.HttpCheckResult
import com.netrecon.app.data.PingSample
import com.netrecon.app.data.SpeedTestResult
import com.netrecon.app.data.TraceHop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

class NetToolsEngine {

    private val timeRegex = Regex("time=([0-9.]+)\\s*ms", RegexOption.IGNORE_CASE)
    private val fromIpRegex = Regex("From\\s+([0-9a-fA-F.:]+)", RegexOption.IGNORE_CASE)
    private val parenIpRegex = Regex("\\(([0-9.]+)\\)")

    suspend fun runPingSequence(
        target: String,
        count: Int = 10,
        intervalMs: Long = 500L,
        onSample: (PingSample, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val sanitized = sanitizeHost(target)
        for (seq in 1..count) {
            if (!currentCoroutineContext().isActive) break
            val (latency, rawLine) = singlePing(sanitized)
            onSample(
                PingSample(
                    seq = seq,
                    latencyMs = latency,
                    success = latency != null,
                    isDuplicate = rawLine.contains("DUP!", ignoreCase = true)
                ),
                rawLine
            )
            if (seq < count) delay(intervalMs)
        }
    }

    private fun singlePing(host: String): Pair<Float?, String> {
        return try {
            val proc = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", host)
                .redirectErrorStream(true)
                .start()
            val output = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            proc.waitFor()

            val match = timeRegex.find(output)
            if (match != null) {
                val ms = match.groupValues[1].toFloatOrNull()
                val summary = output.lines().firstOrNull { it.contains("time=", ignoreCase = true) }
                    ?: "reply from $host: time=${ms}ms"
                Pair(ms, summary.trim())
            } else {
                Pair(null, "timeout: sem resposta de $host")
            }
        } catch (e: Exception) {
            Pair(null, "erro ping: ${e.message}")
        }
    }

    suspend fun runTraceroute(
        target: String,
        maxHops: Int = 18,
        onHop: (TraceHop) -> Unit
    ): List<TraceHop> = withContext(Dispatchers.IO) {
        val sanitized = sanitizeHost(target)
        val destIp = try {
            InetAddress.getByName(sanitized).hostAddress ?: sanitized
        } catch (_: Exception) {
            sanitized
        }

        val hops = mutableListOf<TraceHop>()
        for (ttl in 1..maxHops) {
            if (!currentCoroutineContext().isActive) break
            val start = System.nanoTime()
            val hop = try {
                val proc = ProcessBuilder(
                    "/system/bin/ping", "-c", "1", "-t", ttl.toString(), "-W", "2", destIp
                ).redirectErrorStream(true).start()
                val output = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
                proc.waitFor()
                val elapsed = (System.nanoTime() - start) / 1_000_000f

                val reached = output.contains("bytes from", ignoreCase = true)
                val parsedMs = timeRegex.find(output)?.groupValues?.get(1)?.toFloatOrNull()

                if (reached) {
                    TraceHop(
                        ttl = ttl,
                        ip = destIp,
                        hostname = sanitized,
                        latencyMs = parsedMs ?: elapsed,
                        reachedTarget = true
                    )
                } else {
                    val hopIp = parenIpRegex.find(output)?.groupValues?.get(1)
                        ?: fromIpRegex.find(output)?.groupValues?.get(1)?.trimEnd(':')
                        ?: "*"
                    val hostName = if (hopIp != "*") {
                        try {
                            InetAddress.getByName(hopIp).hostName
                        } catch (_: Exception) {
                            hopIp
                        }
                    } else "*"
                    TraceHop(
                        ttl = ttl,
                        ip = hopIp,
                        hostname = hostName,
                        latencyMs = if (hopIp != "*") elapsed else null,
                        reachedTarget = hopIp == destIp
                    )
                }
            } catch (_: Exception) {
                TraceHop(ttl = ttl, ip = "*", hostname = "*", latencyMs = null, reachedTarget = false)
            }

            hops.add(hop)
            onHop(hop)
            if (hop.reachedTarget) break
        }
        hops
    }

    suspend fun dnsLookup(host: String): List<String> = withContext(Dispatchers.IO) {
        val sanitized = sanitizeHost(host)
        try {
            InetAddress.getAllByName(sanitized).mapNotNull { it.hostAddress }.distinct()
        } catch (e: Exception) {
            listOf("Falha DNS: ${e.message}")
        }
    }

    suspend fun httpCheck(urlInput: String): HttpCheckResult = withContext(Dispatchers.IO) {
        val url = if (urlInput.startsWith("http://") || urlInput.startsWith("https://")) {
            urlInput.trim()
        } else {
            "http://${urlInput.trim()}"
        }
        val start = System.nanoTime()
        try {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                instanceFollowRedirects = false
                requestMethod = "GET"
            }
            val code = conn.responseCode
            val server = conn.getHeaderField("Server") ?: "-"
            val latency = (System.nanoTime() - start) / 1_000_000L
            conn.disconnect()
            HttpCheckResult(
                url = url,
                statusCode = code,
                latencyMs = latency,
                serverHeader = server,
                ok = code in 200..399,
                message = "HTTP $code (${latency}ms) | Server: $server"
            )
        } catch (e: Exception) {
            val latency = (System.nanoTime() - start) / 1_000_000L
            HttpCheckResult(
                url = url,
                statusCode = 0,
                latencyMs = latency,
                serverHeader = "-",
                ok = false,
                message = "Falha HTTP: ${e.message}"
            )
        }
    }

    suspend fun runDownloadSpeedTest(
        endpoint: String = "https://speed.cloudflare.com/__down?bytes=5000000"
    ): SpeedTestResult = withContext(Dispatchers.IO) {
        try {
            val start = System.nanoTime()
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 10000
                requestMethod = "GET"
            }
            var totalBytes = 0L
            val buffer = ByteArray(16 * 1024)
            conn.inputStream.use { input ->
                while (currentCoroutineContext().isActive) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalBytes += read
                }
            }
            conn.disconnect()
            val durationMs = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
            val mbps = (totalBytes * 8f) / (durationMs / 1000f) / 1_000_000f
            SpeedTestResult(
                downloadMbps = mbps,
                bytesTransferred = totalBytes,
                durationMs = durationMs,
                endpoint = endpoint
            )
        } catch (e: Exception) {
            SpeedTestResult(endpoint = endpoint, error = e.message ?: "Erro no teste de velocidade")
        }
    }

    private fun sanitizeHost(input: String): String {
        return input.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .replace(Regex("[^a-zA-Z0-9.:\\-_]"), "")
    }
}
