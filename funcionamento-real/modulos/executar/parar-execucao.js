import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="parar-execucao",categoria="executar",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:executar:parar-execucao",[]);h.push(registro);salvar("omega:executar:parar-execucao",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"parar execucao: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:executar:parar-execucao",[])}
