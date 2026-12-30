import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="executar-tarefa",categoria="executar",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:executar:executar-tarefa",[]);h.push(registro);salvar("omega:executar:executar-tarefa",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"executar tarefa: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:executar:executar-tarefa",[])}
