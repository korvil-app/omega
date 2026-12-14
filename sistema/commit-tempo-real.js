/* KORVIL — commit em tempo real (S.O.K.)
   Enquanto usa qualquer app: salva no aparelho na hora e, com o GitHub conectado
   uma vez no painel do S.O.K. (token só neste aparelho), commita em tempo real
   no repositório da IA em sistema/estado/. Nunca apaga: cada commit é uma
   versão nova e dá pra desfazer pelo histórico do GitHub/painel. */
(function(){
 var repo=(location.pathname.split('/')[1]||'korvil-app');
 var fila={},timer=null,ultimo={};
 function token(){return localStorage.getItem('korvil-token')||localStorage.getItem('sok-token')||''}
 function b64(s){return btoa(unescape(encodeURIComponent(s)))}
 async function sha(path,t){try{var r=await fetch('https://api.github.com/repos/korvil-app/'+repo+'/contents/'+path,{headers:{Authorization:'Bearer '+t}});if(r.ok){var j=await r.json();return j.sha}}catch(e){}return null}
 async function commitar(path,conteudo,msg){var t=token();if(!t)return{ok:false,motivo:'sem-token'};
  var s=await sha(path,t);var body={message:msg||('KORVIL tempo real: '+path),content:b64(conteudo)};if(s)body.sha=s;
  var r=await fetch('https://api.github.com/repos/korvil-app/'+repo+'/contents/'+path,{method:'PUT',headers:{Authorization:'Bearer '+t,'Content-Type':'application/json'},body:JSON.stringify(body)});
  return{ok:r.ok,status:r.status}}
 function salvar(chave,dados){ /* auto-save imediato no aparelho + commit em tempo real */
  try{localStorage.setItem('korvil-estado-'+repo+'-'+chave,JSON.stringify(dados))}catch(e){}
  fila[chave]=dados;clearTimeout(timer);timer=setTimeout(async function(){
   for(var k in fila){var c=JSON.stringify({repo:repo,chave:k,atualizado:new Date().toISOString(),dados:fila[k]},null,2);
    if(ultimo[k]!==c){var r=await commitar('sistema/estado/'+k+'.json',c,'KORVIL tempo real: '+repo+' '+k);if(r.ok)ultimo[k]=c;}}
   fila={};},1500);}
 /* evolução automática: a cada 3 min registra o estado se algo mudou */
 setInterval(function(){var snap={};for(var i=0;i<localStorage.length;i++){var k=localStorage.key(i);if(k&&k.indexOf('korvil-')===0&&k.indexOf('token')<0)snap[k]=localStorage.getItem(k)}
  salvar('evolucao-3min',{quando:new Date().toISOString(),chaves:Object.keys(snap).length});},3*60*1000);
 window.KORVIL_COMMIT={repo:repo,salvar:salvar,commitar:commitar,conectado:function(){return !!token()}};
})();
