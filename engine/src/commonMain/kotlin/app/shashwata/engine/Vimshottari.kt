package app.shashwata.engine

import kotlin.math.floor

data class JanmaNakshatra(val moonLon: Double, val rashi: Int, val nakshatra: Int, val pada: Int, val lord: String, val balanceYears: Double)
data class DashaPeriod(val lord: String, val start: AstroTime, val end: AstroTime, val level: Int = 1, val sub: List<DashaPeriod> = emptyList(), val graha: Graha? = null)

/** Vimshottari dasha: 120 years, nine lords in nakshatra-lord order, year length 365.2425 days (Gregorian mean year). */
object Vimshottari {
    const val YEAR_DAYS = 365.2425
    private val step = 360.0 / 27

    fun janma(moonSidereal: Double): JanmaNakshatra {
        val n = floor(moonSidereal / step).toInt(); val frac = (moonSidereal % step) / step
        val lord = Names.NAKSHATRA_LORD[n % 9]
        return JanmaNakshatra(moonSidereal, floor(moonSidereal / 30).toInt(), n, floor(frac * 4).toInt() + 1, lord, Names.DASHA_YEARS.getValue(lord) * (1 - frac))
    }

    /** The nine maha dashas from birth; the first is the balance of the birth nakshatra's lord. */
    fun mahaDashas(birth: AstroTime, jm: JanmaNakshatra): List<DashaPeriod> {
        val out = ArrayList<DashaPeriod>(); var i = Names.NAKSHATRA_LORD.indexOf(jm.lord); var t = birth.ut
        for (c in 0 until 9) {
            val lord = Names.NAKSHATRA_LORD[(i + c) % 9]
            val yrs = if (c == 0) jm.balanceYears else Names.DASHA_YEARS.getValue(lord)
            out += DashaPeriod(lord, AstroTime(t), AstroTime(t + yrs * YEAR_DAYS)); t += yrs * YEAR_DAYS
        }
        return out
    }
}
