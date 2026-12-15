// OMEGA - entrega e assistente pessoal. Sem voz, sem camera: so recebe eventos korvil:*.
(function(root){
"use strict";
function criarEstado(){return{entregas:[],artefatos:[]};}
function registrarEntrega(estado,e){
  if(!e||!e.titulo)throw new Error("entrega sem titulo");
  var item={id:e.id||("e"+(estado.entregas.length+1)),ia:e.ia||"desconhecida",titulo:String(e.titulo),
    detalhe:e.detalhe||"",quando:e.quando||new Date().toISOString(),origem:e.origem||"manual"};
  return{entregas:[item].concat(estado.entregas),artefatos:estado.artefatos.slice()};
}
function registrarArtefato(estado,a){
  if(!a||!a.titulo)throw new Error("artefato sem titulo");
  var item={id:a.id||("a"+(estado.artefatos.length+1)),ia:a.ia||"desconhecida",titulo:String(a.titulo),
    conteudo:a.conteudo||"",status:"pendente",quando:a.quando||new Date().toISOString()};
  return{entregas:estado.entregas.slice(),artefatos:[item].concat(estado.artefatos)};
}
function decidirArtefato(estado,id,decisao){
  if(decisao!=="aprovado"&&decisao!=="recusado")throw new Error("decisao invalida");
  var achou=false;
  var artefatos=estado.artefatos.map(function(a){if(a.id===id){achou=true;return Object.assign({},a,{status:decisao});}return a;});
  if(!achou)throw new Error("artefato nao encontrado");
  return{entregas:estado.entregas.slice(),artefatos:artefatos};
}
function filaPendentes(estado){return estado.artefatos.filter(function(a){return a.status==="pendente";});}
function resumoDia(estado,dia){
  var d=dia||new Date().toISOString().slice(0,10);
  var doDia=estado.entregas.filter(function(e){return String(e.quando).slice(0,10)===d;});
  var porIa={};doDia.forEach(function(e){porIa[e.ia]=(porIa[e.ia]||0)+1;});
  return{dia:d,totalEntregas:doDia.length,porIa:porIa,pendentes:filaPendentes(estado).length,
    aprovados:estado.artefatos.filter(function(a){return a.status==="aprovado";}).length,
    recusados:estado.artefatos.filter(function(a){return a.status==="recusado";}).length};
}
var api={criarEstado:criarEstado,registrarEntrega:registrarEntrega,registrarArtefato:registrarArtefato,
  decidirArtefato:decidirArtefato,filaPendentes:filaPendentes,resumoDia:resumoDia};
if(typeof module!=="undefined"&&module.exports)module.exports=api;
root.OmegaHub=api;
})(typeof window!=="undefined"?window:globalThis);
