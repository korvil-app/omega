#!/usr/bin/env python3
import json,urllib.request,urllib.parse,os
OK={"MIT","Apache-2.0","BSD-2-Clause","BSD-3-Clause","MPL-2.0"}
def buscar(q):
 url="https://api.github.com/search/repositories?q="+urllib.parse.quote(q+" stars:>100")+"&sort=stars&per_page=10"
 req=urllib.request.Request(url,headers={"Accept":"application/vnd.github+json","User-Agent":"KORVIL"})
 d=json.load(urllib.request.urlopen(req,timeout=30))
 return [{"nome":x["full_name"],"url":x["html_url"],"licenca":(x.get("license") or {}).get("spdx_id")} for x in d["items"] if (x.get("license") or {}).get("spdx_id") in OK]
if __name__=="__main__":
 p=buscar("executar e concluir");os.makedirs("propostas",exist_ok=True);open("propostas/propostas.json","w").write(json.dumps(p,ensure_ascii=False,indent=2));print(len(p))
