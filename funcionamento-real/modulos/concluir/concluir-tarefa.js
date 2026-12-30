import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="concluir-tarefa",categoria="concluir",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:concluir:concluir-tarefa",[]);h.push(registro);salvar("omega:concluir:concluir-tarefa",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"concluir tarefa: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:concluir:concluir-tarefa",[])}
