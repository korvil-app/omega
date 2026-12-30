// K-ONECTOR:copia-total:sincronizar — K-TP testa, ARMAGEDOM confere, motor do K-OSMOS, ESCRITUARIO dispara ao enviar. Não apaga nada.
async function testeAutomatico(mapa){const r=[];const ok=(n,v)=>r.push({teste:n,ok:!!v});
 ok('27 itens, K-OSMOS último',mapa.itens.length===27&&mapa.itens[26].nome==='K-OSMOS');
 ok('sem duplicados',new Set(mapa.itens.map(i=>i.nome)).size===27);
 ok('donos certos',mapa.donos.teste.includes('K-TP')&&mapa.donos.copia.includes('K-LONE'));
 const pacote=await gerarPacote({mapa},'senha-de-teste-local');const aberto=await abrirPacote(pacote,'senha-de-teste-local');
 ok('pacote criptografado abre e restaura igual',aberto.mapa.versao===mapa.versao);
 ok('comando K-ONECTOR',pacote.comando===K_ONECTOR);
 return {passou:r.every(x=>x.ok),resultados:r}}
