# NetRecon — Diagnóstico de Redes e Wi-Fi em Campo (Android)

![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-00FF88?style=for-the-badge&logo=android&logoColor=0A0E14)
![Language](https://img.shields.io/badge/Kotlin-2.0%20%2B%20Jetpack%20Compose-00E5FF?style=for-the-badge&logo=kotlin&logoColor=0A0E14)
![Root](https://img.shields.io/badge/Sem%20Root-Sem%20Termux-FFB020?style=for-the-badge)
![License](https://img.shields.io/badge/License-AGPL--3.0-blue?style=for-the-badge)

**NetRecon** é um aplicativo Android nativo desenvolvido em **Kotlin** e **Jetpack Compose** para profissionais de suporte, técnicos de campo e entusiastas de redes que precisam diagnosticar conexões Wi-Fi, mapear equipamentos na rede local, investigar lentidão ou loops em switches e gerar relatórios técnicos diretamente pelo celular — **sem precisar carregar notebook, sem root e sem depender de Termux**.

A interface foi projetada com visual de terminal em tema escuro de alto contraste (ideal para leitura rápida em campo) e operação prática com uma só mão, acompanhada por um **console ao vivo** na parte inferior e **guias interativos de ajuda (`[?]` e `? AJUDA`)** dentro do próprio app.

---

## Sumário

- [Visão Geral da Arquitetura](#visão-geral-da-arquitetura)
- [Fluxograma: Qual Ferramenta Usar em Cada Problema](#fluxograma-qual-ferramenta-usar-em-cada-problema)
- [Guia Completo das Telas e Botões](#guia-completo-das-telas-e-botões)
  - [1. HUD — Painel Principal e Teste 1-Toque](#1-hud--painel-principal-e-teste-1-toque)
  - [2. WI-FI — Radar de Antenas, Canais e Roaming](#2-wi-fi--radar-de-antenas-canais-e-roaming)
  - [3. LAN — Descoberta de IPs e Classificador de Dispositivos](#3-lan--descoberta-de-ips-e-classificador-de-dispositivos)
  - [4. NET — Ping, Traceroute, DNS, HTTP e SpeedTest](#4-net--ping-traceroute-dns-http-e-speedtest)
  - [5. LOOP — Detecção de Broadcast Storm e STP em Switches (SNMP)](#5-loop--detecção-de-broadcast-storm-e-stp-em-switches-snmp)
  - [6. SEC — Auditoria Defensiva de Portas, TLS e Wi-Fi](#6-sec--auditoria-defensiva-de-portas-tls-e-wi-fi)
  - [7. LOGS — Visualizador Instantâneo e Exportação de Relatórios](#7-logs--visualizador-instantâneo-e-exportação-de-relatórios)
  - [8. Central de Ajuda (? AJUDA), Pop-ups [?] e Update Local](#8-central-de-ajuda--ajuda-pop-ups--e-update-local)
- [Fluxo do Teste Completo de 1 Toque](#fluxo-do-teste-completo-de-1-toque)
- [Limites Conhecidos do Android sem Root](#limites-conhecidos-do-android-sem-root)
- [Estrutura do Projeto](#estrutura-do-projeto)
- [Como Compilar e Instalar](#como-compilar-e-instalar)
- [Licença](#licença)

---

## Visão Geral da Arquitetura

O aplicativo é dividido em camadas bem separadas: **Telas (Compose UI)**, **Orquestração de Estado (`ViewModel`)** e **Motores de Rede Nativos (`engine/`)** que usam diretamente as APIs do Android e sockets padrão.

```mermaid
flowchart TD
    UI["Interface Jetpack Compose\n(HUD | WI-FI | LAN | NET | LOOP | SEC | LOGS | AJUDA)"]
    VM["NetReconViewModel\n(Estado em tempo real + Console ao vivo)"]

    E1["WifiRadarEngine\n(WifiManager + OUI + Roaming)"]
    E2["LanScannerEngine + DeviceClassifierEngine\n(ICMP/TCP + NetBIOS + SSDP + mDNS + HTTP)"]
    E3["NetToolsEngine\n(Ping + Traceroute TTL + DNS + HTTP + Speed)"]
    E4["LoopDetectorEngine\n(MulticastLock UDP + DUP! + SNMP v2c STP)"]
    E5["SecAuditEngine\n(38 Portas TCP + Banners + TLS + Rogue AP)"]
    E6["ReportExporter & AppUpdaterEngine\n(PDF / JSON / CSV + Update OTA Local)"]

    UI <--> VM
    VM --> E1
    VM --> E2
    VM --> E3
    VM --> E4
    VM --> E5
    VM --> E6
```

---

## Fluxograma: Qual Ferramenta Usar em Cada Problema

Esse fluxo resume a lógica prática de atendimento em campo (também disponível de forma interativa dentro do botão **`? AJUDA`** do app):

```mermaid
flowchart LR
    P["Problema reportado na rede"] --> Q1{"Sinal Wi-Fi fraco\nou caindo ao andar?"}
    Q1 -- "Sim" --> W["Aba WI-FI\nScan Antenas + Canais\n+ Modo Caminhada"]
    Q1 -- "Não" --> Q2{"Rede travando de repente\nou switch caindo?"}
    Q2 -- "Sim" --> L["Aba LOOP\nBroadcast Storm\n+ Rastreador STP (SNMP)"]
    Q2 -- "Não" --> Q3{"Precisa descobrir\nquem está na rede?"}
    Q3 -- "Sim" --> LAN["Aba LAN\nMapear Hosts & APs\n(TV / Impressora / PC / Cam)"]
    Q3 -- "Não" --> Q4{"Internet lenta,\nsem rota ou DNS?"}
    Q4 -- "Sim" --> NET["Aba NET\nPing GW + Traceroute\n+ DNS/HTTP + SpeedTest"]
    Q4 -- "Não" --> SEC["Aba SEC\nAuditoria de Portas,\nTLS e Rogue AP"]

    W --> LOG["Aba LOGS\nVer Agora ou\nExportar PDF/JSON/CSV"]
    L --> LOG
    LAN --> LOG
    NET --> LOG
    SEC --> LOG
```

---

## Guia Completo das Telas e Botões

Todas as telas compartilham três elementos fixos:
- **Barra superior:** versão do app, força do sinal atual em `dBm` e botão **`? AJUDA`**.
- **Console ao vivo (rodapé):** mostra em tempo real o andamento de cada teste com horário e cor por nível (comando, sucesso, alerta, erro). Pode ser expandido (`[^]`) ou limpo (`CLR`).
- **Menu inferior:** acesso direto às 7 abas (`HUD`, `WI-FI`, `LAN`, `NET`, `LOOP`, `SEC`, `LOGS`).

---

### 1. HUD — Painel Principal e Teste 1-Toque

Central de acompanhamento rápido da conexão atual e atalhos para todos os módulos.

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **Conexão Atual // Telemetria** | Atualiza a cada 2 segundos: SSID, BSSID (MAC exato da antena), fabricante (via tabela OUI), sinal (`dBm`), canal/banda (`2.4`, `5` ou `6 GHz`), link (`Mbps`), IP local, Gateway e gráfico de variação de sinal (*sparkline*). | Confirmar imediatamente em qual antena o celular está conectado e se o sinal está estável (ideal acima de `-67 dBm`). |
| **Campo Nome do Ponto + `▶ TESTAR PONTO & SALVAR LOG`** | Limpa o cache de memória de testes anteriores e executa automaticamente: **Wi-Fi → Ping no Gateway → Auditoria de Portas/TLS → Salva Log**. | Fazer vistorias rápidas caminhando setor por setor com apenas um toque, gerando um registro confiável por local. |
| **Ações Rápidas de Campo (6 botões)** | Atalhos diretos para `RADAR WI-FI`, `SCAN LAN/IPs`, `LOOP / STP`, `PING / TRACE`, `AUDITORIA SEC` e `? GUIA PROBLEMAS`. | Navegar rapidamente usando apenas o polegar. |

---

### 2. WI-FI — Radar de Antenas, Canais e Roaming

Análise completa do ambiente sem fio ao redor do celular.

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **`SCAN ANTENAS`** | Varre todas as redes e pontos de acesso visíveis listando SSID, MAC (BSSID), fabricante, canal, frequência, segurança (`WPA3`, `WPA2`, `WPA`, `WEP`, `ABERTA`) e indicação de `WPS`. | Conferir se uma antena específica está ligada, transmitindo com boa potência e usando criptografia adequada. |
| **`CAMINHADA` (Modo Caminhada)** | Atualiza a leitura periodicamente enquanto você anda e registra no painel **Roaming Detectado** toda troca de antena (`BSSID anterior → novo BSSID`). | Encontrar zonas de sombra (buracos de sinal) e problemas de roaming em corredores, salões ou galpões. |
| **Congestionamento de Canais (Top 6)** | Mostra barras comparando quantos APs estão dividindo os mesmos canais. | Identificar interferência quando muitas antenas disputam o mesmo canal (principalmente em 2.4 GHz). |
| **Toque em uma Antena da lista** | Abre detalhes completos daquele AP; se for a rede em que você está conectado, exibe atalhos diretos para `SCAN LAN` e `AUDITAR GW`. | Inspecionar um ponto de acesso específico sem trocar de tela manualmente. |

---

### 3. LAN — Descoberta de IPs e Classificador de Dispositivos

Mapeia todos os equipamentos ativos na mesma sub-rede/VLAN onde o celular está conectado (incluindo aparelhos via Wi-Fi e via cabo).

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **Informações da Sub-rede** | Exibe IP local, máscara CIDR, Gateway padrão e servidores DNS recebidos via DHCP. | Verificar se o celular recebeu IP válido da faixa correta (ou se há falha de DHCP). |
| **`MAPEAR HOSTS & APs NA LAN`** | Varre a sub-rede `/24` em paralelo (ICMP + sondas TCP) combinando **NetBIOS (UDP 137)**, **SSDP/UPnP**, **mDNS/Bonjour**, **título HTTP** e **portas de assinatura**. | Descobrir quem está ativo na rede e classificar automaticamente cada IP com etiqueta colorida: **`[TV]` Smart TV**, **`[PRN]` Impressora**, **`[CAM]` Câmera/DVR**, **`[PC]` Notebook/PC**, **`[MOB]` Celular/Tablet**, **`[NET]` Roteador/AP/Switch** ou **`[IOT]`**. |
| **Botão `PING` (em cada dispositivo)** | Leva o IP escolhido direto para a aba `NET` e inicia um teste de ping contínuo. | Medir estabilidade e tempo de resposta daquele equipamento específico. |
| **Botão `SCAN PORTAS / SEC` (em cada dispositivo)** | Leva o IP escolhido para a aba `SEC` e inicia a auditoria de portas e serviços. | Descobrir quais serviços/painéis estão abertos naquele equipamento. |

---

### 4. NET — Ping, Traceroute, DNS, HTTP e SpeedTest

Caixa de ferramentas clássica de conectividade e desempenho.

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **Campo Alvo + Atalhos `GW`, `8.8.8.8`, `1.1.1.1`** | Define o IP ou domínio de destino. O botão **`GW`** preenche automaticamente o IP do roteador/gateway atual. | Alternar rapidamente entre testar a rede interna (`GW`) e a saída para a internet (`8.8.8.8` / `1.1.1.1`). |
| **`PING (10x)` / `PARAR PING`** | Envia sequência ICMP mostrando gráfico ao vivo, latência mínima/média/máxima, jitter, perda de pacotes e alerta de pacotes duplicados (`DUP!`). | Separar falhas locais (perda no Gateway) de falhas no link externo. |
| **`TRACEROUTE`** | Mapeia cada roteador no caminho (até 18 saltos) usando incremento de TTL sem precisar de root e verifica automaticamente se algum IP repete em ciclo (**Loop L3**). | Descobrir em qual ponto exato do trajeto a comunicação trava ou fica lenta. |
| **`DNS + HTTP`** | Resolve o domínio via DNS e testa uma requisição HTTP retornando código de status, latência e cabeçalho `Server`. | Identificar quando a internet funciona por IP mas o DNS está com falha, ou validar se um painel web interno responde. |
| **`SPEEDTEST`** | Mede a taxa real de download em Mbps. | Comprovar a velocidade efetivamente entregue naquela antena/ponto. |

---

### 5. LOOP — Detecção de Broadcast Storm e STP em Switches (SNMP)

Módulo focado em diagnosticar travamentos súbitos, loops de cabos/switches e falhas de comunicação após oscilações de energia.

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **`▶ DETECTAR BROADCAST STORM`** | Monitora tráfego multicast/broadcast UDP por 5 segundos (`MulticastLock`) enquanto envia rajada de ping ao Gateway checando pacotes `DUP!` e cruzando com a força do sinal Wi-Fi. | Detectar sinais claros de tempestade de broadcast ou saturação na LAN mesmo sem root (ex.: Wi-Fi forte `-50 dBm` com Gateway perdendo pacotes ou retornando `DUP!`). |
| **Rastreador STP de Switches (`▶ RASTREAR PORTAS BLOQUEADAS STP`)** | Consulta um IP, lista ou faixa de switches gerenciáveis (ex.: `10.0.0.1-20`) via **SNMP v2c nativo (UDP 161)** usando community somente leitura. Lê `sysName`, `Topology Changes` do Spanning Tree, portas em **`BLOCKING` / `BROKEN`** e portas configuradas que estejam **`ADMIN UP / LINK DOWN`** (possível *err-disabled* / queda de cabo). | Apontar exatamente **qual switch e qual porta física** (com nome e descrição `ifAlias`, ex.: `Gi1/0/14`) sofreu bloqueio do Spanning Tree ou caiu após um pico de luz. |
| **`VERIFICAR ROTA VIA TRACEROUTE`** | Executa o Traceroute e destaca qualquer ciclo de roteamento (Camada 3). | Garantir que a instabilidade não é causada por loop de rota entre roteadores. |

---

### 6. SEC — Auditoria Defensiva de Portas, TLS e Wi-Fi

Ferramenta de verificação defensiva para identificar configurações expostas na infraestrutura autorizada.

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **`INICIAR AUDITORIA COMPLETA`** | Testa **38 portas TCP** relevantes (SSH, Telnet, FTP, HTTP/HTTPS, SMB, RDP, SNMP, Winbox, RTSP, JetDirect, Smart TVs, bancos de dados etc.), coleta banners de serviço e confirma claramente quando 0 portas estão abertas (firewall ativo). | Identificar portas administrativas inseguras abertas (como Telnet `23` ou HTTP `80` sem criptografia) ou serviços inesperados. |
| **Certificado TLS / HTTPS** | Quando a porta `443` ou `8443` está aberta, inspeciona emissor, titular e data de validade do certificado. | Alertar certificados vencidos em painéis e servidores internos. |
| **Achados de Segurança & Wi-Fi** | Consolida alertas de portas críticas, redes sem senha (`ABERTA`), criptografia antiga (`WEP`/`WPA`), `WPS` ativo, sobreposição de canais 2.4 GHz e **possível Rogue AP** (mesmo SSID aparecendo simultaneamente com segurança diferente). | Visão rápida de riscos de configuração no local avaliado. |

---

### 7. LOGS — Visualizador Instantâneo e Exportação de Relatórios

Histórico de todos os pontos registrados pelo botão **`Testar Ponto & Salvar Log`**.

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **`▶ VER AGORA (NA TELA)`** | Abre um pop-up em tema escuro com todo o conteúdo estruturado do relatório (`[1]` Wi-Fi, `[2]` Ping, `[3]` Portas Abertas, `[4]` Auditoria e Alertas). | Conferir os dados completos instantaneamente no celular sem precisar gerar nem compartilhar arquivos. |
| **`PDF` / `JSON` / `CSV`** | Gera o arquivo do relatório e abre o menu de compartilhamento do Android. | Enviar evidências técnicas formatadas (PDF) ou dados estruturados (JSON/CSV) para chamados, planilhas ou e-mail. |

---

### 8. Central de Ajuda (`? AJUDA`), Pop-ups `[?]` e `UPDATE` Local

Pensado para que o aplicativo seja autoexplicativo durante o uso real.

| Recurso / Botão | O que faz | Para que serve em campo |
|---|---|---|
| **Ícone `[?]` em cada card/botão** | Abre um pop-up explicando **o que é**, **que teste executa**, **quais diagnósticos entrega** e **em quais cenários usar**. | Tirar dúvidas na hora sem sair da tela atual. |
| **Botão `? AJUDA` (topo)** | Abre a visão geral do app e uma lista com **9 problemas frequentes** (looping, switch caindo após apagão, antena fora do ar, Wi-Fi lento, roaming, descobrir IP/MAC, segurança, falha de DNS/rota e relatórios). | Dentro do passo a passo de cada problema, os nomes das ferramentas são **links clicáveis em ciano** que levam direto para o recurso certo. |
| **Botão `UPDATE` (aparece ao lado do título apenas dentro de `? AJUDA`)** | Permite digitar o IP atual do seu computador/servidor local (ideal para redes com DHCP dinâmico), testa se o servidor está online (`/version.json`), avisa claramente se estiver inacessível ou em outra sub-rede, e baixa + inicia a instalação da nova versão do APK direto no app. | Atualizar o app rapidamente pela rede local sempre que compilar uma melhoria. |

---

## Fluxo do Teste Completo de 1 Toque

Sempre que o botão **`▶ TESTAR PONTO & SALVAR LOG`** é pressionado na aba **HUD**, o NetRecon segue esta sequência para garantir dados limpos e atuais:

```mermaid
flowchart LR
    A["0. Limpa Cache\nZera memória de\ntestes anteriores"] --> B["1. Coleta Wi-Fi\nSSID, BSSID, dBm,\ncanal e APs visíveis"]
    B --> C["2. Ping Rápido\n5 amostras no Gateway\n(média, jitter, perda)"]
    C --> D["3. Auditoria GW\n38 portas + TLS +\nchecagem Rogue AP"]
    D --> E["4. Salva Log\nDisponível em LOGS\n(Ver Agora / PDF / JSON / CSV)"]
```

---

## Limites Conhecidos do Android sem Root

Para manter total transparência técnica sobre como o sistema operacional se comporta sem privilégios de root:

- **Descoberta de IP interno de uma antena:** sem estar conectado ao Wi-Fi, o Android consegue ler **MAC (BSSID), fabricante, sinal, canal e segurança** das antenas ao redor; para mapear **IPs internos** na aba `LAN`, o celular precisa estar conectado naquela rede/VLAN.
- **Tabela ARP no Android 10+:** versões recentes do Android restringem o acesso direto a `/proc/net/arp`. Para contornar isso sem root, o NetRecon utiliza **NetBIOS (UDP 137)**, **SSDP/UPnP**, **mDNS/Bonjour** e análise de portas/HTTP para identificar dispositivos.
- **Limitação de frequência de Scan Wi-Fi:** o Android limita a quantidade de varreduras Wi-Fi por minuto por padrão. Em aparelhos próprios de suporte, desativar *"Limitação de busca por Wi-Fi"* nas **Opções do Desenvolvedor** libera leituras mais frequentes no Modo Caminhada.
- **Rastreador STP (SNMP):** requer que o celular alcance o IP de gerência dos switches (porta `UDP 161`) e que o SNMP v2c de leitura esteja habilitado nos switches.

---

## Estrutura do Projeto

```text
NetRecon/
├── .github/workflows/build-apk.yml        # Build automático do APK via GitHub Actions
├── app/src/main/java/com/netrecon/app/
│   ├── MainActivity.kt                    # Navegação, barra superior, ? AJUDA e diálogo UPDATE
│   ├── data/
│   │   ├── Models.kt                      # Modelos de dados (Wi-Fi, LAN, Loop/STP, Relatórios)
│   │   ├── OuiLookup.kt                   # Base offline de fabricantes por prefixo MAC (OUI)
│   │   └── HelpContent.kt                 # Textos dos pop-ups [?] e 9 playbooks interativos
│   ├── engine/
│   │   ├── WifiRadarEngine.kt             # Leitura Wi-Fi, canais, roaming e alertas Rogue AP
│   │   ├── LanScannerEngine.kt            # Varredura paralela da sub-rede /24
│   │   ├── DeviceClassifierEngine.kt      # Identificação via NetBIOS, SSDP, mDNS, HTTP e portas
│   │   ├── NetToolsEngine.kt              # Ping, Traceroute sem root, DNS, HTTP e SpeedTest
│   │   ├── LoopDetectorEngine.kt          # Broadcast Storm UDP + cliente SNMP v2c (STP)
│   │   ├── SecAuditEngine.kt              # Scanner de 38 portas TCP, banners e inspeção TLS
│   │   ├── ReportExporter.kt              # Gerador de PDF (PdfDocument), JSON e CSV
│   │   └── AppUpdaterEngine.kt            # Verificação e download OTA via servidor local
│   ├── viewmodel/NetReconViewModel.kt     # Orquestração de estado (StateFlow) e terminal ao vivo
│   └── ui/
│       ├── theme/Theme.kt                 # Paleta escura estilo terminal/hacker
│       ├── components/HackerComponents.kt # Cards HUD, gráficos sparkline, terminal e pop-up [?]
│       └── screens/                       # Telas Dashboard, WifiRadar, Lan, NetTools, Loop, Audit, Reports, Help
├── web/
│   ├── ApkServer.java                     # Servidor HTTP local leve (Java 17) para distribuição/OTA do APK
│   └── index.html                         # Página web local de download
├── build-apk.bat                          # Atalho de compilação local (Windows)
├── start-download-server.bat              # Atalho para subir o servidor local na porta 8080
└── CHANGELOG.md                           # Histórico detalhado de versões
```

---

## Como Compilar e Instalar

### Opção 1 — Compilação automática na nuvem (GitHub Actions)
O repositório já inclui o workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml). A cada `push` na branch `main` (ou disparo manual em **Actions**), o GitHub compila o projeto e disponibiliza o artefato **`NetRecon-debug-apk`** pronto para download.

### Opção 2 — Compilação local (Android Studio ou Gradle CLI)
1. Tenha **JDK 17** e **Android SDK (API 34)** instalados.
2. Abra a pasta do projeto no **Android Studio** ou execute na raiz:
   ```bash
   gradle assembleDebug
   ```
   *(No Windows, você também pode usar `build-apk.bat`.)*
3. O APK será gerado em:
   `app/build/outputs/apk/debug/app-debug.apk`
4. **Opcional (distribuição pela rede local):** execute `start-download-server.bat` (ou `java web/ApkServer.java 8080`) e acesse `http://<IP-DO-SEU-PC>:8080` pelo navegador do celular na mesma rede — ou use o botão **`UPDATE`** dentro de `? AJUDA` no app.

---

## Uso Ético e Responsável

O **NetRecon** foi desenvolvido exclusivamente para fins de **diagnóstico, manutenção, aprendizado e auditoria defensiva em redes próprias ou expressamente autorizadas**.

## Licença

Este projeto está licenciado sob a licença **GNU Affero General Public License v3.0 (AGPL-3.0)** — consulte o arquivo [`LICENSE`](LICENSE) para mais detalhes. Modificações e redistribuições devem manter o crédito ao projeto original e preservar a mesma licença de código aberto.
