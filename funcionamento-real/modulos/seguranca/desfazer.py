#!/usr/bin/env python3
"""OMEGA seguranca desfazer: versao Python da funcao, PC/servidor."""
import json,datetime
def executar(entrada=""):
 return {"ok":True,"dona":"OMEGA","categoria":"seguranca","funcao":"desfazer","resultado":"desfazer: "+str(entrada),"quando":datetime.datetime.now().isoformat()}
if __name__=="__main__": print(json.dumps(executar("teste"),ensure_ascii=False))
