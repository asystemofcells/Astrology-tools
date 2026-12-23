/* The booking page. It writes a WhatsApp message on the visitor's device and opens WhatsApp with it. This page sends and stores nothing. */
(function () {
  'use strict';
  var D = JSON.parse(document.getElementById('book-data').textContent), LOC = { en: 'en-IN', hi: 'hi-IN', bn: 'bn-IN', or: 'or-IN' }[D.lang], IST = 330;
  var $ = function (id) { return document.getElementById(id); }, f = $('book'), send = $('bk-send'), msg = $('bk-msg'), copy = $('bk-copy'), note = $('bk-note');
  var picked = function (n) { var e = f.querySelector('input[name=' + n + ']:checked'); return e ? e.value : ''; };
  function chip(name, value, text) { var l = document.createElement('label'), i = document.createElement('input'), s = document.createElement('span'); i.type = 'radio'; i.name = name; i.value = value; s.textContent = text; l.appendChild(i); l.appendChild(s); return l; }

  /* the next days, counted in India; a day she is closed is left out */
  var now = new Date(Date.now() + IST * 60000), days = [];
  for (var i = 1; days.length < D.days && i < 60; i++) { var d = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth(), now.getUTCDate() + i)); if (D.closed.indexOf(d.getUTCDay()) < 0) days.push(d); }
  days.forEach(function (d, i) { $('bk-days').appendChild(chip('day', i, d.toLocaleDateString(LOC, { weekday: 'short', day: 'numeric', month: 'short', timeZone: 'UTC' }))); });

  /* with real hours: chips in India time, with the visitor's own time beside them when they live somewhere else */
  var away = new Date().getTimezoneOffset() !== -IST, zone = Intl.DateTimeFormat().resolvedOptions().timeZone || '';
  var h12 = function (s) { var p = s.split(':'), H = +p[0]; return (H % 12 || 12) + ':' + p[1] + (H < 12 ? ' am' : ' pm'); };
  var mine = function (d, s) { var p = s.split(':'); return new Date(Date.UTC(d.getUTCFullYear(), d.getUTCMonth(), d.getUTCDate(), +p[0], +p[1]) - IST * 60000).toLocaleString('en-IN', { weekday: 'short', hour: 'numeric', minute: '2-digit', hour12: true }); };
  function drawSlots() {
    if (!D.slots) return; var box = $('bk-slots'), was = picked('slot'), d = picked('day') === '' ? null : days[+picked('day')]; box.textContent = '';
    D.slots.forEach(function (s) { var c = chip('slot', s, h12(s) + (away && d ? ' · ' + mine(d, s) + ' ' + D.yourTime : '')); if (s === was) c.firstChild.checked = true; box.appendChild(c); });
  }

  /* the message is in English so that the person who answers always reads the same thing; the language to talk in is one of its lines */
  function text() {
    var svc = picked('svc'), d = picked('day') === '' ? null : days[+picked('day')], s = picked('slot'), n = $('bk-name').value.trim(), l = [];
    l.push('Namaste. I would like to book a consultation.');
    if (svc) l.push('Consultation: ' + D.services[svc]);
    if (d) l.push('Day: ' + d.toLocaleDateString('en-IN', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC' }));
    if (s) l.push('Time: ' + (D.slots ? h12(s) + ' India time' + (away && d ? ' (' + mine(d, s) + ' for me)' : '') : 'in the ' + s + ', India time'));
    if (away && zone) l.push('I am in: ' + zone.replace(/_/g, ' '));
    if (n) l.push('Name: ' + n);
    l.push('Language: ' + { en: 'English', hi: 'Hindi', bn: 'Bengali', or: 'Odia' }[$('bk-lang').value]);
    return l.join('\n');
  }
  function update() {
    var ok = picked('svc') && picked('day') !== '' && picked('slot'), m = text(); msg.textContent = m; note.textContent = ok ? D.ready : D.pickFirst;
    send.setAttribute('aria-disabled', ok ? 'false' : 'true'); if (ok) send.href = 'https://wa.me/' + D.wa + '?text=' + encodeURIComponent(m); else send.removeAttribute('href');
  }
  f.addEventListener('change', function (e) { if (e.target.name === 'day') drawSlots(); update(); }); f.addEventListener('input', update); f.addEventListener('submit', function (e) { e.preventDefault(); });
  copy.addEventListener('click', function () {
    var select = function () { var r = document.createRange(); r.selectNodeContents(msg); var s = getSelection(); s.removeAllRanges(); s.addRange(r); };
    var done = function () { copy.textContent = D.copied; setTimeout(function () { copy.textContent = D.copy; }, 1500); };
    try { navigator.clipboard.writeText(text()).then(done, select); } catch (e) { select(); }
  });
  var want = new URLSearchParams(location.search).get('service'); if (want && D.services[want]) f.querySelector('input[name=svc][value=' + want + ']').checked = true;
  drawSlots(); update();
})();
