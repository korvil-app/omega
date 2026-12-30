import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="executar-passos",categoria="executar",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:executar:executar-passos",[]);h.push(registro);salvar("omega:executar:executar-passos",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"executar passos: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:executar:executar-passos",[])}
