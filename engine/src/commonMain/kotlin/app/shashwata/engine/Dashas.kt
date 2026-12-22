package app.shashwata.engine

import kotlin.math.floor

/**
 * Planetary period systems. Each is a cycle of lords with fixed years; every period is divided among the lords in the same
 * proportions, starting with the period's own lord, to any depth. The first period at birth is the unexpired balance.
 */
class DashaSystem(val id: String, val total: Double, val lords: List<Pair<String, Graha>>, val years: List<Double>) {
    init { require(lords.size == years.size) }

    /** Periods nested to [levels] (1 = maha only). [startIndex] is the lord running at birth, [elapsedFraction] the part of it already past. */
    fun tree(birth: AstroTime, startIndex: Int, elapsedFraction: Double, levels: Int, lifespanYears: Double = 120.0): List<DashaPeriod> {
        val out = ArrayList<DashaPeriod>(); val yd = Vimshottari.YEAR_DAYS
        var virtualStart = birth.ut - elapsedFraction * years[startIndex] * yd
        var i = startIndex
        while (virtualStart - birth.ut < lifespanYears * yd) {
            val len = years[i] * yd
            val p = build(i, virtualStart, len, 1, levels, birth.ut)
            if (p != null) out += p
            virtualStart += len; i = (i + 1) % lords.size
        }
        return out
    }

    private fun build(i: Int, start: Double, len: Double, level: Int, maxLevel: Int, clip: Double): DashaPeriod? {
        val end = start + len
        if (end <= clip) return null
        val kids = ArrayList<DashaPeriod>()
        if (level < maxLevel) {
            var s = start
            for (k in lords.indices) {
                val j = (i + k) % lords.size; val l = len * years[j] / total
                build(j, s, l, level + 1, maxLevel, clip)?.let { kids += it }
                s += l
            }
        }
        return DashaPeriod(lords[i].first, AstroTime(maxOf(start, clip)), AstroTime(end), level, kids, lords[i].second)
    }
}

object Dashas {
    private val step = 360.0 / 27

    val vimshottari = DashaSystem("vimshottari", 120.0,
        listOf("Ketu" to Graha.Ketu, "Venus" to Graha.Venus, "Sun" to Graha.Sun, "Moon" to Graha.Moon, "Mars" to Graha.Mars, "Rahu" to Graha.Rahu, "Jupiter" to Graha.Jupiter, "Saturn" to Graha.Saturn, "Mercury" to Graha.Mercury),
        listOf(7.0, 20.0, 6.0, 10.0, 7.0, 18.0, 16.0, 19.0, 17.0))

    /** Yogini: eight yoginis, 36 years, from Mangala; nakshatra n (1 = Ashwini) starts at yogini (n + 3) mod 8. */
    val yogini = DashaSystem("yogini", 36.0,
        listOf("Mangala" to Graha.Moon, "Pingala" to Graha.Sun, "Dhanya" to Graha.Jupiter, "Bhramari" to Graha.Mars, "Bhadrika" to Graha.Mercury, "Ulka" to Graha.Saturn, "Siddha" to Graha.Venus, "Sankata" to Graha.Rahu),
        listOf(1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0))

    /** Ashtottari: 108 years. Nakshatra groups from Ardra: Sun 4, Moon 3, Mars 3, Mercury 4, Saturn 3, Jupiter 3, Rahu 3, Venus 4 (Abhijit omitted). */
    val ashtottari = DashaSystem("ashtottari", 108.0,
        listOf("Sun" to Graha.Sun, "Moon" to Graha.Moon, "Mars" to Graha.Mars, "Mercury" to Graha.Mercury, "Saturn" to Graha.Saturn, "Jupiter" to Graha.Jupiter, "Rahu" to Graha.Rahu, "Venus" to Graha.Venus),
        listOf(6.0, 15.0, 8.0, 17.0, 10.0, 19.0, 12.0, 21.0))
    private val ashtottariGroupSizes = listOf(4, 3, 3, 4, 3, 3, 3, 4)

    fun vimshottari(birth: AstroTime, moonSidereal: Double, levels: Int = 5): List<DashaPeriod> {
        val n = floor(moonSidereal / step).toInt(); val frac = (moonSidereal % step) / step
        return vimshottari.tree(birth, n % 9, frac, levels)
    }
    fun yogini(birth: AstroTime, moonSidereal: Double, levels: Int = 3): List<DashaPeriod> {
        val n = floor(moonSidereal / step).toInt(); val frac = (moonSidereal % step) / step
        val k = ((n + 1) + 3) % 8; val idx = (if (k == 0) 8 else k) - 1
        return yogini.tree(birth, idx, frac, levels)
    }
    fun ashtottari(birth: AstroTime, moonSidereal: Double, levels: Int = 3): List<DashaPeriod> {
        val n = floor(moonSidereal / step).toInt(); val frac = (moonSidereal % step) / step
        val fromArdra = (n - 5 + 27) % 27            // Ardra is nakshatra index 5
        var acc = 0; var group = 0
        while (acc + ashtottariGroupSizes[group] <= fromArdra) { acc += ashtottariGroupSizes[group]; group++ }
        val elapsed = ((fromArdra - acc) + frac) / ashtottariGroupSizes[group]
        return ashtottari.tree(birth, group, elapsed, levels)
    }
    /** BPHS: Ashtottari applies when Rahu is in a kendra or trikona (not the lagna) from the lord of the lagna. */
    fun ashtottariApplicable(chart: Chart): Boolean {
        val lord = Rules.signLord[chart.lagnaSign]
        val d = (chart[Graha.Rahu].sign - chart[lord].sign + 12) % 12 + 1
        return d in intArrayOf(4, 7, 10, 5, 9)
    }
    /** The period running at [t] at each level, outermost first. */
    fun running(tree: List<DashaPeriod>, t: AstroTime): List<DashaPeriod> {
        val out = ArrayList<DashaPeriod>(); var level = tree
        while (true) { val p = level.firstOrNull { t.ut >= it.start.ut && t.ut < it.end.ut } ?: break; out += p; level = p.sub }
        return out
    }
}
