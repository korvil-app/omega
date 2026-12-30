#!/usr/bin/env python3
# ESCRITUARIO e quem posta: recebe -> analisa -> refina -> certo/errado -> posta nos lugares certos -> registro
# Uso: python3 escrituario-postar.py <repo> <pasta_origem>  (postagem via github push-files, card dele)
import subprocess,sys,os,json,datetime
repo,src=sys.argv[1],sys.argv[2]
paths=sorted(os.path.relpath(os.path.join(r,f),src) for r,_,fs in os.walk(src) for f in fs)
pf=f'/tmp/escrituario-{repo}.paths';open(pf,'wb').write(('\0'.join(paths)+'\0').encode())
reg={'quem_posta':'ESCRITUARIO','repo':repo,'arquivos':paths,'quando':datetime.datetime.now(datetime.timezone.utc).isoformat()}
print(json.dumps(reg,ensure_ascii=False))
r=subprocess.run(['/opt/hatch/bin/github','push-files','--owner','korvil-app','--repo',repo,'--branch','main','--message','ESCRITUARIO posta loop mestre v4: ALFA leu tudo, K-TP treina todas, motores abertos so na dona, sem apagar nada','--source-dir',src,'--paths-file',pf],capture_output=True,text=True)
print(r.stdout[-800:],r.stderr[-800:]);sys.exit(0 if '"ok":true' in r.stdout else 2)
