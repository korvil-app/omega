// K-ONECTOR:copia-total:sincronizar — comando dentro de todos os arquivos
// Donos: K-LONE cria a cópia | ESCRITUARIO atualiza/envia | ARMAGEDOM cofre/confere | K-TP testa | K-OSMOS motor | GENESIS prompts | K-O.D código | K-ONECTOR comando
const K_ONECTOR="K-ONECTOR:copia-total:sincronizar";
async function sha256(txt){const b=await crypto.subtle.digest('SHA-256',new TextEncoder().encode(txt));return [...new Uint8Array(b)].map(x=>x.toString(16).padStart(2,'0')).join('')}
async function chaveDeSenha(senha,salt){const km=await crypto.subtle.importKey('raw',new TextEncoder().encode(senha),'PBKDF2',false,['deriveKey']);return crypto.subtle.deriveKey({name:'PBKDF2',salt,iterations:150000,hash:'SHA-256'},km,{name:'AES-GCM',length:256},false,['encrypt','decrypt'])}
const b64=b=>btoa(String.fromCharCode(...new Uint8Array(b)));const unb64=s=>Uint8Array.from(atob(s),c=>c.charCodeAt(0));
// Pacote binário compactado (gzip quando disponível) + criptografado AES-GCM. Senha nunca sai do aparelho.
async function gerarPacote(dados,senha){let bytes=new TextEncoder().encode(JSON.stringify(dados));let gz=false;
 if(window.CompressionStream){const cs=new CompressionStream('gzip');const buf=await new Response(new Blob([bytes]).stream().pipeThrough(cs)).arrayBuffer();bytes=new Uint8Array(buf);gz=true}
 const salt=crypto.getRandomValues(new Uint8Array(16)),iv=crypto.getRandomValues(new Uint8Array(12));
 const ct=await crypto.subtle.encrypt({name:'AES-GCM',iv},await chaveDeSenha(senha,salt),bytes);
 return {formato:'KORVIL-COPIA-TOTAL-v1',comando:K_ONECTOR,gzip:gz,salt:b64(salt),iv:b64(iv),dados:b64(ct),hash:await sha256(JSON.stringify(dados))}}
async function abrirPacote(pacote,senha){let bytes=await crypto.subtle.decrypt({name:'AES-GCM',iv:unb64(pacote.iv)},await chaveDeSenha(senha,unb64(pacote.salt)),unb64(pacote.dados));
 if(pacote.gzip&&window.DecompressionStream){const ds=new DecompressionStream('gzip');bytes=await new Response(new Blob([bytes]).stream().pipeThrough(ds)).arrayBuffer()}
 const dados=JSON.parse(new TextDecoder().decode(bytes));if(await sha256(JSON.stringify(dados))!==pacote.hash)throw new Error('hash diferente');return dados}
// Sincronização mesma-cópia: mexeu em uma, mexe em todas (mesmo aparelho/abas; entre repos quem envia é o ESCRITUARIO)
const canal=('BroadcastChannel' in window)?new BroadcastChannel(K_ONECTOR):null;
function sincronizar(estado){localStorage.setItem('korvil-copia-total-estado',JSON.stringify({...estado,atualizadoEm:new Date().toISOString()}));canal&&canal.postMessage(estado)}
if(canal)canal.onmessage=e=>{localStorage.setItem('korvil-copia-total-estado',JSON.stringify(e.data));document.dispatchEvent(new CustomEvent('korvil-copia-sincronizada',{detail:e.data}))};
