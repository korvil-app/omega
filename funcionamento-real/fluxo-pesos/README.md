# Fluxo dos pesos - OMEGA

Cerebro do Alfa evoluindo do que ja existe, sem comecar do zero.

Fluxo automatico: indexa os 17 repositorios, entende tudo que ja tem, gera dados de treino pro K-TP, gera/atualiza os pesos do Alfa, voce usa, aprende sozinho e so vai atualizando os pesos. Sequencia da estrutura com todas funcionando ao mesmo tempo, 65.536 combinacoes por ideia.

Abrir: https://korvil-app.github.io/omega/funcionamento-real/fluxo-pesos/

- index.html: pagina testavel, indexar, registrar uso/correcao, gerar treino e pesos, baixar completo, copiar codigo completo, microfone e voz, auto-save.
- fluxo-pesos.js / fluxo_pesos.py: nucleo, indice, treino, pesos, uso, combinacoes.
- indexador-repositorios.js/.py: le a arvore e o conteudo dos 17 repos.
- gerador-treino.js/.py: pares de treino em JSONL para o K-TP.
- pesos-memoria.js/.py: pesos de memoria versionados com hash.
- treino-lora.py: LoRA/QLoRA no PC/Actions sobre Qwen3-0.6B/4B (Apache-2.0).
- workflow-actions-exemplo.yml: copie para .github/workflows/ para ativar no Actions.
- indice-inicial.json, treino-inicial.jsonl, pesos-memoria-inicial.json: ja gerados do que este repositorio e as 17 IAs ja tem.

Honesto: treino neural pesado roda no PC/Actions, nao no navegador do celular. Pesos base baixam uma vez no aparelho e ativam automatico. Token so do cofre no aparelho, nunca no codigo. Nada antigo foi apagado ou substituido.
