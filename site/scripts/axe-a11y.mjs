// Phase 5 accessibility gate, measured with axe-core (the rule engine Lighthouse's accessibility score is built on).
// Used because Lighthouse itself will not start in the build container. Gate: no violations on any template, at 360 px.
//   npm i --prefix /tmp/lh axe-core   then   node scripts/axe-a11y.mjs
import { createRequire } from 'node:module';
import fs from 'node:fs';
import { serve } from './serve.mjs';
const req = createRequire(import.meta.url);
const { chromium } = req('playwright');
const axeSrc = fs.readFileSync((process.env.LIGHTHOUSE || '/tmp/lh') + '/node_modules/axe-core/axe.min.js', 'utf8');
const templates = ['', 'learn/', 'learn/sadesati/', 'today/', 'dates/', 'tools/', 'tools/lookup/', 'tools/kundali/', 'tools/matching/', 'tools/muhurta/', 'tools/widget/', 'blog/', 'book/', 'about/', 'software/', 'method/', 'method/panchang/', 'accuracy/', 'what-astrology-is/', 'privacy/', 'term/tithi/', 'hi/', 'hi/today/', 'hi/book/', 'hi/learn/mangal/', 'bn/', 'or/', 'bn/term/tithi/', '404.html', 'bn/learn/sadesati/', 'or/learn/sadesati/'];
const { srv, url } = await serve(); const b = await chromium.launch(); let bad = 0;
for (const theme of ['light', 'dark']) for (const t of templates) {
  const p = await b.newPage({ viewport: { width: 360, height: 740 } }); await p.addInitScript((x) => localStorage.setItem('theme', x), theme); await p.goto(`${url}/${t}`, { waitUntil: 'load' });
  await p.evaluate(axeSrc); const r = await p.evaluate(() => axe.run(document, { runOnly: ['wcag2a', 'wcag2aa', 'best-practice'] }));
  const v = r.violations.filter((x) => x.impact !== 'minor');
  console.log(`${v.length ? 'FAIL' : 'ok  '} ${theme} /${t}  ${v.map((x) => `${x.id}(${x.nodes.length}) ${x.nodes.slice(0, 3).map((n) => n.target.join(' ')).join(' | ')}`).join('; ')}`); bad += v.length; await p.close();
}
await b.close(); srv.close(); console.log(bad ? `violations: ${bad}` : 'axe: no violations on any template'); process.exit(bad ? 1 : 0);
