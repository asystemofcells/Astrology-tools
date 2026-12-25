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
// the vratas of one year too, and the Ekadashis of early 2027 on which the Smarta and Vaishnava days were wrong or missing (docs/methods/known-differences.md, D-016)
const at = [22.7196, 75.8577, 'Asia/Kolkata', 'Indore'], ref = JSON.parse(readFileSync(resolve(here, '../../fixtures/reference/observances.json'), 'utf8')), J = JSON.parse;
const show = (l) => l.map((m) => `${m.id} ${m.date}`), have = show(J(api.observances(ref.year, 1, 1, ref.year, 12, 31, ...at)).monthly);
for (const w of show(ref.monthly)) if (!have.includes(w)) bad.push(`vrata ${w}: not on the site`);
const e27 = J(api.observances(2027, 1, 1, 2027, 3, 31, ...at)).monthly.filter((m) => m.rule === 'ekadashi').map((m) => `${m.date}${m.alt ? ' ' + m.alt : ''}`);
for (const w of ['2027-01-18 2027-01-19', '2027-03-04']) if (!e27.includes(w)) bad.push(`Ekadashi ${w}: the site has ${e27.join(', ')}`);
// the fast is never broken before Ekadashi is over, nor before the next sunrise
let parana = 0;
for (const m of J(api.observances(2026, 1, 1, 2030, 12, 31, ...at)).monthly.filter((x) => x.rule === 'ekadashi')) {
  const d = m.date.split('-').map(Number), t = J(api.observanceTimes(...d, m.id, m.rule, m.window.start.ms, m.window.end.ms, ...at)).lines[0], rise = J(api.panchang(...d, ...at)).nextSunrise.ms; parana++;
  if (t.start.ms < m.window.end.ms - 6e4 && t.key === 'parana' || t.start.ms < rise - 6e4 || (t.end && t.end.ms <= t.start.ms)) bad.push(`parana ${m.date}: ${t.key} ${t.start.local}`);
}
// Guna Milan: Sheep and Monkey are enemies, and Mesha is Kshatriya (D-018)
const koota = (a, b, k) => J(api.matching(a, b)).koota.find((x) => x.name === k).score, star = (i) => (i + .5) * 360 / 27;
if (koota(star(7), star(21), 'Yoni') !== 0 || koota(star(21), star(7), 'Yoni') !== 0) bad.push('Yoni: Pushya and Shravana should score 0');
if (koota(5, 35, 'Varna') !== 1 || koota(35, 5, 'Varna') !== 0) bad.push('Varna: Mesha should rank above Vrishabha');
// every festival on the list has a name in all four languages
const nm = J(readFileSync(resolve(here, '../../content/observances.json'), 'utf8')).names, own = J(readFileSync(resolve(here, '../content/tools.json'), 'utf8')).observances;
for (const id of new Set(J(api.observances(2026, 1, 1, 2027, 12, 31, ...at)).festivals.filter((f) => !f.minor && f.id !== 'devuthani').map((f) => f.id))) for (const l of ['en', 'hi', 'bn', 'or']) if (!{ ...nm[id], ...own[id] }[l]) bad.push(`${id} has no name in ${l}`);
console.log(`vratas: ${ref.monthly.length} dates of ${ref.year}, ${parana} times to break the Ekadashi fast`);
mkdirSync(resolve(here, '../src/data'), { recursive: true });
writeFileSync(resolve(here, '../src/data/accuracy-engine.json'), JSON.stringify({ records: fx.length, worstMinutes: Object.fromEntries(Object.entries(worst).map(([k, v]) => [k, +v.toFixed(2)])), outside: bad.length }, null, 1));
if (bad.length) { console.log('OUTSIDE', bad.slice(0, 12), bad.length); process.exit(1); }
console.log('passed');
