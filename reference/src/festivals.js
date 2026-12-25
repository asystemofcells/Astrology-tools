/*! festivals.js — tithi-rule observance dates computed from panchang.js (no tables, works for any year). */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory(require('astronomy-engine'), require('./panchang.js'));
  else root.Festivals = factory(root.Astronomy, root.Panchang);
})(typeof self !== 'undefined' ? self : this, function (A, P) {
  'use strict';
  const MS = 86400000, H = 3600000;
  const tithiNo = t => Math.floor(P.elong(t) / 12) + 1;                      // 1..30
  // civil date (y,m,d) at the place -> sunrise etc.
  function dayInfo(y, m, d, place) {
    const ss = P.sunriseSunset({ y, m, d }, place.lat, place.lon, place.elev);
    const len = ss.set - ss.rise;
    return {
      y, m, d, rise: ss.rise, set: ss.set, nextRise: ss.nextRise, len,
      purvahna: [ss.rise, new Date(+ss.rise + len * 0.2)],
      madhyahna: [new Date(+ss.rise + len * 0.4), new Date(+ss.rise + len * 0.6)],
      aparahna: [new Date(+ss.rise + len * 0.6), new Date(+ss.rise + len * 0.8)],
      pradosh: [ss.set, new Date(+ss.set + 144 * 60000)],
      nishita: (() => { const night = ss.nextRise - ss.set, mid = +ss.set + night / 2; return [new Date(mid - 24 * 60000), new Date(mid + 24 * 60000)]; })(),
      arunodaya: [new Date(+ss.rise - 96 * 60000), ss.rise],
    };
  }
  // minutes the given tithi (1..30) is present inside [a,b]
  function overlapMin(T, a, b) {
    const N = 24; let c = 0;                                                  // sample; windows are <= 3h so 7.5-min resolution
    for (let i = 0; i < N; i++) { const t = new Date(+a + (b - a) * (i + 0.5) / N); if (tithiNo(t) === T) c++; }
    return c * (b - a) / N / 60000;
  }
  const dayStr = i => `${i.y}-${String(i.m).padStart(2, '0')}-${String(i.d).padStart(2, '0')}`;
  function addDays(y, m, d, n) { const t = new Date(Date.UTC(y, m - 1, d) + n * MS); return [t.getUTCFullYear(), t.getUTCMonth() + 1, t.getUTCDate()]; }
  function civilOf(t, place) { const l = new Date(+t + (place.tz != null ? place.tz : 330) * 60000); return [l.getUTCFullYear(), l.getUTCMonth() + 1, l.getUTCDate()]; }

  // Time window of tithi T (1..30) inside an amanta lunar month (new moon -> new moon, elongation runs 0 -> 360)
  function elongCross(target, a, b) {
    let lo = +a + 60000, hi = +b - 60000;
    for (let i = 0; i < 44 && hi - lo > 500; i++) { const mid = (lo + hi) / 2; if (P.elong(new Date(mid)) < target) lo = mid; else hi = mid; }
    return new Date((lo + hi) / 2);
  }
  function tithiWindow(T, month) {
    const a = month.start, b = month.end;
    return { start: T === 1 ? a : elongCross((T - 1) * 12, a, b), end: T === 30 ? b : elongCross(T * 12, a, b) };
  }
  // Candidate civil days for a tithi window and the rule-chosen day
  function pickDay(T, win, rule, place, opts) {
    opts = opts || {};
    const [y0, m0, d0] = civilOf(win.start, place), [y1, m1, d1] = civilOf(win.end, place);
    const nDays = Math.round((Date.UTC(y1, m1 - 1, d1) - Date.UTC(y0, m0 - 1, d0)) / MS);
    const days = [];
    for (let k = -1; k <= Math.min(nDays + 1, 4); k++) { const c = addDays(y0, m0, d0, k); days.push(dayInfo(c[0], c[1], c[2], place)); }
    const score = di => {
      switch (rule) {
        case 'sunrise': { if (tithiNo(di.rise) === T) return 1000; return 0; }
        case 'aparahna': return overlapMin(T, ...di.aparahna);
        case 'madhyahna': return overlapMin(T, ...di.madhyahna);
        case 'purvahna': return overlapMin(T, ...di.purvahna);
        case 'pradosh': return overlapMin(T, ...di.pradosh);
        case 'nishita': return overlapMin(T, ...di.nishita);
        case 'arunodaya': return overlapMin(T, ...di.arunodaya);
        // the tithi at sunrise, if it lasts three muhurtas (a fifth of the day) after it; if it is shorter, the day before
        case 'udaya3': { if (tithiNo(di.rise) === T) return tithiNo(new Date(+di.rise + di.len * 0.2 - 1000)) === T ? 1000 : 1; return tithiNo(di.nextRise) === T ? 500 : 0; }
        case 'moonrise': { const mr = moonrise(di, place); return mr && tithiNo(mr) === T ? 1 : 0; }
        default: return 0;
      }
    };
    let best = null, bs = 0;
    for (const di of days) { const s = score(di); if (s > bs + 1e-9) { best = di; bs = s; } }       // earliest day wins ties
    if (!best && (rule === 'sunrise' || rule === 'udaya3')) {                                                              // tithi never touches a sunrise (kshaya): take the day with most daytime overlap
      for (const di of days) { const s = overlapMin(T, di.rise, di.set); if (s > bs + 1e-9) { best = di; bs = s; } }
    }
    return best ? { day: best, score: bs, days } : null;
  }
  function moonrise(di, place) {
    const obs = new A.Observer(place.lat, place.lon, place.elev || 0);
    const r = A.SearchRiseSet(A.Body.Moon, obs, +1, di.rise, 1.2);
    return r ? r.date : null;
  }
  // The day an observance falls on. When the tithi never meets the rule's window on any day: the day whose sunrise has the tithi.
  // 'pradosh+1' is the day after the pradosh day (Holi follows Holika Dahan).
  function observedDay(T, win, rule, place) {
    if (rule === 'ekadashi') return ekadashiDay(T, win, place);
    if (rule === 'pradosh+1') { const k = observedDay(T, win, 'pradosh', place); if (!k) return k; const c = addDays(k.day.y, k.day.m, k.day.d, 1); return { day: dayInfo(c[0], c[1], c[2], place), score: k.score, days: k.days }; }
    return pickDay(T, win, rule, place) || pickDay(T, win, 'sunrise', place);
  }
  // Ekadashi as most families keep it (Smarta): the sunrise with the tithi; the second of two; the day before when Dwadashi would be over by the next sunrise.
  function ekadashiDay(T, win, place) {
    const [y0, m0, d0] = civilOf(win.start, place); const days = [];
    for (let k = -1; k <= 3; k++) { const c = addDays(y0, m0, d0, k); days.push(dayInfo(c[0], c[1], c[2], place)); }
    const at = days.map((d, i) => i).filter(i => tithiNo(days[i].rise) === T);
    const i = at.length >= 2 ? at[1] : at.length === 1 ? (tithiNo(days[at[0]].nextRise) === T + 1 ? at[0] : at[0] - 1) : days.findIndex(d => +win.start >= +d.rise && +win.start < +d.nextRise);
    return days[i] ? { day: days[i], score: 1, days } : null;
  }
  // The Vaishnava day when it is another one: Dashami still runs at dawn (96 minutes before sunrise), or Dwadashi has the next two sunrises.
  function vaishnavaDay(T, di, place) {
    const a = addDays(di.y, di.m, di.d, 1), b = dayInfo(a[0], a[1], a[2], place);
    return tithiNo(di.arunodaya[0]) === T - 1 || (tithiNo(b.rise) === T + 1 && tithiNo(b.nextRise) === T + 1) ? dayStr(b) : null;
  }
  const MONTH = P.NAMES.MONTH;
  // Observance definitions. month = amanta index (0 Chaitra..11 Phalguna). paksha 'S'|'K'. n = tithi in paksha (1..15; 15=Purnima/Amavasya)
  const DEFS = [
    { id: 'ugadi',        m: 0,  p: 'S', n: 1,  rule: 'sunrise' },
    { id: 'ramnavami',    m: 0,  p: 'S', n: 9,  rule: 'madhyahna' },
    { id: 'hanumanjayanti', m: 0, p: 'S', n: 15, rule: 'sunrise' },
    { id: 'akshayatritiya', m: 1, p: 'S', n: 3, rule: 'udaya3' },
    { id: 'gurupurnima',  m: 3,  p: 'S', n: 15, rule: 'udaya3' },
    { id: 'nagpanchami',  m: 4,  p: 'S', n: 5,  rule: 'udaya3' },
    { id: 'rakshabandhan', m: 4, p: 'S', n: 15, rule: 'udaya3' },
    { id: 'janmashtami',  m: 4,  p: 'K', n: 8,  rule: 'nishita' },
    { id: 'hartalika',    m: 5,  p: 'S', n: 3,  rule: 'sunrise' },
    { id: 'ganeshchaturthi', m: 5, p: 'S', n: 4, rule: 'madhyahna' },
    { id: 'anantchaturdashi', m: 5, p: 'S', n: 14, rule: 'sunrise' },
    { id: 'navratri',     m: 6,  p: 'S', n: 1,  rule: 'sunrise' },
    { id: 'durgaashtami', m: 6,  p: 'S', n: 8,  rule: 'sunrise' },
    { id: 'mahanavami',   m: 6,  p: 'S', n: 9,  rule: 'aparahna' },
    { id: 'dussehra',     m: 6,  p: 'S', n: 10, rule: 'aparahna' },
    { id: 'sharadpurnima',m: 6,  p: 'S', n: 15, rule: 'nishita' },
    { id: 'karwachauth',  m: 6,  p: 'K', n: 4,  rule: 'moonrise' },
    { id: 'dhanteras',    m: 6,  p: 'K', n: 13, rule: 'pradosh' },
    { id: 'narakchaturdashi', m: 6, p: 'K', n: 14, rule: 'arunodaya' },
    { id: 'diwali',       m: 6,  p: 'K', n: 15, rule: 'pradosh' },
    { id: 'govardhan',    m: 7,  p: 'S', n: 1,  rule: 'purvahna' },
    { id: 'bhaidooj',     m: 7,  p: 'S', n: 2,  rule: 'aparahna' },
    { id: 'chhath',       m: 7,  p: 'S', n: 6,  rule: 'pradosh' },
    { id: 'devuthani',    m: 7,  p: 'S', n: 11, rule: 'ekadashi' },
    { id: 'kartikpurnima',m: 7,  p: 'S', n: 15, rule: 'pradosh' },
    { id: 'vasantpanchami', m: 10, p: 'S', n: 5, rule: 'purvahna' },
    { id: 'mahashivratri', m: 10, p: 'K', n: 14, rule: 'nishita' },
    { id: 'holika',       m: 11, p: 'S', n: 15, rule: 'pradosh' },
    { id: 'holi', m: 11, p: 'S', n: 15, rule: 'pradosh+1' },
    { id: 'rangpanchami', m: 11, p: 'K', n: 5, rule: 'sunrise' },
    { id: 'buddhapurnima', m: 1, p: 'S', n: 15, rule: 'sunrise' },
    // kept by some families or regions
    { id: 'sheetalaashtami', m: 11, p: 'K', n: 8, rule: 'sunrise', minor: true },
    { id: 'gangaur', m: 0, p: 'S', n: 3, rule: 'sunrise', minor: true },
    { id: 'parashurama', m: 1, p: 'S', n: 3, rule: 'pradosh', minor: true },
    { id: 'vatsavitri', m: 1, p: 'K', n: 15, rule: 'sunrise', minor: true },
    { id: 'rathyatra', m: 3, p: 'S', n: 2, rule: 'sunrise', minor: true },
    { id: 'hariyaliteej', m: 4, p: 'S', n: 3, rule: 'sunrise', minor: true },
    { id: 'kajariteej', m: 4, p: 'K', n: 3, rule: 'sunrise', minor: true },
    { id: 'rishipanchami', m: 5, p: 'S', n: 5, rule: 'madhyahna', minor: true },
    { id: 'radhaashtami', m: 5, p: 'S', n: 8, rule: 'sunrise', minor: true },
    { id: 'ahoiashtami', m: 6, p: 'K', n: 8, rule: 'pradosh', minor: true },
    { id: 'tulsivivah', m: 7, p: 'S', n: 12, rule: 'sunrise', minor: true },
    { id: 'kaalbhairav', m: 7, p: 'K', n: 8, rule: 'sunrise', minor: true },
    { id: 'dattatreya', m: 8, p: 'S', n: 15, rule: 'pradosh', minor: true },
    { id: 'rathasaptami', m: 10, p: 'S', n: 7, rule: 'sunrise', minor: true },
  ];
  // Pitru Paksha: amanta Bhadrapada Purnima + Krishna 1..15, Shraddha by Aparahna
  function pitruPaksha(year, place) {
    const out = [];
    // find amanta Bhadrapada (idx 5) lunation whose Krishna paksha ends around Sep/Oct of `year`
    const mon = findMonth(5, new Date(Date.UTC(year, 7, 1)), false);
    if (!mon) return out;
    for (let n = 0; n <= 15; n++) {
      const T = n === 0 ? 15 : 15 + n;                     // 15 = Shukla Purnima, 16..30 = Krishna 1..15
      const win = tithiWindow(T, mon);
      const pk = pickDay(T, win, 'aparahna', place);
      out.push({ label: n === 0 ? 'Purnima' : n === 15 ? 'Amavasya' : n, tithi: T, win, date: pk && dayStr(pk.day), info: pk });
    }
    return out;
  }
  function findMonth(idx, from, wantAdhik) {
    let t = new Date(+from);
    for (let i = 0; i < 18; i++) { const m = P.lunarMonth(new Date(+t)); if (m.idx === idx && !m.adhik) return m; t = new Date(+m.end + 3 * MS); }
    return null;
  }
  // All lunar months overlapping [from,to]
  function monthsBetween(from, to) {
    const res = []; let t = new Date(+from - 35 * MS);
    for (let i = 0; i < 60; i++) { const m = P.lunarMonth(new Date(+t)); res.push(m); if (+m.end > +to) break; t = new Date(+m.end + 3 * MS); }
    return res;
  }
  function between(from, to, place, defs) {
    const out = []; const months = monthsBetween(from, to);
    for (const mon of months) {
      if (mon.adhik) continue;
      for (const f of (defs || DEFS)) {
        if (f.m !== mon.idx) continue;
        const T = f.p === 'S' ? f.n : 15 + f.n;
        const win = tithiWindow(T, mon);
        const pk = observedDay(T, win, f.rule, place);
        if (!pk) continue;
        const di = pk.day; if (+di.rise < +from - MS || +di.rise > +to + MS) continue;
        out.push({ id: f.id, date: dayStr(di), rule: f.rule, tithi: T, win, spansDays: pk.days.filter(x => (f.rule === 'sunrise' ? 0 : 1)).length, month: mon.name, amantaIdx: mon.idx, minor: !!f.minor, alt: f.rule === 'ekadashi' ? vaishnavaDay(T, di, place) : null });
      }
    }
    return out.sort((a, b) => a.date < b.date ? -1 : a.date > b.date ? 1 : 0);
  }

  // The Mondays of Shravana as the north counts it: after the full moon of Ashadha, up to the full moon of Shravana
  function shravanaMondays(from, to, place) {
    const out = [];
    for (const mon of monthsBetween(from, to)) { if (mon.idx !== 4 || mon.adhik) continue;
      const before = P.lunarMonth(new Date(+mon.start - 3 * MS)); const a = tithiWindow(15, before).end, b = tithiWindow(15, mon).end; const c0 = civilOf(a, place);
      for (let k = 0; k <= 32; k++) { const c = addDays(c0[0], c0[1], c0[2], k); if (new Date(Date.UTC(c[0], c[1] - 1, c[2])).getUTCDay() !== 1) continue;
        const di = dayInfo(c[0], c[1], c[2], place); if (+di.rise >= +a && +di.rise < +b && +di.rise >= +from - MS && +di.rise <= +to + MS) out.push({ id: 'shravansomvar', date: dayStr(di), minor: true }); } }
    return out;
  }
  const EKADASHI_S = ['Kamada','Mohini','Nirjala','Devshayani','Putrada','Parsva','Papankusha','Prabodhini (Dev Uthani)','Mokshada','Pausha Putrada','Jaya','Amalaki'];       // by month idx (amanta == purnimanta for Shukla)
  const EKADASHI_K = ['Papmochani','Varuthini','Apara','Yogini','Kamika','Aja','Indira','Rama','Utpanna','Saphala','Shattila','Vijaya'];                                // by PURNIMANTA month idx
  const MONTHLY = [
    { id: 'ekadashi_s', T: 11, rule: 'ekadashi' }, { id: 'ekadashi_k', T: 26, rule: 'ekadashi' },
    { id: 'purnima', T: 15, rule: 'sunrise' }, { id: 'amavasya', T: 30, rule: 'sunrise' },
    { id: 'pradosh_s', T: 13, rule: 'pradosh' }, { id: 'pradosh_k', T: 28, rule: 'pradosh' },
    { id: 'sankashti', T: 19, rule: 'moonrise' }, { id: 'shivaratri', T: 29, rule: 'nishita' },
    { id: 'vinayaka', T: 4, rule: 'madhyahna', minor: true }, { id: 'durgashtami', T: 8, rule: 'sunrise', minor: true },
  ];
  function monthly(from, to, place) {
    const out = []; const months = monthsBetween(from, to);
    for (const mon of months) for (const f of MONTHLY) {
      const win = tithiWindow(f.T, mon); const pk = observedDay(f.T, win, f.rule, place); if (!pk) continue;
      const di = pk.day; if (+di.rise < +from - MS || +di.rise > +to + MS) continue;
      const pm = (mon.idx + 1) % 12;                                           // purnimanta month for Krishna paksha
      let name = null;
      if (f.id === 'ekadashi_s') name = mon.adhik ? 'Padmini' : EKADASHI_S[mon.idx];      // the two ekadashis of an Adhik month have names of their own
      if (f.id === 'ekadashi_k') name = mon.adhik ? 'Parama' : EKADASHI_K[pm];
      out.push({ id: f.id, date: dayStr(di), win, name, adhik: mon.adhik, month: mon.name, minor: !!f.minor, alt: f.rule === 'ekadashi' ? vaishnavaDay(f.T, di, place) : null });
    }
    return out.sort((a, b) => a.date < b.date ? -1 : a.date > b.date ? 1 : 0);
  }
  // Solar ingress (sankranti): date observed = date of the instant, or next day if after sunset
  function sankrantis(from, to, place) {
    const out = []; let t = new Date(+from - 2 * MS);
    for (let k = 0; k < 16; k++) {
      const cur = Math.floor(P.sunSid(t) / 30), nxt = (cur + 1) % 12;
      const inst = P.crossing(P.sunSid, nxt * 30, new Date(+t), new Date(+t + 33 * MS));
      if (+inst > +to + 2 * MS) break;
      const [y, m, d] = civilOf(inst, place); const di = dayInfo(y, m, d, place);
      const obs = +inst > +di.set ? addDays(y, m, d, 1) : [y, m, d];
      out.push({ id: 'sankranti', rashi: nxt, instant: inst, date: dayStr({ y: obs[0], m: obs[1], d: obs[2] }), afterSunset: +inst > +di.set });
      t = new Date(+inst + 2 * MS);
    }
    return out.filter(x => +x.instant >= +from - MS);
  }
  return { DEFS, MONTHLY, between, monthly, shravanaMondays, sankrantis, pitruPaksha, tithiWindow, dayInfo, pickDay, moonrise, tithiNo, monthsBetween, findMonth, civilOf, dayStr };
});
