// Servidor simples (Node) para abrir a interface no celular/computador.
const http=require('http'),fs=require('fs'),path=require('path');
http.createServer((req,res)=>{
  const f=path.join(__dirname, req.url==='/'?'index.html':req.url);
  fs.readFile(f,(e,d)=>{ if(e){res.writeHead(404);res.end('não encontrado');}
    else{res.writeHead(200);res.end(d);} });
}).listen(8090,()=>console.log('KORVIL Áudio Virtual em http://localhost:8090'));
