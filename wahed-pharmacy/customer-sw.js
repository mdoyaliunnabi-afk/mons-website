const CACHE="wahed-customer-v1";
const FILES=["./customer.html","./customer.webmanifest","./icon.svg","./qr.html"];
self.addEventListener("install",event=>{event.waitUntil(caches.open(CACHE).then(c=>c.addAll(FILES)));self.skipWaiting()});
self.addEventListener("activate",event=>{event.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith("wahed-customer-")&&k!==CACHE).map(k=>caches.delete(k)))));self.clients.claim()});
self.addEventListener("fetch",event=>{if(event.request.method!=="GET")return;const u=new URL(event.request.url);if(u.origin!==self.location.origin)return;event.respondWith((async()=>{const cache=await caches.open(CACHE);try{const r=await fetch(event.request);if(r.ok)cache.put(event.request,r.clone());return r}catch(e){return await cache.match(event.request)||new Response("ইন্টারনেট সংযোগ নেই।",{status:503})}})())});
