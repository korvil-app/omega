// Ômega — voz pelo sistema K-ONVERSA
function falar(t){let u=new SpeechSynthesisUtterance(t);u.lang='pt-BR';speechSynthesis.speak(u)}
function ouvir(cb){let SR=window.SpeechRecognition||window.webkitSpeechRecognition;if(!SR)return false;let r=new SR();r.lang='pt-BR';r.continuous=true;r.onresult=e=>cb(e.results[e.results.length-1][0].transcript);r.onend=()=>{try{r.start()}catch(e){}};r.start();return true}
