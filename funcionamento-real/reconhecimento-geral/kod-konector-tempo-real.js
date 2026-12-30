import {MAPA} from "./mapa-geral.js";
import {reconhecerIdeia} from "./identificador-intencao.js";
import {registrarIdeia,registrarCorrecao,consultarMemoriaAntes} from "./cerebro-aprendizado.js";
// Linguagem K-O.D + konector: todos dentro de todos, conectados, se conhecendo e se acompanhando.
export const COMANDOS_KOD={
  "K-reconhecer":t=>reconhecerIdeia(t),
  "K-registrar-ideia":t=>registrarIdeia(t),
  "K-corrigir":t=>{const p=String(t).split("=>");return registrarCorrecao((p[0]||"").trim(),(p[1]||"").trim())},
  "K-consultar-memoria":t=>consultarMemoriaAntes(t),
  "K-mapa":()=>({ias:MAPA.ias.map(i=>i.nome),fluxo:MAPA.fluxo,regras:MAPA.regras})
};
export function executarKod(linha){
  const partes=String(linha).trim().split(/\s+/);const cmd=partes[0];const texto=partes.slice(1).join(" ");
  const fn=COMANDOS_KOD[cmd];
  if(!fn)return {erro:"comando Kod nao reconhecido",comandos:Object.keys(COMANDOS_KOD)};
  const resultado=fn(texto);
  try{new BroadcastChannel("korvil-konector").postMessage({cmd,texto,quando:Date.now()})}catch(e){}
  return {cmd,resultado};
}
export async function acompanharTodos(){
  const resultados=await Promise.all(MAPA.ias.map(async ia=>{
    try{const r=await fetch(ia.pagina+"manifesto.json",{cache:"no-store"});
      return {id:ia.id,nome:ia.nome,online:r.ok,status:r.status}}
    catch(e){return {id:ia.id,nome:ia.nome,online:false,erro:String(e)}}
  }));
  return {quando:new Date().toISOString(),total:resultados.length,
    online:resultados.filter(r=>r.online).length,resultados,
    honesto:"acompanhamento por consulta ao manifesto de cada repo; tempo real continuo depende do app/servico rodando no aparelho"};
}
export function ouvirKonector(callback){
  try{const canal=new BroadcastChannel("korvil-konector");canal.onmessage=e=>callback(e.data);return canal}
  catch(e){return null}
}
