// Phase 5 gate: Lighthouse accessibility score of at least 95 on every template. Needs Lighthouse (not a dependency of the site):
//   npm i --prefix /tmp/lh lighthouse   then   LIGHTHOUSE=/tmp/lh node scripts/lighthouse-a11y.mjs
import { execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';
import { serve } from './serve.mjs';
const lh = process.env.LIGHTHOUSE || '/tmp/lh';
const templates = (process.env.TEMPLATES || ['', 'learn/', 'learn/sadesati/', 'today/', 'dates/', 'tools/', 'tools/lookup/', 'tools/kundali/', 'tools/matching/', 'tools/muhurta/', 'tools/widget/', 'book/', 'about/', 'software/', 'method/', 'method/panchang/', 'accuracy/', 'what-astrology-is/', 'term/tithi/', 'hi/', 'hi/today/', 'bn/learn/sadesati/', 'or/learn/sadesati/'].join(',')).split(',');
const { srv, url } = await serve(); let worst = 100; const rows = [];
for (const t of templates) {
  const out = execFileSync(`${lh}/node_modules/.bin/lighthouse`, [`${url}/${t}`, '--only-categories=accessibility', '--output=json', '--quiet', '--chrome-flags=--headless=new --no-sandbox --disable-gpu --disable-dev-shm-usage', '--form-factor=mobile', '--screenEmulation.mobile'], { env: { ...process.env, CHROME_PATH: '/opt/pw-browsers/chromium' }, maxBuffer: 1 << 28, encoding: 'utf8' });
  const j = JSON.parse(out); const score = Math.round(j.categories.accessibility.score * 100);
  const bad = Object.values(j.audits).filter((a) => a.score !== null && a.score < 1 && a.scoreDisplayMode === 'binary').map((a) => a.id);
  rows.push(`${String(score).padStart(3)}  /${t}  ${bad.join(' ')}`); worst = Math.min(worst, score);
}
srv.close(); console.log(rows.join('\n')); console.log('lowest score', worst); process.exit(worst >= 95 ? 0 : 1);
