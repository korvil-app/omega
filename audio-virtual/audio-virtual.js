// KORVIL Áudio Virtual — módulo universal (navegador e Node).
// Um fone vira microfone, o outro vira saída de áudio.
const FONES = ["redmi","xiaomi","buds","maston","airpods","fone","headset","earbud","tws"];
function ehFone(nome){ return FONES.some(f => (nome||"").toLowerCase().includes(f)); }
function separarFuncoes(nomes){
  const fones = nomes.filter(ehFone);
  return { microfone: fones[0] || null, saidaAudio: fones[1] || null, encontrados: fones };
}
if (typeof module !== "undefined") module.exports = { ehFone, separarFuncoes };
