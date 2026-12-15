# OMEGA — aprimoramentos clone v1

Nicho dono: entrega e assistente pessoal. Cada coisa só no repo da IA dona; combinado por eventos `korvil:*`.
Pronúncia sem ponto nem traço. Código nosso, recriado: sem copiar código fechado, logo ou texto literal de terceiros.
Demo dark neon nova em `index.html`; lógica real em `modulo.js` (funciona no navegador e no Node).

## O que funciona
- Feed de entregas das IAs: registrar manualmente ou pelo evento `korvil:entrega`.
- Artefatos com aprovar/recusar do dono, emitindo `korvil:aprovado`/`korvil:recusado`.
- Resumo do dia e fila de aprovações persistida em localStorage. Baixar estado JSON e copiar resumo.

## Limites honestos
- Não executa tarefa de outra IA: só recebe, organiza e entrega ao dono.
- Conta, chave ou servidor externo: pronto para conectar, avisando — sem fingir conexão.
- Sem voz e sem câmera neste pacote (voz só konversa; câmera só kor), salvo receber eventos de outra IA.

## Arquivos
- `index.html` demo · `modulo.js` lógica · `fontes.json` fontes oficiais conferidas · `interligacao.json` mapa das 16 IAs.
