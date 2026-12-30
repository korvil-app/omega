import {reconhecerIdeia} from "./identificador-intencao.js";
const CHAVE="korvil:cerebro-alfa:memoria";
function ler(){try{return JSON.parse(localStorage.getItem(CHAVE)||"[]")}catch(e){return[]}}
function gravar(m){try{localStorage.setItem(CHAVE,JSON.stringify(m))}catch(e){}return m}
export function registrarIdeia(texto,origem="korvil"){
  const r=reconhecerIdeia(texto);const m=ler();
  const item={tipo:"ideia",texto,origem,dona:r.dona.id,combinadas:r.combinadas.map(i=>i.id),quando:new Date().toISOString()};
  m.push(item);gravar(m);
  return {...item,totalMemoria:m.length,destino:"korvil-app/alfa cerebro/memoria"};
}
export function registrarCorrecao(texto,correcao){
  const m=ler();const item={tipo:"correcao",texto,correcao,quando:new Date().toISOString()};
  m.push(item);gravar(m);
  return {...item,totalMemoria:m.length,uso:"correcao vira exemplo de treino do K-TP para o cerebro do Alfa"};
}
export function consultarMemoriaAntes(texto){
  const palavras=String(texto).toLowerCase().split(/\W+/).filter(p=>p.length>3);
  const achados=ler().filter(i=>palavras.some(p=>JSON.stringify(i).toLowerCase().includes(p)));
  return {consultarAntesDeResponderOuCriar:true,achados:achados.slice(-20),reconhecimento:reconhecerIdeia(texto),
    regra:"memoria consultada antes de responder ou criar; ideia nova e correcao entram e o cerebro entende mais o que KORVIL quer"};
}
export function exportarMemoria(){return JSON.stringify({destino:"korvil-app/alfa cerebro/memoria",itens:ler()},null,2)}
