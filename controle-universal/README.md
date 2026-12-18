# KORVIL Controle Universal

Controle remoto universal Android (celular e TV Box Android 10), pacote
`com.korvil.controle`, minSdk 26, targetSdk 33, Java puro, sem dependencias.

## O que faz

- **Procura automatica ao abrir** (e no botao PROCURAR TUDO AGORA, com opcao
  de repetir a cada 1 minuto):
  - Wi-Fi: redes visiveis e **ocultas** (a oculta aparece sem nome; o
    Android nao revela nome nem senha dela), com sinal, canal, frequencia
    e seguranca.
  - Bluetooth: pareados + Bluetooth LE por perto, mesmo sem nome, com
    sinal; botao para conectar e listar servicos/caracteristicas BLE.
  - Rede da casa (so a sub-rede /24 do proprio usuario): mDNS/Bonjour
    (Cast, AirPlay, Spotify Connect, HomeKit, MQTT, impressora, SMB,
    Android TV Remote, Sonos, Hue, Shelly, ESPHome, ADB sem fio, HTTP),
    SSDP/UPnP/DLNA com descricao do aparelho, escuta de anuncios Tuya
    (UDP 6666/6667) e varredura de portas comuns com classificacao do
    tipo provavel (TV, Chromecast, Alexa, camera IP, roteador,
    Home Assistant, provavel Tuya/Steck etc.).
- **Controle por toque**: botoes grandes (ligar, volume, canal, setas, OK,
  voltar, home, menu, play/pausa, parar), area de deslizar/tocar e voz
  pt-BR ("volume mais", "canal menos", "play", "voltar"...).
- **Gestos de mao na camera/webcam USB**: segue o movimento da mao
  (GestureEngine do KORVIL Central). Mao p/ direita do usuario = seta
  direita, esquerda = seta esquerda, cima = volume +, baixo = volume -,
  acenar = voltar, mao bem perto = play/pausa. Nao reconhece dedos.
- **Favoritos** e aparelho escolhido guardados; URL de comando por aparelho.

## O que controla de verdade

- **DLNA/UPnP**: play, pausa, parar, volume e mudo (SOAP AVTransport /
  RenderingControl).
- **Comando web personalizado**: URL modelo com `{cmd}` salva por aparelho
  (Home Assistant webhook, ESP32/ESPHome, painel que aceita GET).
- **Wake-on-LAN**: acorda/liga pelo MAC (se ativado no aparelho).
- **Infravermelho**: perfis Samsung/LG/Sony/NEC generico, se o celular ou
  TV Box tiver emissor IR (o app avisa se tem).

## Limites honestos

Reconhecer nao e controlar. Lampada/plugue Steck/Tuya pede chave local ou
ponte (Home Assistant/Tuya); Chromecast/Android TV e AirPlay pedem
protocolo proprio; Alexa pede rotina/webhook ou ponte na conta; Bluetooth
fechado depende do protocolo de cada aparelho; TV/ar antigo sem emissor IR
pede blaster Wi-Fi (ex.: Broadlink). O app diz isso na tela de cada
aparelho em vez de fingir que controlou.

## Build

`./build.sh` (aapt2 + javac + d8 + zipalign + apksigner), usando JDK 17 e
Android build-tools 34 em `~/workspace/.korvil-build-tools/` por padrao.
APK: `~/workspace/your_files/KORVIL-Controle-Universal.apk`.
Repositorio: https://github.com/korvil-app/omega, pasta nova
`controle-universal/` (a integracao nao cria repositorio novo; nada do
que ja existia no Omega foi alterado). O app (v1.1+) consulta
`controle-universal/apk/version.json` ao
abrir e oferece "Atualizar agora" sem pendrive, conferindo o SHA-256 do
APK baixado (guardado em texto `.b64` em `apk/`); o Android pede a
confirmacao da instalacao. A chave de assinatura NAO fica no repositorio
publico; novas versoes sao compiladas e assinadas com a mesma chave fora
dele, senao qualquer um poderia assinar uma atualizacao falsa.
