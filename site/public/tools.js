/* Client side of the online tools. Everything is computed here, in the page, by the engine (engine.js). No network calls except
   reading this site's own static files (lookup.json). Nothing typed is stored or sent. */
(function () {
  'use strict';
  var D = JSON.parse(document.getElementById('tool-data').textContent);
  var root = document.getElementById('tool'), G = D.generic, S = D.strings, N = D.names, L = D.lang, UI = D.ui;
  var RASHI_EN = ['Mesha', 'Vrishabha', 'Mithuna', 'Karka', 'Simha', 'Kanya', 'Tula', 'Vrishchika', 'Dhanu', 'Makara', 'Kumbha', 'Meena'];
  var GRAHA_EN = { Sun: 'Sun', Moon: 'Moon', Mars: 'Mars', Mercury: 'Mercury', Jupiter: 'Jupiter', Venus: 'Venus', Saturn: 'Saturn', Rahu: 'Rahu', Ketu: 'Ketu' };
  var NAK_EN = ['Ashwini', 'Bharani', 'Krittika', 'Rohini', 'Mrigashira', 'Ardra', 'Punarvasu', 'Pushya', 'Ashlesha', 'Magha', 'Purva Phalguni', 'Uttara Phalguni', 'Hasta', 'Chitra', 'Swati', 'Vishakha', 'Anuradha', 'Jyeshtha', 'Mula', 'Purva Ashadha', 'Uttara Ashadha', 'Shravana', 'Dhanishta', 'Shatabhisha', 'Purva Bhadrapada', 'Uttara Bhadrapada', 'Revati'];
  var VARA_EN = ['Ravivara', 'Somavara', 'Mangalavara', 'Budhavara', 'Guruvara', 'Shukravara', 'Shanivara'];
  var MONTH_EN = ['Chaitra', 'Vaishakha', 'Jyeshtha', 'Ashadha', 'Shravana', 'Bhadrapada', 'Ashwin', 'Kartik', 'Margashirsha', 'Pausha', 'Magha', 'Phalguna'];
  var api = function () { return globalThis.ShashwataEngine; };

  /* ---------- small helpers ---------- */
  function h(tag, attrs, kids) {
    var e = document.createElement(tag);
    for (var k in (attrs || {})) { if (k === 'class') e.className = attrs[k]; else if (k === 'text') e.textContent = attrs[k]; else if (k === 'html') e.innerHTML = attrs[k]; else if (k.slice(0, 2) === 'on') e.addEventListener(k.slice(2), attrs[k]); else if (attrs[k] !== false && attrs[k] != null) e.setAttribute(k, attrs[k] === true ? '' : attrs[k]); }
    (kids || []).forEach(function (c) { if (c != null) e.appendChild(typeof c === 'string' ? document.createTextNode(c) : c); });
    return e;
  }
  function clear(e) { while (e.firstChild) e.removeChild(e.firstChild); return e; }
  var pad = function (n) { return (n < 10 ? '0' : '') + n; };
  var tm = function (o) { return o.local.split(' ')[1]; };
  var dt = function (o) { return o.local.split(' ')[0]; };
  var tmd = function (o, base) { return dt(o) === base ? tm(o) : dt(o).slice(5) + ' ' + tm(o); };
  var termHref = function (id) { return D.base + 'term/' + id + '/'; };
  var term = function (id, text) { return h('a', { href: termHref(id) }, [text]); };
  function field(label, input, id) { return h('div', {}, [h('label', { for: id }, [label]), input]); }
  function row(k, v) { return h('div', { class: 'row' }, [h('div', { class: 'k' }, [k]), h('div', { class: 'v' }, [].concat(v))]); }
  function table(head, rows) { return h('table', { tabindex: '0' }, [h('thead', {}, [h('tr', {}, head.map(function (x) { return h('th', {}, [x]); }))]), h('tbody', {}, rows.map(function (r) { return h('tr', {}, r.map(function (c) { return h('td', {}, [].concat(c)); })); }))]); }
  function today() { var d = new Date(); return { y: d.getFullYear(), m: d.getMonth() + 1, d: d.getDate() }; }
  function isoToday() { var t = today(); return t.y + '-' + pad(t.m) + '-' + pad(t.d); }
  function parts(iso) { var p = iso.split('-').map(Number); return { y: p[0], m: p[1], d: p[2] }; }
  function lang(v, f) { return (v && v[L]) || f; }
  var rashiName = function (i) { return (N.rashi[L] || [])[i] || RASHI_EN[i]; };
  var nakName = function (i) { return (N.nak[L] || [])[i] || NAK_EN[i]; };
  var varaName = function (i) { return (N.vara[L] || [])[i] || VARA_EN[i]; };
  var monthName = function (i) { return (N.month[L] || [])[i] || MONTH_EN[i]; };
  var grahaName = function (g) { var m = N.planet[L] || N.planet.en; return m[g] || g; };
  function tithiName(t) {
    var n = t.inPaksha, p = t.paksha;
    if (n === 15) return p === 'Shukla' ? (N.purnima[L] || 'Purnima') : (N.amavasya[L] || 'Amavasya');
    var base = (N.tithi[L] || [])[n - 1] || t.name;
    var pk = N.paksha[p] && N.paksha[p][L] || p;
    return pk + ' ' + base;
  }
  var yogaName = function (y) { return (N.yoga[L] || [])[y.idx] || y.name; };
  var karanaName = function (k) { var m = N.karana[L]; return (m && m[k.name]) || k.name; };

  /* ---------- places ---------- */
  var store = { get: function (k, d) { try { var v = localStorage.getItem(k); return v == null ? d : v; } catch (e) { return d; } }, set: function (k, v) { try { localStorage.setItem(k, v); } catch (e) { } } };
  function placePicker(prefix, label) {
    var sel = h('select', { id: prefix + '-city' }, D.cities.map(function (c) { return h('option', { value: c.id }, [c.name]); }).concat([h('option', { value: '_other' }, ['…'])]));
    sel.value = store.get('place', 'indore'); if (!sel.value) sel.value = 'indore';
    var lat = h('input', { id: prefix + '-lat', type: 'number', step: 'any', placeholder: 'lat' }), lon = h('input', { id: prefix + '-lon', type: 'number', step: 'any', placeholder: 'lon' }), tz = h('input', { id: prefix + '-tz', placeholder: 'Asia/Kolkata' });
    var other = h('div', { class: 'fields', hidden: true }, [field('Latitude', lat, prefix + '-lat'), field('Longitude', lon, prefix + '-lon'), field('Time zone (IANA)', tz, prefix + '-tz')]);
    sel.addEventListener('change', function () { other.hidden = sel.value !== '_other'; if (sel.value !== '_other') store.set('place', sel.value); });
    other.hidden = sel.value !== '_other';
    return {
      el: h('div', {}, [field(label || G.place, sel, prefix + '-city'), other]),
      get: function () { if (sel.value === '_other') return { name: 'Custom', lat: parseFloat(lat.value), lon: parseFloat(lon.value), tz: tz.value.trim() || 'UTC' }; var c = D.cities.find(function (x) { return x.id === sel.value; }); return { name: c.name, lat: c.lat, lon: c.lon, tz: c.iana }; }
    };
  }
  function call(fn) { try { return JSON.parse(fn()); } catch (e) { return { error: String(e && e.message || e) }; } }
  function err(msg) { return h('p', { class: 'err', role: 'alert' }, [msg]); }

  /* ---------- the day line ---------- */
  function dayLine(p) {
    var a = p.sunrise.ms, b = p.sunset.ms, W = 720, x0 = 24, x1 = W - 24;
    var X = function (ms) { return x0 + (ms - a) / (b - a) * (x1 - x0); };
    var ns = 'http://www.w3.org/2000/svg', s = document.createElementNS(ns, 'svg'); s.setAttribute('viewBox', '0 0 ' + W + ' 64'); s.setAttribute('role', 'img');
    s.setAttribute('aria-label', G.sunrise + ' ' + tm(p.sunrise) + ', ' + G.sunset + ' ' + tm(p.sunset));
    function add(tag, at, txt) { var e = document.createElementNS(ns, tag); for (var k in at) e.setAttribute(k, at[k]); if (txt != null) e.textContent = txt; s.appendChild(e); return e; }
    function win(w, cls) { if (!w) return; add('rect', { x: X(w.start.ms), y: 18, width: Math.max(X(w.end.ms) - X(w.start.ms), 2), height: 14, 'class': cls }); }
    win(p.gulika, 'win-bad'); win(p.yamaganda, 'win-bad'); win(p.rahuKaal, 'win-bad'); win(p.abhijit, 'win-good');
    add('line', { x1: x0, x2: x1, y1: 25, y2: 25, 'class': 'bar' });
    add('circle', { cx: x0, cy: 25, r: 4, 'class': 'sun' }); add('circle', { cx: x1, cy: 25, r: 4, 'class': 'sun' });
    add('text', { x: x0, y: 52, 'text-anchor': 'start' }, tm(p.sunrise)); add('text', { x: x1, y: 52, 'text-anchor': 'end' }, tm(p.sunset));
    var now = Date.now(); if (now > a && now < b) add('line', { x1: X(now), x2: X(now), y1: 10, y2: 40, 'class': 'now' });
    var wrap = h('div', { class: 'dayline' }, [s]);
    wrap.appendChild(h('div', { class: 'legend' }, [h('span', {}, [h('i', { class: 'lg-bad', style: 'background:var(--wash)' }), G.rahu + ', ' + G.yama + ', ' + G.gulika]), h('span', {}, [h('i', { style: 'background:var(--wash2)' }), G.abhijit])]));
    return wrap;
  }

  /* ---------- tools ---------- */
  var T = {};

  T.panchang = function () {
    var pl = placePicker('p'), date = h('input', { id: 'p-date', type: 'date', value: isoToday() }), out = h('div', { 'aria-live': 'polite' });
    function run() {
      var d = parts(date.value), p = pl.get(), r = call(function () { return api().panchang(d.y, d.m, d.d, p.lat, p.lon, p.tz, p.name); });
      clear(out); if (r.error) { out.appendChild(err(r.error)); return; }
      var day = r.date;
      out.appendChild(dayLine(r));
      out.appendChild(h('div', { class: 'rows' }, [
        row(term('vara', G.weekday), varaName(r.weekday)),
        row(term('tithi', G.tithi), [tithiName(r.tithi) + ' ' + G.until + ' ' + tmd(r.tithi.end, day)]),
        row(term('nakshatra', G.nakshatra), [nakName(r.nakshatra.idx) + ', ' + r.nakshatra.pada + ' ' + G.until + ' ' + tmd(r.nakshatra.end, day)]),
        row(term('yoga_panchang', G.yoga), [yogaName(r.yoga) + ' ' + G.until + ' ' + tmd(r.yoga.end, day)]),
        row(term('karana', G.karana), [karanaName(r.karana) + ' ' + G.until + ' ' + tmd(r.karana.end, day)]),
        row(term('lunar_month', G.month), [monthName(r.month.idx) + (r.month.adhik ? ' (' + (S.adhik || 'Adhik') + ')' : '')]),
        row(UI.moon_sign, [term('rashi_' + (r.moonRashi + 1), rashiName(r.moonRashi))]), row(UI.sun_sign, [term('rashi_' + (r.sunRashi + 1), rashiName(r.sunRashi))]),
        row(term('sunrise', G.sunrise), tm(r.sunrise)), row(G.sunset, tm(r.sunset)),
        row(term('rahu_kalam', G.rahu), tm(r.rahuKaal.start) + ' – ' + tm(r.rahuKaal.end)), row(term('yamagandam', G.yama), tm(r.yamaganda.start) + ' – ' + tm(r.yamaganda.end)),
        row(term('gulika', G.gulika), tm(r.gulika.start) + ' – ' + tm(r.gulika.end)), row(term('abhijit', G.abhijit), r.abhijit ? tm(r.abhijit.start) + ' – ' + tm(r.abhijit.end) : G.none),
        row(term('brahma_muhurta', G.brahma), tm(r.brahmaMuhurta.start) + ' – ' + tm(r.brahmaMuhurta.end))]));
      out.appendChild(h('p', { class: 'small' }, [UI.today_note]));
    }
    [date, pl.el.querySelector('select')].forEach(function (e) { e.addEventListener('change', run); });
    root.appendChild(h('div', { class: 'fields' }, [pl.el, field(G.date, date, 'p-date')])); root.appendChild(out); run();
  };

  T.dates = function () {
    var pl = placePicker('d'), yr = h('input', { id: 'd-year', type: 'number', value: today().y, min: 1900, max: 2100 }), out = h('div');
    var idOf = { ekadashi_s: 'ekadashi', ekadashi_k: 'ekadashi', pradosh_s: 'pradosh', pradosh_k: 'pradosh' };
    function name(o) { var id = o.id; return (o.name ? o.name + ' ' : '') + (D.obsNames[idOf[id] || id] || id); }
    function check(id) { var c = D.checklists[idOf[id] || id] || D.checklists.generic; if (!c) return null; return h('details', {}, [h('summary', {}, [S.practice || UI.practice_varies]), h('ul', {}, c.map(function (x) { return h('li', {}, [x]); })), h('p', { class: 'small' }, [UI.practice_varies])]); }
    function run() {
      var y = +yr.value, p = pl.get(), r = call(function () { return api().observances(y, 1, 1, y, 12, 31, p.lat, p.lon, p.tz, p.name); });
      clear(out); if (r.error) { out.appendChild(err(r.error)); return; }
      var all = r.festivals.concat(r.monthly).map(function (o) { return { date: o.date, label: name(o), o: o }; }).concat(r.sankrantis.map(function (s) { return { date: s.date, label: (D.obsNames.sankranti || '') + ' ' + rashiName(s.rashi) + (s.afterSunset ? ' *' : ''), o: { id: 'sankranti' } }; }));
      all.sort(function (a, b) { return a.date < b.date ? -1 : 1; });
      out.appendChild(h('ul', { class: 'plain' }, all.map(function (x) { return h('li', {}, [h('strong', {}, [x.date + '  ']), x.label, check(x.o.id)]); })));
      out.appendChild(h('p', { class: 'small' }, [UI.practice_varies]));
    }
    [yr, pl.el.querySelector('select')].forEach(function (e) { e.addEventListener('change', run); });
    root.appendChild(h('div', { class: 'fields' }, [pl.el, field(G.year, yr, 'd-year')])); root.appendChild(out); run();
  };

  function birthInputs(prefix) {
    var pl = placePicker(prefix), date = h('input', { id: prefix + '-date', type: 'date', required: true, value: store.get(prefix + 'd', '') }), time = h('input', { id: prefix + '-time', type: 'time', required: true, value: '12:00' });
    return { el: h('div', { class: 'fields' }, [field(G.date, date, prefix + '-date'), field(G.time, time, prefix + '-time'), pl.el]), place: pl, date: date, time: time,
      kundali: function (ay, tn, hs) { var d = parts(date.value), tt = time.value.split(':').map(Number), p = pl.get(); return call(function () { return api().kundali(d.y, d.m, d.d, tt[0], tt[1], p.lat, p.lon, p.tz, p.name, ay || 'lahiri', !!tn, hs || 'whole_sign'); }); } };
  }
  function timeNote(k) { return k.timeStatus === 'Gap' ? h('p', { class: 'note' }, [G.gap]) : k.timeStatus === 'Ambiguous' ? h('p', { class: 'note' }, [G.ambiguous]) : null; }
  function dashaTable(k) {
    return table([G.planet, G.start, G.end], k.vimshottari.map(function (m) {
      return [[term(m.lord.toLowerCase(), grahaName(m.lord))], dt(m.start), dt(m.end)];
    }));
  }

  T.birth = function () {
    var b = birthInputs('b'), out = h('div'), go = h('button', { class: 'btn', type: 'button', text: UI.b_go });
    go.addEventListener('click', function () {
      clear(out); if (!b.date.value) return; var k = b.kundali(); if (k.error) { out.appendChild(err(k.error)); return; }
      out.appendChild(timeNote(k) || h('span'));
      out.appendChild(h('div', { class: 'rows' }, [row(term('nakshatra', UI.b_pada ? G.star : G.star), nakName(k.moon.nakshatra) + ', ' + UI.b_pada + ' ' + k.moon.pada), row(term('rashi', G.moonSign), term('rashi_' + (k.moon.rashi + 1), rashiName(k.moon.rashi))),
        row(UI.b_ruler, term(k.moon.dashaLord.toLowerCase(), grahaName(k.moon.dashaLord))), row(term('lagna', G.lagna), term('rashi_' + (k.lagnaSign + 1), rashiName(k.lagnaSign)))]));
      out.appendChild(h('h2', {}, [UI.b_dasha])); out.appendChild(dashaTable(k)); out.appendChild(h('p', { class: 'small' }, [UI.b_note]));
    });
    root.appendChild(b.el); root.appendChild(h('p', {}, [go])); root.appendChild(out);
  };

  T.kundali = function () {
    var b = birthInputs('k'), out = h('div'), go = h('button', { class: 'btn', type: 'button', text: G.go });
    var ay = h('select', { id: 'k-ay' }, [['lahiri', 'Lahiri'], ['raman', 'Raman'], ['krishnamurti', 'Krishnamurti (KP)'], ['true_chitrapaksha', 'True Chitrapaksha']].map(function (x) { return h('option', { value: x[0] }, [x[1]]); }));
    var nd = h('select', { id: 'k-nd' }, [h('option', { value: '0' }, [G.meanNode]), h('option', { value: '1' }, [G.trueNode])]);
    var hs = h('select', { id: 'k-hs' }, [['whole_sign', 'Whole sign'], ['equal', 'Equal'], ['sripati', 'Sripati (Porphyry)'], ['placidus', 'Placidus']].map(function (x) { return h('option', { value: x[0] }, [x[1]]); }));
    go.addEventListener('click', function () {
      clear(out); if (!b.date.value) return; var k = b.kundali(ay.value, nd.value === '1', hs.value); if (k.error) { out.appendChild(err(k.error)); return; }
      out.appendChild(timeNote(k) || h('span'));
      out.appendChild(h('p', {}, [term('lagna', G.lagna) , ': ', term('rashi_' + (k.lagnaSign + 1), rashiName(k.lagnaSign)), ' ' + (k.lagna % 30).toFixed(2) + '°, D9: ', rashiName(k.lagnaD9), '. ', term('ayanamsa', G.ayanamsa), ' ' + k.ayanamsa.toFixed(4) + '°']));
      out.appendChild(table([G.planet, G.sign, G.degree, G.house, G.nakshatra, 'D9', G.dignity, ''], k.grahas.map(function (g) {
        return [term(g.graha.toLowerCase(), grahaName(g.graha)), term('rashi_' + (g.sign + 1), rashiName(g.sign)), g.deg.toFixed(2) + '°', String(g.house), nakName(g.nakshatra) + ' ' + g.pada, rashiName(g.d9), g.dignity.replace(/([A-Z])/g, ' $1').trim(), g.retrograde && g.graha !== 'Rahu' && g.graha !== 'Ketu' ? term('retrograde', G.retro) : ''];
      })));
      out.appendChild(h('h2', {}, [G.dasha])); out.appendChild(dashaTable(k));
      out.appendChild(h('p', {}, [G.running + ': ' + k.running.map(function (r) { return grahaName(r.lord); }).join(' / ')]));
      out.appendChild(h('h2', {}, [term('yoga', G.yogas)]));
      out.appendChild(h('ul', { class: 'chips' }, k.yogas.map(function (y) { return h('li', {}, [term('yoga_' + y, y.replace(/_/g, ' '))]); })));
      out.appendChild(h('p', { class: 'small' }, [G.moreOnYoga]));
      var md = k.mangalDosha; out.appendChild(h('p', {}, [term('mangal_dosha', 'Mangal dosha'), ': ' + (md.fromLagna || md.fromMoon || md.fromVenus ? [md.fromLagna ? 'lagna' : '', md.fromMoon ? 'Moon' : '', md.fromVenus ? 'Venus' : ''].filter(Boolean).join(', ') : G.none) + (md.cancellations.length ? '. ' + md.cancellations.join('; ') : '')]));
    });
    root.appendChild(b.el); root.appendChild(h('div', { class: 'fields' }, [field(G.ayanamsa, ay, 'k-ay'), field(G.node, nd, 'k-nd'), field(G.houses, hs, 'k-hs')])); root.appendChild(h('p', {}, [go])); root.appendChild(out);
    root.appendChild(h('p', { class: 'small' }, [G.timeNote]));
  };

  T.matching = function () {
    var a = birthInputs('mb'), c = birthInputs('mg'), out = h('div'), go = h('button', { class: 'btn', type: 'button', text: G.go });
    var koota = { Varna: 'koota_varna', Vashya: 'koota_vashya', Tara: 'koota_tara', Yoni: 'koota_yoni', 'Graha Maitri': 'koota_graha_maitri', Gana: 'koota_gana', Bhakoot: 'koota_bhakoot', Nadi: 'koota_nadi' };
    go.addEventListener('click', function () {
      clear(out); if (!a.date.value || !c.date.value) return; var kb = a.kundali(), kg = c.kundali(); if (kb.error || kg.error) { out.appendChild(err(kb.error || kg.error)); return; }
      var mb = kb.grahas[1].lon, mg = kg.grahas[1].lon, r = call(function () { return api().matching(mb, mg); });
      out.appendChild(h('h2', {}, [term('ashtakoot', 'Ashtakoot') , ': ' + r.total + ' / ' + r.max]));
      out.appendChild(table(['', G.score, '', ''], r.koota.map(function (x) { return [term(koota[x.name], x.name), x.score + ' / ' + x.max, x.note, '']; }).map(function (x) { return x.slice(0, 3); })));
      out.appendChild(h('h2', {}, [term('dashakoot', 'Dashakoot')]));
      out.appendChild(table(['', '', ''], r.dashakoot.map(function (x) { return [term('porutham_' + x.name.toLowerCase().replace(/ /g, '_'), x.name), x.ok ? G.ok : G.no, x.note]; })));
      var fn = function (k) { var m = k.mangalDosha; return m.fromLagna || m.fromMoon || m.fromVenus ? (m.cancellations.length ? 'present, with cancellation: ' + m.cancellations.join('; ') : 'present') : G.none; };
      out.appendChild(h('h2', {}, [term('mangal_dosha', 'Mangal dosha')])); out.appendChild(h('p', {}, [G.boy + ': ' + fn(kb) + '. ' + G.girl + ': ' + fn(kg) + '.']));
      out.appendChild(h('p', { class: 'note' }, [{ en: 'This is a tradition’s checklist, one input among many. A low score does not mean a match should be refused, and a high score does not promise anything.', hi: 'यह परंपरा की सूची है, अनेक आधारों में एक। कम अंक का अर्थ यह नहीं कि रिश्ता मना कर दिया जाए, और अधिक अंक कोई वादा नहीं करते।' }[L] || 'This is a tradition’s checklist, one input among many. A low score does not mean a match should be refused, and a high score does not promise anything.']));
    });
    root.appendChild(h('h2', {}, [G.boy])); root.appendChild(a.el); root.appendChild(h('h2', {}, [G.girl])); root.appendChild(c.el); root.appendChild(h('p', {}, [go])); root.appendChild(out);
  };

  T.muhurta = function () {
    var pl = placePicker('m'), date = h('input', { id: 'm-date', type: 'date', value: isoToday() }), out = h('div');
    var bd = h('input', { id: 'm-bd', type: 'date' }), bt = h('input', { id: 'm-bt', type: 'time', value: '12:00' }), bp = placePicker('mbp', G.place + ' (birth)');
    function run() {
      var d = parts(date.value), p = pl.get(), r = call(function () { return api().muhurta(d.y, d.m, d.d, p.lat, p.lon, p.tz, p.name); });
      clear(out); if (r.error) { out.appendChild(err(r.error)); return; }
      var nat = { auspicious: G.auspicious, neutral: G.neutral, inauspicious: G.inauspicious };
      out.appendChild(h('h2', {}, [term('choghadiya', 'Choghadiya')]));
      out.appendChild(table([G.day + ' / ' + G.night, '', ''], r.choghadiya.map(function (c) { return [tm(c.start) + ' – ' + tm(c.end) + (c.night ? ' (' + G.night + ')' : ''), term('choghadiya_' + c.name.toLowerCase(), c.name), nat[c.nature]]; })));
      out.appendChild(h('h2', {}, [term('hora', 'Hora')]));
      out.appendChild(table(['', ''], r.hora.map(function (x) { return [tm(x.start) + ' – ' + tm(x.end), term(x.lord.toLowerCase(), grahaName(x.lord))]; })));
      if (bd.value) {
        var b = parts(bd.value), tt = bt.value.split(':').map(Number), bpp = bp.get();
        var k = call(function () { return api().kundali(b.y, b.m, b.d, tt[0], tt[1], bpp.lat, bpp.lon, bpp.tz, bpp.name, 'lahiri', false, 'whole_sign'); });
        if (!k.error) { var s = call(function () { return api().dayStrength(k.grahas[1].lon, d.y, d.m, d.d, p.lat, p.lon, p.tz); });
          out.appendChild(h('h2', {}, [term('tarabala', 'Tarabala') + ' / ' + 'Chandrabala']));
          out.appendChild(h('p', {}, [term('tarabala', 'Tarabala'), ': ' + s.tara + ' (' + (s.taraFavourable ? G.auspicious : G.inauspicious) + '). ', term('chandrabala', 'Chandrabala'), ': ' + (s.chandrabala ? G.auspicious : G.inauspicious) + '.'])); }
      }
      out.appendChild(h('p', { class: 'small' }, [{ en: 'These are traditional rules of thumb, not events in the sky.', hi: 'ये परंपरागत नियम हैं, आकाश की घटनाएँ नहीं।' }[L] || 'These are traditional rules of thumb, not events in the sky.']));
    }
    [date, bd, bt, pl.el.querySelector('select'), bp.el.querySelector('select')].forEach(function (e) { e.addEventListener('change', run); });
    root.appendChild(h('div', { class: 'fields' }, [pl.el, field(G.date, date, 'm-date')]));
    root.appendChild(h('details', {}, [h('summary', {}, ['Tarabala / Chandrabala']), h('div', { class: 'fields' }, [field(G.date + ' (birth)', bd, 'm-bd'), field(G.time + ' (birth)', bt, 'm-bt'), bp.el])]));
    root.appendChild(out); run();
  };

  T.pitru = function () {
    var pl = placePicker('r'), yr = h('input', { id: 'r-year', type: 'number', value: today().y, min: 1900, max: 2100 }), out = h('div');
    function run() {
      var y = +yr.value, p = pl.get(), r = call(function () { return api().pitruPaksha(y, p.lat, p.lon, p.tz, p.name); });
      clear(out); if (r.error) { out.appendChild(err(r.error)); return; }
      out.appendChild(table(['', G.date, G.tithi], r.map(function (x) { return [x.label, x.date || '–', tm(x.window.start) + ' – ' + tm(x.window.end)]; })));
      out.appendChild(h('p', { class: 'small' }, [UI.practice_varies]));
    }
    [yr, pl.el.querySelector('select')].forEach(function (e) { e.addEventListener('change', run); });
    root.appendChild(h('div', { class: 'fields' }, [pl.el, field(G.year, yr, 'r-year')])); root.appendChild(out); run();
  };

  T.sade = function () {
    var sel = h('select', { id: 's-sign' }, RASHI_EN.map(function (_, i) { return h('option', { value: i }, [rashiName(i)]); })), y0 = h('input', { id: 's-from', type: 'number', value: today().y - 5, min: 1900, max: 2100 }), y1 = h('input', { id: 's-to', type: 'number', value: today().y + 30, min: 1900, max: 2100 }), out = h('div');
    var phase = { Rising: 'Rising (12th)', Peak: 'Peak (1st)', Setting: 'Setting (2nd)', Fourth: 'Dhaiya (4th)', Eighth: 'Dhaiya (8th)' };
    function run() {
      var r = call(function () { return api().sadeSati(+sel.value, +y0.value, +y1.value, 22.7, 75.9, 'Asia/Kolkata'); });
      clear(out); if (r.error) { out.appendChild(err(r.error)); return; }
      out.appendChild(table([term('sade_sati_phase', 'Phase'), G.start, G.end, G.sign], r.map(function (w) { return [phase[w.phase], dt(w.from), dt(w.to), rashiName(w.sign)]; })));
      out.appendChild(h('p', { class: 'small' }, [{ en: 'Dates are in Indian time. Saturn can enter a sign, go back out and re-enter, so one phase can appear in more than one row.', hi: 'तिथियाँ भारतीय समय में हैं। शनि राशि में जाकर लौट सकता है और फिर प्रवेश कर सकता है, इसलिए एक चरण एक से अधिक पंक्ति में दिख सकता है।' }[L] || 'Dates are in Indian time. Saturn can enter a sign, go back out and re-enter, so one phase can appear in more than one row.']));
    }
    [sel, y0, y1].forEach(function (e) { e.addEventListener('change', run); });
    root.appendChild(h('div', { class: 'fields' }, [field(G.moonSign, sel, 's-sign'), field(S.from, y0, 's-from'), field(S.to, y1, 's-to')])); root.appendChild(out); run();
  };

  T.rahukaal = function () {
    var pl = placePicker('w'), out = h('div');
    function run() {
      var p = pl.get(), t = today(), rows = [];
      for (var i = 0; i < 7; i++) { var d = new Date(t.y, t.m - 1, t.d + i), r = call(function () { return api().panchang(d.getFullYear(), d.getMonth() + 1, d.getDate(), p.lat, p.lon, p.tz, p.name); }); if (!r.error) rows.push([r.date, varaName(r.weekday), tm(r.rahuKaal.start) + ' – ' + tm(r.rahuKaal.end)]); }
      clear(out); out.appendChild(table([G.date, G.weekday, term('rahu_kalam', G.rahu)], rows));
      out.appendChild(h('p', { class: 'small' }, [{ en: 'Rahu Kaal is a custom: an eighth of the daytime chosen by weekday. It is not an astronomical event.', hi: 'राहु काल एक रीति है: वार के अनुसार दिन का आठवाँ भाग। यह खगोलीय घटना नहीं है।' }[L] || 'Rahu Kaal is a custom: an eighth of the daytime chosen by weekday.']));
    }
    pl.el.querySelector('select').addEventListener('change', run); root.appendChild(pl.el); root.appendChild(out); run();
  };

  T.eclipse = function () {
    var pl = placePicker('e'), a = h('input', { id: 'e-from', type: 'number', value: today().y, min: 1900, max: 2100 }), b = h('input', { id: 'e-to', type: 'number', value: today().y + 2, min: 1900, max: 2100 }), out = h('div');
    function run() {
      var p = pl.get(), r = call(function () { return api().eclipses(+a.value, +b.value, p.lat, p.lon, p.tz, p.name); });
      clear(out); if (r.error) { out.appendChild(err(r.error)); return; }
      out.appendChild(table([G.date, '', '', ''], r.map(function (x) { return [dt(x.peak) + ' ' + tm(x.peak), term('eclipse', x.solar ? G.solar : G.lunar), x.kind, x.visible ? G.visible : G.notVisible]; })));
      out.appendChild(h('p', { class: 'small' }, [{ en: 'Sutak applies only where the eclipse is visible.', hi: 'सूतक केवल वहीं लागू है जहाँ ग्रहण दिखे।' }[L] || 'Sutak applies only where the eclipse is visible.']));
    }
    [a, b, pl.el.querySelector('select')].forEach(function (e) { e.addEventListener('change', run); });
    root.appendChild(h('div', { class: 'fields' }, [pl.el, field(S.from || G.year, a, 'e-from'), field(S.to || G.year, b, 'e-to')])); root.appendChild(out); run();
  };

  T.tithi = function () {
    var b = birthInputs('t'), ty = h('input', { id: 't-year', type: 'number', value: today().y, min: 1900, max: 2100 }), rule = h('select', { id: 't-rule' }, [h('option', { value: 'aparahna' }, [S.aparahna]), h('option', { value: 'sunrise' }, [S.sunrise])]), out = h('div'), go = h('button', { class: 'btn', type: 'button', text: G.go });
    go.addEventListener('click', function () {
      clear(out); if (!b.date.value) return;
      var d = parts(b.date.value), tt = b.time.value.split(':').map(Number), p = b.place.get();
      var r = call(function () { return api().tithiAnniversary(d.y, d.m, d.d, tt[0], tt[1], p.lat, p.lon, p.tz, p.name, +ty.value, rule.value); });
      if (r.error) { out.appendChild(err(r.error)); return; }
      out.appendChild(h('p', {}, [term('tithi', G.tithi) , ': ' + r.paksha + ' ' + r.tithiInPaksha + ', ' + monthName(MONTH_EN.indexOf(r.originalMonth)) + (r.originalAdhik ? ' (Adhik)' : '')]));
      out.appendChild(r.dates.length ? table([G.date, G.month, G.tithi], r.dates.map(function (x) { return [x.date, x.month, tm(x.window.start) + ' – ' + tm(x.window.end)]; })) : h('p', {}, [S.none]));
      out.appendChild(h('p', { class: 'small' }, [UI.practice_varies]));
    });
    root.appendChild(b.el); root.appendChild(h('div', { class: 'fields' }, [field(S.target, ty, 't-year'), field(S.rule, rule, 't-rule')])); root.appendChild(h('p', {}, [go])); root.appendChild(out);
  };

  /* ---------- term lookup ---------- */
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
  T.lookup = function () {
    var q = h('input', { id: 'q', type: 'search', placeholder: S.ph, autocomplete: 'off', 'aria-describedby': 'q-help' }), out = h('div', { 'aria-live': 'polite' }), idx = null;
    function show(keys) {
      clear(out); if (!keys.length) { out.appendChild(h('p', {}, [S.none])); return; }
      out.appendChild(h('ul', { class: 'plain' }, keys.map(function (k) {
        var e = idx.entries[k], isG = k.indexOf('guide:') === 0, id = k.split(':')[1], title = lang(e.t, e.t.en), one = lang(e.one, e.one.en);
        return h('li', {}, [h('a', { href: D.base + (isG ? 'learn/' + id : 'term/' + id) + '/' }, [h('strong', {}, [title])]), h('br'), h('span', { class: 'mute' }, [one])]);
      })));
    }
    function run() {
      if (!idx) return; var v = q.value; if (!norm(v)) { clear(out); return; }
      var exact = (idx.aliases[norm(v)] || []).map(function (a) { return a.kind + ':' + a.id; });
      var qv = embed(v, idx.dim), sc = idx.items.map(function (it) { var d = 0; for (var i = 0; i < qv.length; i++) d += qv[i] * it.v[i]; return [d / (127 * 127), it.k]; }).sort(function (a, b) { return b[0] - a[0]; });
      var near = sc.filter(function (x) { return x[0] > 0.2; }).slice(0, 6).map(function (x) { return x[1]; });
      var keys = exact.concat(near.filter(function (k) { return exact.indexOf(k) < 0; })).slice(0, 8);
      show(keys);
    }
    root.appendChild(h('label', { for: 'q' }, [S.ph])); root.appendChild(q); root.appendChild(h('p', { id: 'q-help', class: 'small' }, [S.intro || ''])); root.appendChild(out);
    fetch('/lookup.json').then(function (r) { return r.json(); }).then(function (j) { idx = j; q.addEventListener('input', run); run(); });
  };

  T.widget = function () {
    var origin = location.origin, code = '<script src="' + origin + '/widget.js" data-city="indore" data-lang="' + L + '"><\/script>';
    var pre = h('pre', { tabindex: '0' }, [h('code', { text: code })]);
    root.appendChild(h('p', {}, [{ en: 'Put this where you want the Panchang to appear. Choose a city by its id (indore, delhi, mumbai, kolkata, bhubaneswar, houston, london, and the others in the tools).', hi: 'इसे वहाँ रखें जहाँ पंचांग दिखाना हो। शहर का id चुनें (indore, delhi, mumbai, kolkata, bhubaneswar, houston, london आदि)।' }[L] || '']));
    root.appendChild(pre);
    root.appendChild(h('p', { class: 'small' }, [{ en: 'It computes in the visitor’s browser, sets no cookies, makes no requests to other sites, and shows a plain link back to this site.', hi: 'यह आगंतुक के ब्राउज़र में गणना करता है, कोई कुकी नहीं रखता, अन्य साइटों से कोई अनुरोध नहीं करता, और इस साइट का सादा लिंक दिखाता है।' }[L] || '']));
    var live = h('div', { id: 'widget-live' }); root.appendChild(h('h2', {}, ['Preview'])); root.appendChild(live);
    var s = document.createElement('script'); s.src = '/widget.js'; s.setAttribute('data-city', 'indore'); s.setAttribute('data-lang', L); s.setAttribute('data-target', 'widget-live'); document.body.appendChild(s);
  };

  (T[D.tool] || function () { })();
})();
