package app.shashwata.engine

import kotlin.math.*

enum class EclipseKind { Penumbral, Partial, Total, Annular }
data class Eclipse(val solar: Boolean, val kind: EclipseKind, val peak: AstroTime, val visible: Boolean, val magnitude: Double = 0.0, val obscuration: Double = 0.0,
    /** From first to last contact: with the umbra for the Moon (null when it is penumbral only), at the place for the Sun (null when not seen there). */ val contact: Window? = null,
    /** The part of [contact] with the Sun or Moon above the horizon of the place. Null when none of it can be seen; [visible] only asks about the middle. */ val seen: Window? = null,
    /** the greatest moment as this place sees it; for a solar eclipse not seen here, the greatest anywhere on the Earth */ val greatest: AstroTime = peak) {
    /** Sutak as most families count it: from 9 hours before a lunar and 12 hours before a solar eclipse, to its end. Only where the eclipse is seen. */
    val sutak: Window? get() = if (seen == null || contact == null) null else Window(contact.start.addDays(if (solar) -0.5 else -0.375), contact.end)
}

/**
 * Solar and lunar eclipses with visibility from a place. Geometry from Sun and Moon positions (cone shadows), not a port of
 * astronomy-engine's search, so peak times can differ from the prototype by a few minutes; kinds and visibility are compared in tests.
 * Earth radius for the lunar shadow includes 88 km of atmosphere (Danjon-style enlargement), as astronomy-engine does.
 */
class Eclipses(private val sky: Sky = Sky()) {
    private val eph = sky.eph
    private val rs = RiseSet(eph)
    private val RE = Const.EARTH_EQUATORIAL_RADIUS_KM
    private val RSUN = 695700.0; private val RMOON = 1737.4

    private fun vec(body: Body, t: AstroTime): DoubleArray {
        val p = eph.position(body, t); val km = p.distanceAu * Const.KM_PER_AU; val c = cos(p.lat * Const.DEG2RAD)
        return doubleArrayOf(km * c * cos(p.lon * Const.DEG2RAD), km * c * sin(p.lon * Const.DEG2RAD), km * sin(p.lat * Const.DEG2RAD))
    }
    private fun norm(v: DoubleArray) = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
    private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])
    private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
    private fun angle(a: DoubleArray, b: DoubleArray) = Const.RAD2DEG * acos((dot(a, b) / (norm(a) * norm(b))).coerceIn(-1.0, 1.0))

    /** Golden section minimum of f over [a, b] (days), to about 10 seconds. */
    private fun minimize(a0: Double, b0: Double, f: (AstroTime) -> Double): AstroTime {
        val g = (sqrt(5.0) - 1) / 2; var a = a0; var b = b0
        var c = b - g * (b - a); var d = a + g * (b - a); var fc = f(AstroTime(c)); var fd = f(AstroTime(d))
        var i = 0
        while (b - a > 10.0 / 86400 && i++ < 80) {
            if (fc < fd) { b = d; d = c; fd = fc; c = b - g * (b - a); fc = f(AstroTime(c)) } else { a = c; c = d; fc = fd; d = a + g * (b - a); fd = f(AstroTime(d)) }
        }
        return AstroTime((a + b) / 2)
    }

    private fun refraction(altDeg: Double): Double {      // Bennett, degrees, as in astronomy-engine "normal"
        if (altDeg < -1.0) return 0.0
        return 1.02 / tan((altDeg + 10.3 / (altDeg + 5.11)) * Const.DEG2RAD) / 60.0
    }
    private fun moonAltitudeApparent(t: AstroTime, place: Place): Double = apparentAltitude(Body.Moon, t, place)
    /** Center altitude (topocentric) including refraction. Uses the upper limb search machinery minus the semi-diameter. */
    private fun apparentAltitude(body: Body, t: AstroTime, place: Place): Double {
        val (ra, dec, dist) = eph.equatorialOfDate(body, t)
        val st = Frames.siderealTimeHours(t.ut, t.tt); val phi = place.lat * Const.DEG2RAD
        val c = 1 / hypot(cos(phi), Const.EARTH_FLATTENING * sin(phi)); val s = Const.EARTH_FLATTENING * Const.EARTH_FLATTENING * c
        val stl = (15 * st + place.lon) * Const.DEG2RAD
        val obs = doubleArrayOf(Const.EARTH_EQUATORIAL_RADIUS_KM * c * cos(phi) * cos(stl) / Const.KM_PER_AU, Const.EARTH_EQUATORIAL_RADIUS_KM * c * cos(phi) * sin(stl) / Const.KM_PER_AU, Const.EARTH_EQUATORIAL_RADIUS_KM * s * sin(phi) / Const.KM_PER_AU)
        val cd = cos(dec * Const.DEG2RAD)
        val v = doubleArrayOf(dist * cd * cos(ra * Const.DEG2RAD) - obs[0], dist * cd * sin(ra * Const.DEG2RAD) - obs[1], dist * sin(dec * Const.DEG2RAD) - obs[2])
        val zen = doubleArrayOf(cos(phi) * cos(stl), cos(phi) * sin(stl), sin(phi))
        val alt = Const.RAD2DEG * asin(dot(v, zen) / norm(v))
        return alt + refraction(alt)
    }

    /** Lunar eclipses with peak in [from, to]. Visible means the Moon is above the horizon at mid-eclipse and the eclipse is not penumbral only. */
    fun lunar(from: AstroTime, to: AstroTime, place: Place): List<Eclipse> {
        val out = ArrayList<Eclipse>(); var t = from
        while (true) {
            val full = Solve.nextAngle(sky::elongation, 180.0, t, 6.0, 40.0) ?: break
            if (full.ut > to.ut + 1) break
            t = full.addDays(10.0)
            val sep = { x: AstroTime -> val m = vec(Body.Moon, x); val s = vec(Body.Sun, x); angle(m, doubleArrayOf(-s[0], -s[1], -s[2])) }
            val peak = minimize(full.ut - 0.15, full.ut + 0.15, sep)
            if (peak.ut < from.ut || peak.ut > to.ut) continue
            val m = vec(Body.Moon, peak); val s = vec(Body.Sun, peak); val dm = norm(m); val ds = norm(s)
            val rEff = 6371.0 + 88.0
            val piM = Const.RAD2DEG * asin(rEff / dm); val piS = Const.RAD2DEG * asin(rEff / ds); val sS = Const.RAD2DEG * asin(RSUN / ds); val sM = Const.RAD2DEG * asin(RMOON / dm)
            val umbra = piM + piS - sS; val penumbra = piM + piS + sS; val d = sep(peak)
            val kind = when { d + sM <= umbra -> EclipseKind.Total; d - sM < umbra -> EclipseKind.Partial; d - sM < penumbra -> EclipseKind.Penumbral; else -> null } ?: continue
            val alt = moonAltitudeApparent(peak, place)
            val contact = if (kind == EclipseKind.Penumbral) null else around(peak, 0.12) { x -> val mm = vec(Body.Moon, x); val ss = vec(Body.Sun, x)
                sep(x) - Const.RAD2DEG * (asin(RMOON / norm(mm)) + asin(rEff / norm(mm)) + asin(rEff / norm(ss)) - asin(RSUN / norm(ss))) }
            out += Eclipse(false, kind, peak, alt > 0 && kind != EclipseKind.Penumbral, magnitude = (umbra + sM - d) / (2 * sM), contact = contact, seen = contact?.let { up(Body.Moon, it, place) })
        }
        return out
    }

    /** Solar eclipses with greatest eclipse in [from, to]; visible from [place] if the Sun is partly covered while above the horizon. */
    fun solar(from: AstroTime, to: AstroTime, place: Place): List<Eclipse> {
        val out = ArrayList<Eclipse>(); var t = from
        while (true) {
            val nm = Solve.nextAngle(sky::elongation, 0.0, t, 6.0, 40.0) ?: break
            if (nm.ut > to.ut + 1) break
            t = nm.addDays(10.0)
            // distance of Earth's centre from the Sun-Moon axis (km)
            val axisDist = { x: AstroTime -> val m = vec(Body.Moon, x); val s = vec(Body.Sun, x); val u = doubleArrayOf(m[0] - s[0], m[1] - s[1], m[2] - s[2]); val un = norm(u); norm(cross(s, doubleArrayOf(u[0] / un, u[1] / un, u[2] / un))) }
            val peak = minimize(nm.ut - 0.15, nm.ut + 0.15, axisDist)
            if (peak.ut < from.ut || peak.ut > to.ut) continue
            val m = vec(Body.Moon, peak); val s = vec(Body.Sun, peak)
            val L = norm(doubleArrayOf(m[0] - s[0], m[1] - s[1], m[2] - s[2])); val dm = norm(m)
            val d = axisDist(peak)
            val penumbraAtEarth = RMOON + dm * (RSUN + RMOON) / L
            if (d > RE + penumbraAtEarth) continue
            // umbral radius at the point of the Earth nearest the Moon (positive: total; negative: annular)
            fun umbraAt(z: Double) = RMOON - z * (RSUN - RMOON) / L
            val zNear = dm - sqrt(max(RE * RE - d * d, 0.0)).let { if (d < RE) it else 0.0 }
            val uNear = umbraAt(if (d < RE) dm - sqrt(RE * RE - d * d) else dm)
            val uFar = umbraAt(if (d < RE) dm + sqrt(RE * RE - d * d) else dm)
            val central = d < RE + abs(uNear)
            val kind = if (!central) EclipseKind.Partial else if (uNear > 0 && uFar > 0) EclipseKind.Total else if (uNear < 0 && uFar < 0) EclipseKind.Annular else if (uNear > 0) EclipseKind.Total else EclipseKind.Annular
            @Suppress("UNUSED_VARIABLE") val unused = zNear
            // local visibility: topocentric Sun-Moon separation minimum
            val topoSep = { x: AstroTime -> topoSeparation(x, place) }
            val localPeak = minimize(peak.ut - 0.25, peak.ut + 0.25, topoSep)
            val (sep, sSun, sMoon) = topoRadii(localPeak, place)
            val alt = apparentAltitude(Body.Sun, localPeak, place)
            val covered = sep < sSun + sMoon && alt > 0
            val contact = if (sep < sSun + sMoon) around(localPeak, 0.12) { x -> val (d1, a, b) = topoRadii(x, place); d1 - a - b } else null
            val seen = contact?.let { up(Body.Sun, it, place) }
            out += Eclipse(true, kind, peak, covered, obscuration = if (covered) obscuration(sep, sSun, sMoon) else 0.0, contact = contact.takeIf { seen != null }, seen = seen, greatest = if (seen != null) localPeak else peak)
        }
        return out
    }

    /** The times on either side of [mid] where [f], negative at [mid], turns positive; within [reach] days. */
    private fun around(mid: AstroTime, reach: Double, f: (AstroTime) -> Double): Window? {
        if (f(mid) >= 0 || f(mid.addDays(-reach)) <= 0 || f(mid.addDays(reach)) <= 0) return null
        fun edge(a0: Double, b0: Double): AstroTime { var a = a0; var b = b0; while (kotlin.math.abs(b - a) > 1.0 / 86400) { val m = (a + b) / 2; if (f(AstroTime(m)) < 0) a = m else b = m }; return AstroTime((a + b) / 2) }
        return Window(edge(mid.ut, mid.ut - reach), edge(mid.ut, mid.ut + reach))
    }
    /** The stretch of [w] during which [body] is up, looked at every two minutes. */
    private fun up(body: Body, w: Window, place: Place): Window? {
        val n = ((w.end.ut - w.start.ut) * 720).toInt().coerceAtLeast(1); val on = (0..n).map { AstroTime(w.start.ut + (w.end.ut - w.start.ut) * it / n) }.filter { apparentAltitude(body, it, place) > 0 }
        return if (on.isEmpty()) null else Window(on.first(), on.last())
    }

    private fun topoVec(body: Body, t: AstroTime, place: Place): DoubleArray {
        val (ra, dec, dist) = eph.equatorialOfDate(body, t)
        val st = Frames.siderealTimeHours(t.ut, t.tt); val phi = place.lat * Const.DEG2RAD
        val c = 1 / hypot(cos(phi), Const.EARTH_FLATTENING * sin(phi)); val s = Const.EARTH_FLATTENING * Const.EARTH_FLATTENING * c
        val stl = (15 * st + place.lon) * Const.DEG2RAD
        val obs = doubleArrayOf(Const.EARTH_EQUATORIAL_RADIUS_KM * c * cos(phi) * cos(stl), Const.EARTH_EQUATORIAL_RADIUS_KM * c * cos(phi) * sin(stl), Const.EARTH_EQUATORIAL_RADIUS_KM * s * sin(phi))
        val cd = cos(dec * Const.DEG2RAD); val km = dist * Const.KM_PER_AU
        return doubleArrayOf(km * cd * cos(ra * Const.DEG2RAD) - obs[0], km * cd * sin(ra * Const.DEG2RAD) - obs[1], km * sin(dec * Const.DEG2RAD) - obs[2])
    }
    private fun topoSeparation(t: AstroTime, place: Place) = angle(topoVec(Body.Sun, t, place), topoVec(Body.Moon, t, place))
    private fun topoRadii(t: AstroTime, place: Place): Triple<Double, Double, Double> {
        val sv = topoVec(Body.Sun, t, place); val mv = topoVec(Body.Moon, t, place)
        return Triple(angle(sv, mv), Const.RAD2DEG * asin(RSUN / norm(sv)), Const.RAD2DEG * asin(RMOON / norm(mv)))
    }
    /** Fraction of the Sun's disc covered, for angular radii R (Sun), r (Moon) and centre separation d. */
    private fun obscuration(d: Double, R: Double, r: Double): Double {
        if (d >= R + r) return 0.0
        if (d <= abs(R - r)) return if (r >= R) 1.0 else (r * r) / (R * R)
        val a = acos(((d * d + R * R - r * r) / (2 * d * R)).coerceIn(-1.0, 1.0)); val b = acos(((d * d + r * r - R * R) / (2 * d * r)).coerceIn(-1.0, 1.0))
        val area = R * R * (a - sin(a) * cos(a)) + r * r * (b - sin(b) * cos(b))
        return area / (PI * R * R)
    }
}
