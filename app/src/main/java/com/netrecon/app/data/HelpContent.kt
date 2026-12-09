package com.netrecon.app.data

object HelpContent {

    val featureHelps: Map<String, FeatureHelp> = mapOf(
        "hud_telemetry" to FeatureHelp(
            id = "hud_telemetry",
            title = "Telemetria Wi-Fi em Tempo Real",
            whatItIs = "Painel principal que mostra em tempo real em qual antena (AP) seu celular está conectado agora.",
            whatItTests = "Lê a cada 2 segundos o SSID, BSSID (MAC exato da antena), fabricante (OUI), força do sinal em dBm, canal, banda (2.4/5/6 GHz), velocidade de link, IP local e Gateway.",
            diagnostics = listOf(
                "Identifica exatamente qual antena está atendendo o ponto onde você está parado.",
                "Gráfico sparkline mostra se o sinal está oscilando ou caindo abaixo de -72 dBm.",
                "Indica rapidamente se você pegou IP válido (DHCP funcionando) e qual é o Gateway."
            ),
            whenToUse = listOf(
                "Ao chegar em um setor com reclamação de Wi-Fi fraco ou lento.",
                "Para conferir se o celular conectou no AP correto daquele galpão ou se ficou preso num AP distante."
            )
        ),
        "hud_full_test" to FeatureHelp(
            id = "hud_full_test",
            title = "Teste Completo de Ponto (1 Toque)",
            whatItIs = "Botão automático que executa toda a rotina básica de vistoria de um ponto sem você precisar abrir cada ferramenta separadamente.",
            whatItTests = "Executa em sequência: Scan Wi-Fi + Telemetria do AP + Ping ao Gateway + Auditoria de portas/TLS + Checkup de segurança Wi-Fi e salva um Relatório pronto.",
            diagnostics = listOf(
                "Gera uma foto completa da saúde daquele ponto/antena com data e hora.",
                "Consolida alertas críticos (sinal fraco, perda de pacotes, portas inseguras ou Rogue AP) em um só lugar."
            ),
            whenToUse = listOf(
                "Em rondas preventivas caminhando por vários setores/galpões.",
                "Quando precisa gerar evidência rápida em PDF/JSON/CSV para anexar em chamado técnico."
            )
        ),
        "wifi_radar" to FeatureHelp(
            id = "wifi_radar",
            title = "Radar Wi-Fi & Antenas",
            whatItIs = "Scanner das antenas (Access Points) visíveis ao redor do seu celular.",
            whatItTests = "Varre os canais 2.4, 5 e 6 GHz listando SSID, BSSID (MAC), fabricante automático, dBm, canal, tipo de criptografia e WPS.",
            diagnostics = listOf(
                "Confirma se uma antena específica está realmente transmitindo sinal.",
                "Mostra o gráfico de congestionamento de canais (interferência co-canal).",
                "Ao tocar em um AP conectado, permite pular direto para Scan LAN ou Auditoria do Gateway."
            ),
            whenToUse = listOf(
                "Para verificar se uma antena travou, desligou ou está transmitindo fraco.",
                "Para descobrir interferência quando muitos APs competem no mesmo canal (especialmente 2.4 GHz)."
            )
        ),
        "wifi_walking" to FeatureHelp(
            id = "wifi_walking",
            title = "Modo Caminhada (Monitor de Roaming)",
            whatItIs = "Monitoramento contínuo pensado para percorrer grandes plantas (corredores, galpões, pátios).",
            whatItTests = "Atualiza varreduras periodicamente e registra toda vez que o celular troca de antena (BSSID anterior → novo BSSID) com o sinal no momento da troca.",
            diagnostics = listOf(
                "Detecta zonas de sombra (buracos de cobertura entre antenas).",
                "Mostra 'sticky client' (quando o celular fica preso numa antena longe com -85 dBm sem fazer roaming)."
            ),
            whenToUse = listOf(
                "Quando usuários reclamam que chamadas/coletores caem ao se deslocar pelo galpão.",
                "Durante vistorias longas andando ponto a ponto."
            )
        ),
        "lan_scanner" to FeatureHelp(
            id = "lan_scanner",
            title = "LAN Scanner (Descoberta de IPs)",
            whatItIs = "Mapeador de equipamentos ativos na mesma sub-rede (/24) do Wi-Fi onde você está conectado.",
            whatItTests = "Faz varredura paralela (ICMP + sondas TCP rápidas nas portas 80, 443, 22, 53, 8291, 23) e resolve hostnames e fabricantes.",
            diagnostics = listOf(
                "Descobre o IP do Gateway, antenas (APs), switches, impressoras e servidores ativos na rede.",
                "Permite clicar em qualquer host para rodar Ping ou Scanner de Portas/Segurança na hora."
            ),
            whenToUse = listOf(
                "Para encontrar o IP de gerência de um AP, câmera ou switch na rede local.",
                "Para conferir se equipamentos críticos responderam após uma queda de energia."
            )
        ),
        "tools_ping" to FeatureHelp(
            id = "tools_ping",
            title = "Ping Contínuo (Latência, Jitter e Perda)",
            whatItIs = "Teste clássico de conectividade ICMP em tempo real com gráfico visual.",
            whatItTests = "Envia pacotes ICMP para o alvo (Gateway, IP interno ou 8.8.8.8) medindo tempo mínimo, médio, máximo, variação (jitter) e % de perda.",
            diagnostics = listOf(
                "Diferencia problema local (perda no Gateway) de problema externo/link (Gateway ok, 8.8.8.8 falhando).",
                "Jitter alto ou perda intermitente denuncia saturação, cabo ruim, interferência ou loop."
            ),
            whenToUse = listOf(
                "Primeiro teste em qualquer chamado de 'internet lenta' ou 'sistema caindo'.",
                "Para validar estabilidade de um link ou switch após reiniciar."
            )
        ),
        "tools_trace" to FeatureHelp(
            id = "tools_trace",
            title = "Traceroute Visual (Sem Root)",
            whatItIs = "Rastreador de caminho salto a salto até o destino usando incremento de TTL.",
            whatItTests = "Descobre cada roteador no trajeto e o tempo de resposta em milissegundos de cada salto, alertando automaticamente se houver loop de roteamento (IPs repetidos).",
            diagnostics = listOf(
                "Aponta exatamente em qual salto o tráfego para ou fica lento (rede interna vs. operadora).",
                "Detecta automaticamente Loop de Camada 3 (roteamento em ciclo)."
            ),
            whenToUse = listOf(
                "Quando o Gateway responde, mas sites ou sistemas externos não abrem.",
                "Para comprovar se o gargalo está na sua rede ou no provedor de internet."
            )
        ),
        "tools_dns_speed" to FeatureHelp(
            id = "tools_dns_speed",
            title = "DNS, HTTP Check e SpeedTest",
            whatItIs = "Testes de camada de aplicação e velocidade de banda.",
            whatItTests = "Resolve nomes via DNS, faz requisição HTTP para checar resposta/portal cativo e mede a taxa real de download em Mbps.",
            diagnostics = listOf(
                "Identifica quando o ping para 8.8.8.8 funciona mas o DNS está fora (sites não abrem pelo nome).",
                "Valida se um painel web interno/AP está respondendo e mede a banda real entregue naquela antena."
            ),
            whenToUse = listOf(
                "Quando há reclamação de 'sem internet' mas o ping por IP responde.",
                "Para validar a velocidade entregue depois de instalar ou ajustar um Access Point."
            )
        ),
        "loop_broadcast" to FeatureHelp(
            id = "loop_broadcast",
            title = "Detector de Broadcast Storm & Sintomas L2",
            whatItIs = "Sensor rápido que mede rajadas de tráfego broadcast/multicast e anomalias de ping na LAN sem precisar de root.",
            whatItTests = "Ativa o MulticastLock por 5s medindo pacotes UDP/s (mDNS, SSDP, NetBIOS) enquanto testa rajada de ping no Gateway verificando pacotes duplicados (DUP!) e cruzando com a força do sinal Wi-Fi.",
            diagnostics = listOf(
                "Pacotes DUP! ou broadcast explosivo (>60 pkt/s) confirmam loop físico ativo.",
                "Sinal Wi-Fi ótimo (-50 dBm) com Gateway travando/perdendo pacotes indica forte suspeita de loop ou switch saturado."
            ),
            whenToUse = listOf(
                "Quando a rede inteira fica lenta ou cai de repente após alguém mexer em cabos.",
                "Após apagão ou oscilação elétrica quando switches começam a cair e voltar sem motivo aparente."
            )
        ),
        "loop_snmp_stp" to FeatureHelp(
            id = "loop_snmp_stp",
            title = "Rastreador STP / Switches (SNMP v2c)",
            whatItIs = "Consulta direta aos switches gerenciáveis via SNMP (porta UDP 161) para apontar exatamente qual switch e qual porta foi bloqueada pelo Spanning Tree.",
            whatItTests = "Lê sysName, contadores de Topology Change STP, estado STP de cada porta (BLOCKING / BROKEN) e portas com descrição que estão Admin UP mas Link DOWN (possível err-disabled/BPDU Guard).",
            diagnostics = listOf(
                "Mostra exatamente o nome do switch, o IP, há quantos segundos o STP disparou e o nome físico + descrição da porta bloqueada (ex.: Gi1/0/14).",
                "Economiza horas procurando cabo por cabo em racks espalhados pela planta."
            ),
            whenToUse = listOf(
                "Sempre que suspeitar de looping em switch gerenciável e precisar achar a porta exata do bloqueio.",
                "Após oscilação de energia para encontrar portas derrubadas (err-disabled) ou switches reiniciando STP."
            )
        ),
        "audit_security" to FeatureHelp(
            id = "audit_security",
            title = "Auditoria Defensiva (Portas, TLS e Wi-Fi)",
            whatItIs = "Scanner defensivo de vulnerabilidades de configuração no equipamento alvo e no ambiente Wi-Fi.",
            whatItTests = "Verifica 27 portas críticas de infraestrutura (Telnet, SSH, HTTP/HTTPS, SNMP, Winbox, SMB, RDP, bancos), captura banners, valida validade de certificado TLS e analisa criptografia Wi-Fi + detecção de Rogue AP.",
            diagnostics = listOf(
                "Alerta portas inseguras expostas (como Telnet 23 ou HTTP administrativo sem TLS).",
                "Detecta redes abertas/WEP/WPS e possível AP clonado (mesmo SSID com segurança diferente)."
            ),
            whenToUse = listOf(
                "Ao homologar uma nova antena ou switch antes de colocar em produção.",
                "Em auditorias de segurança ou suspeita de equipamento não autorizado na planta."
            )
        ),
        "reports_logs" to FeatureHelp(
            id = "reports_logs",
            title = "Relatórios de Campo (PDF, JSON e CSV)",
            whatItIs = "Histórico de todos os pontos testados pelo botão 'Testar Ponto & Salvar Log'.",
            whatItTests = "Empacota telemetria Wi-Fi, Ping, portas abertas e achados de auditoria em documentos prontos para compartilhar.",
            diagnostics = listOf(
                "PDF formatado para enviar no WhatsApp, e-mail ou anexar em ordem de serviço.",
                "CSV/JSON para importar em planilhas ou sistemas de inventário."
            ),
            whenToUse = listOf(
                "Para documentar a entrega de um serviço ou comprovar falhas intermitentes ao cliente/gestão."
            )
        )
    )

    val playbooks: List<HelpPlaybook> = listOf(
        HelpPlaybook(
            id = "pb_loop",
            tag = "LOOP / STP",
            title = "Rede com looping ou switch bloqueando porta",
            symptomSummary = "Rede lenta de repente, pacotes caindo em massa ou porta bloqueada pelo Spanning Tree.",
            severity = AuditSeverity.CRITICAL,
            steps = listOf(
                HelpStep(
                    "1. Confirme o sintoma de tempestade na LAN",
                    listOf(
                        HelpSegment.Plain("Abra o "),
                        HelpSegment.ToolLink("Detector de Broadcast Storm", ToolActionId.START_BROADCAST_CHECK),
                        HelpSegment.Plain(" para medir rajadas UDP e verificar se o Gateway retorna pacotes DUP! mesmo com Wi-Fi forte.")
                    )
                ),
                HelpStep(
                    "2. Localize o switch e a porta exata via SNMP",
                    listOf(
                        HelpSegment.Plain("No módulo "),
                        HelpSegment.ToolLink("Rastreador STP (SNMP)", ToolActionId.OPEN_LOOP),
                        HelpSegment.Plain(", informe o IP ou faixa dos switches (ex.: 10.10.0.1-30) e a community de leitura. O app listará exatamente qual switch teve Topology Change e qual porta entrou em BLOCKING ou BROKEN.")
                    )
                ),
                HelpStep(
                    "3. Confirme se não há loop de rota (Camada 3)",
                    listOf(
                        HelpSegment.Plain("Rode um "),
                        HelpSegment.ToolLink("Traceroute", ToolActionId.START_TRACEROUTE),
                        HelpSegment.Plain(" para ver se algum IP de roteador repete em ciclo.")
                    )
                )
            ),
            quickTip = "Se o Rastreador STP mostrar TopChange há poucos segundos, comece fisicamente pelo switch com menor tempo desde a última mudança!"
        ),
        HelpPlaybook(
            id = "pb_power_flap",
            tag = "APAGÃO / FLAP",
            title = "Switch caindo e voltando após apagão / oscilação elétrica",
            symptomSummary = "Após queda de luz, um switch trava, perde comunicação intermitente ou derruba portas.",
            severity = AuditSeverity.HIGH,
            steps = listOf(
                HelpStep(
                    "1. Monitore quedas no Gateway ou IP do switch",
                    listOf(
                        HelpSegment.Plain("Use o "),
                        HelpSegment.ToolLink("Ping Contínuo", ToolActionId.START_PING_GW),
                        HelpSegment.Plain(" apontando para o IP do switch afetado ou Gateway para enxergar o padrão de queda e jitter no gráfico.")
                    )
                ),
                HelpStep(
                    "2. Cheque portas err-disabled e reinícios de STP",
                    listOf(
                        HelpSegment.Plain("Rode o "),
                        HelpSegment.ToolLink("Rastreador STP / SNMP", ToolActionId.OPEN_LOOP),
                        HelpSegment.Plain(" para ver se portas importantes ficaram 'ADMIN UP / LINK DOWN' (err-disabled) ou se o STP está disparando repetidamente.")
                    )
                ),
                HelpStep(
                    "3. Mapeie quais equipamentos voltaram na LAN",
                    listOf(
                        HelpSegment.Plain("Execute o "),
                        HelpSegment.ToolLink("Scan LAN", ToolActionId.START_LAN_SCAN),
                        HelpSegment.Plain(" para confirmar quais APs e switches responderam após o retorno da energia.")
                    )
                )
            ),
            quickTip = "Switches que perdem a configuração não salva (running-config vs startup-config) após apagão frequentemente voltam sem STP ou VLAN — cheque se as portas de gerência respondem no Scan LAN."
        ),
        HelpPlaybook(
            id = "pb_ap_down",
            tag = "WI-FI / AP",
            title = "Verificar se uma antena (AP) está funcionando",
            symptomSummary = "Usuários de um setor sem Wi-Fi ou sinal muito fraco vindo de outro galpão.",
            severity = AuditSeverity.HIGH,
            steps = listOf(
                HelpStep(
                    "1. Confira em qual antena você está conectado",
                    listOf(
                        HelpSegment.Plain("Olhe o BSSID (MAC) e dBm na aba "),
                        HelpSegment.ToolLink("HUD Telemetria", ToolActionId.OPEN_HUD),
                        HelpSegment.Plain(". Mesmo embaixo da antena, você pode estar conectado num AP distante.")
                    )
                ),
                HelpStep(
                    "2. Procure o MAC da antena no Radar Wi-Fi",
                    listOf(
                        HelpSegment.Plain("Abra o "),
                        HelpSegment.ToolLink("Radar Wi-Fi", ToolActionId.START_WIFI_SCAN),
                        HelpSegment.Plain(" debaixo do AP e confira se o BSSID dele aparece com sinal forte (-40 a -55 dBm). Se não aparecer, o rádio/PoE do AP pode estar desligado.")
                    )
                ),
                HelpStep(
                    "3. Valide a entrega de rede pela antena",
                    listOf(
                        HelpSegment.Plain("Conectado nessa antena, rode "),
                        HelpSegment.ToolLink("Ping ao Gateway", ToolActionId.START_PING_GW),
                        HelpSegment.Plain(" e um "),
                        HelpSegment.ToolLink("SpeedTest", ToolActionId.START_SPEEDTEST),
                        HelpSegment.Plain(" para confirmar que o cabo/uplink dela não está degradado.")
                    )
                )
            ),
            quickTip = "Se a antena transmite Wi-Fi forte mas o Ping ao Gateway falha, o problema geralmente está no cabo de rede, VLAN da porta do switch ou injetor PoE."
        ),
        HelpPlaybook(
            id = "pb_wifi_slow",
            tag = "LENTIDÃO",
            title = "Wi-Fi com sinal bom, mas internet lenta ou travando",
            symptomSummary = "Sinal cheio no celular, porém páginas e sistemas demoram para abrir.",
            severity = AuditSeverity.MEDIUM,
            steps = listOf(
                HelpStep(
                    "1. Verifique congestionamento de canais",
                    listOf(
                        HelpSegment.Plain("No "),
                        HelpSegment.ToolLink("Radar Wi-Fi", ToolActionId.START_WIFI_SCAN),
                        HelpSegment.Plain(", olhe o gráfico de canais. Muitos APs no mesmo canal (ou fora de 1/6/11 no 2.4 GHz) derrubam a velocidade.")
                    )
                ),
                HelpStep(
                    "2. Separe gargalo interno de gargalo externo",
                    listOf(
                        HelpSegment.Plain("Teste primeiro o "),
                        HelpSegment.ToolLink("Ping ao Gateway", ToolActionId.START_PING_GW),
                        HelpSegment.Plain(" e depois rode um "),
                        HelpSegment.ToolLink("Traceroute", ToolActionId.START_TRACEROUTE),
                        HelpSegment.Plain(" para 8.8.8.8 para ver onde a latência sobe.")
                    )
                ),
                HelpStep(
                    "3. Meça DNS, HTTP e banda real",
                    listOf(
                        HelpSegment.Plain("Use "),
                        HelpSegment.ToolLink("DNS + HTTP", ToolActionId.START_DNS_HTTP),
                        HelpSegment.Plain(" e "),
                        HelpSegment.ToolLink("SpeedTest", ToolActionId.START_SPEEDTEST),
                        HelpSegment.Plain(" para confirmar se o problema é DNS lento ou link saturado.")
                    )
                )
            ),
            quickTip = "Gateway < 5ms + SpeedTest baixo geralmente indica limitação de banda no link externo ou controle de QoS/SSID."
        ),
        HelpPlaybook(
            id = "pb_roaming",
            tag = "ROAMING",
            title = "Conexão cai ao caminhar pela planta / galpão",
            symptomSummary = "Coletores, celulares ou chamadas travam quando a pessoa muda de corredor.",
            severity = AuditSeverity.MEDIUM,
            steps = listOf(
                HelpStep(
                    "1. Ative o rastreador de caminhada",
                    listOf(
                        HelpSegment.Plain("Ligue o "),
                        HelpSegment.ToolLink("Modo Caminhada", ToolActionId.TOGGLE_WALKING),
                        HelpSegment.Plain(" e percorra o trajeto onde ocorrem as quedas.")
                    )
                ),
                HelpStep(
                    "2. Observe o gráfico de sinal e o log de trocas",
                    listOf(
                        HelpSegment.Plain("Acompanhe o sparkline no "),
                        HelpSegment.ToolLink("HUD", ToolActionId.OPEN_HUD),
                        HelpSegment.Plain(" e os eventos de Roaming no "),
                        HelpSegment.ToolLink("Radar Wi-Fi", ToolActionId.OPEN_WIFI),
                        HelpSegment.Plain(". Se o sinal cair abaixo de -78 dBm sem trocar de BSSID, há zona de sombra ou potência mal ajustada.")
                    )
                )
            ),
            quickTip = "Para roaming suave em galpões, o ideal é manter sobreposição de sinal entre -65 e -70 dBm entre antenas vizinhas."
        ),
        HelpPlaybook(
            id = "pb_find_ip",
            tag = "DESCOBERTA",
            title = "Descobrir IP e MAC de uma antena ou equipamento",
            symptomSummary = "Precisa acessar a interface web/SSH de um AP, switch ou impressora mas não sabe o IP.",
            severity = AuditSeverity.INFO,
            steps = listOf(
                HelpStep(
                    "1. Conecte-se à rede e mapeie a sub-rede",
                    listOf(
                        HelpSegment.Plain("Conectado no Wi-Fi daquele segmento, abra o "),
                        HelpSegment.ToolLink("Scan LAN", ToolActionId.START_LAN_SCAN),
                        HelpSegment.Plain(" para listar todos os IPs ativos, hostnames e portas abertas (80, 443, 22, 8291).")
                    )
                ),
                HelpStep(
                    "2. Cruze com o fabricante/MAC no Radar Wi-Fi",
                    listOf(
                        HelpSegment.Plain("Use o "),
                        HelpSegment.ToolLink("Radar Wi-Fi", ToolActionId.OPEN_WIFI),
                        HelpSegment.Plain(" para ver o BSSID e fabricante (Ubiquiti, MikroTik, Intelbras, Aruba) da antena mais próxima.")
                    )
                ),
                HelpStep(
                    "3. Identifique os serviços do host encontrado",
                    listOf(
                        HelpSegment.Plain("Toque em 'SCAN PORTAS / SEC' no equipamento encontrado ou abra a "),
                        HelpSegment.ToolLink("Auditoria Defensiva", ToolActionId.OPEN_AUDIT),
                        HelpSegment.Plain(" para ler o banner HTTP/SSH e confirmar qual aparelho é.")
                    )
                )
            ),
            quickTip = "Lembre-se: sem conectar no Wi-Fi você vê o MAC (BSSID) da antena; conectado no Wi-Fi você descobre os IPs internos via Scan LAN."
        ),
        HelpPlaybook(
            id = "pb_security",
            tag = "SEGURANÇA",
            title = "Suspeita de falha de segurança, porta exposta ou Rogue AP",
            symptomSummary = "Auditoria de rede, rede Wi-Fi suspeita com mesmo nome ou portas administrativas abertas.",
            severity = AuditSeverity.HIGH,
            steps = listOf(
                HelpStep(
                    "1. Faça varredura de antenas para achar Rogue AP",
                    listOf(
                        HelpSegment.Plain("Rode o "),
                        HelpSegment.ToolLink("Radar Wi-Fi", ToolActionId.START_WIFI_SCAN),
                        HelpSegment.Plain(" — o app alerta automaticamente se o mesmo SSID aparecer com criptografia divergente (ex.: WPA2 e ABERTA).")
                    )
                ),
                HelpStep(
                    "2. Audite portas, banners e certificado TLS",
                    listOf(
                        HelpSegment.Plain("Execute a "),
                        HelpSegment.ToolLink("Auditoria do Gateway", ToolActionId.START_AUDIT_GW),
                        HelpSegment.Plain(" ou digite o IP do AP/switch na aba "),
                        HelpSegment.ToolLink("AUDIT", ToolActionId.OPEN_AUDIT),
                        HelpSegment.Plain(" para detectar Telnet (23), FTP (21), SMB (445), HTTP sem TLS ou certificados vencidos.")
                    )
                )
            ),
            quickTip = "Sempre desative Telnet (23) e WPS em ambientes corporativos e restrinja Winbox/SSH apenas à VLAN de gerência."
        ),
        HelpPlaybook(
            id = "pb_no_internet_sector",
            tag = "COMUNICAÇÃO",
            title = "Sem comunicação em um setor (DNS, Gateway ou Rota)",
            symptomSummary = "Wi-Fi conecta mas não navega ou não acessa servidores internos.",
            severity = AuditSeverity.HIGH,
            steps = listOf(
                HelpStep(
                    "1. Cheque IP, Máscara, Gateway e DNS recebidos",
                    listOf(
                        HelpSegment.Plain("Confira na aba "),
                        HelpSegment.ToolLink("LAN", ToolActionId.OPEN_LAN),
                        HelpSegment.Plain(" se o celular recebeu IP válido da faixa certa (se vier 169.254.x.x ou sem IP, o servidor DHCP não está alcançável).")
                    )
                ),
                HelpStep(
                    "2. Teste Gateway → IP externo → DNS",
                    listOf(
                        HelpSegment.Plain("Rode "),
                        HelpSegment.ToolLink("Ping ao Gateway", ToolActionId.START_PING_GW),
                        HelpSegment.Plain(", depois teste "),
                        HelpSegment.ToolLink("DNS + HTTP", ToolActionId.START_DNS_HTTP),
                        HelpSegment.Plain(" e "),
                        HelpSegment.ToolLink("Traceroute", ToolActionId.START_TRACEROUTE),
                        HelpSegment.Plain(" para localizar o ponto exato de bloqueio.")
                    )
                )
            ),
            quickTip = "Ping em 8.8.8.8 OK + DNS falhando = problema de servidor DNS ou porta 53 bloqueada no firewall."
        ),
        HelpPlaybook(
            id = "pb_evidence",
            tag = "RELATÓRIO",
            title = "Documentar vistoria e enviar relatório técnico",
            symptomSummary = "Precisa comprovar qualidade de sinal, latência e segurança de cada ponto visitado.",
            severity = AuditSeverity.OK,
            steps = listOf(
                HelpStep(
                    "1. Execute o teste unificado em cada setor",
                    listOf(
                        HelpSegment.Plain("Na aba "),
                        HelpSegment.ToolLink("HUD", ToolActionId.OPEN_HUD),
                        HelpSegment.Plain(", digite o nome do ponto (ex.: Galpão 2 - AP 04) e toque em 'TESTAR PONTO & SALVAR LOG'.")
                    )
                ),
                HelpStep(
                    "2. Exporte e compartilhe",
                    listOf(
                        HelpSegment.Plain("Abra "),
                        HelpSegment.ToolLink("Relatórios (LOGS)", ToolActionId.OPEN_REPORTS),
                        HelpSegment.Plain(" e toque em PDF, JSON ou CSV para enviar direto no WhatsApp ou e-mail.")
                    )
                )
            ),
            quickTip = "Você pode acumular vários pontos durante a ronda e exportar todos os PDFs ao final da visita."
        )
    )
}
