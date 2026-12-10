/* App: rendering, routing, lookup, panchang, dates, booking, widgets. No framework. */
(function () {
'use strict';
const P = Panchang, F = Festivals, S = Sky;
const WA = '919301034842', WA_SHOW = '+91 93010 34842';
const PLACEHOLDER_HOURS = true; // flip to false once Shashwata confirms her real hours
const SLOTS = ['10:00', '11:00', '12:00', '15:00', '16:00', '17:00']; // IST, Monday to Saturday
const LOC = { en: 'en-IN', hi: 'hi-IN', bn: 'bn-IN', or: 'or-IN' };
const MS = 86400000;

const CITIES = [
  ['indore', 'Indore', 22.7196, 75.8577, 'Asia/Kolkata', 330], ['ujjain', 'Ujjain', 23.1765, 75.7885, 'Asia/Kolkata', 330],
  ['bhopal', 'Bhopal', 23.2599, 77.4126, 'Asia/Kolkata', 330], ['delhi', 'Delhi', 28.6139, 77.2090, 'Asia/Kolkata', 330],
  ['mumbai', 'Mumbai', 19.0760, 72.8777, 'Asia/Kolkata', 330], ['pune', 'Pune', 18.5204, 73.8567, 'Asia/Kolkata', 330],
  ['ahmedabad', 'Ahmedabad', 23.0225, 72.5714, 'Asia/Kolkata', 330], ['jaipur', 'Jaipur', 26.9124, 75.7873, 'Asia/Kolkata', 330],
  ['nagpur', 'Nagpur', 21.1458, 79.0882, 'Asia/Kolkata', 330], ['raipur', 'Raipur', 21.2514, 81.6296, 'Asia/Kolkata', 330],
  ['lucknow', 'Lucknow', 26.8467, 80.9462, 'Asia/Kolkata', 330], ['patna', 'Patna', 25.5941, 85.1376, 'Asia/Kolkata', 330],
  ['kolkata', 'Kolkata', 22.5726, 88.3639, 'Asia/Kolkata', 330], ['bhubaneswar', 'Bhubaneswar', 20.2961, 85.8245, 'Asia/Kolkata', 330],
  ['cuttack', 'Cuttack', 20.4625, 85.8830, 'Asia/Kolkata', 330], ['guwahati', 'Guwahati', 26.1445, 91.7362, 'Asia/Kolkata', 330],
  ['hyderabad', 'Hyderabad', 17.3850, 78.4867, 'Asia/Kolkata', 330], ['bengaluru', 'Bengaluru', 12.9716, 77.5946, 'Asia/Kolkata', 330],
  ['chennai', 'Chennai', 13.0827, 80.2707, 'Asia/Kolkata', 330],
  ['houston', 'Houston', 29.7604, -95.3698, 'America/Chicago', -360], ['newyork', 'New York', 40.7128, -74.0060, 'America/New_York', -300],
  ['london', 'London', 51.5074, -0.1278, 'Europe/London', 0], ['dubai', 'Dubai', 25.2048, 55.2708, 'Asia/Dubai', 240],
  ['singapore', 'Singapore', 1.3521, 103.8198, 'Asia/Singapore', 480], ['sydney', 'Sydney', -33.8688, 151.2093, 'Australia/Sydney', 600],
].map(c => ({ id: c[0], name: c[1], lat: c[2], lon: c[3], iana: c[4], tz0: c[5] }));

/* ---------- state ---------- */
const store = {
  get(k, d) { try { const v = localStorage.getItem(k); return v == null ? d : v; } catch (e) { return d; } },
  set(k, v) { try { localStorage.setItem(k, v); } catch (e) {} },
  del(k) { try { localStorage.removeItem(k); } catch (e) {} },
};
const st = {
  lang: store.get('lang', null),
  city: store.get('city', 'indore'),
  weeks: 10,
  svc: null,
  route: 'home',
  pitruYear: null,
};
if (!LANGS.includes(st.lang)) {
  const n = (navigator.language || 'en').slice(0, 2);
  st.lang = LANGS.includes(n) ? n : 'en';
}
const li = () => LANGS.indexOf(st.lang);
const t = k => { const v = UI[k]; return v ? (v[li()] || v[0]) : k; };
const L = o => o ? (o[st.lang] != null ? o[st.lang] : o.en) : '';
const hasL = o => !!(o && o[st.lang] != null);
let usedFallback = false;
const Lf = o => { if (o && o[st.lang] == null && st.lang !== 'en') usedFallback = true; return L(o); };

/* ---------- telemetry: anonymous, no ids, no cookies, no birth data ---------- */
const TELEMETRY = { url: '', buffer: [] };       // set url to the collector endpoint on the live site
function track(e, p) {
  const ev = { e, p: p || {}, l: st.lang, r: st.route, t: Date.now() };
  TELEMETRY.buffer.push(ev); if (TELEMETRY.buffer.length > 200) TELEMETRY.buffer.shift();
  if (TELEMETRY.url) { try { navigator.sendBeacon(TELEMETRY.url, JSON.stringify(ev)); } catch (x) {} }
}
window.__tel = TELEMETRY.buffer;

/* ---------- DOM helper ---------- */
function h(tag, attrs, ...kids) {
  const el = document.createElement(tag);
  if (attrs) for (const k in attrs) {
    const v = attrs[k]; if (v == null || v === false) continue;
    if (k === 'class') el.className = v;
    else if (k.slice(0, 2) === 'on') el.addEventListener(k.slice(2), v);
    else if (k === 'html') el.innerHTML = v;
    else if (v === true) el.setAttribute(k, '');
    else el.setAttribute(k, v);
  }
  (function add(a) { for (const c of a) { if (c == null || c === false) continue; if (Array.isArray(c)) add(c); else el.append(c.nodeType ? c : document.createTextNode(String(c))); } })(kids);
  return el;
}

/* ---------- places, time, names ---------- */
const cityOf = id => CITIES.find(c => c.id === id) || CITIES[0];
function tzMin(c, d) {
  try {
    const p = new Intl.DateTimeFormat('en-US', { timeZone: c.iana, timeZoneName: 'longOffset' }).formatToParts(d).find(x => x.type === 'timeZoneName').value;
    const m = /GMT([+-])(\d{1,2}):?(\d{2})?/.exec(p); if (!m) return 0;
    return (m[1] === '-' ? -1 : 1) * (+m[2] * 60 + (+m[3] || 0));
  } catch (e) { return c.tz0; }
}
const placeOf = (c, d) => ({ lat: c.lat, lon: c.lon, tz: tzMin(c, d || new Date()), elev: 0 });
function T(d, tz) { const l = new Date(+d + tz * 60000); let hh = l.getUTCHours(); const mm = l.getUTCMinutes(); const ap = hh < 12 ? 'am' : 'pm'; hh = hh % 12 || 12; return hh + ':' + String(mm).padStart(2, '0') + ' ' + ap; }
const ymdOf = (d, tz) => { const l = new Date(+d + tz * 60000); return [l.getUTCFullYear(), l.getUTCMonth() + 1, l.getUTCDate()]; };
const noonUTC = (y, m, d) => new Date(Date.UTC(y, m - 1, d, 12));
function fDate(y, m, d, o) { return noonUTC(y, m, d).toLocaleDateString(LOC[st.lang], Object.assign({ timeZone: 'UTC' }, o || { day: 'numeric', month: 'short', year: 'numeric' })); }
const fStr = (s, o) => { const a = s.split('-').map(Number); return fDate(a[0], a[1], a[2], o); };
function untilStr(end, tz, baseYmd) {
  const e = ymdOf(end, tz); let s = T(end, tz);
  if (e[0] !== baseYmd[0] || e[1] !== baseYmd[1] || e[2] !== baseYmd[2]) s += ', ' + fDate(e[0], e[1], e[2], { day: 'numeric', month: 'short' });
  return s;
}
const NMt = (k, i) => (st.lang === 'en' ? P.NAMES[k.toUpperCase()][i] : ((NM[k] && NM[k][st.lang]) ? NM[k][st.lang][i] : P.NAMES[k.toUpperCase()][i]));
const nRashi = i => NMt('rashi', i), nNak = i => NMt('nak', i), nVara = i => st.lang === 'en' ? ['Sunday','Monday','Tuesday','Wednesday','Thursday','Friday','Saturday'][i] : NMt('vara', i), nMonth = i => NMt('month', i);
const nYoga = i => (NM.yoga && NM.yoga[st.lang]) ? NM.yoga[st.lang][i] : P.NAMES.YOGA[i];
const nKarana = n => (NM.karana && NM.karana[st.lang] && NM.karana[st.lang][n]) || n;
const nPlanet = p => (NM.planet[st.lang] || NM.planet.en)[p] || p;
function nTithi(x) {
  const i = x.inPaksha; let nm;
  if (i === 15) nm = st.lang === 'en' ? (x.paksha === 'Shukla' ? 'Purnima' : 'Amavasya') : NM[x.paksha === 'Shukla' ? 'purnima' : 'amavasya'][st.lang];
  else nm = st.lang === 'en' ? P.NAMES.TITHI[i - 1] : NM.tithi[st.lang][i - 1];
  const pk = st.lang === 'en' ? x.paksha : NM.paksha[x.paksha][st.lang];
  return i === 15 ? nm : pk + ' ' + nm;
}
function samvat(y, m, idx) { return (m <= 4 && idx >= 9) ? y + 56 : y + 57; }

/* ---------- fonts ---------- */
const FONTS = {
  base: 'family=Newsreader:wght@400;500;600&family=Hanken+Grotesk:wght@400;500;600',
  hi: 'family=Noto+Sans+Devanagari:wght@400;500;600&family=Noto+Serif+Devanagari:wght@400;500',
  bn: 'family=Noto+Sans+Bengali:wght@400;500;600&family=Noto+Serif+Bengali:wght@400;500',
  or: 'family=Noto+Sans+Oriya:wght@400;500;600',
};
const fontLoaded = {};
function loadFonts(l) {
  [l, 'base'].forEach(k => {
    if (!FONTS[k] || fontLoaded[k]) return; fontLoaded[k] = 1;
    if (document.querySelector('link[data-font="' + k + '"]')) return;
    document.head.append(h('link', { rel: 'stylesheet', href: 'https://fonts.googleapis.com/css2?' + FONTS[k] + '&display=swap', 'data-font': k }));
  });
}

/* ---------- search over the guide ---------- */
const norm = s => String(s || '').toLowerCase().normalize('NFKD').replace(/[̀-ͯ]/g, '').replace(/[^\p{L}\p{M}\p{N}]+/gu, ' ').trim();
const skel = s => { s = norm(s); if (/[^\x00-\x7f]/.test(s)) return s.replace(/\s/g, ''); return s.replace(/sh|ch/g, 's').replace(/([bdgkpt])h/g, '$1').replace(/[wv]/g, 'v').replace(/[aeiouy\s]/g, '').replace(/(.)\1+/g, '$1'); };
const keyCache = new Map();
function keysOf(g) {
  if (keyCache.has(g.id)) return keyCache.get(g.id);
  const alias = g.alias.map(norm), titles = Object.values(g.t).map(norm);
  const k = { alias, titles, skels: alias.concat(titles).map(skel).filter(x => x.length >= 3), hay: ' ' + titles.concat(Object.values(g.one).map(norm)).join(' ') + ' ' };
  keyCache.set(g.id, k); return k;
}
function search(q) {
  const n = norm(q); if (n.length < 2) return []; const sk = skel(q); const toks = n.split(' ');
  return GUIDE.map(g => {
    const K = keysOf(g); let s = 0;
    for (const a of K.alias) { if (a === n) s = Math.max(s, 10); else if (a.includes(n) || (n.includes(a) && a.length > 3)) s = Math.max(s, 7); }
    for (const x of K.titles) if (x.includes(n)) s = Math.max(s, 8);
    if (sk.length >= 3) for (const a of K.skels) if (a.includes(sk) || (sk.includes(a) && a.length >= 4)) s = Math.max(s, 5);
    let o = 0; for (const w of toks) if (w.length > 2 && K.hay.includes(w)) o++;
    if (o) s += o * 0.5;
    return { g, s };
  }).filter(x => x.s >= 3).sort((a, b) => b.s - a.s).slice(0, 5).map(x => x.g);
}
const gById = id => GUIDE.find(g => g.id === id);

/* ---------- pieces ---------- */
function citySelect(onchange) {
  const sel = h('select', { 'aria-label': t('place') }, CITIES.map(c => h('option', { value: c.id, selected: c.id === st.city }, c.name)));
  sel.addEventListener('change', () => { st.city = sel.value; store.set('city', st.city); track('place_change', { city: st.city }); (onchange || route)(); });
  return sel;
}
function waHref(msg) { return 'https://wa.me/' + WA + '?text=' + encodeURIComponent(msg); }
function waLink(cls, label, msg, evt) {
  return h('a', { class: cls, href: waHref(msg), target: '_blank', rel: 'noopener', onclick: () => track('wa_click', { where: evt || 'link' }) }, label);
}
const hello = 'Namaste. I found your website and would like to ask about a consultation.';

function dayLine(c, pl) {
  const NS = 'http://www.w3.org/2000/svg', W = 600, x0 = 8, x1 = W - 8;
  const a = +c.sunrise, b = +c.sunset, X = d => x0 + (x1 - x0) * Math.min(1, Math.max(0, (+d - a) / (b - a)));
  const el = (n, at) => { const e = document.createElementNS(NS, n); for (const k in at) e.setAttribute(k, at[k]); return e; };
  const svg = el('svg', { viewBox: '0 0 ' + W + ' 54', role: 'img', 'aria-label': t('sunrise') + ' ' + T(c.sunrise, pl.tz) + ', ' + t('sunset') + ' ' + T(c.sunset, pl.tz) });
  svg.append(el('rect', { class: 'dl-rahu', x: X(c.rahuKaal.start), y: 8, width: X(c.rahuKaal.end) - X(c.rahuKaal.start), height: 20 }));
  if (c.abhijit) svg.append(el('rect', { class: 'dl-abh', x: X(c.abhijit.start), y: 28, width: X(c.abhijit.end) - X(c.abhijit.start), height: 14 }));
  svg.append(el('line', { class: 'dl-base', x1: x0, x2: x1, y1: 28, y2: 28 }), el('line', { class: 'dl-tick', x1: x0, x2: x0, y1: 18, y2: 38 }), el('line', { class: 'dl-tick', x1: x1, x2: x1, y1: 18, y2: 38 }));
  const now = Date.now();
  if (now >= a && now <= b) { svg.append(el('line', { class: 'dl-now', x1: X(now), x2: X(now), y1: 2, y2: 50 }), el('circle', { cx: X(now), cy: 28, r: 4, fill: 'var(--accent)' })); }
  const rng = s => s ? T(s.start, pl.tz) + ' – ' + T(s.end, pl.tz) : t('none');
  return h('div', { class: 'dayline' }, svg,
    h('div', { class: 'row small', style: 'justify-content:space-between;margin-top:6px' }, h('span', null, t('sunrise') + ' ' + T(c.sunrise, pl.tz)), h('span', null, t('sunset') + ' ' + T(c.sunset, pl.tz))),
    h('div', { class: 'legend' }, h('span', { class: 'r' }, h('i'), t('rahu') + ' ' + rng(c.rahuKaal)), h('span', { class: 'a' }, h('i'), t('abhijit') + ' ' + rng(c.abhijit))));
}
function panchangFor(city) {
  const now = new Date(), pl = placeOf(city, now); let ymd = ymdOf(now, pl.tz);
  let c = P.compute(ymd[0], ymd[1], ymd[2], pl);
  if (+now < +c.sunrise) { const p = new Date(Date.UTC(ymd[0], ymd[1] - 1, ymd[2]) - MS); ymd = [p.getUTCFullYear(), p.getUTCMonth() + 1, p.getUTCDate()]; c = P.compute(ymd[0], ymd[1], ymd[2], pl); }
  return { c, pl, ymd };
}
function todayHead(city, c, ymd) {
  return [h('div', { class: 'today-big' }, nTithi(c.tithi) + ' · ' + nNak(c.nakshatra.idx)),
    h('div', { class: 'mute' }, fDate(ymd[0], ymd[1], ymd[2], { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }) + ', ' + city.name)];
}
function todayFull() {
  const city = cityOf(st.city), { c, pl, ymd } = panchangFor(city), tz = pl.tz;
  const rng = s => s ? T(s.start, tz) + ' – ' + T(s.end, tz) : t('none');
  const pm = (c.month.idx + (c.tithi.paksha === 'Krishna' ? 1 : 0)) % 12;
  const row = (k, v, sub) => [h('dt', null, k), h('dd', null, v, sub ? h('small', null, sub) : null)];
  const ut = e => t('until') + ' ' + untilStr(e, tz, ymd);
  return h('div', null,
    h('div', { class: 'picker' }, h('label', null, t('place') + ' '), citySelect()),
    todayHead(city, c, ymd), dayLine(c, pl),
    h('dl', { class: 'facts' },
      row(t('vara'), nVara(c.weekday)),
      row(t('tithi'), nTithi(c.tithi), ut(c.tithi.end)),
      row(t('nakshatra'), nNak(c.nakshatra.idx) + ' (' + t('b_pada') + ' ' + c.nakshatra.pada + ')', ut(c.nakshatra.end)),
      row(t('yoga'), nYoga(c.yoga.idx), ut(c.yoga.end)),
      row(t('karana'), nKarana(c.karana.name), ut(c.karana.end)),
      row(t('moon_sign'), nRashi(c.moonRashi)), row(t('sun_sign'), nRashi(c.sunRashi)),
      row(t('month_l'), (c.month.adhik ? t('adhik') + ' ' : '') + nMonth(c.month.idx) + ' (' + t('amanta') + ')', nMonth(pm) + ' (' + t('purnimanta') + ') · ' + t('samvat') + ' ' + samvat(ymd[0], ymd[1], c.month.idx)),
      row(t('rahu'), rng(c.rahuKaal)), row(t('yama'), rng(c.yamaganda)), row(t('gulika'), rng(c.gulika)), row(t('abhijit'), rng(c.abhijit))),
    h('p', { class: 'small' }, t('today_note')));
}

/* ---------- lookup ---------- */
function lookupBox(withTopics) {
  const out = h('ul', { class: 'results', 'aria-live': 'polite' });
  const inp = h('input', { class: 'q', id: 'q', type: 'text', autocomplete: 'off', placeholder: t('lookup_ph'), 'aria-describedby': 'qh' });
  let timer;
  inp.addEventListener('input', () => {
    out.replaceChildren(); const v = inp.value.trim(); if (v.length < 2) return;
    const r = search(v);
    if (!r.length) { out.append(h('li', null, h('span', { class: 'mute', style: 'display:block;padding:14px 0' }, t('lookup_none')))); clearTimeout(timer); timer = setTimeout(() => track('lookup_none'), 900); return; }
    r.forEach(g => out.append(h('li', null, h('a', { href: '#g-' + g.id, onclick: () => track('lookup_open', { id: g.id }) }, h('b', null, Lf(g.t)), h('span', null, Lf(g.one))))));
  });
  const topTopics = ['sadesati', 'pitrupaksha', 'mangal', 'kaalsarp', 'gemstones', 'fooled'].map(gById).filter(Boolean);
  return h('div', { class: 'lookup' },
    h('label', { for: 'q' }, t('lookup_h')), h('p', { class: 'small hint', id: 'qh' }, t('lookup_p')), inp, out,
    withTopics ? h('div', { class: 'chips' }, topTopics.map(g => h('a', { href: '#g-' + g.id }, Lf(g.t))), h('a', { href: '#learn' }, t('all_topics'))) : null);
}

/* ---------- dates ---------- */
const TODO_KEY = { sarvapitru: 'shraddha', shraddha: 'shraddha', ekadashi_s: 'ekadashi', ekadashi_k: 'ekadashi', pradosh_s: 'pradosh', pradosh_k: 'pradosh', makarsankranti: 'generic', sankranti: 'generic' };
const GUIDE_OF = { sarvapitru: 'pitrupaksha', shraddha: 'pitrupaksha', ekadashi_s: 'ekadashi', ekadashi_k: 'ekadashi', navratri: 'navratri', durgaashtami: 'navratri', mahanavami: 'navratri', dussehra: 'navratri', dhanteras: 'diwali', narakchaturdashi: 'diwali', diwali: 'diwali', govardhan: 'diwali', bhaidooj: 'diwali' };
const MAJOR = new Set(F.DEFS.map(d => d.id).concat(['sarvapitru', 'makarsankranti']));
function collect(city, from, to) {
  const pl = placeOf(city, from), items = [];
  const nm = (id, extra) => (FEST[id] ? (FEST[id][li()] || FEST[id][0]) : id) + (extra || '');
  F.between(from, to, pl).forEach(x => { if (x.id === 'devuthani') return; items.push({ id: x.id, date: x.date, title: nm(x.id), win: x.win, sub: null }); });
  F.monthly(from, to, pl).forEach(x => {
    if (x.id === 'devuthani') return;
    const base = x.id.startsWith('ekadashi') ? 'ekadashi' : x.id.startsWith('pradosh') ? 'pradosh' : x.id;
    items.push({ id: x.id, date: x.date, title: nm(base) + (x.name ? ' · ' + x.name : ''), win: x.win });
  });
  F.sankrantis(from, to, pl).forEach(x => {
    const mk = x.rashi === 9; items.push({ id: mk ? 'makarsankranti' : 'sankranti', date: x.date, title: mk ? nm('makarsankranti') : nm('sankranti') + ' ' + nRashi(x.rashi), win: null });
  });
  const y0 = ymdOf(from, pl.tz)[0];
  [y0, y0 + 1].forEach(yr => { try { F.pitruPaksha(yr, pl).forEach(p => { if (!p.date) return; const d0 = Date.parse(p.date + 'T12:00:00Z'); if (d0 < +from - MS || d0 > +to + MS) return;
    const am = p.label === 'Amavasya'; items.push({ id: am ? 'sarvapitru' : 'shraddha', date: p.date, title: am ? nm('sarvapitru') : nm('shraddha') + ' · ' + (p.label === 'Purnima' ? NMt('tithi', 0) && (st.lang === 'en' ? 'Purnima' : NM.purnima[st.lang]) : (st.lang === 'en' ? P.NAMES.TITHI[p.label - 1] : NM.tithi[st.lang][p.label - 1])), win: p.win }); }); } catch (e) {} });
  const seen = new Set();
  return items.filter(i => { const k = i.date + i.id; if (seen.has(k)) return false; seen.add(k); return true; }).sort((a, b) => a.date < b.date ? -1 : a.date > b.date ? 1 : (MAJOR.has(b.id) - MAJOR.has(a.id)));
}
function todoFor(id) {
  const key = TODO_KEY[id] || (TODO[id] ? id : 'generic'); const o = TODO[key] || TODO.generic;
  return o[st.lang] || o.en;
}
function eventNode(it, city) {
  const tz = placeOf(city).tz, ymd = it.date.split('-').map(Number);
  const items = todoFor(it.id), gid = GUIDE_OF[it.id];
  const wd = new Date(Date.UTC(ymd[0], ymd[1] - 1, ymd[2])).getUTCDay();
  const head = [h('div', { class: 'd' }, String(ymd[2]), h('small', { class: 'mute' }, fDate(ymd[0], ymd[1], ymd[2], { weekday: 'short' }))), h('div', { class: 'n' + (MAJOR.has(it.id) ? ' major' : '') }, it.title,
    it.win && it.win.start ? h('small', { class: 'mute' }, t('tithi_runs') + ' ' + untilStr(it.win.start, tz, ymd) + ' – ' + untilStr(it.win.end, tz, ymd)) : null), h('span', { class: 'chev', 'aria-hidden': 'true' }, '›')];
  const body = h('div', { class: 'body' },
    h('ul', { class: 'check' }, items.map((txt, i) => { const key = 'tk:' + it.date + ':' + it.id + ':' + i; const cb = h('input', { type: 'checkbox', checked: store.get(key, '') === '1' });
      cb.addEventListener('change', () => { cb.checked ? store.set(key, '1') : store.del(key); track('check'); }); return h('li', null, h('label', { style: 'display:flex;gap:12px;cursor:pointer;align-items:flex-start;width:100%' }, cb, h('span', null, txt))); })),
    h('p', { class: 'small' }, t('practice_varies')), gid ? h('a', { href: '#g-' + gid, class: 'small' }, t('learn_more')) : null);
  return h('details', { class: 'ev', ontoggle: e => { if (e.target.open) track('date_open', { id: it.id }); } }, h('summary', null, head), body);
}
function datesList(city, weeks, limit) {
  const from = new Date(Date.now() - MS / 2), to = new Date(Date.now() + weeks * 7 * MS);
  let items = collect(city, from, to); const today = new Date(Date.now() + placeOf(city).tz * 60000).toISOString().slice(0, 10);
  items = items.filter(i => i.date >= today); if (limit) items = items.slice(0, limit);
  const box = h('div'); let cur = '';
  items.forEach(it => { const m = it.date.slice(0, 7); if (m !== cur) { cur = m; box.append(h('div', { class: 'mon' }, fStr(it.date, { month: 'long', year: 'numeric' }))); } box.append(eventNode(it, city)); });
  return box;
}
function datesPage() {
  const city = cityOf(st.city);
  const holder = h('div'); const draw = () => holder.replaceChildren(datesList(city, st.weeks));
  draw();
  return h('div', null, h('h1', null, t('dates_h')), h('p', { class: 'lead', style: 'margin-top:12px' }, t('dates_p')),
    h('div', { class: 'picker' }, h('label', null, t('place') + ' '), citySelect()), holder,
    h('p', null, h('button', { class: 'linkbtn', onclick: () => { st.weeks += 10; draw(); track('more_dates'); } }, t('more_dates'))));
}

/* ---------- widget strings ---------- */
const W = {
  none: ['', '', '', ''],
  s_none: ['Saturn is not in the 12th, 1st or 2nd sign from your Moon sign, so Sade Sati is not running now.', 'शनि आपकी चंद्र राशि से 12वीं, 1ली या 2री राशि में नहीं है, इसलिए अभी साढ़ेसाती नहीं चल रही।', 'শনি আপনার চন্দ্র রাশি থেকে দ্বাদশ, প্রথম বা দ্বিতীয় রাশিতে নেই, তাই এখন সাড়ে সাতি চলছে না।', 'ଶନି ଆପଣଙ୍କ ଚନ୍ଦ୍ର ରାଶିରୁ ଦ୍ୱାଦଶ, ପ୍ରଥମ କିମ୍ବା ଦ୍ୱିତୀୟ ରାଶିରେ ନାହାଁନ୍ତି, ତେଣୁ ବର୍ତ୍ତମାନ ସାଢ଼େସାତି ଚାଲିନାହିଁ।'],
  s_first: ['Sade Sati, first phase: Saturn is in the sign before your Moon sign.', 'साढ़ेसाती, पहला चरण: शनि आपकी चंद्र राशि से पहले वाली राशि में है।', 'সাড়ে সাতি, প্রথম পর্যায়: শনি আপনার চন্দ্র রাশির আগের রাশিতে আছে।', 'ସାଢ଼େସାତି, ପ୍ରଥମ ପର୍ଯ୍ୟାୟ: ଶନି ଆପଣଙ୍କ ଚନ୍ଦ୍ର ରାଶିର ପୂର୍ବ ରାଶିରେ ଅଛନ୍ତି।'],
  s_peak: ['Sade Sati, middle phase: Saturn is over your Moon sign.', 'साढ़ेसाती, मध्य चरण: शनि आपकी चंद्र राशि पर है।', 'সাড়ে সাতি, মধ্য পর্যায়: শনি আপনার চন্দ্র রাশির ওপর আছে।', 'ସାଢ଼େସାତି, ମଧ୍ୟ ପର୍ଯ୍ୟାୟ: ଶନି ଆପଣଙ୍କ ଚନ୍ଦ୍ର ରାଶି ଉପରେ ଅଛନ୍ତି।'],
  s_last: ['Sade Sati, last phase: Saturn is in the sign after your Moon sign.', 'साढ़ेसाती, अंतिम चरण: शनि आपकी चंद्र राशि के बाद वाली राशि में है।', 'সাড়ে সাতি, শেষ পর্যায়: শনি আপনার চন্দ্র রাশির পরের রাশিতে আছে।', 'ସାଢ଼େସାତି, ଶେଷ ପର୍ଯ୍ୟାୟ: ଶନି ଆପଣଙ୍କ ଚନ୍ଦ୍ର ରାଶିର ପରବର୍ତ୍ତୀ ରାଶିରେ ଅଛନ୍ତି।'],
  s_note: ['This only tells you where Saturn is. It does not say what will happen to you. Read the guide above for what the tradition says and what it does not.', 'यह केवल बताता है कि शनि कहाँ है। यह नहीं बताता कि आपके साथ क्या होगा। परंपरा क्या कहती है और क्या नहीं, यह ऊपर के लेख में पढ़ें।', 'এটি শুধু বলে শনি কোথায় আছে। আপনার কী হবে তা বলে না। ঐতিহ্য কী বলে আর কী বলে না, তা ওপরের লেখায় পড়ুন।', 'ଏହା କେବଳ କହେ ଶନି କେଉଁଠି ଅଛନ୍ତି। ଆପଣଙ୍କ ସହ କ’ଣ ହେବ ତାହା କହେ ନାହିଁ। ପରମ୍ପରା କ’ଣ କହେ ଓ କ’ଣ କହେ ନାହିଁ, ତାହା ଉପରେ ପଢ଼ନ୍ତୁ।'],
  s_next: ['Saturn next changes sign on', 'शनि अगली बार राशि बदलता है', 'শনি পরের বার রাশি বদলায়', 'ଶନି ପରବର୍ତ୍ତୀ ଥର ରାଶି ବଦଳାନ୍ତି'],
  e_lunar: ['Lunar eclipse', 'चंद्र ग्रहण', 'চন্দ্রগ্রহণ', 'ଚନ୍ଦ୍ରଗ୍ରହଣ'], e_solar: ['Solar eclipse', 'सूर्य ग्रहण', 'সূর্যগ্রহণ', 'ସୂର୍ଯ୍ୟଗ୍ରହଣ'],
  k_total: ['total', 'पूर्ण', 'পূর্ণ', 'ପୂର୍ଣ୍ଣ'], k_partial: ['partial', 'आंशिक', 'আংশিক', 'ଆଂଶିକ'], k_annular: ['annular', 'वलयाकार', 'বলয়', 'ବଳୟାକାର'], k_penumbral: ['penumbral', 'उपच्छाया', 'উপচ্ছায়া', 'ଉପଛାୟା'],
  vis_y: ['Visible from here', 'यहाँ से दिखेगा', 'এখান থেকে দেখা যাবে', 'ଏଠାରୁ ଦେଖାଯିବ'], vis_n: ['Not visible from here', 'यहाँ से नहीं दिखेगा', 'এখান থেকে দেখা যাবে না', 'ଏଠାରୁ ଦେଖାଯିବ ନାହିଁ'],
  day: ['Day', 'वार', 'বার', 'ବାର'], when: ['When', 'कब', 'কখন', 'କେତେବେଳେ'], date: ['Date', 'तारीख', 'তারিখ', 'ତାରିଖ'], lord: ['Planet', 'ग्रह', 'গ্রহ', 'ଗ୍ରହ'], from: ['From', 'से', 'থেকে', 'ଠାରୁ'], to: ['Until', 'तक', 'পর্যন্ত', 'ପର୍ଯ୍ୟନ୍ତ'],
  hours: ['Hours shown are examples until Shashwata confirms her own.', 'दिखाए गए समय उदाहरण हैं, जब तक शाश्वता अपने समय की पुष्टि नहीं करतीं।', 'দেখানো সময়গুলি উদাহরণ, শাশ্বতা নিজের সময় নিশ্চিত না করা পর্যন্ত।', 'ଦେଖାଯାଇଥିବା ସମୟ ଉଦାହରଣ, ଶାଶ୍ୱତା ନିଜ ସମୟ ନିଶ୍ଚିତ ନକରିବା ପର୍ଯ୍ୟନ୍ତ।'],
  pick_first: ['Choose a service, a day and a time to continue.', 'आगे बढ़ने के लिए सेवा, दिन और समय चुनें।', 'এগোতে একটি পরিষেবা, দিন ও সময় বেছে নিন।', 'ଆଗକୁ ବଢ଼ିବାକୁ ଏକ ସେବା, ଦିନ ଓ ସମୟ ବାଛନ୍ତୁ।'],
  theme: ['Switch light and dark', 'हल्का या गहरा रंग', 'হালকা বা গাঢ় রং', 'ହାଲୁକା କିମ୍ବା ଗାଢ଼ ରଙ୍ଗ'],
  msg_lang: ['Preferred language', '', '', ''],
};
const w = k => W[k][li()] || W[k][0];

/* ---------- widgets ---------- */
function sadeWidget() {
  const city = cityOf(st.city), box = h('div', { class: 'wid' }), now = new Date();
  const sat = Math.floor(S.planetSid('Saturn', now) / 30);
  const out = h('div'); let sel = null;
  const draw = () => {
    out.replaceChildren(); if (sel == null) return;
    const d = ((sat - sel) + 12) % 12; const key = d === 11 ? 's_first' : d === 0 ? 's_peak' : d === 1 ? 's_last' : 's_none';
    out.append(h('div', { class: 'status' }, w(key)), h('p', { class: 'small' }, w('s_note')));
  };
  const btns = h('div', { class: 'signs' }, Array.from({ length: 12 }, (_, i) => { const b = h('button', { type: 'button', 'aria-pressed': 'false' }, nRashi(i)); b.addEventListener('click', () => { sel = i; btns.querySelectorAll('button').forEach((x, j) => x.setAttribute('aria-pressed', j === i)); track('sade_pick'); draw(); }); return b; }));
  let nextTxt = '';
  try { const ing = S.ingresses('Saturn', now, new Date(+now + 900 * MS), 6)[0]; if (ing) { const pl = placeOf(city); const y = ymdOf(ing.time, pl.tz); nextTxt = w('s_next') + ' ' + fDate(y[0], y[1], y[2]) + ' (' + nRashi(ing.to) + ').'; } } catch (e) {}
  box.append(h('p', null, h('b', null, t('w_saturn_now') + ' ' + nRashi(sat) + '. '), nextTxt), h('p', { class: 'small' }, t('w_moon_pick')), btns, out);
  return box;
}
function pitruWidget() {
  const city = cityOf(st.city), pl = placeOf(city), now = new Date(); let yr = ymdOf(now, pl.tz)[0];
  let rows = F.pitruPaksha(yr, pl); const last = rows[rows.length - 1];
  if (last && last.date && Date.parse(last.date + 'T23:59:59Z') < +now - MS) { yr++; rows = F.pitruPaksha(yr, pl); }
  const tr = rows.filter(r => r.date).map(r => { const a = r.date.split('-').map(Number), wd = new Date(Date.UTC(a[0], a[1] - 1, a[2])).getUTCDay();
    const nm = r.label === 'Purnima' ? (st.lang === 'en' ? 'Purnima' : NM.purnima[st.lang]) : r.label === 'Amavasya' ? (st.lang === 'en' ? 'Amavasya (Sarva Pitru)' : NM.amavasya[st.lang]) : (st.lang === 'en' ? P.NAMES.TITHI[r.label - 1] : NM.tithi[st.lang][r.label - 1]) + ' ' + (st.lang === 'en' ? 'Krishna' : NM.paksha.Krishna[st.lang]);
    return h('tr', null, h('td', null, nm), h('td', null, fDate(a[0], a[1], a[2], { day: 'numeric', month: 'short' })), h('td', null, nVara(wd))); });
  return h('div', { class: 'wid' }, h('p', null, h('b', null, t('w_year_dates') + ' · ' + city.name + ' ' + yr)), h('div', { class: 'picker' }, citySelect()),
    h('div', { class: 'scroll' }, h('table', { class: 't' }, h('thead', null, h('tr', null, h('th', null, t('tithi')), h('th', null, w('date')), h('th', null, w('day')))), h('tbody', null, tr))), h('p', { class: 'small' }, t('practice_varies')));
}
function rahuWidget() {
  const city = cityOf(st.city), now = new Date(), pl = placeOf(city, now), ymd = ymdOf(now, pl.tz), rows = [];
  for (let i = 0; i < 7; i++) { const dd = new Date(Date.UTC(ymd[0], ymd[1] - 1, ymd[2] + i)); const c = P.compute(dd.getUTCFullYear(), dd.getUTCMonth() + 1, dd.getUTCDate(), pl);
    rows.push(h('tr', { class: i === 0 ? 'now' : null }, h('td', null, nVara(c.weekday)), h('td', null, fDate(dd.getUTCFullYear(), dd.getUTCMonth() + 1, dd.getUTCDate(), { day: 'numeric', month: 'short' })), h('td', null, T(c.rahuKaal.start, pl.tz) + ' – ' + T(c.rahuKaal.end, pl.tz)))); }
  return h('div', { class: 'wid' }, h('div', { class: 'picker' }, h('label', null, t('place') + ' '), citySelect()),
    h('div', { class: 'scroll' }, h('table', { class: 't' }, h('thead', null, h('tr', null, h('th', null, w('day')), h('th', null, w('date')), h('th', null, t('rahu')))), h('tbody', null, rows))));
}
function festWidget(ids) {
  const city = cityOf(st.city), now = new Date(), pl = placeOf(city, now), set = new Set(ids), rows = [];
  if (set.has('ekadashi')) F.monthly(now, new Date(+now + 200 * MS), pl).filter(x => x.id.startsWith('ekadashi')).forEach(x => rows.push([x.date, FEST.ekadashi[li()] + ' · ' + x.name]));
  else F.between(now, new Date(+now + 400 * MS), pl).filter(x => set.has(x.id)).forEach(x => rows.push([x.date, FEST[x.id][li()] || FEST[x.id][0]]));
  const first = rows.length ? rows.map(r => r[0]) : [];
  return h('div', { class: 'wid' }, h('p', null, h('b', null, t('w_year_dates') + ' · ' + city.name)), h('div', { class: 'picker' }, citySelect()),
    h('div', { class: 'scroll' }, h('table', { class: 't' }, h('tbody', null, rows.map(r => { const a = r[0].split('-').map(Number), wd = new Date(Date.UTC(a[0], a[1] - 1, a[2])).getUTCDay(); return h('tr', null, h('td', null, r[1]), h('td', null, fDate(a[0], a[1], a[2], { day: 'numeric', month: 'short', year: 'numeric' })), h('td', null, nVara(wd))); })))),
    h('p', { class: 'small' }, t('practice_varies')));
}
function eclipseWidget() {
  const city = cityOf(st.city), now = new Date(), pl = placeOf(city, now);
  const list = S.eclipses(now, new Date(+now + 1000 * MS), pl).filter(e => !e.penumbralOnly);
  const rows = list.map(e => { const y = ymdOf(e.peak, pl.tz);
    return h('tr', null, h('td', null, w(e.type === 'lunar' ? 'e_lunar' : 'e_solar') + ' (' + w('k_' + e.kind) + ')'), h('td', null, fDate(y[0], y[1], y[2]) + ', ' + T(e.peak, pl.tz)), h('td', null, w(e.visible ? 'vis_y' : 'vis_n'))); });
  return h('div', { class: 'wid' }, h('div', { class: 'picker' }, h('label', null, t('place') + ' '), citySelect()), h('div', { class: 'scroll' }, h('table', { class: 't' }, h('tbody', null, rows))));
}
function birthWidget() {
  const out = h('div'); const sel = h('select', { id: 'bp' }, CITIES.map(c => h('option', { value: c.id, selected: c.id === st.city }, c.name)));
  const d = h('input', { type: 'date', id: 'bd', required: true, min: '1900-01-01', max: new Date().toISOString().slice(0, 10) }), tm = h('input', { type: 'time', id: 'bt', value: '12:00' });
  const form = h('form', { class: 'picker', style: 'align-items:flex-end;gap:14px 20px', onsubmit: e => {
    e.preventDefault(); if (!d.value) return; const c = cityOf(sel.value), a = d.value.split('-').map(Number), b = (tm.value || '12:00').split(':').map(Number);
    const approx = new Date(Date.UTC(a[0], a[1] - 1, a[2], 12)), tz = tzMin(c, approx), inst = new Date(Date.UTC(a[0], a[1] - 1, a[2], b[0], b[1]) - tz * 60000);
    const jm = P.janmaFromMoon(inst), seq = P.vimshottari(inst, jm), now = Date.now();
    const y = x => x.toLocaleDateString(LOC[st.lang], { month: 'short', year: 'numeric', timeZone: 'UTC' });
    track('birth_calc');
    out.replaceChildren(h('p', { class: 'status' }, nRashi(jm.rashi) + ' · ' + nNak(jm.nakshatra) + ' (' + t('b_pada') + ' ' + jm.pada + ')'),
      h('p', null, t('moon_sign') + ': ' + nRashi(jm.rashi) + ' · ' + t('b_ruler') + ' ' + nPlanet(jm.lord)),
      h('p', null, h('b', null, t('b_dasha'))),
      h('div', { class: 'scroll' }, h('table', { class: 't' }, h('thead', null, h('tr', null, h('th', null, w('lord')), h('th', null, w('from')), h('th', null, w('to')))),
        h('tbody', null, seq.filter(s => +s.start < +inst + 101 * 365.25 * MS).map(s => h('tr', { class: now >= +s.start && now < +s.end ? 'now' : null }, h('td', null, nPlanet(s.lord) + (now >= +s.start && now < +s.end ? ' · ' + t('b_now') : '')), h('td', null, y(s.start)), h('td', null, y(s.end))))))),
      h('p', { class: 'small' }, t('b_note')));
  } },
    h('label', null, t('b_date'), h('br'), d), h('label', null, t('b_time'), h('br'), tm), h('label', null, t('b_place'), h('br'), sel), h('button', { class: 'btn', type: 'submit' }, t('b_go')));
  return h('div', { class: 'wid' }, form, out);
}
function widgetFor(spec) {
  try {
    if (!spec) return null;
    if (spec === 'today') return h('div', { class: 'wid' }, todayFull());
    if (spec === 'pitru') return pitruWidget(); if (spec === 'sade') return sadeWidget(); if (spec === 'rahu') return rahuWidget();
    if (spec === 'eclipse') return eclipseWidget(); if (spec === 'birth') return birthWidget();
    if (spec.startsWith('fest:')) return festWidget(spec.slice(5).split(','));
  } catch (e) { console.error(e); }
  return null;
}

/* ---------- pages ---------- */
function guidePage(g) {
  usedFallback = false;
  const sec = (label, ...kids) => [h('h2', null, label), ...kids];
  const list = (cls, arr) => h('ul', { class: cls }, (arr || []).map(x => h('li', null, x)));
  const parts = [];
  parts.push(h('a', { class: 'crumb', href: '#learn' }, '‹ ' + t('all_topics')), h('h1', null, Lf(g.t)), h('p', { class: 'lead', style: 'margin-top:12px' }, Lf(g.one)));
  const body = [];
  if (g.what) body.push(...sec(t('g_what'), h('p', null, Lf(g.what))));
  if (g.say) body.push(...sec(t('g_say'), h('p', null, Lf(g.say))));
  if (g.stat) body.push(...sec(t('g_stat'), h('p', null, Lf(g.stat))));
  const wid = widgetFor(g.widget); if (wid) body.push(wid);
  if (g.myths) body.push(...sec(t('g_myths'), list('', Lf(g.myths))));
  if (g.flags) body.push(...sec(t('g_flags'), list('flags', Lf(g.flags))));
  if (g.ask) body.push(...sec(t('g_ask'), list('asks', Lf(g.ask))));
  if (g.src) body.push(...sec(t('g_src'), h('div', { class: 'src' }, g.src.map(s => h('p', null, s)))));
  const note = usedFallback ? h('p', { class: 'note' }, t('g_pending')) : null;
  track('guide_open', { id: g.id });
  return h('article', { class: 'g' }, parts, note, body, h('p', { style: 'margin-top:44px' }, h('a', { class: 'btn primary', href: '#book' }, t('cta_book'))));
}
function learnPage() {
  return h('div', null, h('h1', null, t('nav_learn')), h('p', { style: 'margin-top:14px' }, h('a', { href: '#astrology' }, L(PAGES.what.t) + ' ›')), lookupBox(false),
    h('ul', { class: 'topics' }, GUIDE.map(g => h('li', null, h('a', { href: '#g-' + g.id }, h('b', null, Lf(g.t)), h('span', null, Lf(g.one)))))));
}
const SVC = ['full', 'edu', 'rem', 'match', 'ask'];
function servicesNode(link) {
  return h('div', null, SVC.map(k => h('div', { class: 'opt', style: 'cursor:default;display:block' }, h('b', null, t('svc_' + k)), h('small', null, t('svc_' + k + '_d')),
    link ? h('a', { class: 'small', href: '#book', onclick: () => { st.svc = k; track('svc_pick', { svc: k }); } }, t('cta_book')) : null)));
}
function bookPage() {
  const nowI = new Date(Date.now() + 330 * 60000), days = [];
  for (let i = 1; days.length < 14; i++) { const dd = new Date(Date.UTC(nowI.getUTCFullYear(), nowI.getUTCMonth(), nowI.getUTCDate() + i)); if (dd.getUTCDay() === 0) continue; days.push(dd); }
  let day = null, slot = null, lang = st.lang, name = '';
  const localTz = (() => { try { return Intl.DateTimeFormat().resolvedOptions().timeZone; } catch (e) { return 'Asia/Kolkata'; } })();
  const localTime = (dd, sl) => { const [hh, mm] = sl.split(':').map(Number); const inst = new Date(Date.UTC(dd.getUTCFullYear(), dd.getUTCMonth(), dd.getUTCDate(), hh, mm) - 330 * 60000); try { return inst.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit', timeZone: localTz }); } catch (e) { return ''; } };
  const isIST = (() => { try { return new Date().getTimezoneOffset() === -330; } catch (e) { return true; } })();
  const fmt12 = sl => { const [hh, mm] = sl.split(':').map(Number); return (hh % 12 || 12) + ':' + String(mm).padStart(2, '0') + ' ' + (hh < 12 ? 'am' : 'pm'); };
  const prev = h('div', { class: 'preview', 'aria-live': 'polite' }), send = h('a', { class: 'btn primary', target: '_blank', rel: 'noopener' }, t('send_wa')), hint = h('p', { class: 'small' });
  const copyBtn = h('button', { class: 'btn', type: 'button' }, t('copy'));
  const msg = () => {
    const sv = SVC.find(k => k === st.svc); const dd = day != null ? days[day] : null;
    const lines = ['Namaste. I would like to request a consultation.', 'Service: ' + (sv ? UI['svc_' + sv][0] : '-'), dd ? 'Day: ' + dd.toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC' }) : null,
      slot ? 'Time: ' + fmt12(slot) + ' India time' + (isIST ? '' : ' (' + localTime(dd, slot) + ' my time, ' + localTz + ')') : null, name ? 'Name: ' + name : null, 'Preferred language: ' + { en: 'English', hi: 'Hindi', bn: 'Bengali', or: 'Odia' }[lang]];
    return lines.filter(Boolean).join('\n');
  };
  const upd = () => {
    const ok = st.svc && day != null && slot; prev.textContent = msg();
    send.setAttribute('href', ok ? waHref(msg()) : '#book'); send.setAttribute('aria-disabled', ok ? 'false' : 'true'); send.style.opacity = ok ? 1 : .45; send.style.pointerEvents = ok ? 'auto' : 'none';
    hint.textContent = ok ? t('wa_note') : w('pick_first');
  };
  send.addEventListener('click', () => track('book_wa_click', { svc: st.svc, lang }));
  copyBtn.addEventListener('click', () => { const m = msg(); const done = () => { copyBtn.textContent = t('copied'); setTimeout(() => copyBtn.textContent = t('copy'), 1500); };
    try { navigator.clipboard.writeText(m).then(done, () => sel()); } catch (e) { sel(); } function sel() { const r = document.createRange(); r.selectNodeContents(prev); const s = getSelection(); s.removeAllRanges(); s.addRange(r); } track('book_copy'); });
  const svcs = h('fieldset', null, h('legend', null, t('step_service')), SVC.map(k => { const r = h('input', { type: 'radio', name: 'svc', value: k, checked: st.svc === k }); r.addEventListener('change', () => { st.svc = k; track('svc_pick', { svc: k }); upd(); }); return h('label', { class: 'opt' }, r, h('span', null, h('b', null, t('svc_' + k)), h('small', null, t('svc_' + k + '_d')))); }));
  const slotBox = h('div', { class: 'slots' });
  const drawSlots = () => { slotBox.replaceChildren(...SLOTS.map(sl => { const r = h('input', { type: 'radio', name: 'slot', value: sl, checked: slot === sl }); r.addEventListener('change', () => { slot = sl; upd(); });
    return h('label', null, r, h('span', null, fmt12(sl) + (!isIST && day != null ? ' · ' + localTime(days[day], sl) + ' ' + t('your_time') : ''))); })); };
  const dayBox = h('div', { class: 'slots' }, days.map((dd, i) => { const r = h('input', { type: 'radio', name: 'day', value: i }); r.addEventListener('change', () => { day = i; drawSlots(); upd(); });
    return h('label', null, r, h('span', null, dd.toLocaleDateString(LOC[st.lang], { weekday: 'short', day: 'numeric', month: 'short', timeZone: 'UTC' }))); }));
  drawSlots();
  const nameIn = h('input', { type: 'text', autocomplete: 'given-name', 'aria-label': t('your_name'), placeholder: t('your_name') }); nameIn.addEventListener('input', () => { name = nameIn.value.trim().slice(0, 60); upd(); });
  const langSel = h('select', { 'aria-label': t('talk_in') }, LANGS.map(l => h('option', { value: l, selected: l === lang }, LANG_LABEL[l]))); langSel.addEventListener('change', () => { lang = langSel.value; upd(); });
  upd();
  return h('div', null, h('h1', null, t('book_h')), h('p', { class: 'lead', style: 'margin-top:12px' }, t('book_p')),
    h('div', { style: 'margin-top:34px' }, svcs,
      h('fieldset', null, h('legend', null, t('step_day')), dayBox), h('fieldset', null, h('legend', null, t('step_time')), slotBox, PLACEHOLDER_HOURS ? h('p', { class: 'small', style: 'margin-top:10px' }, w('hours')) : null),
      h('fieldset', null, h('div', { class: 'picker' }, nameIn, h('label', null, t('talk_in') + ' '), langSel), h('p', { class: 'small' }, t('bk_hint'))),
      prev, h('div', { class: 'row' }, send, copyBtn), hint,
      h('p', null, t('or_call') + ' ', h('b', null, WA_SHOW))));
}
function aboutPage() {
  return h('div', null, h('h1', null, t('about_h')), h('p', { class: 'lead', style: 'margin-top:14px' }, t('about_p1')), h('p', null, t('about_p2')),
    h('p', { class: 'about-q' }, t('about_q')), h('h2', null, t('principles_h')), h('ul', { class: 'principles' }, UI.principles[li()].map(x => h('li', null, x))),
    h('section', { class: 'blk' }, h('h2', null, t('contact')), h('p', null, h('b', null, t('wa_label') + ' / ' + t('phone') + ': '), WA_SHOW), h('div', { class: 'row' }, waLink('btn primary', t('cta_wa'), hello, 'about'), h('a', { class: 'btn', href: '#book' }, t('cta_book')))));
}
function homePage() {
  const city = cityOf(st.city), { c, pl, ymd } = panchangFor(city);
  const evs = h('div'); try { evs.append(datesList(city, 3, 4)); } catch (e) { console.error(e); }
  return h('div', null,
    h('h1', null, t('hero_h')), h('p', { class: 'lead', style: 'margin-top:18px' }, t('hero_p')),
    h('div', { class: 'row', style: 'margin-top:22px' }, h('a', { class: 'btn primary', href: '#book' }, t('cta_book')), waLink('btn', t('cta_wa'), hello, 'hero')),
    lookupBox(true),
    h('section', { class: 'blk' }, h('h2', null, L(PAGES.what.t)), h('p', null, L(PAGES.what.home_p)), h('p', null, h('a', { href: '#astrology' }, L(PAGES.what.read) + ' ›'))),
    h('section', { class: 'blk' }, h('h2', null, t('today_h') + ' ' + city.name), h('div', { class: 'picker' }, citySelect()), todayHead(city, c, ymd), dayLine(c, pl), h('p', null, h('a', { href: '#today' }, t('nav_today') + ' ›'))),
    h('section', { class: 'blk' }, h('h2', null, t('dates_h')), evs, h('p', null, h('a', { href: '#dates' }, t('nav_dates') + ' ›'))),
    h('section', { class: 'blk' }, h('h2', null, t('birth_h')), h('p', { class: 'mute' }, t('birth_p')), birthWidget()),
    h('section', { class: 'blk' }, h('h2', null, t('book_h')), servicesNode(true)),
    h('section', { class: 'blk' }, h('h2', null, t('principles_h')), h('ul', { class: 'principles' }, UI.principles[li()].map(x => h('li', null, x))), h('p', { style: 'margin-top:20px' }, h('a', { href: '#about' }, t('nav_about') + ' ›'))));
}


/* ---------- long-form pages ---------- */
function proseNode(sec) {
  const out = [h('h2', null, Lf(sec.h))];
  if (sec.p) Lf(sec.p).forEach(x => out.push(h('p', null, x)));
  if (sec.l) out.push(h('ul', null, Lf(sec.l).map(x => h('li', null, x))));
  return out;
}
function withNote(build) { usedFallback = false; const body = build(); return { body, note: usedFallback ? h('p', { class: 'note' }, t('g_pending')) : null }; }
function whatPage() {
  const P0 = PAGES.what, r = withNote(() => P0.sec.map(proseNode));
  const head = [h('h1', null, Lf(P0.t)), h('p', { class: 'lead', style: 'margin-top:12px' }, Lf(P0.lead))];
  return h('article', { class: 'g' }, head, usedFallback ? h('p', { class: 'note' }, t('g_pending')) : null, r.body,
    h('p', { style: 'margin-top:36px' }, h('a', { href: '#g-fooled' }, Lf(P0.more) + ' ›')), h('p', null, h('a', { href: '#method' }, Lf(PAGES.soft.method_link) + ' ›')));
}
function methodPage() {
  usedFallback = false; const M = PAGES.method;
  const head = [h('h1', null, Lf(M.t)), h('p', { class: 'lead', style: 'margin-top:12px' }, Lf(M.lead))];
  const body = [h('h2', null, Lf(M.conv_h)), h('ul', null, Lf(M.conv).map(x => h('li', null, x))),
    h('h2', null, Lf(M.check_h)), h('div', { class: 'scroll' }, h('table', { class: 't' }, h('thead', null, h('tr', null, Lf(M.th).map(x => h('th', null, x)))), h('tbody', null, Lf(M.rows).map(r => h('tr', null, r.map(x => h('td', null, x))))))),
    h('h2', null, Lf(M.lim_h)), h('ul', null, Lf(M.lim).map(x => h('li', null, x))), h('p', { class: 'note' }, Lf(M.next))];
  return h('article', { class: 'g' }, head, usedFallback ? h('p', { class: 'note' }, t('g_pending')) : null, body);
}
function softwarePage() {
  usedFallback = false; const S0 = PAGES.soft;
  const head = [h('h1', null, Lf(S0.t)), h('p', { class: 'lead', style: 'margin-top:12px' }, Lf(S0.lead))];
  const items = S0.items.map(it => h('div', { class: 'prod' }, h('h2', null, Lf(it.n)), h('div', { class: 'small' }, it.plat + ' · ' + Lf(it.price) + ' · ' + Lf(S0.status)), h('p', null, Lf(it.d))));
  const body = [items, h('h2', { style: 'margin-top:44px' }, Lf(S0.prom_h)), h('ul', { class: 'principles' }, Lf(S0.prom).map(x => h('li', null, x))),
    h('div', { class: 'row', style: 'margin-top:28px' }, waLink('btn primary', Lf(S0.notify), 'Namaste. Please tell me when the Jyotish software is ready.', 'software')),
    h('p', { style: 'margin-top:20px' }, h('a', { href: '#method' }, Lf(S0.method_link) + ' ›'))];
  return h('div', null, head, usedFallback ? h('p', { class: 'note' }, t('g_pending')) : null, body);
}

/* ---------- shell & routing ---------- */
const root = document.getElementById('app');
function shell(page) {
  const nav = h('nav', { class: 'main', 'aria-label': 'Main' }, ['learn', 'today', 'dates', 'software', 'book', 'about'].map(k => h('a', { href: '#' + k, 'aria-current': st.route === k || (k === 'learn' && (st.route.startsWith('g-') || st.route === 'astrology')) ? 'page' : null }, k === 'software' ? PAGES.nav_software[li()] : t('nav_' + k))));
  const tools = h('div', { class: 'tools' }, LANGS.map(l => h('button', { type: 'button', lang: l, 'aria-pressed': String(l === st.lang), onclick: () => { st.lang = l; store.set('lang', l); track('lang_change', { to: l }); document.documentElement.lang = l; loadFonts(l); draw(); } }, LANG_LABEL[l])),
    h('button', { type: 'button', 'aria-label': w('theme'), title: w('theme'), onclick: () => { const cur = document.documentElement.getAttribute('data-theme'); const dark = cur ? cur === 'dark' : matchMedia('(prefers-color-scheme: dark)').matches; const nx = dark ? 'light' : 'dark'; document.documentElement.setAttribute('data-theme', nx); store.set('theme', nx); } }, '◐'));
  const foot = h('footer', null, h('p', { class: 'footnav' }, h('a', { href: '#astrology' }, L(PAGES.what.t)), h('a', { href: '#method' }, L(PAGES.method.t)), h('a', { href: '#software' }, PAGES.nav_software[li()])), h('p', null, t('foot_disc')), h('p', null, t('foot_priv')), h('p', null, 'Shashwata R. Baliga · ' + t('brand_role') + ' · ' + WA_SHOW));
  return h('div', null, h('header', { class: 'top' }, h('a', { class: 'brand', href: '#home' }, 'Shashwata R. Baliga', h('span', null, t('brand_role'))), nav, tools),
    h('main', { id: 'main' }, page), foot, waLink('wa-float', t('wa_label'), hello, 'float'));
}
function parse() { const x = (location.hash || '').replace(/^#/, ''); return x || 'home'; }
function draw() {
  st.route = parse(); let page;
  try {
    if (st.route.startsWith('g-')) { const g = gById(st.route.slice(2)); page = g ? guidePage(g) : learnPage(); }
    else { const R = { home: homePage, learn: learnPage, today: () => h('div', null, h('h1', null, t('nav_today')), todayFull()), dates: datesPage, book: bookPage, about: aboutPage, astrology: whatPage, method: methodPage, software: softwarePage }; page = (R[st.route] || homePage)(); }
  } catch (e) { console.error(e); page = h('p', null, 'Something went wrong while loading this page. Please reload.'); }
  root.replaceChildren(shell(page));
}
let lastRoute = '';
function route() { const r = parse(); const changed = r !== lastRoute; lastRoute = r; draw(); if (changed) { window.scrollTo(0, 0); track('page_view', { page: r.startsWith('g-') ? 'guide' : r }); } }
window.addEventListener('hashchange', route);
const th = store.get('theme', null); if (th === 'light' || th === 'dark') document.documentElement.setAttribute('data-theme', th);
document.documentElement.lang = st.lang; loadFonts(st.lang);
try { const ref = document.referrer && new URL(document.referrer).hostname; if (ref) track('referrer', { host: ref }); } catch (e) {}
route();
window.__app = { st, search, draw };
})();
