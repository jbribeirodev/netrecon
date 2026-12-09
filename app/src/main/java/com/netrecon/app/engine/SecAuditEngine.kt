package com.netrecon.app.engine

import com.netrecon.app.data.AuditFinding
import com.netrecon.app.data.AuditSeverity
import com.netrecon.app.data.PortResult
import com.netrecon.app.data.TlsCertInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.InetSocketAddress
import java.net.Socket
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

class SecAuditEngine {

    private data class PortSpec(
        val port: Int,
        val service: String,
        val risk: AuditSeverity,
        val riskNote: String
    )

    private val infraPorts = listOf(
        PortSpec(21, "FTP", AuditSeverity.HIGH, "Credenciais em texto claro"),
        PortSpec(22, "SSH", AuditSeverity.INFO, "Gerência remota cifrada"),
        PortSpec(23, "TELNET", AuditSeverity.CRITICAL, "Gerência sem criptografia — desativar!"),
        PortSpec(25, "SMTP", AuditSeverity.INFO, "Serviço de e-mail"),
        PortSpec(53, "DNS", AuditSeverity.INFO, "Servidor DNS"),
        PortSpec(69, "TFTP", AuditSeverity.MEDIUM, "Transferência sem autenticação"),
        PortSpec(80, "HTTP", AuditSeverity.MEDIUM, "Painel/HTTP sem TLS"),
        PortSpec(110, "POP3", AuditSeverity.MEDIUM, "E-mail sem TLS"),
        PortSpec(123, "NTP", AuditSeverity.INFO, "Sincronização de horário"),
        PortSpec(135, "MSRPC", AuditSeverity.MEDIUM, "Windows RPC (PC/Servidor)"),
        PortSpec(139, "NetBIOS", AuditSeverity.MEDIUM, "Compartilhamento Windows/Samba"),
        PortSpec(161, "SNMP", AuditSeverity.MEDIUM, "Verificar community string padrão"),
        PortSpec(389, "LDAP", AuditSeverity.MEDIUM, "Diretório sem LDAPS"),
        PortSpec(443, "HTTPS", AuditSeverity.OK, "Painel/Web com TLS"),
        PortSpec(445, "SMB", AuditSeverity.HIGH, "Compartilhamento SMB exposto"),
        PortSpec(515, "LPD", AuditSeverity.INFO, "Impressora de rede (LPD)"),
        PortSpec(554, "RTSP", AuditSeverity.MEDIUM, "Stream de câmera IP / DVR"),
        PortSpec(631, "IPP/CUPS", AuditSeverity.INFO, "Impressora de rede (IPP)"),
        PortSpec(1883, "MQTT", AuditSeverity.MEDIUM, "Broker IoT sem TLS"),
        PortSpec(3000, "LG-webOS", AuditSeverity.INFO, "Smart TV LG / Web app"),
        PortSpec(3306, "MySQL", AuditSeverity.HIGH, "Banco de dados exposto na LAN"),
        PortSpec(3389, "RDP", AuditSeverity.HIGH, "Área de trabalho remota exposta"),
        PortSpec(5060, "SIP", AuditSeverity.INFO, "Telefonia VoIP"),
        PortSpec(5432, "PostgreSQL", AuditSeverity.HIGH, "Banco de dados exposto na LAN"),
        PortSpec(5900, "VNC", AuditSeverity.HIGH, "Acesso remoto gráfico exposto"),
        PortSpec(7000, "AirPlay", AuditSeverity.INFO, "Apple TV / AirPlay"),
        PortSpec(8000, "HTTP-Alt", AuditSeverity.INFO, "Serviço web / Câmera Hikvision"),
        PortSpec(8001, "Samsung-TV", AuditSeverity.INFO, "Smart TV Samsung"),
        PortSpec(8008, "Chromecast", AuditSeverity.INFO, "Smart TV / Google Cast"),
        PortSpec(8009, "Cast-TLS", AuditSeverity.INFO, "Smart TV / Google Cast TLS"),
        PortSpec(8060, "Roku", AuditSeverity.INFO, "Smart TV / Roku"),
        PortSpec(8080, "HTTP-Proxy", AuditSeverity.MEDIUM, "Painel/Proxy HTTP alternativo"),
        PortSpec(8291, "Winbox", AuditSeverity.MEDIUM, "Gerência MikroTik — restringir IP"),
        PortSpec(8443, "HTTPS-Alt", AuditSeverity.OK, "Painel administrativo HTTPS"),
        PortSpec(8888, "Web-Mgmt", AuditSeverity.INFO, "Interface web"),
        PortSpec(9100, "JetDirect", AuditSeverity.INFO, "Impressora de rede"),
        PortSpec(37777, "DVR/Intelbras", AuditSeverity.MEDIUM, "Câmera/DVR Intelbras ou Dahua"),
        PortSpec(62078, "iOS-Lockdown", AuditSeverity.INFO, "iPhone / iPad na rede")
    )

    val totalPortCount: Int get() = infraPorts.size

    suspend fun scanPorts(
        targetIp: String,
        onPortChecked: (Int, Int, PortResult?) -> Unit
    ): List<PortResult> = withContext(Dispatchers.IO) {
        val semaphore = Semaphore(20)
        var checked = 0
        val openList = mutableListOf<PortResult>()

        coroutineScope {
            val jobs = infraPorts.map { spec ->
                async(Dispatchers.IO) {
                    semaphore.withPermit {
                        val open = probePortWithBanner(targetIp, spec)
                        synchronized(openList) {
                            checked++
                            if (open != null) openList.add(open)
                            onPortChecked(checked, infraPorts.size, open)
                        }
                    }
                }
            }
            jobs.awaitAll()
        }
        openList.sortedBy { it.port }
    }

    private fun probePortWithBanner(ip: String, spec: PortSpec): PortResult? {
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(ip, spec.port), 450)
                socket.soTimeout = 450
                val banner = grabBanner(socket, spec.port)
                PortResult(
                    port = spec.port,
                    service = spec.service,
                    isOpen = true,
                    banner = banner,
                    risk = spec.risk,
                    riskNote = spec.riskNote
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun grabBanner(socket: Socket, port: Int): String {
        return try {
            if (port == 80 || port == 8080 || port == 8000 || port == 8888) {
                socket.getOutputStream().write("HEAD / HTTP/1.0\r\nHost: target\r\n\r\n".toByteArray())
                socket.getOutputStream().flush()
            }
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val lines = mutableListOf<String>()
            repeat(3) {
                val line = reader.readLine() ?: return@repeat
                if (line.isNotBlank()) lines.add(line.trim())
            }
            lines.firstOrNull { it.startsWith("Server:", true) }
                ?: lines.firstOrNull()?.take(70)
                ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun inspectTlsCertificate(host: String, port: Int = 443): TlsCertInfo? =
        withContext(Dispatchers.IO) {
            try {
                val factory = SSLSocketFactory.getDefault()
                (factory.createSocket() as SSLSocket).use { ssl ->
                    ssl.connect(InetSocketAddress(host, port), 1500)
                    ssl.soTimeout = 1500
                    ssl.startHandshake()
                    val cert = ssl.session.peerCertificates.firstOrNull() as? X509Certificate
                        ?: return@withContext null
                    val fmt = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val expired = cert.notAfter.before(Date())
                    TlsCertInfo(
                        subject = cert.subjectX500Principal.name.take(80),
                        issuer = cert.issuerX500Principal.name.take(80),
                        validUntil = fmt.format(cert.notAfter),
                        isExpired = expired
                    )
                }
            } catch (_: Exception) {
                null
            }
        }

    fun evaluatePortFindings(target: String, openPorts: List<PortResult>, tls: TlsCertInfo?): List<AuditFinding> {
        val findings = mutableListOf<AuditFinding>()
        for (p in openPorts) {
            if (p.risk == AuditSeverity.CRITICAL || p.risk == AuditSeverity.HIGH || p.risk == AuditSeverity.MEDIUM) {
                findings.add(
                    AuditFinding(
                        title = "Porta ${p.port}/${p.service} aberta em $target",
                        detail = buildString {
                            append(p.riskNote)
                            if (p.banner.isNotBlank()) append(" | Banner: ${p.banner}")
                        },
                        severity = p.risk,
                        category = "PORTAS"
                    )
                )
            }
        }
        if (tls != null && tls.isExpired) {
            findings.add(
                AuditFinding(
                    title = "Certificado TLS expirado em $target",
                    detail = "Expirou em ${tls.validUntil} (${tls.subject})",
                    severity = AuditSeverity.HIGH,
                    category = "TLS"
                )
            )
        }
        if (findings.isEmpty()) {
            val detailMsg = if (openPorts.isEmpty()) {
                "${infraPorts.size} portas testadas em $target — 0 abertas (firewall ativo ou sem serviços de entrada)."
            } else {
                "${infraPorts.size} portas testadas (${openPorts.size} aberta(s)) sem exposições de alto risco."
            }
            findings.add(
                AuditFinding(
                    title = "Nenhuma porta crítica exposta em $target",
                    detail = detailMsg,
                    severity = AuditSeverity.OK,
                    category = "PORTAS"
                )
            )
        }
        return findings
    }
}
