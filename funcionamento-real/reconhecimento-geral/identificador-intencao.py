import json, unicodedata, os
MAPA=json.load(open(os.path.join(os.path.dirname(__file__),"mapa-geral.json"),encoding="utf-8"))
def normalizar(t):
    t=unicodedata.normalize("NFD",str(t or "").lower())
    return "".join(c for c in t if unicodedata.category(c)!="Mn")
def reconhecer_ideia(texto):
    t=" "+normalizar(texto)+" "; pontos=[]
    for ia in MAPA["ias"]:
        p=0; achadas=[]
        for kw in ia["palavrasChave"]:
            if normalizar(kw) in t: p+=3 if " " in kw else 2; achadas.append(kw)
        if normalizar(ia["nome"]) in t or normalizar(ia["fala"]) in t: p+=5; achadas.append(ia["nome"])
        pontos.append((p,ia,achadas))
    pontos.sort(key=lambda x:-x[0])
    dona=pontos[0][1] if pontos[0][0]>0 else [i for i in MAPA["ias"] if i["id"]=="kai"][0]
    return {"ideia":texto,"dona":dona,"combinadas":[i for p,i,a in pontos if p>0 and i["id"]!=dona["id"]][:4],"fluxo":MAPA["fluxo"]}
if __name__=="__main__":
    import sys; print(json.dumps(reconhecer_ideia(" ".join(sys.argv[1:]) or "quero falar com a camera ligada"),ensure_ascii=False,indent=2))
