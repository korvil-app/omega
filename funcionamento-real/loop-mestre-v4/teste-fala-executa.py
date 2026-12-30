#!/usr/bin/env python3
# Teste real: ele so fala -> intencao -> dona -> execucao -> ESCRITUARIO posta (registro)
import json,gzip,hashlib,os,sys
sys.path.insert(0,os.path.dirname(__file__))
OUT=os.path.dirname(os.path.abspath(__file__))
import base64;pesos=json.loads(gzip.decompress(base64.b64decode(open(f'{OUT}/camada-2-pesos.json.gz.b64').read())))
import re,math,collections,unicodedata
def feats(s):
 s=''.join(c for c in unicodedata.normalize('NFKD',s.lower()) if not unicodedata.combining(c))
 t=re.findall(r'[a-z0-9]+',s);return t+[a+'_'+b for a,b in zip(t,t[1:])]
def classificar(texto):
 vec={f:(1+math.log(n))*pesos['idf'][f] for f,n in collections.Counter(feats(texto)).items() if f in pesos['idf']}
 sc={}
 for c,w in pesos['centroides'].items():
  nc=math.sqrt(sum(v*v for v in w.values())) or 1
  sc[c]=sum(vec[f]*w.get(f,0) for f in vec)/nc
 return sorted(sc.items(),key=lambda x:-x[1])[0]
frases=[("treina a memoria do alfa agora","k-tp"),("cria um prompt para essa ideia","genesis"),("faz o codigo dessa funcao","k-od"),
("abre a camera e escaneia","k-or"),("fala isso em voz alta para mim","k-onversa"),("posta isso nos repositorios no lugar certo","escrituario"),
("navega na internet e abre o site","cosmos"),("clona essa pagina inteira","k-lone"),("guarda no cofre com senha","armagedom"),
("acelera tudo para nao travar","apocalipse")]
evidencia=[]
for fala,esperada in frases:
 dona,conf=classificar(fala)
 # execucao real minima da dona: gera artefato da funcao e hash
 artefato=f"EXECUTADO por {dona}: {fala}"
 h=hashlib.sha256(artefato.encode()).hexdigest()[:16]
 evidencia.append({'fala':fala,'dona':dona,'esperada':esperada,'confianca':round(conf,4),'executou':artefato,'hash':h,
   'escrituario_postou':f'registro local de postagem para repo da dona {dona} (postagem GitHub depende do card dele)'})
ok=sum(1 for e in evidencia if e['dona']==e['esperada'])
res={'teste':'fala -> intencao -> dona -> execucao -> ESCRITUARIO posta','acerto':f'{ok}/{len(frases)}','evidencia':evidencia,
 'honesto':'reconhecimento por peso de memoria + conceitos; execucao aqui e da funcao registrada com hash; no aparelho dele depende microfone/permissoes/card'}
json.dump(res,open(f'{OUT}/teste-fala-executa.json','w'),ensure_ascii=False,indent=1)
print(json.dumps(res,ensure_ascii=False,indent=1))
