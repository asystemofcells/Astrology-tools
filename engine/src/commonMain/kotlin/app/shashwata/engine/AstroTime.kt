package app.shashwata.engine

import kotlin.math.floor
import kotlin.math.pow

/*
 * Time scales. Port of the relevant parts of astronomy-engine (MIT licence, Don Cross), see docs/methods/ephemeris.md.
 * UT is days since J2000 (2000-01-01 12:00 UTC). UT1 and UTC are treated as equal (difference under 0.9 s since 1972).
 */
internal object Const {
    const val C_AUDAY = 173.1446326846693
    const val KM_PER_AU = 1.4959787069098932e+8
    const val DEG2RAD = 0.017453292519943296
    const val RAD2DEG = 57.295779513082321
    const val ASEC2RAD = 4.848136811095359935899141e-6
    const val ARC = 3600.0 * 57.295779513082321
    const val ASEC180 = 180.0 * 60 * 60
    const val ASEC360 = 2 * ASEC180
    const val PI2 = 2 * kotlin.math.PI
    const val DAYS_PER_TROPICAL_YEAR = 365.24217
    const val J2000_EPOCH_MS = 946728000000L          // 2000-01-01T12:00:00Z
    const val MS_PER_DAY = 86_400_000.0
    const val EARTH_FLATTENING = 0.996647180302104
    const val EARTH_EQUATORIAL_RADIUS_KM = 6378.1366
    const val EARTH_EQUATORIAL_RADIUS_AU = EARTH_EQUATORIAL_RADIUS_KM / KM_PER_AU
    const val SUN_RADIUS_AU = 695700.0 / KM_PER_AU
    const val MOON_EQUATORIAL_RADIUS_AU = 1738.1 / KM_PER_AU
    const val REFRACTION_NEAR_HORIZON = 34.0 / 60.0
}

fun Double.mod360(): Double { val r = this % 360.0; return if (r < 0) r + 360.0 else r }

/** An instant. [ut] is days since J2000 (UT); [tt] is terrestrial time in the same units. */
class AstroTime(val ut: Double) : Comparable<AstroTime> {
    val tt: Double = ut + DeltaT.espenakMeeus(ut) / 86400.0
    fun addDays(d: Double) = AstroTime(ut + d)
    /** Milliseconds since 1970-01-01T00:00:00Z. */
    val epochMillis: Long get() = kotlin.math.round(ut * Const.MS_PER_DAY).toLong() + Const.J2000_EPOCH_MS
    override fun compareTo(other: AstroTime) = ut.compareTo(other.ut)
    override fun toString() = "AstroTime(${epochMillis}ms)"
    companion object {
        fun fromEpochMillis(ms: Long) = AstroTime((ms - Const.J2000_EPOCH_MS) / Const.MS_PER_DAY)
        /** Julian Day (UT) of this instant. */
        fun julianDay(t: AstroTime) = t.ut + 2451545.0
        fun fromJulianDay(jd: Double) = AstroTime(jd - 2451545.0)
    }
}

/** Delta T = TT - UT in seconds: Espenak and Meeus polynomials (NASA eclipse site), as used by astronomy-engine. */
object DeltaT {
    fun espenakMeeus(ut: Double): Double {
        val y = 2000 + ((ut - 14) / Const.DAYS_PER_TROPICAL_YEAR)
        var u: Double
        if (y < -500) { u = (y - 1820) / 100; return -20 + 32 * u * u }
        if (y < 500) {
            u = y / 100
            return 10583.6 - 1014.41 * u + 33.78311 * u.pow(2) - 5.952053 * u.pow(3) - 0.1798452 * u.pow(4) + 0.022174192 * u.pow(5) + 0.0090316521 * u.pow(6)
        }
        if (y < 1600) {
            u = (y - 1000) / 100
            return 1574.2 - 556.01 * u + 71.23472 * u.pow(2) + 0.319781 * u.pow(3) - 0.8503463 * u.pow(4) - 0.005050998 * u.pow(5) + 0.0083572073 * u.pow(6)
        }
        if (y < 1700) { u = y - 1600; return 120 - 0.9808 * u - 0.01532 * u * u + u.pow(3) / 7129.0 }
        if (y < 1800) { u = y - 1700; return 8.83 + 0.1603 * u - 0.0059285 * u.pow(2) + 0.00013336 * u.pow(3) - u.pow(4) / 1174000 }
        if (y < 1860) {
            u = y - 1800
            return 13.72 - 0.332447 * u + 0.0068612 * u.pow(2) + 0.0041116 * u.pow(3) - 0.00037436 * u.pow(4) + 0.0000121272 * u.pow(5) - 0.0000001699 * u.pow(6) + 0.000000000875 * u.pow(7)
        }
        if (y < 1900) { u = y - 1860; return 7.62 + 0.5737 * u - 0.251754 * u.pow(2) + 0.01680668 * u.pow(3) - 0.0004473624 * u.pow(4) + u.pow(5) / 233174 }
        if (y < 1920) { u = y - 1900; return -2.79 + 1.494119 * u - 0.0598939 * u.pow(2) + 0.0061966 * u.pow(3) - 0.000197 * u.pow(4) }
        if (y < 1941) { u = y - 1920; return 21.20 + 0.84493 * u - 0.076100 * u.pow(2) + 0.0020936 * u.pow(3) }
        if (y < 1961) { u = y - 1950; return 29.07 + 0.407 * u - u.pow(2) / 233 + u.pow(3) / 2547 }
        if (y < 1986) { u = y - 1975; return 45.45 + 1.067 * u - u.pow(2) / 260 - u.pow(3) / 718 }
        if (y < 2005) { u = y - 2000; return 63.86 + 0.3345 * u - 0.060374 * u.pow(2) + 0.0017275 * u.pow(3) + 0.000651814 * u.pow(4) + 0.00002373599 * u.pow(5) }
        if (y < 2050) { u = y - 2000; return 62.92 + 0.32217 * u + 0.005589 * u * u }
        if (y < 2150) { u = (y - 1820) / 100; return -20 + 32 * u * u - 0.5628 * (2150 - y) }
        u = (y - 1820) / 100
        return -20 + 32 * u * u
    }
}

/** Calendar helpers on the proleptic Gregorian calendar (no platform dependency). */
object Civil {
    /** Days since 1970-01-01 for a civil date. */
    fun daysFromCivil(y: Int, m: Int, d: Int): Long {
        val yy = if (m <= 2) y - 1 else y
        val era = floor(yy / 400.0).toLong()
        val yoe = yy - era * 400
        val mp = (m + 9) % 12
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }
    /** Civil date (year, month, day) for days since 1970-01-01. */
    fun civilFromDays(z0: Long): Triple<Int, Int, Int> {
        val z = z0 + 719468
        val era = floor(z / 146097.0).toLong()
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = (doy - (153 * mp + 2) / 5 + 1).toInt()
        val m = (if (mp < 10) mp + 3 else mp - 9).toInt()
        return Triple((if (m <= 2) y + 1 else y).toInt(), m, d)
    }
    /** Day of week for days since 1970-01-01: 0 = Sunday. */
    fun weekday(days: Long): Int = (((days + 4) % 7 + 7) % 7).toInt()
    fun isoDate(y: Int, m: Int, d: Int) = "${y.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
}
