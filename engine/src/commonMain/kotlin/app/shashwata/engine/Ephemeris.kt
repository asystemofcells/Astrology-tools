package app.shashwata.engine

import kotlin.math.*

/** Bodies the engine can place. Ketu is always Rahu + 180 degrees. */
enum class Body { Sun, Moon, Mercury, Venus, Mars, Jupiter, Saturn, MeanRahu, TrueRahu }

/** Geocentric apparent position referred to the true ecliptic and equinox of date (tropical). Angles in degrees. */
data class EclipticPosition(val lon: Double, val lat: Double, val distanceAu: Double)

/**
 * A source of planetary positions. Two providers are planned:
 *  - [AstronomyEngineEphemeris]: Kotlin port of astronomy-engine (MIT), about one arcminute. Launch provider.
 *  - [JplEphemeris]: reader for NASA JPL DE440 data, stage 2. Format documented in docs/methods/ephemeris.md.
 */
interface Ephemeris {
    val name: String
    /** Nominal accuracy in arcminutes, published on the accuracy page. */
    val accuracyArcminutes: Double
    fun position(body: Body, t: AstroTime): EclipticPosition
    /** Geocentric equatorial position of date: right ascension (degrees), declination (degrees), distance (AU). Needed for rise and set. */
    fun equatorialOfDate(body: Body, t: AstroTime): Triple<Double, Double, Double>
}

/** Placeholder for the stage 2 provider. Reads DE440 Chebyshev records; see docs/methods/ephemeris.md for the file format. */
class JplEphemeris(@Suppress("unused") private val reader: JplFileReader) : Ephemeris {
    override val name = "JPL DE440"
    override val accuracyArcminutes = 0.001
    override fun position(body: Body, t: AstroTime): EclipticPosition = throw NotImplementedError("JPL provider is stage 2 work (docs/methods/ephemeris.md)")
    override fun equatorialOfDate(body: Body, t: AstroTime): Triple<Double, Double, Double> = throw NotImplementedError("JPL provider is stage 2 work")
}

/** Skeleton: platform code supplies the bytes of a DE440 binary segment file. Parsing is stage 2 work. */
interface JplFileReader {
    /** Number of Chebyshev coefficient records, or -1 if the file is not a recognised DE binary. */
    fun recordCount(): Int
}

class AstronomyEngineEphemeris : Ephemeris {
    override val name = "astronomy-engine (Kotlin port)"
    override val accuracyArcminutes = 1.0

    private val vsop = HashMap<String, Array<Array<DoubleArray>>>()
    private fun model(n: String): Array<Array<DoubleArray>> = vsop.getOrPut(n) {
        VsopData.tables.getValue(n).map { coord ->
            coord.map { series ->
                val rows = if (series.isEmpty()) emptyList() else series.split(';'); val a = DoubleArray(rows.size * 3)
                rows.forEachIndexed { i, r -> val p = r.split(','); a[i * 3] = p[0].toDouble(); a[i * 3 + 1] = p[1].toDouble(); a[i * 3 + 2] = p[2].toDouble() }
                a
            }.toTypedArray()
        }.toTypedArray()
    }

    private fun vsopFormula(f: Array<DoubleArray>, t: Double, clamp: Boolean): Double {
        var tpower = 1.0; var coord = 0.0
        for (series in f) {
            var sum = 0.0; var i = 0
            while (i < series.size) { sum += series[i] * cos(series[i + 1] + t * series[i + 2]); i += 3 }
            var incr = tpower * sum
            if (clamp) incr %= Const.PI2
            coord += incr; tpower *= t
        }
        return coord
    }

    /** Heliocentric position in J2000 equatorial axes (AU). */
    private fun helio(name: String, tt: Double): DoubleArray {
        val m = model(name); val t = tt / 365250.0
        val lon = vsopFormula(m[0], t, true); val lat = vsopFormula(m[1], t, false); val rad = vsopFormula(m[2], t, false)
        val rc = rad * cos(lat)
        val e0 = rc * cos(lon); val e1 = rc * sin(lon); val e2 = rad * sin(lat)
        return doubleArrayOf(e0 + 0.000000440360 * e1 - 0.000000190919 * e2,
            -0.000000479966 * e0 + 0.917482137087 * e1 - 0.397776982902 * e2,
            0.397776982902 * e1 + 0.917482137087 * e2)
    }

    private fun sunApparent(t: AstroTime): EclipticPosition {
        val time = t.addDays(-1 / Const.C_AUDAY)
        val e = helio("Earth", time.tt)
        val g = Frames.fromJ2000(doubleArrayOf(-e[0], -e[1], -e[2]), time.tt)
        val ecl = Frames.equatorialToEcliptic(g, Frames.eTilt(time.tt).tobl)
        return EclipticPosition(Frames.lonOf(ecl), Frames.latOf(ecl), sqrt(ecl[0] * ecl[0] + ecl[1] * ecl[1] + ecl[2] * ecl[2]))
    }

    private fun planetVectorJ2000(name: String, t: AstroTime): DoubleArray {
        var ltTime = t
        for (iter in 0 until 10) {
            val obs = helio("Earth", ltTime.tt); val tgt = helio(name, ltTime.tt)
            val pos = doubleArrayOf(tgt[0] - obs[0], tgt[1] - obs[1], tgt[2] - obs[2])
            val lt = sqrt(pos[0] * pos[0] + pos[1] * pos[1] + pos[2] * pos[2]) / Const.C_AUDAY
            val next = t.addDays(-lt)
            if (abs(next.tt - ltTime.tt) < 1.0e-9) return pos
            ltTime = next
        }
        error("light-travel solver did not converge")
    }

    // ---- Moon (Chapront-Touze and Chapront series as simplified by Montenbruck and Pfleger; port of CalcMoon)
    private class MoonRaw(val lon: Double, val lat: Double, val distAu: Double)
    private fun frac(x: Double) = x - floor(x)

    private fun calcMoon(tt: Double): MoonRaw {
        val T = tt / 36525; val T2 = T * T
        val pi2 = Const.PI2; val arc = Const.ARC
        fun sine(phi: Double) = sin(pi2 * phi)
        var dlam = 0.0; var ds = 0.0; var gam1c = 0.0; var sinpi = 3422.7000
        val s1 = sine(0.19833 + 0.05611 * T); val s2 = sine(0.27869 + 0.04508 * T); val s3 = sine(0.16827 - 0.36903 * T)
        val s4 = sine(0.34734 - 5.37261 * T); val s5 = sine(0.10498 - 5.37899 * T); val s6 = sine(0.42681 - 0.41855 * T); val s7 = sine(0.14943 - 5.37511 * T)
        val dl0 = 0.84 * s1 + 0.31 * s2 + 14.27 * s3 + 7.26 * s4 + 0.28 * s5 + 0.24 * s6
        val dl = 2.94 * s1 + 0.31 * s2 + 14.27 * s3 + 9.34 * s4 + 1.12 * s5 + 0.83 * s6
        val dls = -6.40 * s1 - 1.89 * s6
        val df = 0.21 * s1 + 0.31 * s2 + 14.27 * s3 - 88.70 * s4 - 15.30 * s5 + 0.24 * s6 - 1.86 * s7
        val dd = dl0 - dls
        val dgam = (-3332E-9 * sine(0.59734 - 5.37261 * T) - 539E-9 * sine(0.35498 - 5.37899 * T) - 64E-9 * sine(0.39943 - 5.37511 * T))
        val l0 = pi2 * frac(0.60643382 + 1336.85522467 * T - 0.00000313 * T2) + dl0 / arc
        val l = pi2 * frac(0.37489701 + 1325.55240982 * T + 0.00002565 * T2) + dl / arc
        val ls = pi2 * frac(0.99312619 + 99.99735956 * T - 0.00000044 * T2) + dls / arc
        val f = pi2 * frac(0.25909118 + 1342.22782980 * T - 0.00000892 * T2) + df / arc
        val d = pi2 * frac(0.82736186 + 1236.85308708 * T - 0.00000397 * T2) + dd / arc
        // co[k][j + 6] / si[k][j + 6] for argument k = 1..4, multiple j = -6..6
        val co = Array(5) { DoubleArray(13) }; val si = Array(5) { DoubleArray(13) }
        for (i in 1..4) {
            val arg: Double; val max: Int; val fac: Double
            when (i) {
                1 -> { arg = l; max = 4; fac = 1.000002208 }
                2 -> { arg = ls; max = 3; fac = 0.997504612 - 0.002495388 * T }
                3 -> { arg = f; max = 4; fac = 1.000002708 + 139.978 * dgam }
                else -> { arg = d; max = 6; fac = 1.0 }
            }
            co[i][6] = 1.0; co[i][7] = cos(arg) * fac; si[i][6] = 0.0; si[i][7] = sin(arg) * fac
            for (j in 2..max) {
                val c1 = co[i][j - 1 + 6]; val s1x = si[i][j - 1 + 6]; val c2 = co[i][7]; val s2x = si[i][7]
                co[i][j + 6] = c1 * c2 - s1x * s2x; si[i][j + 6] = s1x * c2 + c1 * s2x
            }
            for (j in 1..max) { co[i][-j + 6] = co[i][j + 6]; si[i][-j + 6] = -si[i][j + 6] }
        }
        // Term(p,q,r,s) -> (x, y)
        val tx = DoubleArray(1); val ty = DoubleArray(1)
        fun term(p: Int, q: Int, r: Int, s: Int) {
            var x = 1.0; var y = 0.0
            val idx = intArrayOf(0, p, q, r, s)
            for (k in 1..4) if (idx[k] != 0) {
                val c2 = co[k][idx[k] + 6]; val s2x = si[k][idx[k] + 6]
                val nx = x * c2 - y * s2x; val ny = y * c2 + x * s2x
                x = nx; y = ny
            }
            tx[0] = x; ty[0] = y
        }
        for (r in MoonData.sol) {
            term(r[4].toInt(), r[5].toInt(), r[6].toInt(), r[7].toInt())
            dlam += r[0] * ty[0]; ds += r[1] * ty[0]; gam1c += r[2] * tx[0]; sinpi += r[3] * tx[0]
        }
        var n = 0.0
        for (r in MoonData.addn) { term(r[1].toInt(), r[2].toInt(), r[3].toInt(), r[4].toInt()); n += r[0] * ty[0] }
        dlam += (+0.82 * sine(0.7736 - 62.5512 * T) + 0.31 * sine(0.0466 - 125.1025 * T)
            + 0.35 * sine(0.5785 - 25.1042 * T) + 0.66 * sine(0.4591 + 1335.8075 * T)
            + 0.64 * sine(0.3130 - 91.5680 * T) + 1.14 * sine(0.1480 + 1331.2898 * T)
            + 0.21 * sine(0.5918 + 1056.5859 * T) + 0.44 * sine(0.5784 + 1322.8595 * T)
            + 0.24 * sine(0.2275 - 5.7374 * T) + 0.28 * sine(0.2965 + 2.6929 * T)
            + 0.33 * sine(0.3132 + 6.3368 * T))
        val sArg = f + ds / arc
        val latSeconds = (1.000002708 + 139.978 * dgam) * (18518.511 + 1.189 + gam1c) * sin(sArg) - 6.24 * sin(3 * sArg) + n
        return MoonRaw(pi2 * frac((l0 + dlam / arc) / pi2), (PI / (180 * 3600)) * latSeconds, (arc * Const.EARTH_EQUATORIAL_RADIUS_AU) / (0.999953253 * sinpi))
    }

    private fun moonApparent(t: AstroTime): EclipticPosition {
        val m = calcMoon(t.tt)
        val dcl = m.distAu * cos(m.lat)
        val ecm = doubleArrayOf(dcl * cos(m.lon), dcl * sin(m.lon), m.distAu * sin(m.lat))
        val et = Frames.eTilt(t.tt)
        val eqm = Frames.eclipticToEquatorial(ecm, et.mobl)
        val eqd = Frames.nutation(eqm, t.tt, false)
        val ecl = Frames.equatorialToEcliptic(eqd, et.tobl)
        return EclipticPosition(Frames.lonOf(ecl), Frames.latOf(ecl), m.distAu)
    }

    /** Mean ascending node of the lunar orbit (Meeus). Tropical longitude of date. */
    fun meanNodeTropical(t: AstroTime): Double {
        val T = t.ut / 36525
        return (125.04452 - 1934.136261 * T + 0.0020708 * T * T + T * T * T / 450000).mod360()
    }

    /** Osculating ascending node of the Moon's instantaneous orbit on the ecliptic of date (what Swiss Ephemeris calls the true node). */
    fun trueNodeTropical(t: AstroTime): Double {
        val h = 1.0 / 24.0 / 4  // quarter of an hour on each side
        fun vec(x: AstroTime): DoubleArray {
            val p = moonApparent(x); val c = cos(p.lat * Const.DEG2RAD)
            return doubleArrayOf(p.distanceAu * c * cos(p.lon * Const.DEG2RAD), p.distanceAu * c * sin(p.lon * Const.DEG2RAD), p.distanceAu * sin(p.lat * Const.DEG2RAD))
        }
        val r = vec(t); val a = vec(t.addDays(-h)); val b = vec(t.addDays(h))
        val v = doubleArrayOf((b[0] - a[0]) / (2 * h), (b[1] - a[1]) / (2 * h), (b[2] - a[2]) / (2 * h))
        val hx = r[1] * v[2] - r[2] * v[1]; val hy = r[2] * v[0] - r[0] * v[2]
        return (Const.RAD2DEG * atan2(hx, -hy)).mod360()
    }

    override fun position(body: Body, t: AstroTime): EclipticPosition = when (body) {
        Body.Sun -> sunApparent(t)
        Body.Moon -> moonApparent(t)
        Body.MeanRahu -> EclipticPosition(meanNodeTropical(t), 0.0, 0.0)
        Body.TrueRahu -> EclipticPosition(trueNodeTropical(t), 0.0, 0.0)
        else -> {
            val v = planetVectorJ2000(body.name, t)
            val ecl = Frames.equatorialToEcliptic(Frames.fromJ2000(v, t.tt), Frames.eTilt(t.tt).tobl)
            EclipticPosition(Frames.lonOf(ecl), Frames.latOf(ecl), sqrt(ecl[0] * ecl[0] + ecl[1] * ecl[1] + ecl[2] * ecl[2]))
        }
    }

    override fun equatorialOfDate(body: Body, t: AstroTime): Triple<Double, Double, Double> {
        val p = position(body, t)
        val c = cos(p.lat * Const.DEG2RAD)
        val ecl = doubleArrayOf(c * cos(p.lon * Const.DEG2RAD), c * sin(p.lon * Const.DEG2RAD), sin(p.lat * Const.DEG2RAD))
        val eq = Frames.eclipticToEquatorial(ecl, Frames.eTilt(t.tt).tobl)
        return Triple(Frames.lonOf(eq), Const.RAD2DEG * atan2(eq[2], hypot(eq[0], eq[1])), p.distanceAu)
    }
}
