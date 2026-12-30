import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="automatizar-pc",categoria="automacao",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:automacao:automatizar-pc",[]);h.push(registro);salvar("omega:automacao:automatizar-pc",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"automatizar pc: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:automacao:automatizar-pc",[])}
