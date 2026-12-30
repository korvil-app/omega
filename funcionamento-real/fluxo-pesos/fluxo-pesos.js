// KORVIL — Fluxo automático dos pesos (cérebro do Alfa evoluindo do que já existe)
// Não começa do zero: indexa tudo que já tem nos 17 repositórios, gera dados de
// treino, gera/atualiza pesos de memória e, com o uso, só vai atualizando os pesos.
// Token nunca fica no código: só entra na memória da sessão se KORVIL colar do cofre.
export const VERSAO = "2026-12-30.1";
export const OWNER = "korvil-app";
export const IAS = [
  {
    "id": "alfa",
    "nome": "ALFA",
    "fala": "Alfa",
    "repo": "korvil-app/alfa",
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
];
export const REPOS = IAS.map((ia) => ia.id);
export const SEQUENCIA = [
  "alfa guarda e lembra", "kai entende, decide e comanda", "kbd monta logica e codigo",
  "kor ve camera, tela e imagem", "konversa fala, ouve e traduz",
  "forja constroi e instala", "omega executa e conclui",
  "ktp treina todas", "alfa aprende e atualiza os pesos"
];
export const MENTALIDADE = [
  "um dono por funcao, sem duplicar funcao, todas funcionando ao mesmo tempo combinadas",
  "nunca apagar nem substituir versoes antigas; versao nova entra como arquivo novo",
  "baixar arquivo completo e copiar codigo completo sempre visiveis, nunca travado",
  "auto-save de tudo, sem botao de salvar",
  "chaves e tokens so no cofre do aparelho, nunca em codigo, repo, download ou copia",
  "nao mudar nada que KORVIL nao mandou mudar",
  "so chamar de real o que foi testado; teste no aparelho dele e a prova",
  "aprender com cada uso, ideia nova e correcao, atualizando indice, treino e pesos",
  "nomes falados sem ponto nem traco: Kai, KBD, KOR, Sok, Kod"
];
const SISTEMA = "Voce e o sistema KORVIL. Alfa guarda memoria e pesos, Kai entende e comanda, " +
  "K-B.D logica e codigo, K-O.R visao, K-ONVERSA voz, Forja constroi, Omega executa, " +
  "K-TP treina todas, S.O.K controla. Um dono por funcao, todas ao mesmo tempo combinadas. " +
  "Nunca apagar antigo, baixar/copiar completo sempre, auto-save, chaves so no cofre do aparelho.";

export function normalizar(t) {
  return String(t || "").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
}
export function iaPorId(id) { return IAS.find((i) => i.id === id) || IAS[0]; }

export function pontuarIas(texto) {
  const t = " " + normalizar(texto).replace(/[^a-z0-9]+/g, " ") + " ";
  return IAS.map((ia) => {
    let pontos = 0;
    for (const palavra of ia.palavrasChave || []) {
      const p = normalizar(palavra);
      if (p && t.includes(p)) pontos += p.includes(" ") ? 3 : 2;
    }
    if (t.includes(" " + normalizar(ia.fala) + " ")) pontos += 4;
    if (t.includes(" " + ia.id + " ")) pontos += 4;
    return { id: ia.id, nome: ia.nome, pontos };
  }).sort((a, b) => b.pontos - a.pontos);
}
export function donoDaIdeia(texto) {
  const ranking = pontuarIas(texto);
  const dona = ranking[0].pontos > 0 ? ranking[0] : { id: "kai", nome: "K-A.I", pontos: 0 };
  const combinadas = ranking.filter((r) => r.id !== dona.id && r.pontos > 0).map((r) => r.id);
  return { dona: dona.id, combinadas, ranking };
}

// Milhares de combinações: dona fixa + qualquer subconjunto das outras 16 IAs.
export function gerarCombinacoes(texto, limite = 64) {
  const { dona, combinadas } = donoDaIdeia(texto);
  const apoio = combinadas.length ? combinadas : REPOS.filter((r) => r !== dona);
  const totalPossivel = Math.pow(2, REPOS.length - 1);
  const combinacoes = [];
  const n = apoio.length;
  for (let mascara = 0; mascara < Math.pow(2, n) && combinacoes.length < limite; mascara++) {
    const grupo = [dona];
    for (let i = 0; i < n; i++) if (mascara & (1 << i)) grupo.push(apoio[i]);
    combinacoes.push(grupo);
  }
  combinacoes.sort((a, b) => a.length - b.length);
  return { dona, combinadas, totalPossivel, mostradas: combinacoes.length, combinacoes };
}

export function extrairFuncoes(conteudo) {
  const texto = String(conteudo || "");
  const achadas = new Set();
  const padroes = [
    /function\s+([A-Za-z_$][\w$]*)/g, /class\s+([A-Za-z_$][\w$]*)/g,
    /(?:const|let|var)\s+([A-Za-z_$][\w$]*)\s*=\s*(?:async\s*)?\(/g,
    /^def\s+([A-Za-z_][\w]*)/gm, /^class\s+([A-Za-z_][\w]*)/gm,
    /^#{1,3}\s+(.{3,80})$/gm
  ];
  for (const padrao of padroes) {
    let m; while ((m = padrao.exec(texto)) !== null) achadas.add(m[1].trim());
    if (achadas.size > 200) break;
  }
  return [...achadas].slice(0, 200);
}

export function classificarArquivo(repo, caminho, conteudo = "") {
  const base = caminho.split("/").pop() || caminho;
  const palpite = donoDaIdeia(caminho.replace(/[\/_.-]+/g, " ") + " " + String(conteudo).slice(0, 2000));
  const dona = palpite.ranking[0].pontos > 0 ? palpite.dona : repo;
  const extensao = (base.match(/\.([a-z0-9]+)$/i) || [])[1]?.toLowerCase() || "";
  const tipo = ["html", "htm"].includes(extensao) ? "pagina"
    : ["js", "mjs", "py", "ts", "css", "json", "yml", "yaml", "sh"].includes(extensao) ? "codigo"
    : ["md", "txt"].includes(extensao) ? "documento"
    : ["png", "jpg", "jpeg", "webp", "gif", "svg"].includes(extensao) ? "imagem"
    : ["mp4", "webm", "mp3", "wav"].includes(extensao) ? "midia" : "arquivo";
  return { dona, combinadas: palpite.combinadas, tipo, extensao };
}

// arvores: { repo: [{path, type, size, sha}] }  conteudos: { "repo/caminho": "texto" }
export function construirIndice(arvores, conteudos = {}) {
  const arquivos = [], funcoes = [], criacoes = [], repos = {};
  for (const ia of IAS) {
    const itens = (arvores && arvores[ia.id]) || [];
    let totalArquivos = 0, totalBytes = 0;
    const pastas = {};
    for (const item of itens) {
      if (!item || !item.path) continue;
      const caminho = item.path;
      const pasta = caminho.includes("/") ? caminho.split("/")[0] : "(raiz)";
      pastas[pasta] = (pastas[pasta] || 0) + 1;
      if (item.type === "tree") continue;
      totalArquivos++; totalBytes += item.size || 0;
      const conteudo = conteudos[ia.id + "/" + caminho] || "";
      const classe = classificarArquivo(ia.id, caminho, conteudo);
      const registro = {
        repo: ia.id, caminho, tamanho: item.size || 0, sha: item.sha || null,
        dona: classe.dona, combinadas: classe.combinadas, tipo: classe.tipo,
        extensao: classe.extensao, conteudoLido: Boolean(conteudo)
      };
      arquivos.push(registro);
      if (conteudo) for (const nome of extrairFuncoes(conteudo))
        funcoes.push({ nome, repo: ia.id, caminho, dona: classe.dona });
    }
    for (const criacao of ia.criacoes || [])
      criacoes.push({ repo: ia.id, dona: ia.id, caminho: criacao });
    repos[ia.id] = {
      ia: ia.nome, funcao: ia.funcao, arquivos: totalArquivos, bytes: totalBytes,
      pastas, criacoes: ia.criacoes || []
    };
  }
  return {
    versao: VERSAO, geradoEm: new Date().toISOString(), sequencia: SEQUENCIA,
    mentalidade: MENTALIDADE, repos, arquivos, funcoes, criacoes,
    resumo: {
      repositorios: IAS.length, arquivos: arquivos.length, funcoes: funcoes.length,
      criacoes: criacoes.length,
      conteudosLidos: arquivos.filter((a) => a.conteudoLido).length
    }
  };
}

function exemplo(pergunta, resposta, meta) {
  return {
    messages: [
      { role: "system", content: SISTEMA },
      { role: "user", content: pergunta },
      { role: "assistant", content: resposta }
    ],
    meta: meta || {}
  };
}

export function gerarTreino(indice, eventos = []) {
  const exemplos = [], vistos = new Set();
  const adicionar = (ex) => {
    const chave = ex.messages[1].content + "|" + ex.messages[2].content;
    if (!vistos.has(chave)) { vistos.add(chave); exemplos.push(ex); }
  };
  for (const ia of IAS) {
    adicionar(exemplo("Qual e a funcao de " + ia.nome + " no KORVIL?",
      ia.nome + " (" + ia.fala + "): " + ia.funcao + ". Faz: " + ia.faz +
      ". Repositorio: korvil-app/" + ia.id + ".", { tipo: "funcao-ia", ia: ia.id }));
    for (const palavra of ia.palavrasChave || [])
      adicionar(exemplo("KORVIL pediu algo de " + palavra + ". Qual IA e dona e quem combina?",
        "Dona: " + ia.nome + " (" + ia.fala + "), porque " + ia.funcao +
        ". As outras combinam ao mesmo tempo sem duplicar a funcao dela.",
        { tipo: "ideia-dona", ia: ia.id, palavra }));
    for (const criacao of ia.criacoes || [])
      adicionar(exemplo("Onde fica " + criacao + " e de quem e?",
        "Fica em korvil-app/" + ia.id + "/" + criacao + ", da IA " + ia.nome +
        " (" + ia.funcao + ").", { tipo: "criacao", ia: ia.id }));
  }
  for (const arq of (indice && indice.arquivos) || []) {
    const ia = iaPorId(arq.dona);
    adicionar(exemplo("O que e o arquivo " + arq.caminho + " do repositorio " + arq.repo + "?",
      "E um " + arq.tipo + " de korvil-app/" + arq.repo + ", dona " + ia.nome +
      " (" + ia.funcao + ")" + (arq.combinadas.length
        ? ", combinando com " + arq.combinadas.map((c) => iaPorId(c).nome).join(", ") : "") +
      ". Nao apagar nem substituir; versao nova entra como arquivo novo.",
      { tipo: "arquivo", repo: arq.repo, caminho: arq.caminho, dona: arq.dona }));
  }
  for (const fn of (indice && indice.funcoes) || [])
    adicionar(exemplo("Onde esta a funcao " + fn.nome + "?",
      "Em korvil-app/" + fn.repo + "/" + fn.caminho + ", dona " + iaPorId(fn.dona).nome + ".",
      { tipo: "funcao", repo: fn.repo, caminho: fn.caminho }));
  for (const ev of eventos || []) {
    if (ev.tipo === "correcao" && ev.texto)
      adicionar(exemplo("Correcao de KORVIL: " + (ev.antes || ev.texto),
        "Regra aprendida: " + ev.texto + ". Guardar no Alfa, atualizar pesos e nao repetir o erro.",
        { tipo: "correcao-regra", ia: ev.ia || donoDaIdeia(ev.texto).dona }));
    else if (ev.texto) {
      const d = donoDaIdeia(ev.texto);
      adicionar(exemplo(ev.texto,
        "Entendido. Dona: " + iaPorId(d.dona).nome +
        (d.combinadas.length ? ", combinando com " + d.combinadas.map((c) => iaPorId(c).nome).join(", ") : "") +
        (ev.sucesso ? ". Funcionou; registrar no Alfa e reforcar os pesos." : ". Registrar no Alfa e aprender."),
        { tipo: "uso-" + (ev.tipo || "ideia"), ia: d.dona, sucesso: Boolean(ev.sucesso) }));
    }
  }
  return exemplos;
}
export function treinoParaJsonl(exemplos) {
  return exemplos.map((e) => JSON.stringify(e)).join("\n") + (exemplos.length ? "\n" : "");
}

function pesoNormalizado(valor, maximo) {
  return maximo > 0 ? Math.round((valor / maximo) * 10000) / 10000 : 0;
}

export function gerarPesosMemoria(indice, eventos = [], anterior = null) {
  const associacoes = {}, importancia = {}, correcoes = [];
  const somar = (a, b, v) => {
    associacoes[a] = associacoes[a] || {};
    associacoes[a][b] = (associacoes[a][b] || 0) + v;
  };
  for (const ia of IAS) somar("ia:" + ia.id, "repo:" + ia.id, 10);
  for (const arq of (indice && indice.arquivos) || []) {
    somar("repo:" + arq.repo, "ia:" + arq.dona, 2);
    somar("ia:" + arq.dona, "arquivo:" + arq.repo + "/" + arq.caminho, 1);
    for (const c of arq.combinadas) somar("ia:" + arq.dona, "ia:" + c, 1);
    const profundidade = arq.caminho.split("/").length;
    importancia[arq.repo + "/" + arq.caminho] = Math.round((
      (arq.dona === arq.repo ? 2 : 1) + (arq.conteudoLido ? 1 : 0) +
      Math.min(2, Math.log10((arq.tamanho || 0) + 10)) + Math.max(0, 1.5 - profundidade * 0.2)
    ) * 1000) / 1000;
  }
  for (const ev of eventos || []) {
    if (!ev.texto) continue;
    const d = donoDaIdeia(ev.texto);
    const reforco = ev.tipo === "correcao" ? 8 : ev.sucesso ? 5 : 3;
    somar("ideia:" + normalizar(ev.texto).slice(0, 80), "ia:" + d.dona, reforco);
    for (const c of d.combinadas) somar("ia:" + d.dona, "ia:" + c, reforco / 2);
    if (ev.tipo === "correcao") correcoes.push({ regra: ev.texto, ia: d.dona, quando: ev.quando || null });
  }
  if (anterior && anterior.associacoesBrutas)
    for (const [a, destinos] of Object.entries(anterior.associacoesBrutas))
      for (const [b, v] of Object.entries(destinos)) somar(a, b, v * 0.98);
  let maximo = 0;
  for (const destinos of Object.values(associacoes))
    for (const v of Object.values(destinos)) maximo = Math.max(maximo, v);
  const pesos = {};
  for (const [a, destinos] of Object.entries(associacoes)) {
    pesos[a] = {};
    for (const [b, v] of Object.entries(destinos)) pesos[a][b] = pesoNormalizado(v, maximo);
  }
  return {
    tipo: "pesos-memoria-alfa", versao: ((anterior && anterior.versao) || 0) + 1,
    geradoEm: new Date().toISOString(), sequencia: SEQUENCIA, mentalidade: MENTALIDADE,
    resumoIndice: (indice && indice.resumo) || null,
    eventosAprendidos: (eventos || []).length, correcoes,
    associacoesBrutas: associacoes, pesos, importanciaArquivos: importancia,
    hash: null,
    nota: "Pesos de memoria gerados do que ja tem nos repositorios e do uso. " +
      "Pesos neurais: adaptador LoRA/QLoRA gerado por treino-lora.py no PC/Actions sobre o modelo base."
  };
}

export async function sha256Hex(texto) {
  if (globalThis.crypto && crypto.subtle) {
    const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(texto));
    return [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
  }
  let h1 = 0xdeadbeef, h2 = 0x41c6ce57;
  for (let i = 0; i < texto.length; i++) {
    const ch = texto.charCodeAt(i);
    h1 = Math.imul(h1 ^ ch, 2654435761); h2 = Math.imul(h2 ^ ch, 1597334677);
  }
  return "fnv-" + (h2 >>> 0).toString(16) + (h1 >>> 0).toString(16);
}
export async function selarPesos(pesos) {
  const copia = { ...pesos, hash: null };
  copia.hash = await sha256Hex(JSON.stringify(copia));
  return copia;
}

export function atualizarComUso(estado, evento) {
  const eventos = [...((estado && estado.eventos) || []),
    { ...evento, quando: evento.quando || new Date().toISOString() }];
  const indice = (estado && estado.indice) || construirIndice({});
  const treino = gerarTreino(indice, eventos);
  const pesos = gerarPesosMemoria(indice, eventos, estado && estado.pesos);
  return { indice, eventos, treino, pesos, atualizadoEm: new Date().toISOString() };
}

const EXT_TEXTO = /\.(html?|js|mjs|py|md|txt|json|css|yml|yaml)$/i;
export async function indexarRepositorios(opcoes = {}) {
  const token = opcoes.token || "";
  const limiteConteudo = opcoes.limiteConteudoPorRepo ?? 120;
  const cabecalhos = { Accept: "application/vnd.github+json" };
  if (token) cabecalhos.Authorization = "Bearer " + token;
  const arvores = {}, conteudos = {}, avisos = [];
  for (const ia of IAS) {
    if (opcoes.onProgress) opcoes.onProgress("Indexando " + ia.nome + " (" + ia.id + ")...");
    const resp = await fetch("https://api.github.com/repos/" + OWNER + "/" + ia.id +
      "/git/trees/main?recursive=1", { headers: cabecalhos });
    if (!resp.ok) { avisos.push(ia.id + ": HTTP " + resp.status); arvores[ia.id] = []; continue; }
    const dados = await resp.json();
    if (dados.truncated) avisos.push(ia.id + ": arvore truncada pela API, indice parcial deste repo");
    arvores[ia.id] = dados.tree || [];
    if (opcoes.lerConteudo !== false && limiteConteudo > 0) {
      const candidatos = arvores[ia.id]
        .filter((i) => i.type === "blob" && EXT_TEXTO.test(i.path) && (i.size || 0) <= 65536)
        .sort((a, b) => (b.path.includes("funcionamento-real") - a.path.includes("funcionamento-real")) ||
          a.path.length - b.path.length)
        .slice(0, limiteConteudo);
      for (let i = 0; i < candidatos.length; i += 8) {
        await Promise.all(candidatos.slice(i, i + 8).map(async (item) => {
          try {
            const r = await fetch("https://raw.githubusercontent.com/" + OWNER + "/" + ia.id +
              "/main/" + item.path.split("/").map(encodeURIComponent).join("/"),
              token ? { headers: { Authorization: "Bearer " + token } } : undefined);
            if (r.ok) conteudos[ia.id + "/" + item.path] = await r.text();
          } catch (e) { /* conteudo opcional; metadados ja indexados */ }
        }));
      }
    }
  }
  const indice = construirIndice(arvores, conteudos);
  indice.avisos = avisos;
  return indice;
}

function base64Utf8(texto) {
  const bytes = new TextEncoder().encode(texto);
  let bin = "";
  for (let i = 0; i < bytes.length; i += 32768)
    bin += String.fromCharCode(...bytes.subarray(i, i + 32768));
  return btoa(bin);
}
// Exporta versao nova para o Alfa sem apagar nem substituir nada (pasta com data/hora).
export async function exportarParaAlfa(token, arquivos) {
  if (!token) throw new Error("Cole o token do cofre no aparelho para exportar.");
  const carimbo = new Date().toISOString().replace(/[:.]/g, "-");
  const enviados = [];
  for (const [nome, conteudo] of Object.entries(arquivos)) {
    const caminho = "funcionamento-real/fluxo-pesos/versoes/" + carimbo + "/" + nome;
    const resp = await fetch("https://api.github.com/repos/" + OWNER + "/alfa/contents/" +
      caminho.split("/").map(encodeURIComponent).join("/"), {
      method: "PUT",
      headers: { Authorization: "Bearer " + token, Accept: "application/vnd.github+json" },
      body: JSON.stringify({ message: "Fluxo pesos: nova versao " + nome, content: base64Utf8(conteudo), branch: "main" })
    });
    if (!resp.ok) throw new Error("Exportar " + nome + ": HTTP " + resp.status);
    enviados.push(caminho);
  }
  return enviados;
}
