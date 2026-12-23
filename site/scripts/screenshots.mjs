// Pictures of the built site for a person to look at. Usage: node scripts/screenshots.mjs <folder>
import { createRequire } from 'node:module';
import { mkdirSync } from 'node:fs';
import { serve } from './serve.mjs';
const { chromium } = createRequire(import.meta.url)('playwright');
const dir = process.argv[2] || 'shots'; mkdirSync(dir, { recursive: true });
const phone = ['', 'learn/', 'learn/sadesati/', 'learn/diwali/', 'today/', 'dates/', 'tools/', 'tools/kundali/', 'tools/matching/', 'tools/muhurta/', 'tools/tithi/', 'tools/sade/', 'tools/widget/', 'blog/', 'book/', 'about/', 'software/', 'method/', 'accuracy/', 'what-astrology-is/', 'term/rohini/', 'hi/', 'hi/learn/mangal/', 'hi/book/', 'hi/about/', 'bn/', 'bn/learn/sadesati/', 'or/', 'or/learn/sadesati/'];
const desktop = ['', 'learn/', 'learn/pitrupaksha/', 'tools/kundali/', 'book/', 'about/', 'hi/'];
const { srv, url } = await serve(), b = await chromium.launch();
async function act(p, t) {
  if (t === 'tools/kundali/') { await p.fill('#k-date', '1993-07-14'); await p.click('#tool button[type=submit]'); }
  if (t === 'tools/matching/') { await p.fill('#mb-date', '1990-03-05'); await p.fill('#mg-date', '1992-11-20'); await p.click('#tool button[type=submit]'); }
  if (t === 'tools/tithi/') { await p.fill('#t-date', '1990-03-05'); await p.click('#tool button[type=submit]'); }
  if (t === 'book/') { await p.locator('input[name=svc]').first().check(); await p.locator('#bk-days label').nth(1).click(); await p.locator('#bk-slots label').nth(1).click(); }
  await p.waitForTimeout(500);
}
async function shot(list, w, h, theme, scale) {
  const ctx = await b.newContext({ viewport: { width: w, height: h }, deviceScaleFactor: scale, timezoneId: 'Asia/Kolkata', locale: 'en-IN' });
  await ctx.addInitScript((x) => localStorage.setItem('theme', x), theme);
  for (const t of list) { const p = await ctx.newPage(); await p.goto(`${url}/${t}`, { waitUntil: 'networkidle' }); await act(p, t); await p.screenshot({ path: `${dir}/${w}-${theme}-${t.replace(/\//g, '_') || 'home'}.jpg`, type: 'jpeg', quality: 70, fullPage: true }); await p.close(); }
  await ctx.close();
}
await shot(phone, 390, 800, 'light', 1); await shot(desktop, 1280, 900, 'light', 1); await shot(['', 'learn/sadesati/', 'tools/kundali/', 'book/'], 390, 800, 'dark', 1);
{ const p = await b.newPage({ viewport: { width: 390, height: 800 } }); await p.goto(url, { waitUntil: 'networkidle' }); await p.fill('#gq', 'sade satti'); await p.waitForTimeout(500); await p.screenshot({ path: `${dir}/search.jpg`, type: 'jpeg', quality: 70 }); }
await b.close(); srv.close(); console.log('pictures in', dir);
