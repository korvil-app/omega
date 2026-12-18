# Ômega — versão APK

Aplicativo Android do **Ômega** (só Ômega), com a logo original do
repositório (`../icon.svg`) como ícone.

Ao abrir, ele mostra a página **Apps das IAs** (`../apps-ias/`) e cada IA
abre dentro do próprio aplicativo, com seu ícone e logo originais.
Não precisa instalar cada IA separada.

## Atualização automática

- Tudo que for mexido nos repositórios (páginas das IAs) já aparece
  atualizado dentro do aplicativo instalado, sem reinstalar.
- Para uma versão nova do próprio APK: aumente `versionCode` e
  `versionName` em `version.json`. O GitHub compila o `Omega.apk` novo e
  publica na release; o aplicativo instalado percebe, avisa e baixa a
  atualização (um toque em "Atualizar agora" e outro na notificação).

## Arquivos

- `app/` — código da casca Android (WebView + verificador de atualização)
- `version.json` — versão atual do APK
- `build.sh` — compila o `Omega.apk` (gera o ícone da logo original)
- `omega.keystore.b64` — chave de assinatura do Ômega, para toda versão
  nova instalar por cima da anterior mantendo as configurações
