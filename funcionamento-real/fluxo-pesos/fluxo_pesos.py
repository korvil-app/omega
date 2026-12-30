#!/usr/bin/env python3
"""KORVIL - Fluxo automatico dos pesos (cerebro do Alfa evoluindo do que ja existe).

Nao comeca do zero: indexa tudo que ja tem nos 17 repositorios, gera dados de
treino para o K-TP, gera/atualiza pesos de memoria do Alfa e, com o uso, so
vai atualizando os pesos. Token so por variavel de ambiente no aparelho/PC,
nunca no codigo.
"""
import hashlib
import json
import math
import os
import re
import unicodedata
import urllib.request
from datetime import datetime, timezone

VERSAO = "2026-12-30.1"
OWNER = "korvil-app"
IAS = [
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
]
REPOS = [ia["id"] for ia in IAS]
SEQUENCIA = [
    "alfa guarda e lembra", "kai entende, decide e comanda", "kbd monta logica e codigo",
    "kor ve camera, tela e imagem", "konversa fala, ouve e traduz",
    "forja constroi e instala", "omega executa e conclui",
    "ktp treina todas", "alfa aprende e atualiza os pesos",
]
MENTALIDADE = [
    "um dono por funcao, sem duplicar funcao, todas funcionando ao mesmo tempo combinadas",
    "nunca apagar nem substituir versoes antigas; versao nova entra como arquivo novo",
    "baixar arquivo completo e copiar codigo completo sempre visiveis, nunca travado",
    "auto-save de tudo, sem botao de salvar",
    "chaves e tokens so no cofre do aparelho, nunca em codigo, repo, download ou copia",
    "nao mudar nada que KORVIL nao mandou mudar",
    "so chamar de real o que foi testado; teste no aparelho dele e a prova",
    "aprender com cada uso, ideia nova e correcao, atualizando indice, treino e pesos",
    "nomes falados sem ponto nem traco: Kai, KBD, KOR, Sok, Kod",
]
SISTEMA = ("Voce e o sistema KORVIL. Alfa guarda memoria e pesos, Kai entende e comanda, "
           "K-B.D logica e codigo, K-O.R visao, K-ONVERSA voz, Forja constroi, Omega executa, "
           "K-TP treina todas, S.O.K controla. Um dono por funcao, todas ao mesmo tempo combinadas. "
           "Nunca apagar antigo, baixar/copiar completo sempre, auto-save, chaves so no cofre do aparelho.")


def agora():
    return datetime.now(timezone.utc).isoformat()


def normalizar(texto):
    texto = unicodedata.normalize("NFD", str(texto or "").lower())
    return "".join(c for c in texto if not unicodedata.combining(c))


def ia_por_id(ident):
    for ia in IAS:
        if ia["id"] == ident:
            return ia
    return IAS[0]


def pontuar_ias(texto):
    t = " " + re.sub(r"[^a-z0-9]+", " ", normalizar(texto)) + " "
    ranking = []
    for ia in IAS:
        pontos = 0
        for palavra in ia.get("palavrasChave") or []:
            p = normalizar(palavra)
            if p and p in t:
                pontos += 3 if " " in p else 2
        if " " + normalizar(ia["fala"]) + " " in t:
            pontos += 4
        if " " + ia["id"] + " " in t:
            pontos += 4
        ranking.append({"id": ia["id"], "nome": ia["nome"], "pontos": pontos})
    return sorted(ranking, key=lambda r: -r["pontos"])


def dono_da_ideia(texto):
    ranking = pontuar_ias(texto)
    dona = ranking[0] if ranking[0]["pontos"] > 0 else {"id": "kai", "nome": "K-A.I", "pontos": 0}
    combinadas = [r["id"] for r in ranking if r["id"] != dona["id"] and r["pontos"] > 0]
    return {"dona": dona["id"], "combinadas": combinadas, "ranking": ranking}


def gerar_combinacoes(texto, limite=64):
    d = dono_da_ideia(texto)
    apoio = d["combinadas"] or [r for r in REPOS if r != d["dona"]]
    combinacoes = []
    for mascara in range(2 ** len(apoio)):
        if len(combinacoes) >= limite:
            break
        grupo = [d["dona"]] + [apoio[i] for i in range(len(apoio)) if mascara & (1 << i)]
        combinacoes.append(grupo)
    combinacoes.sort(key=len)
    return {"dona": d["dona"], "combinadas": d["combinadas"],
            "totalPossivel": 2 ** (len(REPOS) - 1),
            "mostradas": len(combinacoes), "combinacoes": combinacoes}


def extrair_funcoes(conteudo):
    achadas = []
    for padrao in (r"function\s+([A-Za-z_$][\w$]*)", r"class\s+([A-Za-z_$][\w$]*)",
                   r"(?:const|let|var)\s+([A-Za-z_$][\w$]*)\s*=\s*(?:async\s*)?\(",
                   r"^def\s+([A-Za-z_][\w]*)", r"^class\s+([A-Za-z_][\w]*)",
                   r"^#{1,3}\s+(.{3,80})$"):
        for nome in re.findall(padrao, str(conteudo or ""), flags=re.M):
            nome = nome.strip()
            if nome not in achadas:
                achadas.append(nome)
    return achadas[:200]


def classificar_arquivo(repo, caminho, conteudo=""):
    palpite = dono_da_ideia(re.sub(r"[/_.\-]+", " ", caminho) + " " + str(conteudo)[:2000])
    dona = palpite["dona"] if palpite["ranking"][0]["pontos"] > 0 else repo
    m = re.search(r"\.([a-z0-9]+)$", caminho, flags=re.I)
    extensao = m.group(1).lower() if m else ""
    if extensao in ("html", "htm"):
        tipo = "pagina"
    elif extensao in ("js", "mjs", "py", "ts", "css", "json", "yml", "yaml", "sh"):
        tipo = "codigo"
    elif extensao in ("md", "txt"):
        tipo = "documento"
    elif extensao in ("png", "jpg", "jpeg", "webp", "gif", "svg"):
        tipo = "imagem"
    elif extensao in ("mp4", "webm", "mp3", "wav"):
        tipo = "midia"
    else:
        tipo = "arquivo"
    return {"dona": dona, "combinadas": palpite["combinadas"], "tipo": tipo, "extensao": extensao}


def construir_indice(arvores, conteudos=None):
    conteudos = conteudos or {}
    arquivos, funcoes, criacoes, repos = [], [], [], {}
    for ia in IAS:
        itens = (arvores or {}).get(ia["id"]) or []
        total, total_bytes, pastas = 0, 0, {}
        for item in itens:
            if not item or not item.get("path"):
                continue
            caminho = item["path"]
            pasta = caminho.split("/")[0] if "/" in caminho else "(raiz)"
            pastas[pasta] = pastas.get(pasta, 0) + 1
            if item.get("type") == "tree":
                continue
            total += 1
            total_bytes += item.get("size") or 0
            conteudo = conteudos.get(ia["id"] + "/" + caminho, "")
            classe = classificar_arquivo(ia["id"], caminho, conteudo)
            arquivos.append({
                "repo": ia["id"], "caminho": caminho, "tamanho": item.get("size") or 0,
                "sha": item.get("sha"), "dona": classe["dona"],
                "combinadas": classe["combinadas"], "tipo": classe["tipo"],
                "extensao": classe["extensao"], "conteudoLido": bool(conteudo),
            })
            if conteudo:
                for nome in extrair_funcoes(conteudo):
                    funcoes.append({"nome": nome, "repo": ia["id"],
                                    "caminho": caminho, "dona": classe["dona"]})
        for criacao in ia.get("criacoes") or []:
            criacoes.append({"repo": ia["id"], "dona": ia["id"], "caminho": criacao})
        repos[ia["id"]] = {"ia": ia["nome"], "funcao": ia["funcao"], "arquivos": total,
                           "bytes": total_bytes, "pastas": pastas,
                           "criacoes": ia.get("criacoes") or []}
    return {
        "versao": VERSAO, "geradoEm": agora(), "sequencia": SEQUENCIA,
        "mentalidade": MENTALIDADE, "repos": repos, "arquivos": arquivos,
        "funcoes": funcoes, "criacoes": criacoes,
        "resumo": {"repositorios": len(IAS), "arquivos": len(arquivos),
                   "funcoes": len(funcoes), "criacoes": len(criacoes),
                   "conteudosLidos": sum(1 for a in arquivos if a["conteudoLido"])},
    }


def _exemplo(pergunta, resposta, meta):
    return {"messages": [{"role": "system", "content": SISTEMA},
                         {"role": "user", "content": pergunta},
                         {"role": "assistant", "content": resposta}],
            "meta": meta or {}}


def gerar_treino(indice, eventos=None):
    exemplos, vistos = [], set()

    def adicionar(ex):
        chave = ex["messages"][1]["content"] + "|" + ex["messages"][2]["content"]
        if chave not in vistos:
            vistos.add(chave)
            exemplos.append(ex)

    for ia in IAS:
        adicionar(_exemplo(
            "Qual e a funcao de " + ia["nome"] + " no KORVIL?",
            ia["nome"] + " (" + ia["fala"] + "): " + ia["funcao"] + ". Faz: " + ia["faz"] +
            ". Repositorio: korvil-app/" + ia["id"] + ".",
            {"tipo": "funcao-ia", "ia": ia["id"]}))
        for palavra in ia.get("palavrasChave") or []:
            adicionar(_exemplo(
                "KORVIL pediu algo de " + palavra + ". Qual IA e dona e quem combina?",
                "Dona: " + ia["nome"] + " (" + ia["fala"] + "), porque " + ia["funcao"] +
                ". As outras combinam ao mesmo tempo sem duplicar a funcao dela.",
                {"tipo": "ideia-dona", "ia": ia["id"], "palavra": palavra}))
        for criacao in ia.get("criacoes") or []:
            adicionar(_exemplo(
                "Onde fica " + criacao + " e de quem e?",
                "Fica em korvil-app/" + ia["id"] + "/" + criacao + ", da IA " + ia["nome"] +
                " (" + ia["funcao"] + ").",
                {"tipo": "criacao", "ia": ia["id"]}))
    for arq in (indice or {}).get("arquivos") or []:
        ia = ia_por_id(arq["dona"])
        combina = ""
        if arq["combinadas"]:
            combina = ", combinando com " + ", ".join(ia_por_id(c)["nome"] for c in arq["combinadas"])
        adicionar(_exemplo(
            "O que e o arquivo " + arq["caminho"] + " do repositorio " + arq["repo"] + "?",
            "E um " + arq["tipo"] + " de korvil-app/" + arq["repo"] + ", dona " + ia["nome"] +
            " (" + ia["funcao"] + ")" + combina +
            ". Nao apagar nem substituir; versao nova entra como arquivo novo.",
            {"tipo": "arquivo", "repo": arq["repo"], "caminho": arq["caminho"], "dona": arq["dona"]}))
    for fn in (indice or {}).get("funcoes") or []:
        adicionar(_exemplo(
            "Onde esta a funcao " + fn["nome"] + "?",
            "Em korvil-app/" + fn["repo"] + "/" + fn["caminho"] +
            ", dona " + ia_por_id(fn["dona"])["nome"] + ".",
            {"tipo": "funcao", "repo": fn["repo"], "caminho": fn["caminho"]}))
    for ev in eventos or []:
        if ev.get("tipo") == "correcao" and ev.get("texto"):
            adicionar(_exemplo(
                "Correcao de KORVIL: " + (ev.get("antes") or ev["texto"]),
                "Regra aprendida: " + ev["texto"] +
                ". Guardar no Alfa, atualizar pesos e nao repetir o erro.",
                {"tipo": "correcao-regra", "ia": ev.get("ia") or dono_da_ideia(ev["texto"])["dona"]}))
        elif ev.get("texto"):
            d = dono_da_ideia(ev["texto"])
            combina = ""
            if d["combinadas"]:
                combina = ", combinando com " + ", ".join(ia_por_id(c)["nome"] for c in d["combinadas"])
            fim = (". Funcionou; registrar no Alfa e reforcar os pesos." if ev.get("sucesso")
                   else ". Registrar no Alfa e aprender.")
            adicionar(_exemplo(
                ev["texto"],
                "Entendido. Dona: " + ia_por_id(d["dona"])["nome"] + combina + fim,
                {"tipo": "uso-" + (ev.get("tipo") or "ideia"), "ia": d["dona"],
                 "sucesso": bool(ev.get("sucesso"))}))
    return exemplos


def treino_para_jsonl(exemplos):
    return "".join(json.dumps(e, ensure_ascii=False) + "\n" for e in exemplos)


def gerar_pesos_memoria(indice, eventos=None, anterior=None):
    eventos = eventos or []
    associacoes, importancia, correcoes = {}, {}, []

    def somar(a, b, v):
        associacoes.setdefault(a, {})[b] = associacoes.setdefault(a, {}).get(b, 0) + v

    for ia in IAS:
        somar("ia:" + ia["id"], "repo:" + ia["id"], 10)
    for arq in (indice or {}).get("arquivos") or []:
        somar("repo:" + arq["repo"], "ia:" + arq["dona"], 2)
        somar("ia:" + arq["dona"], "arquivo:" + arq["repo"] + "/" + arq["caminho"], 1)
        for c in arq["combinadas"]:
            somar("ia:" + arq["dona"], "ia:" + c, 1)
        profundidade = len(arq["caminho"].split("/"))
        importancia[arq["repo"] + "/" + arq["caminho"]] = round(
            (2 if arq["dona"] == arq["repo"] else 1) + (1 if arq["conteudoLido"] else 0) +
            min(2, math.log10((arq["tamanho"] or 0) + 10)) +
            max(0, 1.5 - profundidade * 0.2), 3)
    for ev in eventos:
        if not ev.get("texto"):
            continue
        d = dono_da_ideia(ev["texto"])
        reforco = 8 if ev.get("tipo") == "correcao" else 5 if ev.get("sucesso") else 3
        somar("ideia:" + normalizar(ev["texto"])[:80], "ia:" + d["dona"], reforco)
        for c in d["combinadas"]:
            somar("ia:" + d["dona"], "ia:" + c, reforco / 2)
        if ev.get("tipo") == "correcao":
            correcoes.append({"regra": ev["texto"], "ia": d["dona"], "quando": ev.get("quando")})
    if anterior and anterior.get("associacoesBrutas"):
        for a, destinos in anterior["associacoesBrutas"].items():
            for b, v in destinos.items():
                somar(a, b, v * 0.98)
    maximo = max([v for destinos in associacoes.values() for v in destinos.values()] or [0])
    pesos = {a: {b: (round(v / maximo, 4) if maximo else 0) for b, v in destinos.items()}
             for a, destinos in associacoes.items()}
    resultado = {
        "tipo": "pesos-memoria-alfa",
        "versao": ((anterior or {}).get("versao") or 0) + 1,
        "geradoEm": agora(), "sequencia": SEQUENCIA, "mentalidade": MENTALIDADE,
        "resumoIndice": (indice or {}).get("resumo"),
        "eventosAprendidos": len(eventos), "correcoes": correcoes,
        "associacoesBrutas": associacoes, "pesos": pesos,
        "importanciaArquivos": importancia, "hash": None,
        "nota": ("Pesos de memoria gerados do que ja tem nos repositorios e do uso. "
                 "Pesos neurais: adaptador LoRA/QLoRA gerado por treino-lora.py "
                 "no PC/Actions sobre o modelo base."),
    }
    resultado["hash"] = hashlib.sha256(
        json.dumps({**resultado, "hash": None}, ensure_ascii=False, sort_keys=True)
        .encode("utf-8")).hexdigest()
    return resultado


def atualizar_com_uso(estado, evento):
    estado = estado or {}
    eventos = list(estado.get("eventos") or [])
    eventos.append({**evento, "quando": evento.get("quando") or agora()})
    indice = estado.get("indice") or construir_indice({})
    return {"indice": indice, "eventos": eventos,
            "treino": gerar_treino(indice, eventos),
            "pesos": gerar_pesos_memoria(indice, eventos, estado.get("pesos")),
            "atualizadoEm": agora()}


def _get_json(url, token=""):
    req = urllib.request.Request(url, headers={
        "Accept": "application/vnd.github+json",
        "User-Agent": "korvil-fluxo-pesos",
        **({"Authorization": "Bearer " + token} if token else {}),
    })
    with urllib.request.urlopen(req, timeout=60) as resp:
        return json.loads(resp.read().decode("utf-8"))


def _get_texto(url, token=""):
    req = urllib.request.Request(url, headers={
        "User-Agent": "korvil-fluxo-pesos",
        **({"Authorization": "Bearer " + token} if token else {}),
    })
    with urllib.request.urlopen(req, timeout=60) as resp:
        return resp.read().decode("utf-8", "replace")


EXT_TEXTO = re.compile(r"\.(html?|js|mjs|py|md|txt|json|css|yml|yaml)$", re.I)


def indexar_repositorios(token="", limite_conteudo=120, ler_conteudo=True):
    token = token or os.environ.get("GITHUB_TOKEN", "")
    arvores, conteudos, avisos = {}, {}, []
    for ia in IAS:
        try:
            dados = _get_json("https://api.github.com/repos/%s/%s/git/trees/main?recursive=1"
                              % (OWNER, ia["id"]), token)
        except Exception as erro:  # repo inacessivel nao para os outros
            avisos.append("%s: %s" % (ia["id"], erro))
            arvores[ia["id"]] = []
            continue
        if dados.get("truncated"):
            avisos.append(ia["id"] + ": arvore truncada pela API, indice parcial deste repo")
        arvores[ia["id"]] = dados.get("tree") or []
        if ler_conteudo and limite_conteudo > 0:
            candidatos = [i for i in arvores[ia["id"]]
                          if i.get("type") == "blob" and EXT_TEXTO.search(i["path"])
                          and (i.get("size") or 0) <= 65536]
            candidatos.sort(key=lambda i: ("funcionamento-real" not in i["path"], len(i["path"])))
            for item in candidatos[:limite_conteudo]:
                try:
                    conteudos[ia["id"] + "/" + item["path"]] = _get_texto(
                        "https://raw.githubusercontent.com/%s/%s/main/%s"
                        % (OWNER, ia["id"], item["path"]), token)
                except Exception:
                    pass
    indice = construir_indice(arvores, conteudos)
    indice["avisos"] = avisos
    return indice


def fluxo_completo(token="", limite_conteudo=120, eventos=None, pesos_anteriores=None):
    indice = indexar_repositorios(token=token, limite_conteudo=limite_conteudo)
    treino = gerar_treino(indice, eventos or [])
    pesos = gerar_pesos_memoria(indice, eventos or [], pesos_anteriores)
    return {"indice": indice, "treino": treino, "pesos": pesos}


if __name__ == "__main__":
    resultado = fluxo_completo()
    print(json.dumps(resultado["indice"]["resumo"], ensure_ascii=False))
    print("exemplos de treino:", len(resultado["treino"]))
    print("pesos versao:", resultado["pesos"]["versao"], "hash:", resultado["pesos"]["hash"])
