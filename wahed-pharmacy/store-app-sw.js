const CACHE = "wahed-store-app-v3";
const SHELL = [
  "./store.html",
  "./customer-store.webmanifest",
  "./customer-icon-192.png",
  "./customer-icon-512.png"
];

self.addEventListener("install", event => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE);
    await Promise.all(SHELL.map(async path => {
      try {
        const response = await fetch(path, { cache: "reload" });
        if (response.ok) await cache.put(path, response);
      } catch (_) {}
    }));
    await self.skipWaiting();
  })());
});

self.addEventListener("activate", event => {
  event.waitUntil((async () => {
    const keys = await caches.keys();
    await Promise.all(keys.filter(key => key.startsWith("wahed-store-app-") && key !== CACHE).map(key => caches.delete(key)));
    await self.clients.claim();
  })());
});

self.addEventListener("fetch", event => {
  const request = event.request;
  if (request.method !== "GET") return;
  const url = new URL(request.url);
  if (url.origin !== self.location.origin) return;

  if (request.mode === "navigate" && url.pathname.endsWith("/store.html")) {
    event.respondWith((async () => {
      try {
        const fresh = await fetch(request, { cache: "no-store" });
        if (fresh.ok) {
          const cache = await caches.open(CACHE);
          await cache.put("./store.html", fresh.clone());
        }
        return fresh;
      } catch (_) {
        const cache = await caches.open(CACHE);
        return await cache.match("./store.html") || new Response("ইন্টারনেট সংযোগ নেই। আবার চেষ্টা করুন।", {
          status: 503,
          headers: { "Content-Type": "text/plain; charset=utf-8" }
        });
      }
    })());
    return;
  }

  if (url.pathname.endsWith("/customer-store.webmanifest") || url.pathname.endsWith("/customer-icon-192.png") || url.pathname.endsWith("/customer-icon-512.png")) {
    event.respondWith((async () => {
      const cache = await caches.open(CACHE);
      try {
        const fresh = await fetch(request, { cache: "no-store" });
        if (fresh.ok) await cache.put(request, fresh.clone());
        return fresh;
      } catch (_) {
        return await cache.match(request) || new Response("", { status: 504 });
      }
    })());
  }
});
