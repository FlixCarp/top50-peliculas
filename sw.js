// Guarda la web para usarla sin conexión. Con internet siempre pide la versión nueva.
const C='top50-v1',L=['./','manifest.webmanifest','icon-192.png','icon-512.png','big-shoulders-display-800.woff2','big-shoulders-display-900.woff2','figtree-400.woff2','figtree-600.woff2'];
self.addEventListener('install',e=>{e.waitUntil(caches.open(C).then(c=>c.addAll(L)));self.skipWaiting()});
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x.startsWith('top50-')&&x!==C).map(x=>caches.delete(x)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{const q=e.request;if(q.method!=='GET'||new URL(q.url).origin!==location.origin)return;
e.respondWith(fetch(q).then(r=>{if(r.ok){const k=r.clone();e.waitUntil(caches.open(C).then(c=>c.put(q.mode==='navigate'?'./':q,k)))}return r}).catch(()=>caches.match(q.mode==='navigate'?'./':q,{ignoreSearch:true})))});
