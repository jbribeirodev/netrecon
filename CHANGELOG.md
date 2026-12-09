# Changelog — NetRecon

## [2.2.0] - 2026-12-08
### Adicionado
- **Botão `▶ VER AGORA (NA TELA)` na aba `LOGS`**: abre um pop-up instantâneo no visual escuro do relatório PDF (fundo `#0A0E14`, texto claro estruturado em `[1]` Wi-Fi, `[2]` Ping, `[3]` Portas Abertas e `[4]` Auditoria & Alertas) sem precisar exportar nem enviar no WhatsApp para ler.
- **Limpeza automática de cache/memória antes de cada teste completo**: o botão `TESTAR PONTO & SALVAR LOG` na aba `HUD` cancela testes pendentes e zera todos os estados de teste em memória antes de iniciar uma nova coleta 100% limpa.
- **Botão `UPDATE` na barra superior ao abrir `? AJUDA`**: aparece ao lado de `NETRECON v2.2` somente quando a tela de Ajuda está aberta; permite digitar o IP atual do notebook (DHCP), verifica se o servidor local está online (`/version.json`), exibe aviso claro se estiver offline ou em outra faixa de rede, e baixa + inicia a instalação do APK direto pelo app.

---

## [2.1.0] - 2026-12-07
### Adicionado
- **Classificador Inteligente de Dispositivos na LAN (`DeviceClassifierEngine.kt`)** via NetBIOS (UDP 137), SSDP/UPnP, mDNS/Bonjour, HTTP `<title>` e portas de assinatura (`[TV]`, `[PRN]`, `[CAM]`, `[PC]`, `[MOB]`, `[NET]`, `[IOT]`).
- **Documentação atualizada**: `README.md` e `CHANGELOG.md`.

### Corrigido
- Feedback visual na aba `SEC` (38 portas testadas, confirmando claramente quando 0 portas estão abertas).

---

## [2.0.0] - 2026-12-07
### Adicionado
- **Aba `LOOP`** (Broadcast Storm L2 + Rastreador STP/SNMP v2c nativo + Loop L3).
- **Pop-ups `[?]`** em todos os recursos e **Central de Ajuda Interativa (`? AJUDA`)** com playbooks e links clicáveis.

---

## [1.0.0-mvp] - 2026-12-06
### Adicionado
- MVP inicial com tema hacker/terminal em Kotlin + Jetpack Compose (HUD, Radar Wi-Fi, LAN, NetTools, Auditoria Defensiva e Relatórios PDF/JSON/CSV).
