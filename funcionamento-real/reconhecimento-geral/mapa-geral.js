export const MAPA={
  "versao": "2026-12-30.1",
  "repoAtual": "korvil-app/omega",
  "fluxo": "Alfa guarda -> Trindade (Kai, K-B.D, K-O.R) pensa e monta -> Forja constroi -> Omega executa e conclui -> volta para o Alfa aprendendo. S.O.K controla tudo. K-ONVERSA e a voz de todos. Kai puxa as ferramentas das outras IAs.",
  "regras": [
    "um dono por funcao, sem duplicar funcao",
    "nunca apagar nem substituir versoes antigas, versao nova entra como arquivo novo",
    "baixar arquivo completo e copiar codigo completo sempre visiveis, nunca travado",
    "auto-save de tudo, sem botao de salvar",
    "chaves e tokens so no cofre do aparelho, nunca em codigo, repo publico, download ou copia",
    "visual escuro neon cyberpunk holografico, preto e roxo com raios e ciano, organizado, cada IA com suas cores e logo",
    "nomes falados nunca dizem ponto nem traco: K-A.I e Kai, K-B.D e KBD, K-O.R e KOR, S.O.K e Sok, K.L e KL/Korvil Loja, K-O.D e Kod",
    "nao mudar nada que KORVIL nao mandou mudar",
    "so chamar de real e funcionando o que foi testado, teste no aparelho dele e a prova",
    "tudo junto de uma vez, nao so a ultima coisa nem em partes"
  ],
  "promptMaster": "https://korvil-app.github.io/alfa/prompt-master/",
  "corretorIdentificador": "../corretor-identificador.js",
  "ias": [
    {
      "id": "alfa",
      "nome": "ALFA",
      "fala": "Alfa",
      "repo": "korvil-app/alfa",
      "pagina": "https://korvil-app.github.io/alfa/funcionamento-real/",
      "funcao": "cerebro, memoria, fonte, backup e laboratorio",
      "faz": "guardar, lembrar, aprender, backup",
      "palavrasChave": [
        "cerebro",
        "memoria",
        "lembrar",
        "backup",
        "fonte",
        "aprender",
        "guardar",
        "laboratorio",
        "renderizador",
        "compacta",
        "compactar"
      ],
      "criacoes": [
        "laboratorio/renderizador.html",
        "prompt-master/",
        "cerebro/",
        "funcionamento-real/"
      ]
    },
    {
      "id": "kai",
      "nome": "K-A.I",
      "fala": "Kai",
      "repo": "korvil-app/kai",
      "pagina": "https://korvil-app.github.io/kai/funcionamento-real/",
      "funcao": "pensamento, ideias e prompts, zero voz",
      "faz": "entender, pensar, decidir, comandar, prompt",
      "palavrasChave": [
        "ideia",
        "pensar",
        "prompt",
        "decidir",
        "comando",
        "entender",
        "plano",
        "criar prompt"
      ],
      "criacoes": [
        "prompt-master/index.html",
        "funcionamento-real/"
      ]
    },
    {
      "id": "kbd",
      "nome": "K-B.D",
      "fala": "KBD",
      "repo": "korvil-app/kbd",
      "pagina": "https://korvil-app.github.io/kbd/funcionamento-real/",
      "funcao": "logica, dados e codigo em todas as linguagens, incluindo K-O.D",
      "faz": "calcular, programar, logica, algoritmo",
      "palavrasChave": [
        "codigo",
        "programar",
        "logica",
        "algoritmo",
        "dados",
        "calcular",
        "bug",
        "corrigir codigo"
      ],
      "criacoes": [
        "versoes/interna/logica/",
        "funcionamento-real/"
      ]
    },
    {
      "id": "kor",
      "nome": "K-O.R",
      "fala": "KOR",
      "repo": "korvil-app/kor",
      "pagina": "https://korvil-app.github.io/kor/funcionamento-real/",
      "funcao": "cameras, imagens, visual e construcao",
      "faz": "ver camera, tela, imagem, visual",
      "palavrasChave": [
        "camera",
        "ver",
        "tela",
        "imagem",
        "foto",
        "visual",
        "olhar",
        "frente",
        "traseira"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "konversa",
      "nome": "K-ONVERSA",
      "fala": "Conversa",
      "repo": "korvil-app/konversa",
      "pagina": "https://korvil-app.github.io/konversa/funcionamento-real/",
      "funcao": "toda voz, conversa, mensagens e pronuncia",
      "faz": "falar, ouvir, traduzir, mensagem, ligacao",
      "palavrasChave": [
        "voz",
        "falar",
        "ouvir",
        "conversar",
        "traduzir",
        "mensagem",
        "ligar",
        "microfone",
        "pronuncia"
      ],
      "criacoes": [
        "index.html (dicionario de pronuncia)",
        "funcionamento-real/"
      ]
    },
    {
      "id": "keditor",
      "nome": "K-EDITOR",
      "fala": "K-Editor",
      "repo": "korvil-app/keditor",
      "pagina": "https://korvil-app.github.io/keditor/funcionamento-real/",
      "funcao": "imagem e video",
      "faz": "criar e editar imagem e video",
      "palavrasChave": [
        "editar video",
        "editar imagem",
        "video",
        "animar",
        "capa",
        "logo",
        "desenhar"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "sok",
      "nome": "S.O.K",
      "fala": "Sok",
      "repo": "korvil-app/sok",
      "pagina": "https://korvil-app.github.io/sok/funcionamento-real/",
      "funcao": "sistema operacional, controla tudo",
      "faz": "controlar, organizar, distribuir",
      "palavrasChave": [
        "controlar",
        "organizar",
        "sistema",
        "distribuir",
        "sincronizar",
        "atualizar tudo"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "forja",
      "nome": "FORJA",
      "fala": "Forja",
      "repo": "korvil-app/forja",
      "pagina": "https://korvil-app.github.io/forja/funcionamento-real/",
      "funcao": "gera, cria, constroi e instala",
      "faz": "construir app, programa, instalar",
      "palavrasChave": [
        "construir",
        "gerar",
        "instalar",
        "app",
        "programa",
        "montar",
        "empacotar",
        "zip"
      ],
      "criacoes": [
        "k-onvertor/",
        "funcionamento-real/"
      ]
    },
    {
      "id": "omega",
      "nome": "OMEGA",
      "fala": "Omega",
      "repo": "korvil-app/omega",
      "pagina": "https://korvil-app.github.io/omega/funcionamento-real/",
      "funcao": "executa e conclui",
      "faz": "executar, finalizar, entregar pronto",
      "palavrasChave": [
        "executar",
        "finalizar",
        "concluir",
        "entregar",
        "fazer funcionar"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "sistemak",
      "nome": "SISTEMA K",
      "fala": "Sistema K",
      "repo": "korvil-app/sistemak",
      "pagina": "https://korvil-app.github.io/sistemak/funcionamento-real/",
      "funcao": "documentos e servicos",
      "faz": "documentos, agenda, arquivos, servicos",
      "palavrasChave": [
        "documento",
        "agenda",
        "planilha",
        "arquivo",
        "email",
        "calendario",
        "servico"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "ktp",
      "nome": "K-TP",
      "fala": "KTP",
      "repo": "korvil-app/ktp",
      "pagina": "https://korvil-app.github.io/ktp/funcionamento-real/",
      "funcao": "treinamento personalizado e treina as IAs",
      "faz": "treinar voce, Projeto Transformacao, treinar cerebro",
      "palavrasChave": [
        "treino",
        "treinar",
        "aluno",
        "projeto transformacao",
        "exercicio",
        "cronograma"
      ],
      "criacoes": [
        "versoes/interna/treinamento/",
        "funcionamento-real/"
      ]
    },
    {
      "id": "kafortunado",
      "nome": "K-AFORTUNADO",
      "fala": "K-Afortunado",
      "repo": "korvil-app/kafortunado",
      "pagina": "https://korvil-app.github.io/kafortunado/funcionamento-real/",
      "funcao": "financas e empreendedorismo",
      "faz": "dinheiro, venda, negocio, lucro",
      "palavrasChave": [
        "dinheiro",
        "lucro",
        "negocio",
        "preco",
        "empreender",
        "financa"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "kalma",
      "nome": "K-ALMA",
      "fala": "Kalma",
      "repo": "korvil-app/kalma",
      "pagina": "https://korvil-app.github.io/kalma/funcionamento-real/",
      "funcao": "saude e beleza",
      "faz": "saude, corpo, beleza, cuidado",
      "palavrasChave": [
        "saude",
        "corpo",
        "beleza",
        "cuidado",
        "postura",
        "bem estar"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "kloja",
      "nome": "K.L",
      "fala": "KL, Korvil Loja",
      "repo": "korvil-app/kloja",
      "pagina": "https://korvil-app.github.io/kloja/funcionamento-real/",
      "funcao": "so vende, a loja",
      "faz": "vender, loja, cliente, pedido",
      "palavrasChave": [
        "loja",
        "produto",
        "cliente",
        "pedido",
        "comprar",
        "catalogo"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "komfome",
      "nome": "K-OMFOME",
      "fala": "Komfome",
      "repo": "korvil-app/komfome",
      "pagina": "https://korvil-app.github.io/komfome/funcionamento-real/",
      "funcao": "so comida",
      "faz": "comida, cardapio, pedido de comida",
      "palavrasChave": [
        "comida",
        "fome",
        "cardapio",
        "restaurante",
        "lanche",
        "receita"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "klone",
      "nome": "K-LONE",
      "fala": "K-Lone",
      "repo": "korvil-app/klone",
      "pagina": "https://korvil-app.github.io/klone/funcionamento-real/",
      "funcao": "clona e recria personalizado, sem plagio",
      "faz": "clonar, recriar, personalizar",
      "palavrasChave": [
        "clonar",
        "clona",
        "clone",
        "recriar",
        "copiar estilo",
        "personalizar",
        "gemini"
      ],
      "criacoes": [
        "funcionamento-real/"
      ]
    },
    {
      "id": "kod",
      "nome": "K-O.D",
      "fala": "Kod",
      "repo": "korvil-app/kod",
      "pagina": "https://korvil-app.github.io/kod/funcionamento-real/",
      "funcao": "linguagem propria KORVIL",
      "faz": "linguagem, comandos K-, codigo Kod",
      "palavrasChave": [
        "linguagem",
        "kod",
        "comando k",
        "sintaxe",
        "interpretador"
      ],
      "criacoes": [
        "linguagem/",
        "funcionamento-real/"
      ]
    }
  ],
  "pecasAbertas": [
    {
      "nome": "Transformers.js",
      "url": "https://github.com/huggingface/transformers.js",
      "licenca": "Apache-2.0",
      "uso": "entendimento/embeddings/visao/audio no navegador WebGPU/WASM",
      "dona": "alfa"
    },
    {
      "nome": "multilingual-e5-small",
      "url": "https://huggingface.co/Xenova/multilingual-e5-small",
      "licenca": "MIT",
      "uso": "embeddings de ideias e criacoes para busca por sentido",
      "dona": "alfa"
    },
    {
      "nome": "Orama",
      "url": "https://github.com/oramasearch/orama",
      "licenca": "Apache-2.0",
      "uso": "busca hibrida local da memoria e do indice de criacoes",
      "dona": "alfa"
    },
    {
      "nome": "MiniSearch",
      "url": "https://github.com/lucaong/minisearch",
      "licenca": "MIT",
      "uso": "busca leve no navegador, tolerante a erro de digitacao",
      "dona": "sok"
    },
    {
      "nome": "Fuse.js",
      "url": "https://github.com/krisk/Fuse",
      "licenca": "Apache-2.0",
      "uso": "reconhecimento aproximado de nomes e ideias faladas com erro",
      "dona": "kai"
    },
    {
      "nome": "spaCy",
      "url": "https://github.com/explosion/spaCy",
      "licenca": "MIT",
      "uso": "entendimento de texto e intencao em Python",
      "dona": "kai"
    },
    {
      "nome": "lingua-rs",
      "url": "https://github.com/pemistahl/lingua-rs",
      "licenca": "Apache-2.0",
      "uso": "identificar idioma do texto/fala",
      "dona": "konversa"
    },
    {
      "nome": "sqlite-vec",
      "url": "https://github.com/asg017/sqlite-vec",
      "licenca": "MIT/Apache-2.0",
      "uso": "memoria vetorial local SQLite/WASM",
      "dona": "alfa"
    },
    {
      "nome": "Automerge",
      "url": "https://github.com/automerge/automerge",
      "licenca": "MIT",
      "uso": "sincronizar memoria entre aparelho e PC sem perder nada",
      "dona": "sok"
    }
  ],
  "honesto": "Reconhecimento por mapa, regras e palavras-chave, ligado ao corretor-identificador. Entendimento total de verdade depende dos pesos do cerebro local baixados no aparelho, da memoria indexada completa e do teste de KORVIL no aparelho."
};
