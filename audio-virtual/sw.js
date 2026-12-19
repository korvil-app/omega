self.addEventListener('install',e=>{e.waitUntil(caches.open('audio-virtual-v2').then(c=>c.addAll(['index.html','manifest.json','icon.svg'])));self.skipWaiting();});
self.addEventListener('fetch',e=>{e.respondWith(fetch(e.request).catch(()=>caches.match(e.request)));});
