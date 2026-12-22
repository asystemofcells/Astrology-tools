package app.shashwata.engine

import kotlin.math.*

/*
 * Precession (IAU 2006), nutation (IAU 2000B), obliquity and sidereal time.
 * Port of astronomy-engine 2.1.19 (MIT licence, Don Cross).
 */
internal class ETilt(val dpsi: Double, val deps: Double, val ee: Double, val mobl: Double, val tobl: Double)

internal object Frames {
    private fun rot3(rows: Array<DoubleArray>) = rows
    /** v' = M^T v, the convention used by astronomy-engine's rotate(). */
    fun rotate(r: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(
        r[0][0] * v[0] + r[1][0] * v[1] + r[2][0] * v[2],
        r[0][1] * v[0] + r[1][1] * v[1] + r[2][1] * v[2],
        r[0][2] * v[0] + r[1][2] * v[1] + r[2][2] * v[2])

    fun meanObliquity(tt: Double): Double {
        val t = tt / 36525
        val asec = (((((-0.0000000434 * t - 0.000000576) * t + 0.00200340) * t - 0.0001831) * t - 46.836769) * t + 84381.406)
        return asec / 3600.0
    }

    fun iau2000b(tt: Double): Pair<Double, Double> {
        fun mod(x: Double) = (x % Const.ASEC360) * Const.ASEC2RAD
        val t = tt / 36525
        val elp = mod(1287104.79305 + t * 129596581.0481)
        val f = mod(335779.526232 + t * 1739527262.8478)
        val d = mod(1072260.70369 + t * 1602961601.2090)
        val om = mod(450160.398036 - t * 6962890.5431)
        var sarg = sin(om); var carg = cos(om)
        var dp = (-172064161.0 - 174666.0 * t) * sarg + 33386.0 * carg
        var de = (92052331.0 + 9086.0 * t) * carg + 15377.0 * sarg
        var arg = 2.0 * (f - d + om); sarg = sin(arg); carg = cos(arg)
        dp += (-13170906.0 - 1675.0 * t) * sarg - 13696.0 * carg
        de += (5730336.0 - 3015.0 * t) * carg - 4587.0 * sarg
        arg = 2.0 * (f + om); sarg = sin(arg); carg = cos(arg)
        dp += (-2276413.0 - 234.0 * t) * sarg + 2796.0 * carg
        de += (978459.0 - 485.0 * t) * carg + 1374.0 * sarg
        arg = 2.0 * om; sarg = sin(arg); carg = cos(arg)
        dp += (2074554.0 + 207.0 * t) * sarg - 698.0 * carg
        de += (-897492.0 + 470.0 * t) * carg - 291.0 * sarg
        sarg = sin(elp); carg = cos(elp)
        dp += (1475877.0 - 3633.0 * t) * sarg + 11817.0 * carg
        de += (73871.0 - 184.0 * t) * carg - 1924.0 * sarg
        return Pair(-0.000135 + dp * 1.0e-7, 0.000388 + de * 1.0e-7)
    }

    fun eTilt(tt: Double): ETilt {
        val (dpsi, deps) = iau2000b(tt)
        val mean = meanObliquity(tt)
        return ETilt(dpsi, deps, dpsi * cos(mean * Const.DEG2RAD) / 15, mean, mean + deps / 3600)
    }

    /** Precession matrix. into2000 = true gives the matrix that takes a vector of date into J2000. */
    fun precessionRot(tt: Double, into2000: Boolean): Array<DoubleArray> {
        val t = tt / 36525
        var eps0 = 84381.406
        var psia = (((((-0.0000000951 * t + 0.000132851) * t - 0.00114045) * t - 1.0790069) * t + 5038.481507) * t)
        var omegaa = (((((+0.0000003337 * t - 0.000000467) * t - 0.00772503) * t + 0.0512623) * t - 0.025754) * t + eps0)
        var chia = (((((-0.0000000560 * t + 0.000170663) * t - 0.00121197) * t - 2.3814292) * t + 10.556403) * t)
        eps0 *= Const.ASEC2RAD; psia *= Const.ASEC2RAD; omegaa *= Const.ASEC2RAD; chia *= Const.ASEC2RAD
        val sa = sin(eps0); val ca = cos(eps0)
        val sb = sin(-psia); val cb = cos(-psia)
        val sc = sin(-omegaa); val cc = cos(-omegaa)
        val sd = sin(chia); val cd = cos(chia)
        val xx = cd * cb - sb * sd * cc
        val yx = cd * sb * ca + sd * cc * cb * ca - sa * sd * sc
        val zx = cd * sb * sa + sd * cc * cb * sa + ca * sd * sc
        val xy = -sd * cb - sb * cd * cc
        val yy = -sd * sb * ca + cd * cc * cb * ca - sa * cd * sc
        val zy = -sd * sb * sa + cd * cc * cb * sa + ca * cd * sc
        val xz = sb * sc
        val yz = -sc * cb * ca - sa * cc
        val zz = -sc * cb * sa + cc * ca
        return if (into2000) arrayOf(doubleArrayOf(xx, yx, zx), doubleArrayOf(xy, yy, zy), doubleArrayOf(xz, yz, zz))
        else arrayOf(doubleArrayOf(xx, xy, xz), doubleArrayOf(yx, yy, yz), doubleArrayOf(zx, zy, zz))
    }

    fun nutationRot(tt: Double, into2000: Boolean): Array<DoubleArray> {
        val tilt = eTilt(tt)
        val oblm = tilt.mobl * Const.DEG2RAD; val oblt = tilt.tobl * Const.DEG2RAD; val psi = tilt.dpsi * Const.ASEC2RAD
        val cobm = cos(oblm); val sobm = sin(oblm); val cobt = cos(oblt); val sobt = sin(oblt)
        val cpsi = cos(psi); val spsi = sin(psi)
        val xx = cpsi; val yx = -spsi * cobm; val zx = -spsi * sobm
        val xy = spsi * cobt; val yy = cpsi * cobm * cobt + sobm * sobt; val zy = cpsi * sobm * cobt - cobm * sobt
        val xz = spsi * sobt; val yz = cpsi * cobm * sobt - sobm * cobt; val zz = cpsi * sobm * sobt + cobm * cobt
        return if (!into2000) arrayOf(doubleArrayOf(xx, xy, xz), doubleArrayOf(yx, yy, yz), doubleArrayOf(zx, zy, zz))
        else arrayOf(doubleArrayOf(xx, yx, zx), doubleArrayOf(xy, yy, zy), doubleArrayOf(xz, yz, zz))
    }

    fun precession(v: DoubleArray, tt: Double, into2000: Boolean) = rotate(precessionRot(tt, into2000), v)
    fun nutation(v: DoubleArray, tt: Double, into2000: Boolean) = rotate(nutationRot(tt, into2000), v)
    /** J2000 equatorial -> equatorial of date (true equinox and equator). */
    fun fromJ2000(v: DoubleArray, tt: Double) = nutation(precession(v, tt, false), tt, false)

    /** Equatorial (any frame) -> ecliptic with the given obliquity (degrees). Returns (x, y, z). */
    fun equatorialToEcliptic(v: DoubleArray, oblDeg: Double): DoubleArray {
        val c = cos(oblDeg * Const.DEG2RAD); val s = sin(oblDeg * Const.DEG2RAD)
        return doubleArrayOf(v[0], v[1] * c + v[2] * s, -v[1] * s + v[2] * c)
    }
    fun eclipticToEquatorial(v: DoubleArray, oblDeg: Double): DoubleArray {
        val c = cos(oblDeg * Const.DEG2RAD); val s = sin(oblDeg * Const.DEG2RAD)
        return doubleArrayOf(v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c)
    }
    fun lonOf(v: DoubleArray): Double { val l = Const.RAD2DEG * atan2(v[1], v[0]); return if (l < 0) l + 360 else l }
    fun latOf(v: DoubleArray) = Const.RAD2DEG * atan2(v[2], hypot(v[0], v[1]))

    /** Earth rotation angle in degrees. */
    fun era(ut: Double): Double {
        val thet1 = 0.7790572732640 + 0.00273781191135448 * ut
        val thet3 = ut % 1
        var theta = 360 * ((thet1 + thet3) % 1)
        if (theta < 0) theta += 360
        return theta
    }
    /** Greenwich apparent sidereal time in hours [0, 24). */
    fun siderealTimeHours(ut: Double, tt: Double): Double {
        val t = tt / 36525
        val eqeq = 15 * eTilt(tt).ee
        val st = eqeq + 0.014506 + ((((-0.0000000368 * t - 0.000029956) * t - 0.00000044) * t + 1.3915817) * t + 4612.156534) * t
        var gst = ((st / 3600 + era(ut)) % 360) / 15
        if (gst < 0) gst += 24
        return gst
    }
}
