/* Embeddable "Today's Panchang". One script tag, no iframe, no cookies, no tracking, no requests to other sites.
   <script src="https://HOST/widget.js" data-city="indore" data-lang="en"></script>
   The script loads engine.js from the same place it was loaded from, computes in the visitor's browser, and shows a link back. */
(function () {
  var me = document.currentScript || (function () { var s = document.getElementsByTagName('script'); return s[s.length - 1]; })();
  var base = me.src.replace(/[^/]*$/, ''), origin = base.replace(/\/$/, '');
  var CITY = { indore: ['Indore', 22.7196, 75.8577, 'Asia/Kolkata'], ujjain: ['Ujjain', 23.1765, 75.7885, 'Asia/Kolkata'], bhopal: ['Bhopal', 23.2599, 77.4126, 'Asia/Kolkata'], delhi: ['Delhi', 28.6139, 77.2090, 'Asia/Kolkata'], mumbai: ['Mumbai', 19.076, 72.8777, 'Asia/Kolkata'], pune: ['Pune', 18.5204, 73.8567, 'Asia/Kolkata'], ahmedabad: ['Ahmedabad', 23.0225, 72.5714, 'Asia/Kolkata'], jaipur: ['Jaipur', 26.9124, 75.7873, 'Asia/Kolkata'], nagpur: ['Nagpur', 21.1458, 79.0882, 'Asia/Kolkata'], raipur: ['Raipur', 21.2514, 81.6296, 'Asia/Kolkata'], lucknow: ['Lucknow', 26.8467, 80.9462, 'Asia/Kolkata'], patna: ['Patna', 25.5941, 85.1376, 'Asia/Kolkata'], kolkata: ['Kolkata', 22.5726, 88.3639, 'Asia/Kolkata'], bhubaneswar: ['Bhubaneswar', 20.2961, 85.8245, 'Asia/Kolkata'], cuttack: ['Cuttack', 20.4625, 85.883, 'Asia/Kolkata'], guwahati: ['Guwahati', 26.1445, 91.7362, 'Asia/Kolkata'], hyderabad: ['Hyderabad', 17.385, 78.4867, 'Asia/Kolkata'], bengaluru: ['Bengaluru', 12.9716, 77.5946, 'Asia/Kolkata'], chennai: ['Chennai', 13.0827, 80.2707, 'Asia/Kolkata'], houston: ['Houston', 29.7604, -95.3698, 'America/Chicago'], newyork: ['New York', 40.7128, -74.006, 'America/New_York'], london: ['London', 51.5074, -0.1278, 'Europe/London'], dubai: ['Dubai', 25.2048, 55.2708, 'Asia/Dubai'], singapore: ['Singapore', 1.3521, 103.8198, 'Asia/Singapore'], sydney: ['Sydney', -33.8688, 151.2093, 'Australia/Sydney'] };
  var W = { en: { tithi: 'Tithi', nak: 'Nakshatra', rise: 'Sunrise', set: 'Sunset', rahu: 'Rahu Kaal', link: 'Full Panchang', until: 'until' }, bn: { tithi: 'তিথি', nak: 'নক্ষত্র', rise: 'সূর্যোদয়', set: 'সূর্যাস্ত', rahu: 'রাহু কাল', link: 'পুরো পঞ্জিকা', until: 'পর্যন্ত' }, or: { tithi: 'ତିଥି', nak: 'ନକ୍ଷତ୍ର', rise: 'ସୂର୍ଯ୍ୟୋଦୟ', set: 'ସୂର୍ଯ୍ୟାସ୍ତ', rahu: 'ରାହୁ କାଳ', link: 'ପୂରା ପଞ୍ଚାଙ୍ଗ', until: 'ପର୍ଯ୍ୟନ୍ତ' }, hi: { tithi: 'तिथि', nak: 'नक्षत्र', rise: 'सूर्योदय', set: 'सूर्यास्त', rahu: 'राहु काल', link: 'पूरा पंचांग', until: 'तक' } };
  var lang = me.getAttribute('data-lang') || 'en', w = W[lang] || W.en, city = CITY[me.getAttribute('data-city') || 'indore'] || CITY.indore;
  var host = document.getElementById(me.getAttribute('data-target') || '') || (function () { var d = document.createElement('div'); me.parentNode.insertBefore(d, me.nextSibling); return d; })();
  host.style.cssText = 'font:16px/1.5 system-ui,sans-serif;max-width:26rem;border-block:1px solid #E6CFA8;padding:10px 0;color:inherit';
  function render() {
    var d = new Date(), r = JSON.parse(globalThis.ShashwataEngine.panchang(d.getFullYear(), d.getMonth() + 1, d.getDate(), city[1], city[2], city[3], city[0]));
    var t = function (o) { var p = o.local.split(' ')[1].split(':'), H = +p[0]; return (H % 12 || 12) + ':' + p[1] + (H < 12 ? ' am' : ' pm'); };
    if (r.error) { host.textContent = r.error; return; }
    host.textContent = '';
    var rows = [[w.tithi, r.tithi.paksha + ' ' + r.tithi.name + ' ' + w.until + ' ' + t(r.tithi.end)], [w.nak, r.nakshatra.name + ' ' + w.until + ' ' + t(r.nakshatra.end)], [w.rise + ' / ' + w.set, t(r.sunrise) + ' / ' + t(r.sunset)], [w.rahu, t(r.rahuKaal.start) + ' – ' + t(r.rahuKaal.end)]];
    var h = document.createElement('div'); h.style.fontWeight = '600'; h.textContent = city[0] + ', ' + r.date; host.appendChild(h);
    rows.forEach(function (x) { var p = document.createElement('div'); p.textContent = x[0] + ': ' + x[1]; host.appendChild(p); });
    var a = document.createElement('a'); a.href = origin + (lang === 'en' || !W[lang] ? '' : '/' + lang) + '/today/'; a.textContent = w.link; a.style.cssText = 'font-size:.85em'; host.appendChild(a);
  }
  if (globalThis.ShashwataEngine) render(); else { var s = document.createElement('script'); s.src = base + 'engine.js'; s.onload = render; document.head.appendChild(s); }
})();
