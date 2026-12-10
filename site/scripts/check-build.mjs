// Phase 5 gate checks on the built site (dist/). Run after `npm run build`: node scripts/check-build.mjs
//  1. no horizontal scroll at 360 px on every template, in all four languages
//  2. all four languages render (html lang, non-empty h1, expected script in the page)
//  3. dates match /fixtures: the Panchang tool, run in a browser for fixture records, shows the fixture's tithi, nakshatra, sunrise and sunset
//  4. every redirect in redirects/old-urls.csv points at a page that exists
//  5. no request leaves the site (no third-party hosts) on any page
import { createRequire } from 'node:module';
const { chromium } = createRequire(import.meta.url)('playwright');
import { readFileSync, existsSync } from 'node:fs';
import { resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
import { serve } from './serve.mjs';
const here = dirname(fileURLToPath(import.meta.url)), dist = resolve(here, '../dist');
if (!existsSync(resolve(dist, 'index.html'))) { console.error('dist/ is missing: run npm run build'); process.exit(1); }
const { srv, url } = await serve(); const fails = [];
const browser = await chromium.launch(); const ctx = await browser.newContext({ viewport: { width: 360, height: 800 } });
const foreign = new Set(); ctx.on('request', (r) => { const u = new URL(r.url()); if (u.origin !== url && u.protocol.startsWith('http')) foreign.add(u.host); });
const templates = ['', 'learn/', 'learn/sadesati/', 'today/', 'dates/', 'tools/', 'tools/lookup/', 'tools/birth/', 'tools/kundali/', 'tools/matching/', 'tools/muhurta/', 'tools/tithi/', 'tools/pitru/', 'tools/sade/', 'tools/rahukaal/', 'tools/eclipse/', 'tools/widget/', 'book/', 'about/', 'software/', 'method/', 'method/panchang/', 'accuracy/', 'what-astrology-is/', 'term/tithi/'];
const prefix = { en: '', hi: 'hi/', bn: 'bn/', or: 'or/' };
let n = 0;
for (const [lang, pre] of Object.entries(prefix)) for (const t of templates) {
  const page = await ctx.newPage(); const errors = []; page.on('pageerror', (e) => errors.push(String(e))); page.on('console', (m) => { if (m.type() === 'error') errors.push(m.text()); });
  const res = await page.goto(`${url}/${pre}${t}`, { waitUntil: 'networkidle' }); n++;
  const id = `${lang}/${t}`;
  if (!res || res.status() !== 200) { fails.push(`${id}: status ${res && res.status()}`); await page.close(); continue; }
  const m = await page.evaluate(() => ({ sw: document.documentElement.scrollWidth, cw: document.documentElement.clientWidth, lang: document.documentElement.lang, h1: (document.querySelector('h1') || {}).textContent || '' }));
  if (m.sw > m.cw + 1) fails.push(`${id}: horizontal scroll ${m.sw} > ${m.cw}`);
  if (m.lang !== lang) fails.push(`${id}: html lang ${m.lang}`);
  if (!m.h1.trim()) fails.push(`${id}: empty h1`);
  for (const e of errors) fails.push(`${id}: console ${e.slice(0, 160)}`);
  await page.close();
}
console.log(`checked ${n} pages at 360 px (4 languages x ${templates.length} templates)`);

// 3. dates against fixtures, in the browser, through the Panchang tool
const fx = JSON.parse(readFileSync(resolve(here, '../../fixtures/panchang.json'), 'utf8')).records;
const sample = fx.filter((r) => r.city === 'Indore').slice(0, 8).concat(fx.filter((r) => r.city === 'Houston').slice(0, 4));
const page = await ctx.newPage(); await page.goto(`${url}/today/`, { waitUntil: 'networkidle' });
for (const r of sample) {
  const out = await page.evaluate(([y, m, d, lat, lon, tz, city]) => JSON.parse(ShashwataEngine.panchang(y, m, d, lat, lon, tz, city)), [...r.date.split('-').map(Number), r.lat, r.lon, r.tz, r.city]);
  const mins = (a, b) => Math.abs(a - b) / 60000;
  if (mins(out.sunrise.ms, Date.parse(r.sunrise)) > 1 || mins(out.sunset.ms, Date.parse(r.sunset)) > 1) fails.push(`dates ${r.city} ${r.date}: sunrise or sunset differs from fixture`);
  const tOk = out.tithi.num === r.tithi.num || mins(out.sunrise.ms, Date.parse(r.tithi.end)) < 2, nOk = out.nakshatra.idx === r.nakshatra.idx || mins(out.sunrise.ms, Date.parse(r.nakshatra.end)) < 2;
  if (!tOk || !nOk) fails.push(`dates ${r.city} ${r.date}: tithi or nakshatra differs from fixture`);
}
// the visible page shows the same numbers: select the date for one Indore fixture record and read the table
{
  const r = sample[0]; await page.fill('#p-date', r.date); await page.selectOption('#p-city', 'indore');
  await page.waitForTimeout(300); const text = await page.locator('#tool').innerText();
  // the page truncates to the minute; the fixture is within 1 minute (tolerances.md), so the neighbouring minute is accepted
  const hhmm = (iso, k) => { const d = new Date(Date.parse(iso) + 330 * 60000 + k * 60000); return `${String(d.getUTCHours()).padStart(2, '0')}:${String(d.getUTCMinutes()).padStart(2, '0')}`; };
  const shows = (iso) => [-1, 0, 1].some((k) => text.includes(hhmm(iso, k)));
  if (!shows(r.sunrise) || !shows(r.sunset)) fails.push(`visible Panchang for ${r.date} does not show fixture sunrise ${hhmm(r.sunrise, 0)} and sunset ${hhmm(r.sunset, 0)}`);
}
console.log(`dates: ${sample.length} fixture records and one visible page match`);

// every tool page produces output without errors
for (const t of ['tools/birth/', 'tools/kundali/', 'tools/matching/', 'tools/muhurta/', 'tools/tithi/', 'tools/pitru/', 'tools/sade/', 'tools/rahukaal/', 'tools/eclipse/', 'tools/lookup/', 'dates/']) {
  const p = await ctx.newPage(); const errs = []; p.on('pageerror', (e) => errs.push(String(e))); await p.goto(`${url}/${t}`, { waitUntil: 'networkidle' });
  if (t === 'tools/birth/' || t === 'tools/kundali/') { await p.fill('#' + (t.includes('birth') ? 'b' : 'k') + '-date', '1993-07-14'); await p.click('button.btn'); await p.waitForTimeout(500); }
  if (t === 'tools/matching/') { await p.fill('#mb-date', '1990-03-05'); await p.fill('#mg-date', '1992-11-20'); await p.click('button.btn'); await p.waitForTimeout(800); }
  if (t === 'tools/tithi/') { await p.fill('#t-date', '1990-03-05'); await p.click('button.btn'); await p.waitForTimeout(500); }
  if (t === 'tools/lookup/') { await p.fill('#q', 'sade satti'); await p.waitForTimeout(500); }
  const len = (await p.locator('#tool').innerText()).length; if (len < 120 || errs.length) fails.push(`tool ${t}: output ${len} chars, errors ${errs.join('; ').slice(0, 200)}`);
  await p.close();
}
console.log('tool pages produce output');
// lookup finds the right entry
{ const p = await ctx.newPage(); await p.goto(`${url}/tools/lookup/`, { waitUntil: 'networkidle' });
  for (const [q, href] of [['sade satti', '/learn/sadesati/'], ['मांगलिक', '/learn/mangal/'], ['kal sarp', '/learn/kaalsarp/'], ['chaughadiya', '/term/choghadiya/']]) {
    await p.fill('#q', q); await p.waitForTimeout(400); const hrefs = await p.locator('#tool a').evaluateAll((as) => as.map((a) => a.getAttribute('href')));
    if (!hrefs.some((h) => h.endsWith(href))) fails.push(`lookup "${q}" did not offer ${href}: ${hrefs.slice(0, 4)}`);
  } await p.close(); }

// 4. redirects point at existing pages
const rows = JSON.parse(readFileSync(resolve(here, '../src/data/redirects.json'), 'utf8'));
for (const [from, to] of rows) { const f = resolve(dist, '.' + to.replace(/\/$/, ''), 'index.html'); if (!existsSync(f)) fails.push(`redirect ${from} -> ${to}: target does not exist`); }
console.log(`redirects: ${rows.length} rows, targets exist`);
// 5. nothing third party
if (foreign.size) fails.push(`requests left the site: ${[...foreign].join(', ')}`); else console.log('no third-party requests');
await browser.close(); srv.close();
if (fails.length) { console.log('FAILED:'); fails.slice(0, 40).forEach((f) => console.log(' ', f)); console.log(fails.length, 'failures'); process.exit(1); }
console.log('site checks passed');
