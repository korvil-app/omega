# Ponte para a Lâmpada Steck e o Plug: TV Sala obedecerem de verdade

A página do Fone Casa só sabe chamar uma URL. A lâmpada e o plugue
Steck/Tuya não aceitam URL direta: eles falam o protocolo fechado da
Tuya. A **ponte** é o tradutor no meio:

```
toque no fone -> página Fone Casa -> URL da ponte -> Tuya/Alexa -> lâmpada/plugue
```

Tem dois caminhos. O **caminho A (Alexa)** é o mais fácil para começar,
porque a Alexa já está na casa e já conhece os aparelhos. O **caminho B
(Tuya na nuvem)** é o mais "nosso": uma ponte gratuita na nuvem falando
direto com a Tuya, sem depender da Alexa.

Nunca cole senha, chave secreta ou token no chat nem no repositório.
As URLs da ponte ficam salvas só no navegador, na própria página.

---

## Caminho A — Ponte pela Alexa (Voice Monkey)

Serve se a Alexa já liga/desliga a lâmpada e o plugue por voz ou rotina.

1. Ativa a skill **Voice Monkey** no aplicativo Alexa e entra no site
   do Voice Monkey com a mesma conta Amazon.
2. Cria 4 botões virtuais (Routine Trigger):
   `lampada-ligar`, `lampada-desligar`, `plugue-ligar`, `plugue-desligar`.
3. No aplicativo Alexa, cria 4 rotinas: quando o botão virtual for
   "pressionado" (Casa Inteligente), a ação liga ou desliga o aparelho.
4. O Voice Monkey mostra uma URL para cada botão, parecida com:
   `https://api-v3.voicemonkey.io/trigger?token=SEU_TOKEN&device=ID_DO_BOTAO`
5. Na página do Fone Casa, cola cada URL no campo certo:
   "URL para LIGAR a lâmpada", "URL para DESLIGAR a lâmpada" etc.
   Toca em **Salvar URLs** e testa com os botões 1/2/3 toques.

Observação: o plano gratuito do Voice Monkey pode ter limite de
botões/chamadas. Se faltar botão, usa o caminho B.

## Caminho B — Ponte nossa na nuvem (Cloudflare Worker + Tuya)

Uma mini-página gratuita na nuvem (`worker.js` nesta pasta) guarda as
chaves em segredo e fala com a nuvem da Tuya. A página do Fone Casa
chama só uma URL por aparelho:

- Lâmpada: `https://SUA-PONTE.workers.dev/lampada?estado={onoff}&chave=SUA_CHAVE`
- Plugue: `https://SUA-PONTE.workers.dev/plugue?estado={onoff}&chave=SUA_CHAVE`

Passo a passo:

1. Confere se a lâmpada e o plugue aparecem e funcionam no aplicativo
   **Smart Life** (a linha Steck usa a plataforma Tuya). Se só estiverem
   no aplicativo da Steck, pode ser preciso parear de novo no Smart Life.
2. Cria uma conta de desenvolvedor em iot.tuya.com, cria um projeto
   na nuvem (região Américas) e ativa os serviços de gerenciamento e
   controle de dispositivos (IoT Core).
3. No projeto, vincula a conta do aplicativo Smart Life pelo QR code
   (Devices > Link App Account). A lâmpada e o plugue aparecem com
   o **Device ID** de cada um.
4. Cria uma conta gratuita na Cloudflare, cria um Worker e cola o
   código de `worker.js`.
5. No Worker, cadastra os segredos (Settings > Variables and Secrets):
   - `TUYA_CLIENT_ID` — Access ID do projeto Tuya
   - `TUYA_CLIENT_SECRET` — Access Secret do projeto Tuya
   - `LAMPADA_ID` — Device ID da Lâmpada Steck
   - `PLUGUE_ID` — Device ID do Plug: TV Sala
   - `CHAVE_PONTE` — uma senha inventada por você, para ninguém
     chamar a ponte sem ela
   - Opcional: `TUYA_ENDPOINT` (padrão `https://openapi.tuyaus.com`),
     `LAMPADA_CODIGO` (padrão `switch_led`),
     `PLUGUE_CODIGO` (padrão `switch_1`)
6. Publica o Worker, monta as duas URLs acima com a tua chave e cola
   nos campos "URL única" da página do Fone Casa. Salva e testa.

Se a Tuya responder erro de código (`switch_led`/`switch_1`), o código
certo aparece na lista de funções do aparelho no projeto Tuya; troca
em `LAMPADA_CODIGO`/`PLUGUE_CODIGO`.

## Caminho C — Ponte local (Home Assistant)

Se um dia tiver um computador ligado direto em casa com Home
Assistant, ele integra a Tuya e cada automação vira um webhook:
`http://IP_DO_HOME_ASSISTANT:8123/api/webhook/ID_SECRETO`.
Atenção: a página aberta pelo GitHub Pages é HTTPS e o navegador
bloqueia chamar endereço HTTP da rede local; nesse caso o webhook
precisa de endereço HTTPS (ex.: Home Assistant Cloud/Link) ou a
página precisa ser aberta de dentro da rede local.
