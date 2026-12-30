import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="agendar-rotina",categoria="automacao",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:automacao:agendar-rotina",[]);h.push(registro);salvar("omega:automacao:agendar-rotina",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"agendar rotina: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:automacao:agendar-rotina",[])}
