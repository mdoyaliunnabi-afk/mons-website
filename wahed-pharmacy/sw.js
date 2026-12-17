const CACHE="wahed-pos-v153-persist-sales-cart-cart-icons-single-cart-outside-menu-sales-delete-scroll";
const FILES=["./","./manifest.webmanifest","./icon.svg"];

self.addEventListener("install",event=>{
  event.waitUntil(caches.open(CACHE).then(cache=>cache.addAll(FILES)));
  self.skipWaiting();
});

self.addEventListener("activate",event=>{
  event.waitUntil(
    caches.keys().then(keys=>Promise.all(
      keys.filter(k=>k.startsWith("wahed-pos-")&&k!==CACHE).map(k=>caches.delete(k))
    ))
  );
  self.clients.claim();
});

self.addEventListener("fetch",event=>{
  const request=event.request;
  if(request.method!=="GET")return;
  const url=new URL(request.url);
  if(url.origin!==self.location.origin)return;

  const isPage=request.mode==="navigate" ||
    url.pathname.endsWith("/index.html") ||
    url.pathname.endsWith("/wahed-pharmacy/");

  if(isPage){
    event.respondWith((async()=>{
      const cache=await caches.open(CACHE);
      /* Prefer the newest app shell; use cache only when offline. */
      try{
        const response=await fetch(request,{cache:"no-store"});
        if(response && response.ok){event.waitUntil(cache.put(request,response.clone()));return response;}
      }catch(e){}
      const cached=await cache.match(request) || await cache.match("./");
      if(cached)return cached;
      return new Response("অ্যাপ লোড করা যাচ্ছে না। Internet সংযোগ পরীক্ষা করে Refresh করুন।",{status:503,headers:{"Content-Type":"text/plain; charset=utf-8"}});
    })());
    return;
  }

  event.respondWith((async()=>{
    const cached=await caches.match(request);
    if(cached)return cached;
    const response=await fetch(request);
    if(response.ok){
      const copy=response.clone();
      event.waitUntil(caches.open(CACHE).then(cache=>cache.put(request,copy)));
    }
    return response;
  })());
});
