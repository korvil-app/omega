import json, os
from identificador_intencao import reconhecer_ideia
ARQ=os.path.join(os.path.dirname(__file__),"memoria-ideias.jsonl")
def _gravar(item):
    with open(ARQ,"a",encoding="utf-8") as f: f.write(json.dumps(item,ensure_ascii=False)+"\n")
    return item
def registrar_ideia(texto,origem="korvil"):
    r=reconhecer_ideia(texto)
    return _gravar({"tipo":"ideia","texto":texto,"origem":origem,"dona":r["dona"]["id"]})
def registrar_correcao(texto,correcao):
    return _gravar({"tipo":"correcao","texto":texto,"correcao":correcao})
def consultar_memoria_antes(texto):
    itens=[]
    if os.path.exists(ARQ):
        itens=[json.loads(l) for l in open(ARQ,encoding="utf-8") if l.strip()]
    palavras=[p for p in texto.lower().split() if len(p)>3]
    return {"achados":[i for i in itens if any(p in json.dumps(i,ensure_ascii=False).lower() for p in palavras)][-20:],
            "reconhecimento":reconhecer_ideia(texto)}
