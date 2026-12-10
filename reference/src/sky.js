/*! sky.js — slow-planet sidereal ingress (Saturn, Jupiter, Rahu/Ketu mean node), eclipses visible from a place. */
(function (root, factory) {
  if (typeof module === 'object' && module.exports) module.exports = factory(require('astronomy-engine'), require('./panchang.js'));
  else root.Sky = factory(root.Astronomy, root.Panchang);
})(typeof self !== 'undefined' ? self : this, function (A, P) {
  'use strict';
  const MS = 86400000;
  const norm = x => ((x % 360) + 360) % 360;
  // Sidereal (Lahiri) longitude of a planet: geocentric true ecliptic-of-date longitude minus Lahiri ayanamsa(date)
  function planetSid(body, t) {
    const v = A.GeoVector(body, t, true);
    const ect = A.RotateVector(A.Rotation_EQJ_ECT(t), v);
    return norm(A.SphereFromVector(ect).lon - P.ayanamsa(t));
  }
  // Mean lunar node (Rahu), sidereal. Meeus: Omega = 125.04452 - 1934.136261 T + 0.0020708 T^2 + T^3/450000
  function rahuSid(t) {
    const T = (t.getTime() - Date.UTC(2000, 0, 1, 12)) / (36525 * MS);
    const om = 125.04452 - 1934.136261 * T + 0.0020708 * T * T + T * T * T / 450000;
    return norm(om - P.ayanamsa(t));
  }
  const ketuSid = t => norm(rahuSid(t) + 180);
  const BODIES = { Saturn: t => planetSid(A.Body.Saturn, t), Jupiter: t => planetSid(A.Body.Jupiter, t), Rahu: rahuSid, Ketu: ketuSid };
  // all sign changes between from..to (handles retrograde re-entries). step in days.
  function ingresses(name, from, to, stepDays) {
    const f = BODIES[name], out = []; stepDays = stepDays || 5;
    let t0 = new Date(+from), s0 = Math.floor(f(t0) / 30);
    for (let t = +from + stepDays * MS; t <= +to + stepDays * MS; t += stepDays * MS) {
      const t1 = new Date(t), s1 = Math.floor(f(t1) / 30);
      if (s1 !== s0) {
        let a = +t0, b = +t1;
        for (let i = 0; i < 40 && b - a > 1000; i++) { const m = (a + b) / 2; if (Math.floor(f(new Date(m)) / 30) === s0) a = m; else b = m; }
        out.push({ body: name, time: new Date((a + b) / 2), from: s0, to: s1, retro: ((s1 - s0 + 12) % 12) === 11 });
      }
      t0 = t1; s0 = s1;
    }
    return out;
  }
  // Eclipses within a window, with visibility at `place`
  function eclipses(from, to, place) {
    const obs = new A.Observer(place.lat, place.lon, place.elev || 0), out = [];
    let t = new Date(+from);
    for (let i = 0; i < 12; i++) {
      const e = A.SearchLunarEclipse(t); if (+e.peak.date > +to) break;
      const eq = A.Equator(A.Body.Moon, e.peak, obs, true, true), hor = A.Horizon(e.peak, obs, eq.ra, eq.dec, 'normal');
      out.push({ type: 'lunar', kind: e.kind, peak: e.peak.date, moonAltAtPeak: hor.altitude, visible: hor.altitude > 0 && e.kind !== 'penumbral', penumbralOnly: e.kind === 'penumbral' });
      t = new Date(+e.peak.date + 10 * MS);
    }
    t = new Date(+from);
    for (let i = 0; i < 12; i++) {
      const g = A.SearchGlobalSolarEclipse(t); if (+g.peak.date > +to) break;
      let vis = false, obsc = 0;
      try { const l = A.SearchLocalSolarEclipse(new Date(+g.peak.date - 2 * MS), obs); if (Math.abs(+l.peak.time.date - +g.peak.date) < 1 * MS && l.peak.altitude > 0) { vis = true; obsc = l.obscuration; } } catch (e) {}
      out.push({ type: 'solar', kind: g.kind, peak: g.peak.date, visible: vis, obscuration: obsc });
      t = new Date(+g.peak.date + 10 * MS);
    }
    return out.sort((a, b) => a.peak - b.peak);
  }
  return { planetSid, rahuSid, ketuSid, ingresses, eclipses, BODIES };
});
