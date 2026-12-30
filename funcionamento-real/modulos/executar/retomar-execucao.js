import {salvar,ler,corrigirTexto,identificarArquivo} from "../../nucleo.js";
export const funcao="retomar-execucao",categoria="executar",dona="OMEGA";
export function executar(entrada=""){const texto=corrigirTexto(entrada);const registro={funcao,categoria,dona,entrada:texto,quando:new Date().toISOString(),arquivo:identificarArquivo(funcao+".txt",texto)};const h=ler("omega:executar:retomar-execucao",[]);h.push(registro);salvar("omega:executar:retomar-execucao",h.slice(-200));return{ok:true,dona,categoria,funcao,resultado:"retomar execucao: "+(texto||"pronto"),registro}}
export function historico(){return ler("omega:executar:retomar-execucao",[])}
