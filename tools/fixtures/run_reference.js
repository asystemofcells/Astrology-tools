#!/usr/bin/env node
// Runs the prototype engine (reference/src) on the same inputs as the Swiss fixtures and writes the results to
// fixtures/reference/*.json. The prototype is changed only to correct a mistake in it, recorded in docs/methods/known-differences.md (D-012), and to add the festivals of D-013 and the fallback of D-015. Run: node tools/fixtures/run_reference.js
const fs = require('fs'), path = require('path');
const A = require('astronomy-engine');
const P = require('../../reference/src/panchang.js');
const S = require('../../reference/src/sky.js');
const FX = path.join(__dirname, '..', '..', 'fixtures'), OUT = path.join(FX, 'reference');
const rd = f => JSON.parse(fs.readFileSync(path.join(FX, f), 'utf8'));
const wr = (f, o) => fs.writeFileSync(path.join(OUT, f), JSON.stringify(o, null, 1) + '\n');
const r6 = x => Math.round(x * 1e6) / 1e6;
const BODY = { Mars: A.Body.Mars, Mercury: A.Body.Mercury, Jupiter: A.Body.Jupiter, Venus: A.Body.Venus, Saturn: A.Body.Saturn };
const lonOf = (name, t) => name === 'Sun' ? P.sunSid(t) : name === 'Moon' ? P.moonSid(t) : name === 'RahuMean' ? S.rahuSid(t) :
  name === 'KetuMean' ? S.ketuSid(t) : S.planetSid(BODY[name], t);
const dd = (a, b) => { let d = (a - b) % 360; if (d < -180) d += 360; if (d > 180) d -= 360; return d; };

// charts
const charts = rd('charts.json').charts.map(c => {
  const t = new Date(c.utc), out = { id: c.id, planets: {}, ayanamsa: r6(P.ayanamsa(t)) };
  for (const n of ['Sun', 'Moon', 'Mars', 'Mercury', 'Jupiter', 'Venus', 'Saturn', 'RahuMean', 'KetuMean']) {
    const lon = lonOf(n, t), speed = dd(lonOf(n, new Date(+t + 3600000)), lonOf(n, new Date(+t - 3600000))) / 2 * 24;  // deg/day, central difference
    out.planets[n] = { lon: r6(lon), speed: r6(speed), retro: n === 'Sun' || n === 'Moon' ? false : speed < 0 };
    if (n === 'RahuMean' || n === 'KetuMean') out.planets[n].retro = true;
  }
  return out;
});
wr('charts.json', { engine: 'reference/src (prototype)', astronomyEngine: '2.1.19', charts });

// panchang
const rec = rd('panchang.json').records.map(r => {
  const [y, m, d] = r.date.split('-').map(Number);
  const o = P.compute(y, m, d, { lat: r.lat, lon: r.lon, tz: 0 });
  return { city: r.city, date: r.date, sunrise: o.sunrise.toISOString(), sunset: o.sunset.toISOString(),
    tithi: { num: o.tithi.num, end: o.tithi.end.toISOString() },
    nakshatra: { idx: o.nakshatra.idx, pada: o.nakshatra.pada, end: o.nakshatra.end.toISOString() },
    yoga: { idx: o.yoga.idx, end: o.yoga.end.toISOString() },
    karana: { idx: o.karana.idx, end: o.karana.end.toISOString() },
    weekday: o.weekday };
});
wr('panchang.json', { engine: 'reference/src (prototype)', records: rec });

// ingress
const ev = {};
for (const n of ['Saturn', 'Jupiter', 'Rahu'])
  ev[n] = S.ingresses(n, new Date('1900-01-01T00:00:00Z'), new Date('2100-12-31T00:00:00Z'), 5)
    .map(e => ({ time: e.time.toISOString(), from: e.from, to: e.to, retro: e.retro }));
wr('ingress.json', { engine: 'reference/src (prototype)', events: ev });
console.log('reference outputs written:', charts.length, 'charts,', rec.length, 'panchang records,', Object.values(ev).map(v => v.length).join('/'), 'ingress');

// ---- observance-level reference outputs (used as expected values by the Kotlin engine tests, phase 2) ----
const F = require('../../reference/src/festivals.js');
const PL = { Indore: { lat: 22.7196, lon: 75.8577, tz: 330 }, Houston: { lat: 29.7604, lon: -95.3698, tz: -300 } };   // Houston: CDT (Sep/Oct)
const iso = d => d ? d.toISOString() : null;
const pitru = {};
for (const [city, pl] of Object.entries(PL)) for (const y of [2024, 2025, 2026, 2027, 2028])
  pitru[`${city} ${y}`] = F.pitruPaksha(y, pl).map(x => ({ label: x.label, tithi: x.tithi, date: x.date, tithiStart: iso(x.win.start), tithiEnd: iso(x.win.end) }));
wr('pitru_paksha.json', { engine: 'reference/src (prototype)', note: 'Houston uses fixed CDT (-300) because the prototype takes a fixed offset', results: pitru });

const from = new Date('2026-01-01T00:00:00Z'), to = new Date('2027-01-01T00:00:00Z');
const festivals = F.between(from, to, PL.Indore).map(f => ({ id: f.id, date: f.date, rule: f.rule, tithi: f.tithi, month: f.month, tithiStart: iso(f.win.start), tithiEnd: iso(f.win.end) }));
const festivalsByYear = Object.fromEntries([2024, 2025, 2026, 2027, 2028, 2029, 2030, 2031].map(y =>
  [y, F.between(new Date(`${y}-01-01T00:00:00Z`), new Date(`${y + 1}-01-01T00:00:00Z`), PL.Indore).map(f => `${f.id} ${f.date}`)]));
const monthly = F.monthly(from, to, PL.Indore).map(f => ({ id: f.id, date: f.date, name: f.name, month: f.month, adhik: f.adhik }));
const sank = F.sankrantis(from, to, PL.Indore).map(s => ({ rashi: s.rashi, instant: iso(s.instant), date: s.date, afterSunset: s.afterSunset }));
const eclipses = S.eclipses(new Date('2026-01-01T00:00:00Z'), new Date('2028-12-31T00:00:00Z'), { ...PL.Indore })
  .map(e => ({ type: e.type, kind: e.kind, peak: iso(e.peak), visible: e.visible }));
const months = ['2023-07-20', '2023-08-20', '2023-09-20', '2026-05-10', '2026-05-25', '2026-06-20', '2026-10-01', '2027-03-10']
  .map(d => { const m = P.lunarMonth(new Date(d + 'T06:00:00Z')); return { at: d, idx: m.idx, name: m.name, adhik: m.adhik, start: iso(m.start), end: iso(m.end) }; });
const dashas = require('../../fixtures/charts.json').charts.filter((_, i) => [0, 1, 2, 3, 4].includes(i)).map(c => {
  const t = new Date(c.utc), jm = P.janmaFromMoon(t);
  return { id: c.id, moonLon: r6(jm.moonLon), nakshatra: jm.nakshatra, pada: jm.pada, lord: jm.lord, balanceYears: r6(jm.balanceYears),
           mahadashas: P.vimshottari(t, jm).map(x => ({ lord: x.lord, start: iso(x.start), end: iso(x.end) })) };
});
wr('observances.json', { engine: 'reference/src (prototype)', place: 'Indore, tz 330', year: 2026, festivals, festivalsByYear, monthly, sankrantis: sank, eclipses, lunarMonths: months, vimshottari: dashas });
console.log('observance outputs:', festivals.length, 'festivals,', monthly.length, 'monthly,', sank.length, 'sankrantis,', eclipses.length, 'eclipses');
