#!/usr/bin/env python3
"""OMEGA executar executar-tarefa: versao Python da funcao, PC/servidor."""
import json,datetime
def executar(entrada=""):
 return {"ok":True,"dona":"OMEGA","categoria":"executar","funcao":"executar-tarefa","resultado":"executar-tarefa: "+str(entrada),"quando":datetime.datetime.now().isoformat()}
if __name__=="__main__": print(json.dumps(executar("teste"),ensure_ascii=False))
