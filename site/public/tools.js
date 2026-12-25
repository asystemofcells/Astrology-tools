/* Client side of the online tools. Everything is worked out here, in the page, by the engine (engine.js). The only files read are this
   site's own (lookup.json). Nothing typed is stored or sent; a place, a tick or a theme is remembered on this device only.
   A page can hold several tools: every element with data-tool="name" is filled in. data-arg passes a tool its extra setting. */
(function () {
  'use strict';
  var D = JSON.parse(document.getElementById('tool-data').textContent);
  var G = D.generic, N = D.names, L = D.lang, UI = D.ui;
  var LOC = { en: 'en-IN', hi: 'hi-IN', bn: 'bn-IN', or: 'or-IN' }[L];
  var RASHI_EN = ['Mesha', 'Vrishabha', 'Mithuna', 'Karka', 'Simha', 'Kanya', 'Tula', 'Vrishchika', 'Dhanu', 'Makara', 'Kumbha', 'Meena'];
  var NAK_EN = ['Ashwini', 'Bharani', 'Krittika', 'Rohini', 'Mrigashira', 'Ardra', 'Punarvasu', 'Pushya', 'Ashlesha', 'Magha', 'Purva Phalguni', 'Uttara Phalguni', 'Hasta', 'Chitra', 'Swati', 'Vishakha', 'Anuradha', 'Jyeshtha', 'Mula', 'Purva Ashadha', 'Uttara Ashadha', 'Shravana', 'Dhanishta', 'Shatabhisha', 'Purva Bhadrapada', 'Uttara Bhadrapada', 'Revati'];
  var DAY_EN = ['Sunday', 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday'];
  var MONTH_EN = ['Chaitra', 'Vaishakha', 'Jyeshtha', 'Ashadha', 'Shravana', 'Bhadrapada', 'Ashwin', 'Kartik', 'Margashirsha', 'Pausha', 'Magha', 'Phalguna'];
  var api = function () { return globalThis.ShashwataEngine; };

  /* ---------- small helpers ---------- */
  function h(tag, attrs, kids) {
    var e = document.createElement(tag);
    for (var k in (attrs || {})) { if (k === 'class') e.className = attrs[k]; else if (k === 'text') e.textContent = attrs[k]; else if (k.slice(0, 2) === 'on') e.addEventListener(k.slice(2), attrs[k]); else if (attrs[k] !== false && attrs[k] != null) e.setAttribute(k, attrs[k] === true ? '' : attrs[k]); }
    [].concat(kids == null ? [] : kids).forEach(function add(c) { if (c == null) return; if (Array.isArray(c)) c.forEach(add); else e.appendChild(typeof c === 'object' ? c : document.createTextNode(String(c))); });
    return e;
  }
  function svg(tag, at, txt) { var e = document.createElementNS('http://www.w3.org/2000/svg', tag); for (var k in at) e.setAttribute(k, at[k]); if (txt != null) e.textContent = txt; return e; }
  function clear(e) { while (e.firstChild) e.removeChild(e.firstChild); return e; }
  function put(e) { [].slice.call(arguments, 1).forEach(function add(c) { if (c == null) return; if (Array.isArray(c)) c.forEach(add); else e.appendChild(typeof c === 'object' ? c : document.createTextNode(String(c))); }); return e; }
  var pad = function (n) { return (n < 10 ? '0' : '') + n; };
  var ymd = function (iso) { return iso.split('-').map(Number); };
  var isoOf = function (d) { return d.getUTCFullYear() + '-' + pad(d.getUTCMonth() + 1) + '-' + pad(d.getUTCDate()); };
  var addDays = function (iso, n) { var p = ymd(iso); return isoOf(new Date(Date.UTC(p[0], p[1] - 1, p[2] + n))); };
  /* The engine gives local text "2026-12-24 06:58"; people read 6:58 am. */
  function clock(hhmm) { var p = hhmm.split(':'), H = +p[0]; return (H % 12 || 12) + ':' + p[1] + (H < 12 ? ' am' : ' pm'); }
  var tm = function (o) { return clock(o.local.split(' ')[1]); };
  var dt = function (o) { return o.local.split(' ')[0]; };
  function fDate(iso, o) { var p = ymd(iso); return new Date(Date.UTC(p[0], p[1] - 1, p[2], 12)).toLocaleDateString(LOC, Object.assign({ timeZone: 'UTC' }, o || { day: 'numeric', month: 'short', year: 'numeric' })); }
  var tmd = function (o, base) { return dt(o) === base ? tm(o) : fDate(dt(o), { day: 'numeric', month: 'short' }) + ', ' + tm(o); };
  var span = function (w) { return w ? tm(w.start) + ' – ' + tm(w.end) : G.none; };
  var until = function (o, base) { return L === 'en' ? G.until + ' ' + tmd(o, base) : tmd(o, base) + ' ' + G.until; };
  var term = function (id, text) { return h('a', { href: D.base + 'term/' + id + '/' }, text); };
  function field(label, input) { return h('label', {}, [label, h('br'), input]); }
  function table(head, rows, now) {
    return h('div', { class: 'scroll', tabindex: '0', role: 'group' }, h('table', { class: 't' }, [head ? h('thead', {}, h('tr', {}, head.map(function (x) { return h('th', { scope: 'col' }, x); }))) : null,
      h('tbody', {}, rows.map(function (r, i) { return h('tr', { class: now === i ? 'now' : null }, r.map(function (c) { return h('td', {}, c); })); }))]));
  }
  function facts(rows) { return h('dl', { class: 'facts' }, rows.map(function (r) { return [h('dt', {}, r[0]), h('dd', {}, [r[1], r[2] ? h('small', {}, r[2]) : null])]; })); }
  var small = function (x) { return h('p', { class: 'small' }, x); };
  function err(msg) { return h('p', { class: 'err', role: 'alert' }, msg); }
  function call(fn) { try { return JSON.parse(fn()); } catch (e) { return { error: String(e && e.message || e) }; } }
  function lang(v, f) { return (v && v[L]) || f; }

  /* ---------- names ---------- */
  var from = function (list, en) { return function (i) { return (list && list[L] || [])[i] || en[i]; }; };
  var rashiName = from(N.rashi, RASHI_EN), nakName = from(N.nak, NAK_EN), dayName = from(N.vara, DAY_EN), monthName = from(N.month, MONTH_EN);
  var grahaName = function (g) { return (N.planet[L] || N.planet.en)[g] || g; };
  function tithiName(t) {
    var n = t.inPaksha, p = t.paksha;
    if (n === 15) return p === 'Shukla' ? (N.purnima[L] || 'Purnima') : (N.amavasya[L] || 'Amavasya');
    return (N.paksha[p] && N.paksha[p][L] || p) + ' ' + ((N.tithi[L] || [])[n - 1] || t.name);
  }
  var yogaName = function (y) { return (N.yoga[L] || [])[y.idx] || y.name; };
  var karanaName = function (k) { var m = N.karana[L]; return (m && m[k.name]) || k.name; };

  /* ---------- places ---------- */
  var store = { get: function (k, d) { try { var v = localStorage.getItem(k); return v == null ? d : v; } catch (e) { return d; } }, set: function (k, v) { try { v == null ? localStorage.removeItem(k) : localStorage.setItem(k, v); } catch (e) { } } };
  var pickers = [], uid = 0;
  /* follow: a change here moves the other place pickers on the page too, so the whole page speaks of one city */
  function placePicker(onchange, label, follow) {
    var id = 'pl' + (++uid);
    var sel = h('select', { id: id }, D.cities.map(function (c) { return h('option', { value: c.id }, c.name); }).concat([h('option', { value: '_other' }, G.other)]));
    sel.value = store.get('place', 'indore'); if (!sel.value) sel.value = 'indore';
    var lat = h('input', { type: 'number', step: 'any', min: -66, max: 66 }), lon = h('input', { type: 'number', step: 'any', min: -180, max: 180 }), tz = h('input', { type: 'text', value: 'Asia/Kolkata' });
    var other = h('div', { class: 'fields', hidden: true }, [field(G.lat, lat), field(G.lon, lon), field(G.tz, tz)]);
    var me = {
      sel: sel, onchange: onchange, el: field(label || G.place, sel), other: other,
      ready: function () { return sel.value !== '_other' || (lat.value !== '' && lon.value !== ''); },
      get: function () { if (sel.value === '_other') return { name: G.other.replace('…', ''), lat: parseFloat(lat.value), lon: parseFloat(lon.value), tz: tz.value.trim() || 'UTC' }; var c = D.cities.find(function (x) { return x.id === sel.value; }); return { name: c.name, lat: c.lat, lon: c.lon, tz: c.iana }; }
    };
    function changed() { other.hidden = sel.value !== '_other'; if (onchange && me.ready()) onchange(); }
    sel.addEventListener('change', function () {
      if (follow !== false && sel.value !== '_other') { store.set('place', sel.value); pickers.forEach(function (p) { if (p !== me && p.sel.value !== sel.value) { p.sel.value = sel.value; p.other.hidden = true; if (p.onchange) p.onchange(); } }); }
      changed();
    });
    [lat, lon, tz].forEach(function (x) { x.addEventListener('change', changed); });
    if (follow !== false) pickers.push(me);
    return me;
  }
  /* the civil date it is now at a place */
  function todayAt(p) { try { return new Intl.DateTimeFormat('en-CA', { timeZone: p.tz, year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date()); } catch (e) { return isoOf(new Date()); } }
  var panchangOf = function (iso, p) { var d = ymd(iso); return call(function () { return api().panchang(d[0], d[1], d[2], p.lat, p.lon, p.tz, p.name); }); };
  /* the Hindu day begins at sunrise: before sunrise it is still yesterday */
  function hinduToday(p) { var iso = todayAt(p), r = panchangOf(iso, p); if (!r.error && Date.now() < r.sunrise.ms) { iso = addDays(iso, -1); r = panchangOf(iso, p); } return r; }

  /* ---------- the day line ---------- */
  function dayLine(p) {
    var a = p.sunrise.ms, b = p.sunset.ms, W = 600, x0 = 8, x1 = W - 8;
    var X = function (ms) { return x0 + (x1 - x0) * Math.min(1, Math.max(0, (ms - a) / (b - a))); };
    var s = svg('svg', { viewBox: '0 0 ' + W + ' 54', role: 'img', 'aria-label': G.sunrise + ' ' + tm(p.sunrise) + ', ' + G.sunset + ' ' + tm(p.sunset) + ', ' + G.rahu + ' ' + span(p.rahuKaal) });
    s.appendChild(svg('rect', { 'class': 'dl-rahu', x: X(p.rahuKaal.start.ms), y: 8, width: X(p.rahuKaal.end.ms) - X(p.rahuKaal.start.ms), height: 20 }));
    if (p.abhijit) s.appendChild(svg('rect', { 'class': 'dl-abh', x: X(p.abhijit.start.ms), y: 28, width: X(p.abhijit.end.ms) - X(p.abhijit.start.ms), height: 14 }));
    s.appendChild(svg('line', { 'class': 'dl-base', x1: x0, x2: x1, y1: 28, y2: 28 }));
    [x0, x1].forEach(function (x) { s.appendChild(svg('line', { 'class': 'dl-tick', x1: x, x2: x, y1: 18, y2: 38 })); });
    var now = Date.now();
    if (now >= a && now <= b) { s.appendChild(svg('line', { 'class': 'dl-now', x1: X(now), x2: X(now), y1: 2, y2: 50 })); s.appendChild(svg('circle', { cx: X(now), cy: 28, r: 4, style: 'fill:var(--accent)' })); }
    return h('div', { class: 'dayline' }, [s,
      h('div', { class: 'row small', style: 'justify-content:space-between;margin-top:6px' }, [h('span', {}, G.sunrise + ' ' + tm(p.sunrise)), h('span', {}, G.sunset + ' ' + tm(p.sunset))]),
      h('div', { class: 'legend' }, [h('span', { class: 'r' }, [h('i'), G.rahu + ' ' + span(p.rahuKaal)]), h('span', { class: 'a' }, [h('i'), G.abhijit + ' ' + span(p.abhijit)])])]);
  }
  function dayHead(r, place) {
    return [h('div', { class: 'today-big' }, tithiName(r.tithi) + ' · ' + nakName(r.nakshatra.idx)),
      h('div', { class: 'mute' }, fDate(r.date, { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }) + ', ' + place.name)];
  }

  /* ---------- the North Indian chart ---------- */
  var HOUSE_AT = [[150, 78], [76, 34], [34, 78], [76, 150], [34, 222], [76, 266], [150, 222], [224, 266], [266, 222], [224, 150], [266, 78], [224, 34]];
  var ABBR = { en: { Sun: 'Su', Moon: 'Mo', Mars: 'Ma', Mercury: 'Me', Jupiter: 'Ju', Venus: 'Ve', Saturn: 'Sa', Rahu: 'Ra', Ketu: 'Ke' }, hi: { Sun: 'सू', Moon: 'चं', Mars: 'मं', Mercury: 'बु', Jupiter: 'गु', Venus: 'शु', Saturn: 'श', Rahu: 'रा', Ketu: 'के' }, bn: { Sun: 'র', Moon: 'চ', Mars: 'ম', Mercury: 'বু', Jupiter: 'বৃ', Venus: 'শু', Saturn: 'শ', Rahu: 'রা', Ketu: 'কে' }, or: { Sun: 'ର', Moon: 'ଚ', Mars: 'ମ', Mercury: 'ବୁ', Jupiter: 'ବୃ', Venus: 'ଶୁ', Saturn: 'ଶ', Rahu: 'ରା', Ketu: 'କେ' } }[L];
  function chart(lagnaSign, signOf, planets, title) {
    var s = svg('svg', { viewBox: '-2 -2 304 304', 'class': 'chart', role: 'img', 'aria-label': title });
    s.appendChild(svg('path', { 'class': 'ln', d: 'M0 0H300V300H0ZM0 0L300 300M300 0L0 300M150 0L300 150L150 300L0 150Z' }));
    for (var i = 0; i < 12; i++) {
      var sign = (lagnaSign + i) % 12, at = HOUSE_AT[i], here = planets.filter(function (g) { return signOf(g) === sign; }).map(function (g) { return ABBR[g.graha] + (g.retrograde && g.graha !== 'Rahu' && g.graha !== 'Ketu' ? '*' : ''); });
      s.appendChild(svg('text', { 'class': 'no', x: at[0], y: at[1] - 12, 'text-anchor': 'middle' }, String(sign + 1)));
      for (var k = 0; k * 3 < here.length; k++) s.appendChild(svg('text', { x: at[0], y: at[1] + 4 + k * 15, 'text-anchor': 'middle' }, here.slice(k * 3, k * 3 + 3).join(' ')));
    }
    return h('figure', {}, [s, h('figcaption', {}, title)]);
  }

  /* ---------- coming dates ---------- */
  var BASE = { ekadashi_s: 'ekadashi', ekadashi_k: 'ekadashi', pradosh_s: 'pradosh', pradosh_k: 'pradosh', sarvapitru: 'shraddha' };
  var GUIDE = { sarvapitru: 'pitrupaksha', shraddha: 'pitrupaksha', ekadashi_s: 'ekadashi', ekadashi_k: 'ekadashi', navratri: 'navratri', durgaashtami: 'navratri', mahanavami: 'navratri', dussehra: 'navratri', dhanteras: 'diwali', narakchaturdashi: 'diwali', diwali: 'diwali', govardhan: 'diwali', bhaidooj: 'diwali' };
  function collect(p, a, b) {
    var A = ymd(a), B = ymd(b), O = D.obsNames, out = [], seen = {}, major = {};
    var r = call(function () { return api().observances(A[0], A[1], A[2], B[0], B[1], B[2], p.lat, p.lon, p.tz, p.name); }); if (r.error) return r;
    function add(id, date, title, win, big, x) { var k = date + id; if (seen[k] || date < a || date > b) return; seen[k] = 1; x = x || {}; out.push({ id: id, date: date, title: title, win: win, major: big, rule: x.rule, alt: x.alt, at: x.instant, place: p }); }
    /* minor: kept by some families or regions only, so left off this list */
    r.festivals.forEach(function (o) { if (!o.minor && o.id !== 'devuthani') add(o.id, o.date, O[o.id] || o.name || o.id, o.window, true, o); });
    r.monthly.forEach(function (o) { if (!o.minor) add(o.id, o.date, (O[BASE[o.id] || o.id] || o.id) + (o.name ? ' · ' + ((D.ekadashi || {})[o.name] || o.name) : ''), o.window, false, o); });
    r.sankrantis.forEach(function (o) { var mk = o.rashi === 9; add(mk ? 'makarsankranti' : 'sankranti', o.date, mk ? O.makarsankranti : L === 'en' ? O.sankranti + ' ' + rashiName(o.rashi) : rashiName(o.rashi) + ': ' + O.sankranti, null, mk, o); });
    for (var y = A[0]; y <= B[0]; y++) { var pp = call(function () { return api().pitruPaksha(y, p.lat, p.lon, p.tz, p.name); }); if (!pp.error) pp.forEach(function (x) { if (!x.date) return; var am = x.label === 'Amavasya'; add(am ? 'sarvapitru' : 'shraddha', x.date, am ? O.sarvapitru : O.shraddha + ' · ' + shraddhaName(x.label), x.window, am, { rule: 'aparahna' }); }); }
    return out.sort(function (x, z) { return x.date < z.date ? -1 : x.date > z.date ? 1 : (z.major ? 1 : 0) - (x.major ? 1 : 0); });
  }
  function shraddhaName(label) { return label === 'Purnima' ? (N.purnima[L] || 'Purnima') : label === 'Amavasya' ? (N.amavasya[L] || 'Amavasya') : tithiName({ inPaksha: +label, paksha: 'Krishna', name: ['Pratipada', 'Dwitiya', 'Tritiya', 'Chaturthi', 'Panchami', 'Shashthi', 'Saptami', 'Ashtami', 'Navami', 'Dashami', 'Ekadashi', 'Dwadashi', 'Trayodashi', 'Chaturdashi'][label - 1] }); }
  /* the times of one day, worked out when it is opened */
  function eventTimes(it) {
    var p = it.place, d = ymd(it.date); if (it.at) return facts([[UI.ev_sankranti, tmd(it.at, it.date)]]); if (!it.win || !it.rule) return null;
    var r = call(function () { return api().observanceTimes(d[0], d[1], d[2], it.id, it.rule, it.win.start.ms, it.win.end.ms, p.lat, p.lon, p.tz, p.name); }); if (r.error) return null;
    var rows = r.lines.filter(function (x) { return x.key !== 'hari_vasara'; }).map(function (x) { return [UI['ev_' + x.key], tmd(x.start, it.date) + (x.end ? ' – ' + tmd(x.end, x.key === 'parana' ? dt(x.start) : it.date) : '')]; });
    return [rows.length ? facts(rows) : null, r.lines.filter(function (x) { return x.key === 'hari_vasara'; }).map(function (x) { return small(UI.ev_hari_vasara.replace('{n}', tmd(x.start, it.date))); }), r.flags.map(function (f) { return small(UI['ev_' + f]); }), it.id === 'rakshabandhan' && !rows.length ? small(UI.ev_bhadra_none) : null];
  }
  var altLine = function (it) { return UI.ev_vaishnava.replace('{n}', fDate(it.alt, { weekday: 'long', day: 'numeric', month: 'long' })); };
  function eventNode(it) {
    var list = D.checklists[BASE[it.id] || it.id] || D.checklists.generic || [];
    var times = h('div'), body = h('div', { class: 'body' }, [times, h('ul', { class: 'check' }, list.map(function (txt, i) {
      var key = 'tk:' + it.date + ':' + it.id + ':' + i, cb = h('input', { type: 'checkbox' }); cb.checked = store.get(key, '') === '1';
      cb.addEventListener('change', function () { store.set(key, cb.checked ? '1' : null); });
      return h('li', {}, h('label', { style: 'display:flex;gap:12px;cursor:pointer;align-items:flex-start;width:100%' }, [cb, h('span', {}, txt)]));
    })), small(UI.practice_varies), GUIDE[it.id] ? h('a', { class: 'small', href: D.base + 'learn/' + GUIDE[it.id] + '/' }, UI.learn_more) : null]);
    return h('details', { class: 'ev', ontoggle: function () { if (!times.firstChild) put(times, eventTimes(it)); } }, [h('summary', {}, [
      h('div', { class: 'd' }, [fDate(it.date, { day: 'numeric' }), h('small', { class: 'mute' }, fDate(it.date, { weekday: 'short' }))]),
      h('div', { class: 'n' + (it.major ? ' major' : '') }, [it.title, it.win ? h('small', { class: 'mute' }, UI.tithi_runs + ' ' + tmd(it.win.start, it.date) + ' – ' + tmd(it.win.end, it.date)) : null, it.alt ? h('small', { class: 'mute' }, altLine(it)) : null]),
      h('span', { class: 'chev', 'aria-hidden': 'true' }, '›')]), body]);
  }
  function eventList(items) {
    var box = h('div'), cur = '';
    items.forEach(function (it) { var m = it.date.slice(0, 7); if (m !== cur) { cur = m; box.appendChild(h('div', { class: 'mon' }, fDate(it.date, { month: 'long', year: 'numeric' }))); } box.appendChild(eventNode(it)); });
    return box;
  }

  /* ---------- birth details ---------- */
  function birthInputs(labels) {
    labels = labels || {};
    var pl = placePicker(null, labels.place || G.birthPlace, false), n = ++uid;
    var date = h('input', { id: 'bd' + n, type: 'date', required: true, min: '1900-01-01', max: '2100-12-31', autocomplete: 'off' }), time = h('input', { id: 'bt' + n, type: 'time', required: true, value: '12:00' });
    return { el: h('div', {}, [h('div', { class: 'fields' }, [field(labels.date || G.birthDate, date), field(labels.time || G.birthTime, time), pl.el]), pl.other]), place: pl, date: date, time: time,
      ok: function () { return !!date.value && !!time.value && pl.ready(); },
      kundali: function (ay, tn, hs) { var d = ymd(date.value), t = time.value.split(':').map(Number), p = pl.get(); return call(function () { return api().kundali(d[0], d[1], d[2], t[0], t[1], p.lat, p.lon, p.tz, p.name, ay || 'lahiri', !!tn, hs || 'whole_sign'); }); } };
  }
  function timeNote(k) { return k.timeStatus === 'Gap' ? h('p', { class: 'note' }, G.gap) : k.timeStatus === 'Ambiguous' ? h('p', { class: 'note' }, G.ambiguous) : null; }
  function dashaTable(k) {
    var now = Date.now(), my = { month: 'short', year: 'numeric' }, cur = -1;
    k.vimshottari.forEach(function (m, i) { if (now >= m.start.ms && now < m.end.ms) cur = i; });
    return table([G.planet, G.start, G.end], k.vimshottari.map(function (m, i) { return [[term(m.lord.toLowerCase(), grahaName(m.lord)), i === cur ? ' · ' + UI.b_now : ''], fDate(dt(m.start), my), fDate(dt(m.end), my)]; }), cur);
  }
  function form(root, parts, label, run) {
    var f = h('form', { novalidate: true }, [parts, h('p', { style: 'margin-top:18px' }, h('button', { class: 'btn', type: 'submit' }, label))]), out = h('div', { 'aria-live': 'polite' });
    f.addEventListener('submit', function (e) { e.preventDefault(); var bad = f.querySelector('input:invalid'); if (bad) { bad.focus(); if (bad.showPicker) try { bad.showPicker(); } catch (x) { } return; } clear(out); run(out); });
    put(root, f, out);
  }

  /* ---------- the tools ---------- */
  var T = {};

  T.today = function (root) {
    var out = h('div'), pl = placePicker(run);
    function run() { var p = pl.get(), r = hinduToday(p); clear(out); put(out, r.error ? err(r.error) : [dayHead(r, p), dayLine(r)]); }
    put(root, h('div', { class: 'picker' }, pl.el), pl.other, out); run();
  };

  T.panchang = function (root) {
    var out = h('div', { 'aria-live': 'polite' }), pl = placePicker(run), date = h('input', { id: 'p-date', type: 'date', min: '1900-01-01', max: '2100-12-31' }), touched = false;
    pl.sel.id = 'p-city';
    var start = hinduToday(pl.get()); date.value = start.date || todayAt(pl.get());
    function run() {
      if (!touched) { var t = hinduToday(pl.get()); if (t.date) date.value = t.date; }
      if (!date.value) return;
      var p = pl.get(), r = panchangOf(date.value, p); clear(out); if (r.error) { put(out, err(r.error)); return; }
      var day = r.date, y = ymd(day), pm = (r.month.idx + (r.tithi.paksha === 'Krishna' ? 1 : 0)) % 12, sam = (y[1] <= 4 && r.month.idx >= 9) ? y[0] + 56 : y[0] + 57;
      put(out, dayHead(r, p), dayLine(r), facts([
        [term('vara', G.weekday), dayName(r.weekday)],
        [term('tithi', G.tithi), tithiName(r.tithi), until(r.tithi.end, day)],
        [term('nakshatra', G.nakshatra), nakName(r.nakshatra.idx) + ' (' + UI.b_pada + ' ' + r.nakshatra.pada + ')', until(r.nakshatra.end, day)],
        [term('yoga_panchang', G.yoga), yogaName(r.yoga), until(r.yoga.end, day)],
        [term('karana', G.karana), karanaName(r.karana), until(r.karana.end, day)],
        [UI.moon_sign, term('rashi_' + (r.moonRashi + 1), rashiName(r.moonRashi))], [UI.sun_sign, term('rashi_' + (r.sunRashi + 1), rashiName(r.sunRashi))],
        [term('lunar_month', G.month), (r.month.adhik ? UI.adhik + ' ' : '') + monthName(r.month.idx) + ' (' + UI.amanta + ')', monthName(pm) + ' (' + UI.purnimanta + ') · ' + UI.samvat + ' ' + sam],
        [term('sunrise', G.sunrise), tm(r.sunrise)], [G.sunset, tm(r.sunset)],
        [term('rahu_kalam', G.rahu), span(r.rahuKaal)], [term('yamagandam', G.yama), span(r.yamaganda)], [term('gulika', G.gulika), span(r.gulika)],
        [term('abhijit', G.abhijit), span(r.abhijit)], [term('brahma_muhurta', G.brahma), span(r.brahmaMuhurta)]]), small(UI.today_note));
    }
    date.addEventListener('change', function () { touched = true; run(); });
    put(root, h('div', { class: 'fields' }, [pl.el, field(G.date, date)]), pl.other, out); run();
  };

  T.coming = function (root) {      // the short list on the home page
    var out = h('div'), pl = placePicker(run);
    function run() { var p = pl.get(), a = todayAt(p), r = collect(p, a, addDays(a, 28)); clear(out); put(out, r.error ? err(r.error) : eventList(r.slice(0, 4))); }
    run(); put(root, out);
  };

  T.dates = function (root) {
    var out = h('div'), pl = placePicker(run), weeks = 10, y0 = +todayAt(pl.get()).slice(0, 4);
    var what = h('select', { id: 'd-what' }, [h('option', { value: 'next' }, UI.next_weeks)].concat([y0, y0 + 1, y0 + 2].map(function (y) { return h('option', { value: y }, UI.whole_year + ' ' + y); })));
    var more = h('p', {}, h('button', { class: 'linkbtn', type: 'button', onclick: function () { weeks += 10; run(); } }, UI.more_dates));
    function run() {
      var p = pl.get(), a = todayAt(p), next = what.value === 'next', r = next ? collect(p, a, addDays(a, weeks * 7)) : collect(p, what.value + '-01-01', what.value + '-12-31');
      clear(out); more.hidden = !next; put(out, r.error ? err(r.error) : eventList(r));
    }
    what.addEventListener('change', run);
    put(root, h('div', { class: 'fields' }, [pl.el, field(UI.show, what)]), pl.other, out, more); run();
  };

  T.fest = function (root, S, arg) {      // the next dates of the festivals a guide page is about
    var set = arg.split(','), out = h('div'), pl = placePicker(run);
    function run() {
      var p = pl.get(), a = todayAt(p), r = collect(p, a, addDays(a, set[0] === 'ekadashi' ? 200 : 400)); clear(out); if (r.error) { put(out, err(r.error)); return; }
      put(out, table(null, r.filter(function (x) { return set.indexOf(x.id) >= 0 || set.indexOf(BASE[x.id]) >= 0; }).map(function (x) { return [x.alt ? [x.title, h('small', { class: 'mute', style: 'display:block' }, altLine(x))] : x.title, fDate(x.date), fDate(x.date, { weekday: 'long' })]; })));
    }
    put(root, h('h2', {}, UI.w_year_dates), h('div', { class: 'picker' }, pl.el), pl.other, out, small(UI.practice_varies)); run();
  };

  T.birth = function (root) {
    var b = birthInputs({ date: UI.b_date, time: UI.b_time, place: UI.b_place }); b.date.id = 'b-date';
    form(root, b.el, UI.b_go, function (out) {
      var k = b.kundali(); if (k.error) { put(out, err(k.error)); return; }
      put(out, timeNote(k), h('p', { class: 'status' }, rashiName(k.moon.rashi) + ' · ' + nakName(k.moon.nakshatra) + ' (' + UI.b_pada + ' ' + k.moon.pada + ')'),
        facts([[UI.moon_sign, term('rashi_' + (k.moon.rashi + 1), rashiName(k.moon.rashi))], [term('nakshatra', G.nakshatra), nakName(k.moon.nakshatra), UI.b_ruler + ': ' + grahaName(k.moon.dashaLord)], [term('lagna', G.lagna), term('rashi_' + (k.lagnaSign + 1), rashiName(k.lagnaSign))]]),
        h('h3', {}, UI.b_dasha), dashaTable(k), small(UI.b_note));
    });
  };

  T.kundali = function (root, S) {
    var b = birthInputs(); b.date.id = 'k-date';
    var pick = function (id, o) { return h('select', { id: id }, o.map(function (x) { return h('option', { value: x[0] }, x[1]); })); };
    var ay = pick('k-ay', [['lahiri', 'Lahiri'], ['raman', 'Raman'], ['krishnamurti', 'Krishnamurti (KP)'], ['true_chitrapaksha', 'True Chitrapaksha']]), nd = pick('k-nd', [['0', G.meanNode], ['1', G.trueNode]]), hs = pick('k-hs', [['whole_sign', 'Whole sign'], ['equal', 'Equal'], ['sripati', 'Sripati (Porphyry)'], ['placidus', 'Placidus']]);
    var set = h('details', { class: 'more' }, [h('summary', {}, G.settings), h('div', { class: 'fields' }, [field(G.ayanamsa, ay), field(G.node, nd), field(G.houses, hs)])]);
    form(root, [b.el, small(G.timeNote), set], G.go, function (out) {
      var k = b.kundali(ay.value, nd.value === '1', hs.value); if (k.error) { put(out, err(k.error)); return; }
      put(out, timeNote(k), h('p', { class: 'status' }, G.lagna + ': ' + rashiName(k.lagnaSign) + ' ' + (k.lagna % 30).toFixed(1) + '°'),
        h('div', { class: 'charts' }, [chart(k.lagnaSign, function (g) { return g.sign; }, k.grahas, S.d1), chart(k.lagnaD9, function (g) { return g.d9; }, k.grahas, S.d9)]),
        table([G.planet, G.sign, G.degree, G.house, G.nakshatra, 'D9', G.dignity], k.grahas.map(function (g) {
          return [[term(g.graha.toLowerCase(), grahaName(g.graha)), g.retrograde && g.graha !== 'Rahu' && g.graha !== 'Ketu' ? [' (', term('retrograde', G.retro), ')'] : null], term('rashi_' + (g.sign + 1), rashiName(g.sign)), g.deg.toFixed(2) + '°', String(g.house), nakName(g.nakshatra) + ' ' + g.pada, rashiName(g.d9), g.dignity.replace(/([A-Z])/g, ' $1').trim()];
        })),
        h('h2', {}, G.dasha), h('p', {}, G.running + ': ' + k.running.map(function (r) { return grahaName(r.lord); }).join(' / ')), dashaTable(k),
        h('h2', {}, G.yogas), h('ul', { class: 'yogas' }, k.yogas.map(function (y) { return h('li', {}, term('yoga_' + y, (D.yogaNames || {})[y] || y.replace(/_/g, ' '))); })), small(G.moreOnYoga),
        h('p', {}, [term('mangal_dosha', mdName()), ': ' + mangal(k)]), small([G.ayanamsa + ' ' + k.ayanamsa.toFixed(4) + '°']));
    });
  };
  function mdName() { return { en: 'Mangal dosha', hi: 'मंगल दोष', bn: 'মঙ্গল দোষ', or: 'ମଙ୍ଗଳ ଦୋଷ' }[L]; }
  function mangal(k) { var m = k.mangalDosha, f = [m.fromLagna ? G.lagna : null, m.fromMoon ? grahaName('Moon') : null, m.fromVenus ? grahaName('Venus') : null].filter(Boolean); return !f.length ? G.md_no : G.md_yes + ' (' + G.md_from + ': ' + f.join(', ') + ')' + (m.cancellations.length ? '; ' + G.md_cancel + ': ' + m.cancellations.join('; ') : ''); }

  T.matching = function (root) {
    var a = birthInputs(), c = birthInputs(); a.date.id = 'mb-date'; c.date.id = 'mg-date';
    var koota = { Varna: 'koota_varna', Vashya: 'koota_vashya', Tara: 'koota_tara', Yoni: 'koota_yoni', 'Graha Maitri': 'koota_graha_maitri', Gana: 'koota_gana', Bhakoot: 'koota_bhakoot', Nadi: 'koota_nadi' };
    form(root, [h('h2', { class: 'who' }, G.boy), a.el, h('h2', { class: 'who' }, G.girl), c.el], G.go, function (out) {
      var kb = a.kundali(), kg = c.kundali(); if (kb.error || kg.error) { put(out, err(kb.error || kg.error)); return; }
      var r = call(function () { return api().matching(kb.grahas[1].lon, kg.grahas[1].lon); }); if (r.error) { put(out, err(r.error)); return; }
      put(out, h('p', { class: 'score' }, r.total + ' / ' + r.max), h('p', { class: 'note' }, G.n_match),
        table([G.koota, G.score, ''], r.koota.map(function (x) { return [term(koota[x.name], x.name), x.score + ' / ' + x.max, h('div', { class: 'bar', 'aria-hidden': 'true' }, h('i', { style: 'width:' + (100 * x.score / x.max) + '%' }))]; })),
        h('h2', {}, mdName()), h('p', {}, G.boy + ': ' + mangal(kb) + '.'), h('p', {}, G.girl + ': ' + mangal(kg) + '.'),
        h('h2', {}, term('dashakoot', 'Dashakoot')), table([G.koota, G.matches], r.dashakoot.map(function (x) { return [term('porutham_' + x.name.toLowerCase().replace(/ /g, '_'), x.name), x.ok ? G.ok : G.no]; })));
    });
  };

  T.muhurta = function (root) {
    var out = h('div', { 'aria-live': 'polite' }), pl = placePicker(run), date = h('input', { id: 'm-date', type: 'date', value: todayAt(pl.get()) }), b = birthInputs();
    function run() {
      if (!date.value) return; var d = ymd(date.value), p = pl.get(), r = call(function () { return api().muhurta(d[0], d[1], d[2], p.lat, p.lon, p.tz, p.name); });
      clear(out); if (r.error) { put(out, err(r.error)); return; }
      var now = Date.now(), at = function (l) { for (var i = 0; i < l.length; i++) if (now >= l[i].start.ms && now < l[i].end.ms) return i; };
      if (b.ok()) { var k = b.kundali(); if (!k.error) { var s = call(function () { return api().dayStrength(k.grahas[1].lon, d[0], d[1], d[2], p.lat, p.lon, p.tz); });
        if (!s.error) put(out, h('h2', {}, G.tara), facts([[term('tarabala', 'Tarabala'), s.tara, s.taraFavourable ? G.auspicious : G.inauspicious], [term('chandrabala', 'Chandrabala'), s.chandrabala ? G.auspicious : G.inauspicious]])); } }
      put(out, h('h2', {}, term('choghadiya', { en: 'Choghadiya', hi: 'चौघड़िया', bn: 'চৌঘড়িয়া', or: 'ଚୌଘଡ଼ିଆ' }[L])),
        [false, true].map(function (night) { var l = r.choghadiya.filter(function (c) { return c.night === night; }); return [h('h3', {}, night ? G.night : G.day), table([G.when, '', G.quality], l.map(function (c) { return [tm(c.start) + ' – ' + tm(c.end), term('choghadiya_' + c.name.toLowerCase(), c.name), G[c.nature]]; }), at(l))]; }), small(G.n_muhurta),
        h('h2', {}, term('hora', { en: 'Hora', hi: 'होरा', bn: 'হোরা', or: 'ହୋରା' }[L])), table([G.when, G.planet], r.hora.map(function (x) { return [tm(x.start) + ' – ' + tm(x.end), term(x.lord.toLowerCase(), grahaName(x.lord))]; }), at(r.hora)));
    }
    [date, b.date, b.time, b.place.sel].forEach(function (e) { e.addEventListener('change', run); });
    put(root, h('div', { class: 'fields' }, [pl.el, field(G.date, date)]), pl.other, h('details', { class: 'more' }, [h('summary', {}, G.tara), b.el]), out); run();
  };

  T.pitru = function (root) {
    var out = h('div'), pl = placePicker(run), y = +todayAt(pl.get()).slice(0, 4), rows = function (yr) { var p = pl.get(); return call(function () { return api().pitruPaksha(yr, p.lat, p.lon, p.tz, p.name); }); };
    var last = rows(y); if (!last.error && last.length && (last[last.length - 1].date || '9999') < todayAt(pl.get())) y++;
    var yr = h('input', { id: 'r-year', type: 'number', value: y, min: 1900, max: 2100 });
    function run() {
      if (!yr.checkValidity()) return; var r = rows(+yr.value); clear(out); if (r.error) { put(out, err(r.error)); return; }
      put(out, table([G.tithi, G.date, G.weekday], r.filter(function (x) { return x.date; }).map(function (x) { return [shraddhaName(x.label), fDate(x.date, { day: 'numeric', month: 'short' }), fDate(x.date, { weekday: 'long' })]; })), small(UI.practice_varies));
    }
    yr.addEventListener('change', run); put(root, h('div', { class: 'fields' }, [pl.el, field(G.year, yr)]), pl.other, out); run();
  };

  T.sade = function (root, S) {
    var y = +todayAt({ tz: 'Asia/Kolkata' }).slice(0, 4), box = h('div', { 'aria-live': 'polite' }), out = h('div');
    var y0 = h('input', { id: 's-from', type: 'number', value: y - 5, min: 1900, max: 2100 }), y1 = h('input', { id: 's-to', type: 'number', value: y + 30, min: 1900, max: 2100 }), sel = null;
    var W = { Rising: UI.w_first, Peak: UI.w_peak, Setting: UI.w_last, Fourth: UI.w_dhaiya, Eighth: UI.w_dhaiya };
    var get = function (s, a, b) { return call(function () { return api().sadeSati(s, a, b, 22.7, 75.9, 'Asia/Kolkata'); }); };
    function run() {
      if (sel == null) return; var now = Date.now(), r = get(sel, +y0.value, +y1.value), cur = get(sel, y - 1, y + 1); clear(box); clear(out); if (r.error || cur.error) { put(box, err(r.error || cur.error)); return; }
      var c = cur.filter(function (w) { return now >= w.from.ms && now < w.to.ms; })[0], at = -1; r.forEach(function (w, i) { if (now >= w.from.ms && now < w.to.ms) at = i; });
      put(box, h('p', { class: 'status' }, c ? W[c.phase] : UI.w_none), small(UI.w_note));
      put(out, table([G.phase, G.start, G.end], r.map(function (w) { return [G['ph_' + w.phase], fDate(dt(w.from)), fDate(dt(w.to))]; }), at), h('div', { class: 'fields' }, [field(S.from, y0), field(S.to, y1)]), small(G.n_sade));
    }
    var btns = h('div', { class: 'signs', role: 'group', 'aria-label': UI.w_moon_pick }, RASHI_EN.map(function (_, i) {
      return h('button', { type: 'button', 'aria-pressed': 'false', onclick: function (e) { sel = i; [].forEach.call(btns.children, function (x) { x.setAttribute('aria-pressed', x === e.currentTarget); }); run(); } }, rashiName(i));
    }));
    [y0, y1].forEach(function (e) { e.addEventListener('change', run); });
    var birth = h('a', { href: D.base + 'tools/birth/' }, UI.birth_h);
    /* the sign whose middle phase is running is the sign Shani is in */
    for (var i = 0, n = Date.now(); i < 12; i++) { var pk = [].concat(get(i, y - 3, y + 3)).filter(function (w) { return w.phase === 'Peak' && n >= w.from.ms && n < w.to.ms; })[0]; if (pk) { put(root, h('p', {}, [h('b', {}, UI.w_saturn_now + ' ' + rashiName(i) + '.'), ' ', UI.w_saturn_next + ' ' + fDate(dt(pk.to)) + '.'])); break; } }
    put(root, h('p', { class: 'small', style: 'margin-top:20px' }, [UI.w_moon_pick + ' (', birth, ')']), btns, box, out);
  };

  T.rahukaal = function (root) {
    var out = h('div'), pl = placePicker(run);
    function run() {
      var p = pl.get(), t = todayAt(p), rows = [];
      for (var i = 0; i < 7; i++) { var r = panchangOf(addDays(t, i), p); if (!r.error) rows.push([dayName(r.weekday), fDate(r.date, { day: 'numeric', month: 'short' }), span(r.rahuKaal)]); }
      clear(out); put(out, table([G.weekday, G.date, G.rahu], rows, 0), small(G.n_rahu));
    }
    put(root, h('div', { class: 'picker' }, pl.el), pl.other, out); run();
  };

  T.eclipse = function (root, S) {
    var out = h('div'), pl = placePicker(run), y = +todayAt(pl.get()).slice(0, 4), a = h('input', { id: 'e-from', type: 'number', value: y, min: 1900, max: 2100 }), b = h('input', { id: 'e-to', type: 'number', value: y + 2, min: 1900, max: 2100 });
    function run() {
      var p = pl.get(), r = call(function () { return api().eclipses(+a.value, +b.value, p.lat, p.lon, p.tz, p.name); });
      clear(out); if (r.error) { put(out, err(r.error)); return; }
      var now = Date.now(); if (+a.value === y) r = r.filter(function (x) { return x.peak.ms > now - 864e5; });
      put(out, table([G.event, G.peak, ''], r.map(function (x) { return [[x.solar ? G.solar : G.lunar, ' (' + (G['k_' + x.kind.toLowerCase()] || x.kind) + ')'], fDate(dt(x.peak)) + ', ' + tm(x.peak), !x.seen ? G.notVisible : [UI.ecl_seen.replace('{n}', tmd(x.seen.start, dt(x.peak)) + ' – ' + tmd(x.seen.end, dt(x.peak))), h('small', { class: 'mute', style: 'display:block' }, UI.ecl_sutak.replace('{n}', tmd(x.sutak, dt(x.peak))))]]; })), small(G.n_sutak));
    }
    [a, b].forEach(function (e) { e.addEventListener('change', run); });
    put(root, h('div', { class: 'fields' }, [pl.el, field(S.from, a), field(S.to, b)]), pl.other, out); run();
  };

  T.tithi = function (root, S) {
    var b = birthInputs({ date: S.odate, time: S.otime, place: S.oplace }); b.date.id = 't-date';
    var radio = function (v, on) { var r = h('input', { type: 'radio', name: 'tfk', value: v }); r.checked = on; return h('label', {}, [r, h('span', {}, S[v])]); };
    var kinds = h('fieldset', {}, [h('legend', {}, S.rule), h('div', { class: 'slots' }, [radio('aparahna', true), radio('sunrise', false)])]);
    form(root, [kinds, b.el], G.go, function (out) {
      var rule = kinds.querySelector('input:checked').value, d = ymd(b.date.value), t = b.time.value.split(':').map(Number), p = b.place.get(), today = todayAt(p), y = +today.slice(0, 4), first = null, found = [];
      for (var i = 0; i < 4 && found.length < 2; i++) {
        var r = call(function () { return api().tithiAnniversary(d[0], d[1], d[2], t[0], t[1], p.lat, p.lon, p.tz, p.name, y + i, rule); });
        if (r.error) { put(out, err(r.error)); return; } first = first || r;
        r.dates.forEach(function (x) { if (x.date >= today && found.length < 2 && found.indexOf(x.date) < 0) found.push(x.date); });
      }
      var full = { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }, mi = MONTH_EN.indexOf(first.originalMonth), pm = (mi + (first.paksha === 'Krishna' ? 1 : 0)) % 12;
      put(out, h('p', { class: 'small', style: 'margin:28px 0 0' }, S.was), h('p', { class: 'status' }, tithiName({ inPaksha: first.tithiInPaksha, paksha: first.paksha, name: first.originalTithiName || shraddhaPlain(first.tithiInPaksha) }) + ', ' + monthName(mi)),
        small(monthName(mi) + ' (' + UI.amanta + ') · ' + monthName(pm) + ' (' + UI.purnimanta + ')'),
        found[0] ? [h('p', { class: 'small', style: 'margin:22px 0 0' }, S.next), h('p', { class: 'status' }, fDate(found[0], full))] : h('p', {}, S.none), found[1] ? h('p', {}, S.then + ' ' + fDate(found[1], full) + '.') : null,
        first.originalAdhik ? h('p', { class: 'note' }, S.adhik) : null, small(rule === 'aparahna' ? S.note_sh : S.note_bd), small(UI.practice_varies));
    });
  };
  function shraddhaPlain(n) { return ['Pratipada', 'Dwitiya', 'Tritiya', 'Chaturthi', 'Panchami', 'Shashthi', 'Saptami', 'Ashtami', 'Navami', 'Dashami', 'Ekadashi', 'Dwadashi', 'Trayodashi', 'Chaturdashi'][n - 1] || ''; }

  /* ---------- word lookup ---------- */
  function norm(s) {
    s = s.normalize('NFKC').toLowerCase(); var out = '';
    for (var ch of s) { var c = ch.codePointAt(0), isM = /\p{M}/u.test(ch), isLMN = /[\p{L}\p{M}\p{N}]/u.test(ch); if (isM && c < 0x0900) continue; out += isLMN ? ch : ' '; }
    return out.replace(/\s+/g, ' ').trim();
  }
  function embed(text, dim) {
    var s = ' ' + norm(text) + ' ', counts = {}, v = new Array(dim).fill(0), enc = new TextEncoder(), M = (1n << 64n) - 1n;
    var chars = Array.from(s);
    for (var i = 0; i < Math.max(chars.length - 2, 1); i++) { var g = chars.slice(i, i + 3).join(''); counts[g] = (counts[g] || 0) + 1; }
    for (var g2 in counts) {
      var hsh = 0xcbf29ce484222325n; enc.encode(g2).forEach(function (b) { hsh = ((hsh ^ BigInt(b)) * 0x100000001b3n) & M; });
      v[Number(hsh % BigInt(dim))] += (((hsh >> 63n) & 1n) ? 1 : -1) * (1 + Math.log(counts[g2]));
    }
    var n = Math.sqrt(v.reduce(function (a, x) { return a + x * x; }, 0)) || 1; return v.map(function (x) { return Math.round(x / n * 127); });
  }
  T.lookup = function (root, S, arg) {
    var n = ++uid, q = h('input', { id: 'q', class: 'q', type: 'search', placeholder: UI.lookup_ph, autocomplete: 'off', 'aria-label': UI.lookup_h, 'aria-describedby': 'q-help' }), out = h('ul', { class: 'results', 'aria-live': 'polite' }), idx = null, asked = false, max = +arg || 8;
    function show(keys) {
      clear(out); if (!keys.length) { put(out, h('li', {}, h('span', { style: 'display:block;padding:14px 0' }, UI.lookup_none))); return; }
      put(out, keys.map(function (k) {
        var e = idx.entries[k], isG = k.indexOf('guide:') === 0, id = k.split(':')[1];
        return h('li', {}, h('a', { href: D.base + (isG ? 'learn/' + id : 'term/' + id) + '/' }, [h('b', {}, lang(e.t, e.t.en)), h('span', {}, lang(e.one, e.one.en))]));
      }));
    }
    function run() {
      if (!idx) return; var v = q.value; if (norm(v).length < 2) { clear(out); return; }
      var exact = (idx.aliases[norm(v)] || []).map(function (a) { return a.kind + ':' + a.id; });
      var qv = embed(v, idx.dim), sc = idx.items.map(function (it) { var d = 0; for (var i = 0; i < qv.length; i++) d += qv[i] * it.v[i]; return [d / (127 * 127), it.k]; }).sort(function (a, b) { return b[0] - a[0]; });
      var near = sc.filter(function (x) { return x[0] > 0.2; }).slice(0, 6).map(function (x) { return x[1]; }), keys = exact.concat(near.filter(function (k) { return exact.indexOf(k) < 0; }));
      /* the full guide pages come first, and a word whose guide is already listed is left out */
      var g = keys.filter(function (k) { return k.indexOf('guide:') === 0; }), rest = keys.filter(function (k) { return g.indexOf(k) < 0 && !(idx.entries[k].g && g.indexOf('guide:' + idx.entries[k].g) >= 0 && exact.indexOf(k) < 0); });
      show(g.concat(rest).slice(0, max));
    }
    function load() { if (asked) return; asked = true; fetch(D.root + 'lookup.json').then(function (r) { return r.json(); }).then(function (j) { idx = j; run(); }).catch(function () { asked = false; }); }
    q.addEventListener('focus', load); q.addEventListener('input', function () { load(); run(); });
    put(root, h('p', { id: 'q-help', class: 'small hint' }, UI.lookup_p), q, out);
  };

  T.widget = function (root, S) {
    var origin = D.site, code = '<script src="' + origin + '/widget.js" data-city="indore" data-lang="' + L + '"><\/script>', live = h('div', { id: 'widget-live' });
    var copy = h('button', { class: 'btn', type: 'button', onclick: function () { var ok = function () { copy.textContent = UI.copied; setTimeout(function () { copy.textContent = UI.copy; }, 1500); }; try { navigator.clipboard.writeText(code).then(ok, function () { }); } catch (e) { } } }, UI.copy);
    put(root, h('p', {}, S.put), h('pre', { tabindex: '0' }, h('code', { text: code })), copy, h('p', { class: 'small', style: 'margin-top:14px' }, S.small), h('h2', {}, S.preview), live);
    var s = document.createElement('script'); s.src = D.root + 'widget.js'; s.setAttribute('data-city', 'indore'); s.setAttribute('data-lang', L); s.setAttribute('data-target', 'widget-live'); document.body.appendChild(s);
  };

  [].forEach.call(document.querySelectorAll('[data-tool]'), function (root) {
    var id = root.getAttribute('data-tool'); if (!T[id]) return; clear(root); root.classList.remove('today-wait');
    try { T[id](root, D.strings[id] || {}, root.getAttribute('data-arg') || ''); } catch (e) { put(root, err(String(e && e.message || e))); throw e; }
  });
})();
