/*! panchang.js — Vedic Panchang engine on top of astronomy-engine (MIT). Lahiri (Chitrapaksha) sidereal.
 *  Works in browser (window.Astronomy) and Node (require). No network, no storage. */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory(require('astronomy-engine'));
  else root.Panchang = factory(root.Astronomy);
})(typeof self !== 'undefined' ? self : this, function (A) {
  'use strict';
  const TITHI = ['Pratipada','Dwitiya','Tritiya','Chaturthi','Panchami','Shashthi','Saptami','Ashtami','Navami','Dashami','Ekadashi','Dwadashi','Trayodashi','Chaturdashi'];
  const NAK = ['Ashwini','Bharani','Krittika','Rohini','Mrigashira','Ardra','Punarvasu','Pushya','Ashlesha','Magha','Purva Phalguni','Uttara Phalguni','Hasta','Chitra','Swati','Vishakha','Anuradha','Jyeshtha','Mula','Purva Ashadha','Uttara Ashadha','Shravana','Dhanishta','Shatabhisha','Purva Bhadrapada','Uttara Bhadrapada','Revati'];
  const NAK_LORD = ['Ketu','Venus','Sun','Moon','Mars','Rahu','Jupiter','Saturn','Mercury'];       // Vimshottari order, repeats 3x
  const DASHA_YEARS = {Ketu:7,Venus:20,Sun:6,Moon:10,Mars:7,Rahu:18,Jupiter:16,Saturn:19,Mercury:17};
  const YOGA = ['Vishkambha','Priti','Ayushman','Saubhagya','Shobhana','Atiganda','Sukarma','Dhriti','Shula','Ganda','Vriddhi','Dhruva','Vyaghata','Harshana','Vajra','Siddhi','Vyatipata','Variyana','Parigha','Shiva','Siddha','Sadhya','Shubha','Shukla','Brahma','Indra','Vaidhriti'];
  const KARANA_MOVING = ['Bava','Balava','Kaulava','Taitila','Gara','Vanija','Vishti'];
  const RASHI = ['Mesha','Vrishabha','Mithuna','Karka','Simha','Kanya','Tula','Vrishchika','Dhanu','Makara','Kumbha','Meena'];
  const VARA = ['Ravivara','Somavara','Mangalavara','Budhavara','Guruvara','Shukravara','Shanivara'];
  const MONTH = ['Chaitra','Vaishakha','Jyeshtha','Ashadha','Shravana','Bhadrapada','Ashwin','Kartik','Margashirsha','Pausha','Magha','Phalguna'];
  const MS = 86400000;

  const norm = x => ((x % 360) + 360) % 360;
  // Lahiri ayanamsa: matches Swiss Ephemeris SE_SIDM_LAHIRI to <0.005 deg for 1950-2100 (checked in verify script)
  function ayanamsa(date) {
    const T = (date.getTime() - Date.UTC(2000, 0, 1, 12)) / (36525 * MS);
    return 23.857092 + 1.396888 * T + 0.000307 * T * T;   // least-squares fit to Swiss Ephemeris Lahiri 1950-2100, resid < 0.1"
  }
  const sunTrop  = d => A.SunPosition(d).elon;
  const moonTrop = d => A.EclipticGeoMoon(d).lon;
  const sunSid   = d => norm(sunTrop(d)  - ayanamsa(d));
  const moonSid  = d => norm(moonTrop(d) - ayanamsa(d));
  const elong    = d => norm(moonTrop(d) - sunTrop(d));            // tithi/karana, ayanamsa-free
  const yogaLon  = d => norm(sunSid(d) + moonSid(d));

  // Find t in [a,b] where f(t) crosses `target` (monotonic, wrapping at 360) by bisection (to ~1 s)
  function crossing(f, target, a, b) {
    let fa = norm(f(a) - target); if (fa > 180) fa -= 360;
    for (let i = 0; i < 40; i++) {
      const m = new Date((a.getTime() + b.getTime()) / 2);
      let fm = norm(f(m) - target); if (fm > 180) fm -= 360;
      if ((fa < 0) === (fm < 0)) { a = m; fa = fm; } else b = m;
      if (b - a < 500) break;
    }
    return new Date((a.getTime() + b.getTime()) / 2);
  }
  // Time when f reaches the next multiple of `step` degrees after `t` (f increasing; max rate `maxRate` deg/day)
  function nextBoundary(f, step, t, maxRate) {
    const v = f(t), k = Math.floor(v / step) + 1, target = (k * step) % 360;
    let hi = new Date(t.getTime() + ((k * step - v) / (maxRate * 0.5)) * MS + 3600000);
    // grow until crossed
    for (let i = 0; i < 6; i++) { if (norm(f(hi) - target) < 180 && norm(f(hi) - target) < step * 2 + 0.01 || (k*step - v) <= 0) break; hi = new Date(hi.getTime() + 6 * 3600000); }
    return crossing(f, target, t, hi);
  }
  function prevBoundary(f, step, t, maxRate) {
    const v = f(t), k = Math.floor(v / step), cur = k * step;
    const back = ((v - cur) / (maxRate * 0.5)) * MS + 3600000;
    return crossing(f, cur % 360, new Date(t.getTime() - back), t);
  }

  function sunriseSunset(date, lat, lon, elev) {
    const obs = new A.Observer(lat, lon, elev || 0);
    // start search at local-ish midnight preceding the date: use 00:00 UTC of (date - lon/15h) i.e. approx local midnight
    const day0 = new Date(Date.UTC(date.y, date.m - 1, date.d) - (lon / 15) * 3600000 - 3600000 * 0);
    const rise = A.SearchRiseSet(A.Body.Sun, obs, +1, day0, 1);
    const set  = A.SearchRiseSet(A.Body.Sun, obs, -1, rise ? rise.date : day0, 1);
    const nextRise = A.SearchRiseSet(A.Body.Sun, obs, +1, new Date(rise.date.getTime() + 3600000 * 6), 1);
    return { rise: rise.date, set: set.date, nextRise: nextRise.date };
  }

  function karanaName(idx /*0..59*/) {
    if (idx === 0) return 'Kimstughna';
    if (idx >= 57) return ['Shakuni','Chatushpada','Naga'][idx - 57];
    return KARANA_MOVING[(idx - 1) % 7];
  }

  // Lunar month (amanta index 0=Chaitra) + adhik flag, for a given instant.
  function newMoonBefore(t) { return A.SearchMoonPhase(0, new Date(t.getTime() - 31 * MS), 31) ; }
  function lunarMonth(t) {
    // locate new moon N0 <= t < N1
    let n0 = A.SearchMoonPhase(0, new Date(t.getTime() - 30 * MS), 30);
    if (n0 && n0.date > t) n0 = A.SearchMoonPhase(0, new Date(t.getTime() - 60 * MS), 30);
    let n0d = n0.date; let n1d = A.SearchMoonPhase(0, new Date(n0d.getTime() + 20 * MS), 15).date;
    if (n1d <= t) { n0d = n1d; n1d = A.SearchMoonPhase(0, new Date(n0d.getTime() + 20 * MS), 15).date; }
    const r0 = Math.floor(sunSid(n0d) / 30), r1 = Math.floor(sunSid(n1d) / 30);
    const adhik = (r0 === r1);
    // amanta month name: sign Sun is in at new moon, +1. In an adhik month Sun hasn't changed sign: name = next month's name.
    let idx = (r0 + 1) % 12;
    return { idx, name: MONTH[idx], adhik, start: n0d, end: n1d, sunRashiAtStart: r0 };
  }

  // Core: Panchang for a civil date (y,m,d) at a place. tzOffsetMin = minutes east of UTC (IST = 330)
  function compute(y, m, d, place) {
    const lat = place.lat, lon = place.lon, tz = place.tz != null ? place.tz : 330;
    const ss = sunriseSunset({ y, m, d }, lat, lon, place.elev);
    // The day we want is the civil day in `tz`; adjust: SearchRiseSet from approx local midnight finds that day's rise.
    const rise = ss.rise, set = ss.set, nextRise = ss.nextRise;
    const dayLen = set - rise, nightLen = nextRise - set;
    const wd = new Date(Date.UTC(y, m - 1, d)).getUTCDay();
    const out = { date: { y, m, d }, vara: VARA[wd], weekday: wd, sunrise: rise, sunset: set, nextSunrise: nextRise };

    // Tithi at sunrise + end
    const eAt = elong(rise), tIdx = Math.floor(eAt / 12);   // 0..29
    out.tithi = tithiAt(rise);
    out.nakshatra = nakAt(rise);
    out.yoga = yogaAt(rise);
    out.karana = karanaAt(rise);
    out.moonRashi = Math.floor(moonSid(rise) / 30);
    out.sunRashi = Math.floor(sunSid(rise) / 30);
    out.month = lunarMonth(rise);
    // Rahu Kaal etc. (day divided in 8)
    const part = dayLen / 8;
    const rk = [8, 2, 7, 5, 6, 4, 3][wd];          // Sun: 8th, Mon: 2nd, Tue: 7th, Wed: 5th, Thu: 6th, Fri: 4th, Sat: 3rd
    const yk = [5, 4, 3, 2, 1, 7, 6][wd];          // Yamaganda
    const gk = [7, 6, 5, 4, 3, 2, 1][wd];          // Gulika
    const seg = n => ({ start: new Date(rise.getTime() + part * (n - 1)), end: new Date(rise.getTime() + part * n) });
    out.rahuKaal = seg(rk); out.yamaganda = seg(yk); out.gulika = seg(gk);
    // Abhijit: 8th of 15 muhurtas (day/15). Drik omits it on Wednesday.
    const mu = dayLen / 15;
    out.abhijit = wd === 3 ? null : { start: new Date(rise.getTime() + mu * 7), end: new Date(rise.getTime() + mu * 8) };
    out.brahmaMuhurta = { start: new Date(rise.getTime() - 96 * 60000), end: new Date(rise.getTime() - 48 * 60000) };
    out.dayLen = dayLen;
    return out;
  }
  function tithiAt(t) {
    const e = elong(t), n = Math.floor(e / 12);          // 0..29
    const start = prevBoundary(elong, 12, t, 15), end = nextBoundary(elong, 12, t, 15);
    const paksha = n < 15 ? 'Shukla' : 'Krishna'; const k = n % 15;
    const name = n === 14 ? 'Purnima' : n === 29 ? 'Amavasya' : TITHI[k];
    return { num: n + 1, inPaksha: k + 1, paksha, name, start, end };
  }
  function nakAt(t) {
    const L = moonSid(t), n = Math.floor(L / (360 / 27));
    const step = 360 / 27, f = x => moonSid(x);
    const start = prevBoundary(f, step, t, 16), end = nextBoundary(f, step, t, 16);
    const pada = Math.floor((L % step) / (step / 4)) + 1;
    return { idx: n, name: NAK[n], pada, lord: NAK_LORD[n % 9], start, end };
  }
  function yogaAt(t) {
    const L = yogaLon(t), n = Math.floor(L / (360 / 27)), step = 360 / 27;
    const end = nextBoundary(yogaLon, step, t, 16);
    return { idx: n, name: YOGA[n], end };
  }
  function karanaAt(t) {
    const e = elong(t), k = Math.floor(e / 6);           // 0..59
    const end = nextBoundary(elong, 6, t, 15);
    return { idx: k, name: karanaName(k), end, vishti: karanaName(k) === 'Vishti' };
  }

  // Birth-star / dasha from Moon longitude at an instant (Vimshottari)
  function janmaFromMoon(t) {
    const L = moonSid(t), step = 360 / 27, n = Math.floor(L / step), frac = (L % step) / step;
    const lord = NAK_LORD[n % 9]; const order = NAK_LORD;
    const balanceYears = DASHA_YEARS[lord] * (1 - frac);
    return { moonLon: L, rashi: Math.floor(L / 30), nakshatra: n, pada: Math.floor(frac * 4) + 1, lord, balanceYears };
  }
  function vimshottari(birth, jm) {
    const seq = []; let i = order(jm.lord), t = birth.getTime();
    const yearMs = 365.2425 * MS;
    let first = true;
    for (let c = 0; c < 9; c++) {
      const lord = NAK_LORD[(i + c) % 9]; const yrs = first ? jm.balanceYears : DASHA_YEARS[lord]; first = false;
      seq.push({ lord, start: new Date(t), end: new Date(t + yrs * yearMs) }); t += yrs * yearMs;
    }
    return seq;
    function order(l) { return NAK_LORD.indexOf(l); }
  }

  function sankrantiAfter(t, rashiIdx) { // when Sun enters sidereal sign rashiIdx after t
    const a = t, b = new Date(t.getTime() + 370 * MS);
    return crossing(sunSid, rashiIdx * 30, new Date(a.getTime()), b);
  }

  return { compute, tithiAt, nakAt, yogaAt, karanaAt, lunarMonth, janmaFromMoon, vimshottari, ayanamsa, sunSid, moonSid, sunTrop, moonTrop, elong, crossing, sankrantiAfter, sunriseSunset,
    NAMES: { TITHI, NAK, YOGA, RASHI, VARA, MONTH, NAK_LORD, DASHA_YEARS } };
});
