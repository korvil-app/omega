import {reconhecerIdeia} from "./identificador-intencao.js";
const casos=[["quero falar e ouvir sua voz","konversa"],["liga a camera da frente","kor"],["cria um app e instala","forja"],["treino do aluno no projeto transformacao","ktp"],["clona esse site do meu jeito","klone"],["compacta sem perder nada e guarda backup","alfa"]];
let ok=0;for(const [t,esperado] of casos){const r=reconhecerIdeia(t);const passou=r.dona.id===esperado;ok+=passou;console.log(passou?"OK":"FALHOU",t,"->",r.dona.nome)}
console.log(ok+"/"+casos.length);if(ok!==casos.length)process.exit(1);
