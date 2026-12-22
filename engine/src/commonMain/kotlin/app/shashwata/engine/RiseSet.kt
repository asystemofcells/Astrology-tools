package app.shashwata.engine

import kotlin.math.*

/** Rise and set of the Sun or Moon: upper limb, standard refraction of 34 arcminutes, sea level, topocentric. */
class RiseSet(private val eph: Ephemeris) {
    private fun altitudeUpperLimb(body: Body, t: AstroTime, p: Place): Double {
        val (ra, dec, dist) = eph.equatorialOfDate(body, t)
        val st = Frames.siderealTimeHours(t.ut, t.tt)
        val phi = p.lat * Const.DEG2RAD; val sinphi = sin(phi); val cosphi = cos(phi)
        val c = 1 / hypot(cosphi, Const.EARTH_FLATTENING * sinphi)
        val s = Const.EARTH_FLATTENING * Const.EARTH_FLATTENING * c
        val stl = (15 * st + p.lon) * Const.DEG2RAD
        val ach = Const.EARTH_EQUATORIAL_RADIUS_KM * c; val ash = Const.EARTH_EQUATORIAL_RADIUS_KM * s
        val obs = doubleArrayOf(ach * cosphi * cos(stl) / Const.KM_PER_AU, ach * cosphi * sin(stl) / Const.KM_PER_AU, ash * sinphi / Const.KM_PER_AU)
        val cd = cos(dec * Const.DEG2RAD)
        val g = doubleArrayOf(dist * cd * cos(ra * Const.DEG2RAD), dist * cd * sin(ra * Const.DEG2RAD), dist * sin(dec * Const.DEG2RAD))
        val v = doubleArrayOf(g[0] - obs[0], g[1] - obs[1], g[2] - obs[2])
        val r = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])
        val zen = doubleArrayOf(cosphi * cos(stl), cosphi * sin(stl), sinphi)
        val alt = Const.RAD2DEG * asin((v[0] * zen[0] + v[1] * zen[1] + v[2] * zen[2]) / r)
        val radius = if (body == Body.Sun) Const.SUN_RADIUS_AU else Const.MOON_EQUATORIAL_RADIUS_AU
        return alt + Const.RAD2DEG * asin(radius / r)
    }

    /** Next rise (direction +1) or set (-1) after [from], within [limitDays]; null if none (polar day or night). */
    fun search(body: Body, place: Place, direction: Int, from: AstroTime, limitDays: Double): AstroTime? {
        val target = -Const.REFRACTION_NEAR_HORIZON
        val f = { t: AstroTime -> direction * (altitudeUpperLimb(body, t, place) - target) }
        val step = 0.5 / 24.0   // half hour: never skips a rise or set (altitude changes sign at most once per 12 hours away from the poles)
        var a = from; var fa = f(a)
        while (a.ut - from.ut <= limitDays) {
            val b = a.addDays(step); val fb = f(b)
            if (fa < 0 && fb >= 0) return Solve.bisect(a, b, 0.1, f)
            a = b; fa = fb
        }
        return null
    }

    data class SunDay(val rise: AstroTime, val set: AstroTime, val nextRise: AstroTime)
    /**
     * Sunrise, sunset and next sunrise for a civil date at a place. Starts at local midnight of the date, as the
     * prototype started at approximate local midnight. Null where the Sun does not rise (polar night or day).
     */
    fun sunDay(y: Int, m: Int, d: Int, place: Place): SunDay? {
        val start = place.midnight(y, m, d)
        val rise = search(Body.Sun, place, +1, start, 1.5) ?: return null
        val set = search(Body.Sun, place, -1, rise, 1.5) ?: return null
        val next = search(Body.Sun, place, +1, rise.addDays(0.25), 1.5) ?: return null
        return SunDay(rise, set, next)
    }
}
