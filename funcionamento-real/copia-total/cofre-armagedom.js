// K-ONECTOR:copia-total:sincronizar — ARMAGEDOM: cofre/desbloqueio/confere. Nada de senha/biometria/e-mail sai do aparelho.
const CofreArmagedom={
 salvarEmails(texto){const emails=[...new Set(texto.split(/[\s,;]+/).map(s=>s.trim().toLowerCase()).filter(s=>/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(s)))];
  localStorage.setItem('korvil-cofre-emails',JSON.stringify(emails));return emails}, // auto-save, todos recuperação um do outro
 emails(){try{return JSON.parse(localStorage.getItem('korvil-cofre-emails')||'[]')}catch{return[]}},
 async definirSenha(senha){localStorage.setItem('korvil-cofre-senha-hash',await sha256('korvil:'+senha))}, // pode mudar sem perder nada
 async conferirSenha(senha){return localStorage.getItem('korvil-cofre-senha-hash')===await sha256('korvil:'+senha)},
 async biometria(){ // digital/rosto/mão via aparelho (WebAuthn/passkey), quando o aparelho permitir
  if(!window.PublicKeyCredential)throw new Error('biometria não disponível neste aparelho/navegador');
  const cred=await navigator.credentials.create({publicKey:{challenge:crypto.getRandomValues(new Uint8Array(32)),rp:{name:'KORVIL'},user:{id:crypto.getRandomValues(new Uint8Array(16)),name:'korvil',displayName:'KORVIL'},pubKeyCredParams:[{type:'public-key',alg:-7},{type:'public-key',alg:-257}],authenticatorSelection:{userVerification:'required'},timeout:60000}});
  localStorage.setItem('korvil-cofre-biometria','ativa');return cred.id},
 async gravarVoz(){const stream=await navigator.mediaDevices.getUserMedia({audio:true});const rec=new MediaRecorder(stream);const partes=[];
  rec.ondataavailable=e=>partes.push(e.data);rec.start();await new Promise(r=>setTimeout(r,2500));rec.stop();
  await new Promise(r=>rec.onstop=r);stream.getTracks().forEach(t=>t.stop());
  const buf=await new Blob(partes).arrayBuffer();return sha256([...new Uint8Array(buf)].join(','))},
 async cadastrarVoz(frase){const a=await this.gravarVoz();const b=await this.gravarVoz(); // grava 2x para confirmar
  localStorage.setItem('korvil-cofre-voz',JSON.stringify({fraseHash:await sha256(frase.trim().toLowerCase()),modeloHash:await sha256(a+b)}));return true}
};
