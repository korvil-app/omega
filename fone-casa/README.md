# KORVIL Fone Casa

Primeiro programa dos fones: um fone Bluetooth dedicado a
ligar/desligar os dispositivos inteligentes da casa
(Lâmpada Steck e Plug: TV Sala). Só funções básicas.

- Package: `com.korvil.fonecasa`, minSdk 26, targetSdk 33
- Java puro, sem dependências externas
- Build sem Gradle: `./build.sh` (aapt2 + javac + d8 + zipalign + apksigner),
  usando JDK 17 e build-tools 34 em `~/workspace/.korvil-build-tools/`

## Divisão das IAs KORVIL

- **Ômega** executa ligar/desligar (refina, organiza e executa),
  ligada pela **S.O.K.** (sistema que conecta tudo).
  No log: `Ômega executou: Lâmpada Steck ligada`.
- Kai decide regras depois; K-ONVERSA confirma por voz depois;
  K-B.D guarda estado/histórico depois. Sem IA pesada na v1.

## Como funciona

- `FoneService`: serviço em primeiro plano com `MediaSession` ativa
  (+ foco de áudio), que recebe os botões de mídia do fone
  (play/pause, próximo, anterior) mesmo com a tela fechada.
  `MediaButtonReceiver` cobre o broadcast antigo `MEDIA_BUTTON`.
- 1 toque → Lâmpada Steck; 2 toques → Plug: TV Sala;
  3 toques → os dois. Mapeamento editável e salvo (SharedPreferences).
- Lista de aparelhos Bluetooth pareados para escolher o "fone da casa"
  (escolha salva; conectado/desconectado via broadcast ACL e
  `isConnected` por reflexão). `BLUETOOTH_CONNECT` em runtime no
  Android 12+.
- Estado ligado/desligado salvo entre aberturas; log com horário;
  feedback por bip e vibração.
- Controle real: sem ponte Tuya integrada. Cada dispositivo aceita
  uma URL de comando opcional (webhook local, GET/POST, com
  `{estado}`/`{onoff}`/`{dispositivo}`); sem URL, registra a intenção
  e avisa que falta a ponte.

## Limitações

- Não testado em aparelho/fone real; compilação e assinatura
  verificadas no VM.
- Alguns fones enviam botões diferentes ou outro app de mídia pode
  capturar os toques; a tela mostra o último botão recebido para teste.
- Lâmpada/plugue só obedecem de verdade com ponte/URL configurada.

## GitHub e atualização sozinho

Publicado em https://github.com/korvil-app/omega, pasta nova
`fone-casa/` (sem alterar o que já existia no Ômega). O app v1.1+
consulta `fone-casa/apk/version.json` ao abrir e oferece
"Atualizar agora" sem pendrive, conferindo o SHA-256 do APK baixado
(guardado em texto `.b64` em `fone-casa/apk/`); o Android pede a
confirmação da instalação. A chave de assinatura não fica no
repositório público. A v1.0 não tinha atualizador: instalar a v1.1
uma vez manualmente.
