import {corrigirTexto,identificarArquivo} from "./nucleo.js";
export function conferir(p){const ok=["MIT","Apache-2.0","BSD-2-Clause","BSD-3-Clause","MPL-2.0"].includes(p.licenca);return{...p,textoCorrigido:corrigirTexto(p.nome||""),arquivo:identificarArquivo(p.nome||"x"),okLicenca:ok,aprovado:ok&&!!p.url}}
