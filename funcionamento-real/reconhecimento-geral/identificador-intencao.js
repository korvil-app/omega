import {MAPA} from "./mapa-geral.js";
function normalizar(t){return String(t||"").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g,"").replace(/[^a-z0-9 ]/g," ")}
export function reconhecerIdeia(texto){
  const t=" "+normalizar(texto)+" ";
  const pontos=MAPA.ias.map(ia=>{
    let p=0;const achadas=[];
    for(const kw of ia.palavrasChave){if(t.includes(normalizar(kw))){p+=kw.includes(" ")?3:2;achadas.push(kw)}}
    if(t.includes(normalizar(ia.nome))||t.includes(normalizar(ia.fala))){p+=5;achadas.push(ia.nome)}
    return {...ia,pontos:p,achadas};
  }).sort((a,b)=>b.pontos-a.pontos);
  const dona=pontos[0].pontos>0?pontos[0]:MAPA.ias.find(i=>i.id==="kai");
  const combinadas=pontos.filter(i=>i.pontos>0&&i.id!==dona.id).slice(0,4);
  return {ideia:texto,dona:{id:dona.id,nome:dona.nome,fala:dona.fala,repo:dona.repo,pagina:dona.pagina,funcao:dona.funcao,achadas:dona.achadas||[]},
    combinadas:combinadas.map(i=>({id:i.id,nome:i.nome,repo:i.repo,achadas:i.achadas})),
    fluxo:MAPA.fluxo,regras:MAPA.regras,promptMaster:MAPA.promptMaster,
    proximoPasso:"Kai entende e comanda, a IA dona executa na funcao dela, Forja constroi se precisar criar, Omega conclui, Alfa guarda e aprende."};
}
