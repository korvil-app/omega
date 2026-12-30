import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="vigiar-evento",categoria="automacao",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:automacao:vigiar-evento",[]);h.push(registro);salvar("omega:automacao:vigiar-evento",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"vigiar evento: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:automacao:vigiar-evento",[])}
