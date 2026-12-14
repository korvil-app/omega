// Ômega — visão pelo sistema K-O.R
async function abrirCamera(video){let s=await navigator.mediaDevices.getUserMedia({video:true});video.srcObject=s;return s}
