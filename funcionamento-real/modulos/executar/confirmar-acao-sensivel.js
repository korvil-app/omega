import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="confirmar-acao-sensivel",categoria="executar",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:executar:confirmar-acao-sensivel",[]);h.push(registro);salvar("omega:executar:confirmar-acao-sensivel",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"confirmar acao sensivel: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:executar:confirmar-acao-sensivel",[])}
