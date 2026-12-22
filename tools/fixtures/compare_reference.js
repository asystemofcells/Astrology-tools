#!/usr/bin/env node
// Compares the prototype engine outputs (fixtures/reference) with the Swiss Ephemeris fixtures, using the tolerances in
// docs/methods/tolerances.md. Writes fixtures/reference/diff-summary.json. Exit code 1 if anything is outside tolerance.
const fs = require('fs'), path = require('path');
const FX = path.join(__dirname, '..', '..', 'fixtures');
const rd = f => JSON.parse(fs.readFileSync(path.join(FX, f), 'utf8'));
const TOL = { lonArcmin: 1, panchangEndMin: 2, riseSetMin: 1, ingressHours: { Saturn: 3, Jupiter: 2, Rahu: 1 / 6 } };
const dd = (a, b) => { let d = (a - b) % 360; if (d < -180) d += 360; if (d > 180) d -= 360; return d; };
const mins = (a, b) => Math.abs(new Date(a) - new Date(b)) / 60000;
const stat = () => ({ n: 0, max: 0, sum: 0, over: [] });
const note = (s, v, tol, label) => { s.n++; s.sum += v; if (v > s.max) { s.max = v; s.maxAt = label; } if (v > tol) s.over.push({ label, value: +v.toFixed(4) }); };
const STATION = 0.01; // deg/day: below this a planet is 'stationary' and its retrograde flag is not a meaningful test
const out = { tolerances: TOL, sections: {} };

// 1. longitudes
const sw = rd('charts.json').charts, rf = rd('reference/charts.json').charts, S = {};
const bodies = ['Sun', 'Moon', 'Mars', 'Mercury', 'Jupiter', 'Venus', 'Saturn', 'RahuMean', 'KetuMean'];
const retro = { agree: 0, disagree: [] };
sw.forEach((c, i) => {
  for (const b of bodies) {
    const e = Math.abs(dd(c.planets[b].lon, rf[i].planets[b].lon)) * 60;
    note(S[b] = S[b] || stat(), e, TOL.lonArcmin, c.id);
    if (c.planets[b].retro === rf[i].planets[b].retro) retro.agree++;
    else retro.disagree.push({ id: c.id, body: b, speedDegPerDay: c.planets[b].speed, explained: Math.abs(c.planets[b].speed) < STATION });
  }
  note(S.ayanamsa = S.ayanamsa || stat(), Math.abs(c.ayanamsa - rf[i].ayanamsa) * 60, TOL.lonArcmin, c.id);
});
out.sections.longitudeArcmin = Object.fromEntries(Object.entries(S).map(([k, v]) => [k, { n: v.n, max: +v.max.toFixed(4), mean: +(v.sum / v.n).toFixed(4), at: v.maxAt, over: v.over }]));
out.sections.retrograde = { agree: retro.agree, disagree: retro.disagree };

// 2. panchang
const swp = rd('panchang.json').records, rfp = rd('reference/panchang.json').records;
const P = { sunrise: stat(), sunset: stat(), tithiEnd: stat(), nakEnd: stat(), yogaEnd: stat(), karanaEnd: stat() }, idxBad = [];
swp.forEach((r, i) => {
  const q = rfp[i], id = r.city + ' ' + r.date;
  note(P.sunrise, mins(r.sunrise, q.sunrise), TOL.riseSetMin, id); note(P.sunset, mins(r.sunset, q.sunset), TOL.riseSetMin, id);
  const near = (x, y) => mins(x, y) <= TOL.panchangEndMin;
  // limb index at sunrise may differ only when sunrise is within tolerance of a boundary
  for (const [k, K] of [['tithi', 'num'], ['nakshatra', 'idx'], ['yoga', 'idx'], ['karana', 'idx']]) {
    const sameIdx = r[k][K] === q[k][K];
    if (sameIdx) note(P[k === 'tithi' ? 'tithiEnd' : k === 'nakshatra' ? 'nakEnd' : k === 'yoga' ? 'yogaEnd' : 'karanaEnd'], mins(r[k].end, q[k].end), TOL.panchangEndMin, id);
    else if (mins(r.sunrise, r[k].end) > TOL.panchangEndMin && mins(r.sunrise, q[k].end) > TOL.panchangEndMin) idxBad.push({ id, limb: k, swiss: r[k][K], ref: q[k][K] });
    else idxBad.push({ id, limb: k, swiss: r[k][K], ref: q[k][K], note: 'boundary within tolerance of sunrise: allowed' , allowed: true});
  }
});
out.sections.panchangMinutes = Object.fromEntries(Object.entries(P).map(([k, v]) => [k, { n: v.n, max: +v.max.toFixed(3), mean: +(v.sum / v.n).toFixed(3), at: v.maxAt, over: v.over }]));
out.sections.panchangIndexMismatch = { disallowed: idxBad.filter(x => !x.allowed), allowedAtBoundary: idxBad.filter(x => x.allowed).length };

// 3. ingress
const swi = rd('ingress.json').events, rfi = rd('reference/ingress.json').events, I = {};
for (const b of Object.keys(swi)) {
  const s = I[b] = { swissCount: swi[b].length, refCount: rfi[b].length, max: 0, sum: 0, over: [], knownDifferences: [], unmatched: 0 };
  swi[b].forEach((e, i) => {
    const q = rfi[b][i];
    if (!q || q.from !== e.from || q.to !== e.to) { s.unmatched++; return; }
    const h = Math.abs(new Date(e.time) - new Date(q.time)) / 3600000; s.sum += h;
    if (h > s.max) { s.max = h; s.maxAt = e.time; } if (h > TOL.ingressHours[b]) {
      // Explained only if the time difference corresponds to a position difference inside the 1 arcminute longitude tolerance.
      const impliedArcmin = h / 24 * Math.abs(e.speed) * 60;
      (impliedArcmin <= TOL.lonArcmin ? s.knownDifferences : s.over).push({ time: e.time, hours: +h.toFixed(3), speedDegPerDay: e.speed, impliedArcmin: +impliedArcmin.toFixed(4) });
    }
  });
  s.max = +s.max.toFixed(4); s.mean = +(s.sum / (s.swissCount - s.unmatched)).toFixed(4); delete s.sum;
}
out.sections.ingressHours = I;

fs.writeFileSync(path.join(FX, 'reference', 'diff-summary.json'), JSON.stringify(out, null, 1) + '\n');
let fail = 0;
const show = (name, o) => { const bad = (o.over || []).length; fail += bad; console.log(name.padEnd(12), 'n=' + o.n, 'max=' + o.max, 'mean=' + o.mean, bad ? 'OVER ' + bad : 'ok'); };
console.log('-- longitude, arcminutes (tol ' + TOL.lonArcmin + ')'); for (const [k, v] of Object.entries(out.sections.longitudeArcmin)) show(k, v);
console.log('-- panchang, minutes (tol ends ' + TOL.panchangEndMin + ', rise/set ' + TOL.riseSetMin + ')'); for (const [k, v] of Object.entries(out.sections.panchangMinutes)) show(k, v);
console.log('index mismatches not explained by boundary:', out.sections.panchangIndexMismatch.disallowed.length, '; allowed at boundary:', out.sections.panchangIndexMismatch.allowedAtBoundary); fail += out.sections.panchangIndexMismatch.disallowed.length;
const retroBad = retro.disagree.filter(x => !x.explained); console.log('retrograde flag disagreements:', retro.disagree.length, '(unexplained ' + retroBad.length + ')'); fail += retroBad.length;
console.log('-- ingress, hours'); for (const [k, v] of Object.entries(I)) { console.log(k.padEnd(8), 'swiss', v.swissCount, 'ref', v.refCount, 'max', v.max, 'mean', v.mean, 'unmatched', v.unmatched, 'known differences ' + v.knownDifferences.length, v.over.length ? 'OVER ' + v.over.length : 'ok'); fail += v.over.length + v.unmatched; }
console.log(fail ? 'RESULT: ' + fail + ' items outside tolerance' : 'RESULT: all within tolerance'); process.exit(fail ? 1 : 0);
