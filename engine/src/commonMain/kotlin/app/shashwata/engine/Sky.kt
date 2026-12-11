package app.shashwata.engine

import kotlin.math.*

/** Sidereal longitudes and derived quantities, for one ephemeris and one ayanamsa. */
class Sky(val eph: Ephemeris = AstronomyEngineEphemeris(), val ayanamsa: Ayanamsa = Ayanamsa.Lahiri) {
    fun tropical(body: Body, t: AstroTime): Double = eph.position(body, t).lon
    /** Sidereal longitude in degrees [0, 360). */
    fun sidereal(body: Body, t: AstroTime): Double = (tropical(body, t) - ayanamsa.degrees(t)).mod360()
    fun ketu(rahu: Double) = (rahu + 180).mod360()
    fun sun(t: AstroTime) = sidereal(Body.Sun, t)
    fun moon(t: AstroTime) = sidereal(Body.Moon, t)
    /** Moon minus Sun, degrees [0, 360). Ayanamsa cancels. */
    fun elongation(t: AstroTime) = (tropical(Body.Moon, t) - tropical(Body.Sun, t)).mod360()
    /** Sun plus Moon sidereal, used for yoga. */
    fun yogaLongitude(t: AstroTime) = (sun(t) + moon(t)).mod360()
    /** Daily motion in degrees per day, central difference over two hours. */
    fun speed(body: Body, t: AstroTime): Double {
        val h = 1.0 / 24.0
        return Solve.wrap180(sidereal(body, t.addDays(h)) - sidereal(body, t.addDays(-h))) / (2 * h)
    }
    /** Retrograde if the daily motion is negative. The Sun and Moon never are; the mean node always is. */
    fun isRetrograde(body: Body, t: AstroTime): Boolean = when (body) {
        Body.Sun, Body.Moon -> false
        else -> speed(body, t) < 0
    }
    fun rashi(lon: Double) = floor(lon / 30.0).toInt()
}
