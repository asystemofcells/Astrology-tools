// Minimal static server for dist/ (used by the checks). Usage: import { serve } from './serve.mjs'
import { createServer } from 'node:http';
import { readFile, stat } from 'node:fs/promises';
import { resolve, extname, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
const dist = resolve(dirname(fileURLToPath(import.meta.url)), '../dist');
const types = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.json': 'application/json', '.css': 'text/css', '.woff2': 'font/woff2', '.woff': 'font/woff', '.txt': 'text/plain', '.svg': 'image/svg+xml', '.xml': 'application/xml' };
export function serve(port = 0) {
  const srv = createServer(async (req, res) => {
    let p = decodeURIComponent(new URL(req.url, 'http://x').pathname); if (p.endsWith('/')) p += 'index.html';
    let f = resolve(dist, '.' + p);
    try { if ((await stat(f)).isDirectory()) f = resolve(f, 'index.html'); const b = await readFile(f); res.writeHead(200, { 'content-type': types[extname(f)] || 'application/octet-stream' }); res.end(b); }
    catch { res.writeHead(404, { 'content-type': 'text/html; charset=utf-8' }); res.end(await readFile(resolve(dist, '404.html')).catch(() => '<h1>404</h1>')); }
  });
  return new Promise((ok) => srv.listen(port, '127.0.0.1', () => ok({ srv, url: `http://127.0.0.1:${srv.address().port}` })));
}
if (process.argv[1] === fileURLToPath(import.meta.url)) { const { url } = await serve(4321); console.log(url); }
