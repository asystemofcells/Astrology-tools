/* On every page: the light and dark button, and the search box in the header. The search runs here, on the visitor's device, over one
   small file of this site (search-<language>.json) that is read the first time someone types. Nothing that is typed is sent anywhere. */
(function () {
  'use strict';
  var D = JSON.parse(document.getElementById('app-data').textContent), root = document.documentElement;
  document.getElementById('theme').addEventListener('click', function () {
    var dark = root.getAttribute('data-theme') !== 'dark';
    if (dark) root.setAttribute('data-theme', 'dark'); else root.removeAttribute('data-theme');
    try { localStorage.setItem('theme', dark ? 'dark' : 'light'); } catch (e) { }
  });

  /* ---------- matching: exact, part of a word, the same consonants, or a small spelling mistake ---------- */
  var norm = function (s) { return String(s || '').toLowerCase().normalize('NFKD').replace(/[\u0300-\u036f]/g, '').replace(/[^\p{L}\p{M}\p{N}]+/gu, ' ').trim(); };
  var skel = function (s) { s = norm(s); if (/[^\x00-\x7f]/.test(s)) return s.replace(/\s/g, ''); return s.replace(/sh|ch/g, 's').replace(/([bdgkpt])h/g, '$1').replace(/[wv]/g, 'v').replace(/[aeiouy\s]/g, '').replace(/(.)\1+/g, '$1'); };
  function edits(a, b, max) {
    if (Math.abs(a.length - b.length) > max) return max + 1;
    var p2 = null, p = Array.from({ length: b.length + 1 }, function (_, j) { return j; });
    for (var i = 1; i <= a.length; i++) {
      var c = [i], lo = i;
      for (var j = 1; j <= b.length; j++) {
        var v = Math.min(p[j] + 1, c[j - 1] + 1, p[j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1));
        if (p2 && i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) v = Math.min(v, p2[j - 2] + 1);
        c[j] = v; if (v < lo) lo = v;
      }
      if (lo > max) return max + 1; p2 = p; p = c;
    }
    return p[b.length];
  }
  var tol = function (n) { return n >= 8 ? 2 : n >= 4 ? 1 : 0; };
  function fuzzy(n, words) {
    var q = n.split(' ').filter(function (w) { return w.length >= 4; }), run = n.replace(/ /g, ''); if (n !== run && run.length >= 5) q.push(run);
    if (!q.length) return 0; var hit = 0;
    q.forEach(function (w) { var m = tol(w.length); if (words.some(function (c) { return edits(w, c, m) <= m || (w.length >= 5 && c.length > w.length && edits(w, c.slice(0, w.length), m) <= m); })) hit++; });
    return Math.min(1, hit / Math.max(1, q.length - (q.length > 1 && n !== run ? 1 : 0)));
  }
  var BOOST = { guide: 0.6, tool: 0.5, page: 0.4, svc: 0.3, post: 0.3, fest: 0.2, term: 0 };
  function prepare(rows) {
    return rows.map(function (r) {
      var names = r[4], words = {}; names.concat(r[5] ? r[5].split(' ') : []).forEach(function (x) { x.split(' ').forEach(function (w) { if (w.length >= 3) words[w] = 1; }); words[x.replace(/ /g, '')] = 1; });
      return { kind: r[0], href: r[1], t: r[2], sub: r[3], names: names, skels: names.map(skel).filter(function (k) { return k.length >= 3; }), words: Object.keys(words), hay: ' ' + r[5] + ' ' + norm(r[3]) + ' ' };
    });
  }
  function score(it, n, sk, toks) {
    var s = 0;
    it.names.forEach(function (x) { if (x === n) s = Math.max(s, 10); else if (x.indexOf(n) === 0) s = Math.max(s, 8.5); else if (x.indexOf(n) > 0) s = Math.max(s, 7.5); else if (x.length > 3 && (' ' + n + ' ').indexOf(' ' + x + ' ') >= 0) s = Math.max(s, 6); });
    if (s < 5 && sk.length >= 3 && it.skels.some(function (k) { return k.indexOf(sk) >= 0 || (k.length >= 4 && sk.indexOf(k) >= 0); })) s = 5;
    if (s < 4.5) { var f = fuzzy(n, it.words); if (f >= 1) s = 4.5; else if (f >= 0.5) s = Math.max(s, 3.2); }
    toks.forEach(function (w) { if (w.length > 2 && it.hay.indexOf(w) >= 0) s += 0.5; });
    return s;
  }
  function find(q) {
    var n = norm(q), sk = skel(q), toks = n.split(' '), seen = {};
    return items.map(function (it) { var s = score(it, n, sk, toks); return { it: it, s: s && s + BOOST[it.kind] }; }).filter(function (x) { return x.s >= 3; })
      .sort(function (a, b) { return b.s - a.s; }).filter(function (x) { var k = x.it.kind === 'term' ? norm(x.it.t) : x.it.href + x.it.t; if (seen[k]) return false; seen[k] = seen[norm(x.it.t)] = 1; return true; }).slice(0, 8).map(function (x) { return x.it; });
  }

  /* ---------- the box ---------- */
  var box = document.getElementById('gq'), out = document.getElementById('gres'), items = null, asked = false;
  function el(tag, cls, text) { var e = document.createElement(tag); if (cls) e.className = cls; if (text != null) e.textContent = text; return e; }
  function load() { if (asked) return; asked = true; fetch(D.root + 'search-' + D.lang + '.json').then(function (r) { return r.json(); }).then(function (j) { items = prepare(j); show(); }).catch(function () { asked = false; }); }
  function show() {
    var v = box.value.trim(); out.textContent = ''; if (v.length < 2 || !items) { out.hidden = true; return; }
    var r = find(v); out.hidden = false;
    if (!r.length) { out.appendChild(el('li', 'mute none', D.none)); return; }
    r.forEach(function (x) { var a = el('a'); a.href = D.base + x.href; a.appendChild(el('em', '', D.kinds[x.kind])); a.appendChild(el('b', '', x.t)); if (x.sub) a.appendChild(el('span', '', x.sub)); var li = el('li'); li.appendChild(a); out.appendChild(li); });
  }
  box.addEventListener('focus', load); box.addEventListener('input', function () { load(); show(); });
  box.addEventListener('keydown', function (e) {
    var a = out.querySelector('a');
    if (e.key === 'Enter' && a) { e.preventDefault(); a.click(); } else if (e.key === 'Escape') { box.value = ''; show(); } else if (e.key === 'ArrowDown' && a) { e.preventDefault(); a.focus(); }
  });
  out.addEventListener('keydown', function (e) {
    var l = [].slice.call(out.querySelectorAll('a')), i = l.indexOf(document.activeElement);
    if (e.key === 'ArrowDown' && i < l.length - 1) { e.preventDefault(); l[i + 1].focus(); }
    if (e.key === 'ArrowUp') { e.preventDefault(); (i > 0 ? l[i - 1] : box).focus(); }
    if (e.key === 'Escape') { out.hidden = true; box.focus(); }
  });
  document.addEventListener('click', function (e) { if (!e.target.closest || !e.target.closest('.gsearch')) out.hidden = true; });
})();
