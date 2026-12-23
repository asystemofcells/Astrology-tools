// Gate: the JavaScript build of the engine (the one the site and widget run) reproduces fixtures/panchang.json within the same
// tolerances the JVM test uses (tolerances.md): sunrise and sunset 1 minute, limb end times 2 minutes. Run: node scripts/check-engine-js.mjs
import { readFileSync, writeFileSync, mkdirSync } from 'node:fs';
import { createRequire } from 'node:module';
import { resolve, dirname } from 'node:path';
import { fileURLToPath } from 'node:url';
const here = dirname(fileURLToPath(import.meta.url));
globalThis.window = globalThis; createRequire(import.meta.url)('../public/engine.js');
const api = globalThis.ShashwataEngine;
const fx = JSON.parse(readFileSync(resolve(here, '../../fixtures/panchang.json'), 'utf8')).records;
const mins = (a, b) => Math.abs(a - b) / 60000;
const worst = {}, bad = [];
const note = (k, v, tol, id) => { worst[k] = Math.max(worst[k] ?? 0, v); if (v > tol) bad.push(`${id} ${k} ${v.toFixed(2)} min`); };
for (const o of fx) {
  const [y, m, d] = o.date.split('-').map(Number); const id = `${o.city} ${o.date}`;
  const p = JSON.parse(api.panchang(y, m, d, o.lat, o.lon, o.tz, o.city));
  note('sunrise', mins(p.sunrise.ms, Date.parse(o.sunrise)), 1, id); note('sunset', mins(p.sunset.ms, Date.parse(o.sunset)), 1, id);
  if (p.weekday !== o.weekday) bad.push(`${id} weekday`);
  const limb = (name, idx, end, key) => {
    const e = o[name], got = p[name], expEnd = Date.parse(e.end);
    const gi = name === 'tithi' ? got.num : got.idx;
    if (gi === e[key]) note(`${name} end`, mins(got.end.ms, expEnd), 2, id);
    else if (mins(p.sunrise.ms, expEnd) > 2 && mins(p.sunrise.ms, got.end.ms) > 2) bad.push(`${id} ${name} index ${gi} expected ${e[key]}`);
  };
  limb('tithi', 0, 0, 'num'); limb('nakshatra', 0, 0, 'idx'); limb('yoga', 0, 0, 'idx'); limb('karana', 0, 0, 'idx');
}
console.log(`engine.js vs fixtures/panchang.json: ${fx.length} records, worst minutes`, Object.fromEntries(Object.entries(worst).map(([k, v]) => [k, +v.toFixed(2)])));
// every festival of eight years at Indore falls on the day in fixtures/reference/observances.json, and none is missing
const years = JSON.parse(readFileSync(resolve(here, '../../fixtures/reference/observances.json'), 'utf8')).festivalsByYear; let fests = 0;
for (const [y, want] of Object.entries(years)) {
  const got = JSON.parse(api.observances(+y, 1, 1, +y, 12, 31, 22.7196, 75.8577, 'Asia/Kolkata', 'Indore')).festivals.map((f) => `${f.id} ${f.date}`); fests += want.length;
  for (const w of want) if (!got.includes(w)) bad.push(`festival ${w}: the site has ${got.find((g) => g.startsWith(w.split(' ')[0] + ' ')) || 'none'}`);
}
console.log(`festivals: ${fests} dates over ${Object.keys(years).length} years`);
mkdirSync(resolve(here, '../src/data'), { recursive: true });
writeFileSync(resolve(here, '../src/data/accuracy-engine.json'), JSON.stringify({ records: fx.length, worstMinutes: Object.fromEntries(Object.entries(worst).map(([k, v]) => [k, +v.toFixed(2)])), outside: bad.length }, null, 1));
if (bad.length) { console.log('OUTSIDE', bad.slice(0, 12), bad.length); process.exit(1); }
console.log('passed');
