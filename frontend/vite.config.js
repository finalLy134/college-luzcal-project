import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";
import { createHash } from "node:crypto";
import process from "node:process";

function offlineShell() {
  return {
    name: "luzcal-offline-shell",
    apply: "build",
    enforce: "post",
    generateBundle(_, bundle) {
      const urls = [
        "/",
        ...Object.keys(bundle)
          .filter((p) => p.startsWith("assets/"))
          .map((p) => "/" + p),
      ];
      const version = createHash("sha256")
        .update(JSON.stringify(urls))
        .digest("hex")
        .slice(0, 16);
      this.emitFile({
        type: "asset",
        fileName: "sw.js",
        source: `
const cacheName='luzcal-shell-${version}';
const files=${JSON.stringify(urls)};
self.addEventListener('install',event=>event.waitUntil(caches.open(cacheName).then(cache=>cache.addAll(files))));
self.addEventListener('activate',event=>event.waitUntil((async()=>{
 for(const key of await caches.keys()) if(key.startsWith('luzcal-shell-') && key!==cacheName) await caches.delete(key);
 await self.clients.claim();
})()));
self.addEventListener('fetch',event=>{
 const req=event.request,url=new URL(req.url);
 if(req.method!=='GET'||url.origin!==location.origin||url.pathname.startsWith('/api/'))return;
 if(req.mode==='navigate')event.respondWith(fetch(req).catch(()=>caches.open(cacheName).then(c=>c.match('/'))));
 else if(files.includes(url.pathname))event.respondWith(caches.open(cacheName).then(async c=>(await c.match(url.pathname))||fetch(req)));
});
`,
      });
    },
  };
}
const target = process.env.LUZCAL_API_ORIGIN || "http://127.0.0.1:8080";
const proxy = { "/oauth2": target, "/login/oauth2": target, "/api": target };
export default defineConfig({
  plugins: [react(), offlineShell()],
  server: { proxy },
  preview: { proxy },
});
