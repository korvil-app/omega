import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="desfazer",categoria="seguranca",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:seguranca:desfazer",[]);h.push(registro);salvar("omega:seguranca:desfazer",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"desfazer: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:seguranca:desfazer",[])}
