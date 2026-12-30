import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="guardar-no-alfa",categoria="concluir",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:concluir:guardar-no-alfa",[]);h.push(registro);salvar("omega:concluir:guardar-no-alfa",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"guardar no alfa: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:concluir:guardar-no-alfa",[])}
