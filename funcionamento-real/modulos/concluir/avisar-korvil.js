import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="avisar-korvil",categoria="concluir",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:concluir:avisar-korvil",[]);h.push(registro);salvar("omega:concluir:avisar-korvil",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"avisar korvil: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:concluir:avisar-korvil",[])}
