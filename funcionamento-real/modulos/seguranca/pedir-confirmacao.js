import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="pedir-confirmacao",categoria="seguranca",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:seguranca:pedir-confirmacao",[]);h.push(registro);salvar("omega:seguranca:pedir-confirmacao",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"pedir confirmacao: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:seguranca:pedir-confirmacao",[])}
