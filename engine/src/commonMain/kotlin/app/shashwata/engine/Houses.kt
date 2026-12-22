package app.shashwata.engine

import kotlin.math.*

enum class HouseSystem(val id: String) { WholeSign("whole_sign"), Equal("equal"), Sripati("sripati"), Placidus("placidus") }

/** Tropical house geometry for an instant and a place. Angles in degrees. */
class HouseGeometry(val ascendant: Double, val midheaven: Double, val cusps: DoubleArray)

object Houses {
    /** Local apparent sidereal time as RAMC in degrees. */
    fun ramc(t: AstroTime, lonDeg: Double): Double = (Frames.siderealTimeHours(t.ut, t.tt) * 15.0 + lonDeg).mod360()

    fun ascendant(ramc: Double, epsDeg: Double, latDeg: Double): Double {
        val th = ramc * Const.DEG2RAD; val e = epsDeg * Const.DEG2RAD; val phi = latDeg * Const.DEG2RAD
        return (Const.RAD2DEG * atan2(cos(th), -(sin(th) * cos(e) + tan(phi) * sin(e)))).mod360()
    }
    fun midheaven(ramc: Double, epsDeg: Double): Double {
        val th = ramc * Const.DEG2RAD; val e = epsDeg * Const.DEG2RAD
        return (Const.RAD2DEG * atan2(sin(th), cos(th) * cos(e))).mod360()
    }

    /** Placidus cusp by fixed point iteration on the ecliptic longitude. [hourAngleOf] gives |H| in degrees from the semi-diurnal arc. */
    private fun placidusCusp(ramc: Double, eps: Double, lat: Double, hourAngleOf: (Double) -> Double): Double {
        val e = eps * Const.DEG2RAD; val phi = lat * Const.DEG2RAD
        var lam = ramc * Const.DEG2RAD
        for (i in 0 until 60) {
            val dec = asin(sin(e) * sin(lam))
            val x = -tan(phi) * tan(dec)
            val sa = Const.RAD2DEG * acos(x.coerceIn(-1.0, 1.0))           // semi-diurnal arc
            val ra = (ramc + hourAngleOf(sa)) * Const.DEG2RAD
            val next = atan2(sin(ra), cos(ra) * cos(e))
            if (abs(Solve.wrap180((next - lam) * Const.RAD2DEG)) < 1e-10) { lam = next; break }
            lam = next
        }
        return (lam * Const.RAD2DEG).mod360()
    }

    fun geometry(system: HouseSystem, t: AstroTime, lat: Double, lon: Double): HouseGeometry {
        val eps = Frames.eTilt(t.tt).tobl
        val r = ramc(t, lon)
        val asc = ascendant(r, eps, lat); val mc = midheaven(r, eps)
        val c = DoubleArray(12)
        when (system) {
            HouseSystem.Equal, HouseSystem.WholeSign -> for (i in 0 until 12) c[i] = (asc + 30.0 * i).mod360()
            HouseSystem.Sripati -> {
                val d1 = (asc - mc).mod360(); val ic = (mc + 180).mod360(); val d2 = (ic - asc).mod360()
                c[9] = mc; c[10] = (mc + d1 / 3).mod360(); c[11] = (mc + 2 * d1 / 3).mod360(); c[0] = asc
                c[1] = (asc + d2 / 3).mod360(); c[2] = (asc + 2 * d2 / 3).mod360(); c[3] = ic
                for (i in intArrayOf(4, 5, 7, 8)) c[i] = (c[(i + 6) % 12] + 180).mod360()
                c[6] = (asc + 180).mod360()
            }
            HouseSystem.Placidus -> {
                c[9] = mc; c[0] = asc; c[3] = (mc + 180).mod360(); c[6] = (asc + 180).mod360()
                c[10] = placidusCusp(r, eps, lat) { sa -> sa / 3 }
                c[11] = placidusCusp(r, eps, lat) { sa -> 2 * sa / 3 }
                c[1] = placidusCusp(r, eps, lat) { sa -> 60 + 2 * sa / 3 }      // SA + NA/3 with NA = 180 - SA
                c[2] = placidusCusp(r, eps, lat) { sa -> 120 + sa / 3 }
                c[4] = (c[10] + 180).mod360(); c[5] = (c[11] + 180).mod360(); c[7] = (c[1] + 180).mod360(); c[8] = (c[2] + 180).mod360()
            }
        }
        return HouseGeometry(asc, mc, c)
    }

    /** Sidereal ascendant, midheaven and 12 cusps. Whole sign houses start at 0 degrees of the sidereal sign holding the ascendant. */
    fun sidereal(system: HouseSystem, t: AstroTime, lat: Double, lon: Double, ayanamsa: Ayanamsa): HouseGeometry {
        val g = geometry(system, t, lat, lon); val ay = ayanamsa.degrees(t)
        val asc = (g.ascendant - ay).mod360()
        val cusps = if (system == HouseSystem.WholeSign) DoubleArray(12) { (floor(asc / 30) * 30 + 30.0 * it).mod360() }
                    else DoubleArray(12) { (g.cusps[it] - ay).mod360() }
        return HouseGeometry(asc, (g.midheaven - ay).mod360(), cusps)
    }
}
