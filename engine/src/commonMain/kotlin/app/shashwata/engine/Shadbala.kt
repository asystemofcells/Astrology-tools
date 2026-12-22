package app.shashwata.engine

import kotlin.math.*

data class ShadbalaResult(
    val uchcha: Double, val saptavargaja: Double, val ojayugma: Double, val kendradi: Double, val drekkana: Double,
    val dig: Double, val natonnata: Double, val paksha: Double, val tribhaga: Double, val abda: Double, val masa: Double, val vara: Double, val hora: Double, val ayana: Double,
    val cheshta: Double, val naisargika: Double, val drik: Double,
) {
    val sthana get() = uchcha + saptavargaja + ojayugma + kendradi + drekkana
    val kala get() = natonnata + paksha + tribhaga + abda + masa + vara + hora + ayana
    /** Total in virupas (shashtiamsas). 60 virupas = 1 rupa. */
    val total get() = sthana + dig + kala + cheshta + naisargika + drik
    val rupas get() = total / 60.0
}

/**
 * Shadbala, the six-fold strength of the seven grahas, after Brihat Parashara Hora Shastra chapter 27, in virupas.
 * Conventions that vary between schools are fields of [Options] and listed in docs/methods/shadbala.md.
 */
class Shadbala(private val panchang: Panchang = Panchang()) {
    data class Options(val moonPakshaDoubled: Boolean = true, val mercuryAlwaysBenefic: Boolean = true)

    companion object {
        val naisargika = mapOf(Graha.Sun to 60.0, Graha.Moon to 51.43, Graha.Venus to 42.85, Graha.Jupiter to 34.28, Graha.Mercury to 25.71, Graha.Mars to 17.14, Graha.Saturn to 8.57)
        /** Minimum total in virupas for a graha to be called strong (Sun 6.5 rupas, Moon 6, Mars 5, Mercury 7, Jupiter 6.5, Venus 5.5, Saturn 5). */
        val required = mapOf(Graha.Sun to 390.0, Graha.Moon to 360.0, Graha.Mars to 300.0, Graha.Mercury to 420.0, Graha.Jupiter to 390.0, Graha.Venus to 330.0, Graha.Saturn to 300.0)
        private val saptavargas = listOf(1, 2, 3, 7, 9, 12, 30)
        private val J2000_MEAN_LON = mapOf(Graha.Mercury to (252.25032350 to 149472.67411175), Graha.Venus to (181.97909950 to 58517.81538729), Graha.Mars to (355.44656795 to 19140.30268499),
            Graha.Jupiter to (34.39644051 to 3034.74612775), Graha.Saturn to (49.95424423 to 1222.49362201))
        private const val EARTH_MEAN_LON = 100.46457166; private const val EARTH_RATE = 35999.37306329
    }

    /** Relationship points of graha g standing in a sign of a varga, with temporary friendship taken from the rashi chart. */
    private fun vargaPoints(chart: Chart, g: Graha, sign: Int, rashiSign: Int): Double {
        val lord = Rules.signLord[sign]
        if (g == lord || sign in Rules.ownSigns.getValue(g)) return 30.0
        return when (Rules.compound(g, rashiSign, lord, chart[lord].sign)) { 2 -> 22.5; 1 -> 15.0; 0 -> 7.5; -1 -> 3.75; else -> 1.875 }
    }

    fun compute(chart: Chart, options: Options = Options()): Map<Graha, ShadbalaResult> {
        val day = DayContext(chart.instant, chart.place, panchang)
        val sky = chart.sky; val t = chart.instant
        val sunLon = chart[Graha.Sun].lon; val elong = (chart[Graha.Moon].lon - sunLon).mod360()
        val (_, _, _) = sky.eph.equatorialOfDate(Body.Sun, t).let { Triple(it.first, it.second, it.third) }
        val sunRa = sky.eph.equatorialOfDate(Body.Sun, t).first
        val lst = Houses.ramc(t, chart.place.lon)
        val hourAngleHours = Solve.wrap180(lst - sunRa) / 15.0                       // negative before local noon
        val delta = abs(hourAngleHours)                                              // hours from local apparent noon, 0..12
        val lagna = chart.lagna; val mc = chart.houses.midheaven
        val weak = mapOf(Graha.Jupiter to (lagna + 180).mod360(), Graha.Mercury to (lagna + 180).mod360(), Graha.Sun to (mc + 180).mod360(), Graha.Mars to (mc + 180).mod360(),
            Graha.Saturn to lagna, Graha.Moon to mc, Graha.Venus to mc)
        val benefic = mutableSetOf(Graha.Jupiter, Graha.Venus)
        if (elong < 180) benefic += Graha.Moon
        if (options.mercuryAlwaysBenefic) benefic += Graha.Mercury
        val yearLord = lordOfDayAtSankranti(chart, 0.0, yearly = true); val monthLord = lordOfDayAtSankranti(chart, 0.0, yearly = false)
        val result = LinkedHashMap<Graha, ShadbalaResult>()
        for (g in Graha.seven) {
            val p = chart[g]; val rs = p.sign
            // Sthana
            val (exSign, exDeg) = Rules.exaltation.getValue(g); val debil = ((exSign * 30 + exDeg) + 180).mod360()
            var d = abs(Solve.wrap180(p.lon - debil)); val uchcha = d / 3
            val sapta = saptavargas.sumOf { n ->
                val sg = Vargas.sign(p.lon, n)
                if (n == 1 && (Rules.exaltation.getValue(g).first == rs)) 30.0
                else if (n == 1 && Rules.dignity(g, p.lon) { x -> chart[x].sign } == Dignity.Moolatrikona) 45.0
                else if (n == 30) { val ruler = Rules.signLord[sg]; vargaPointsForTrimsamsa(chart, g, ruler) } else vargaPoints(chart, g, sg, rs)
            }
            val navSign = Vargas.sign(p.lon, 9)
            val maleSign = { s: Int -> s % 2 == 0 }
            val wantsEven = g == Graha.Moon || g == Graha.Venus
            val ojayugma = (if (maleSign(rs) != wantsEven) 15.0 else 0.0) + (if (maleSign(navSign) != wantsEven) 15.0 else 0.0)
            val house = chart.wholeSignHouse(p.lon)
            val kendradi = when (house) { 1, 4, 7, 10 -> 60.0; 2, 5, 8, 11 -> 30.0; else -> 15.0 }
            val dr = (p.degreeInSign / 10).toInt().coerceIn(0, 2)
            val drekkana = when (g) { Graha.Sun, Graha.Mars, Graha.Jupiter -> if (dr == 0) 15.0 else 0.0; Graha.Mercury, Graha.Saturn -> if (dr == 1) 15.0 else 0.0; else -> if (dr == 2) 15.0 else 0.0 }
            // Dig
            val dig = (180 - abs(Solve.wrap180(p.lon - weak.getValue(g)))) / 3
            // Kala
            val diurnal = g == Graha.Sun || g == Graha.Jupiter || g == Graha.Venus
            val natonnata = if (g == Graha.Mercury) 60.0 else if (diurnal) 60 - 5 * delta else 5 * delta
            val pk = if (elong <= 180) elong / 3 else (360 - elong) / 3
            var paksha = if (g in benefic) pk else 60 - pk
            if (g == Graha.Moon && options.moonPakshaDoubled) paksha *= 2
            val part = day.tribhagaPart
            val tribhaga = if (g == Graha.Jupiter) 60.0 else {
                val lordOfPart = if (day.isDay) listOf(Graha.Mercury, Graha.Sun, Graha.Saturn)[part] else listOf(Graha.Moon, Graha.Venus, Graha.Mars)[part]
                if (g == lordOfPart) 60.0 else 0.0
            }
            val abda = if (g == yearLord) 15.0 else 0.0; val masa = if (g == monthLord) 30.0 else 0.0
            val vara = if (g == day.weekdayLord) 45.0 else 0.0; val hora = if (g == day.horaLord) 60.0 else 0.0
            val dec = sky.eph.equatorialOfDate(g.body!!, t).second
            val k = 23.45
            var ayana = when (g) { Graha.Moon, Graha.Saturn -> 60 * (k - dec) / (2 * k); Graha.Mercury -> 60 * (k + abs(dec)) / (2 * k); else -> 60 * (k + dec) / (2 * k) }
            if (g == Graha.Sun) ayana *= 2
            // Cheshta
            val cheshta = when (g) {
                Graha.Sun -> ayana; Graha.Moon -> paksha
                else -> {
                    val T = t.ut / 36525.0
                    val (l0, rate) = J2000_MEAN_LON.getValue(g); val meanPlanet = (l0 + rate * T).mod360(); val meanSun = (EARTH_MEAN_LON + 180 + EARTH_RATE * T).mod360()
                    val (seeghra, madhya) = if (g == Graha.Mercury || g == Graha.Venus) meanPlanet to meanSun else meanSun to meanPlanet
                    // chesta kendra = seeghra - (madhya + true) / 2 ; the half-sum is taken on the shorter arc
                    val half = (madhya + Solve.wrap180(p.lon - madhya) / 2).mod360()
                    abs(Solve.wrap180(seeghra - half)) / 3
                }
            }
            result[g] = ShadbalaResult(uchcha, sapta, ojayugma, kendradi, drekkana, dig, natonnata, paksha, tribhaga, abda, masa, vara, hora, ayana, cheshta, naisargika.getValue(g), 0.0)
        }
        // Drik bala: needs all aspects, so second pass
        val drik = drikBala(chart, benefic)
        return result.mapValues { (g, r) -> r.copy(drik = drik.getValue(g)) }
    }

    /** In Trimsamsa the sign of the ruling planet counts as the planet's own sign by lordship. */
    private fun vargaPointsForTrimsamsa(chart: Chart, g: Graha, ruler: Graha): Double {
        if (g == ruler) return 30.0
        return when (Rules.compound(g, chart[g].sign, ruler, chart[ruler].sign)) { 2 -> 22.5; 1 -> 15.0; 0 -> 7.5; -1 -> 3.75; else -> 1.875 }
    }

    /** Lord of the weekday of the last Mesha Sankranti (year) or of the last solar sign ingress (month) before birth. */
    private fun lordOfDayAtSankranti(chart: Chart, @Suppress("UNUSED_PARAMETER") unused: Double, yearly: Boolean): Graha {
        val sunNow = chart[Graha.Sun].lon
        val back = if (yearly) sunNow else sunNow % 30.0                  // degrees to go back to 0 Mesha, or to the start of the sign
        val targetLon = sunNow - back
        val approx = chart.instant.addDays(-back / 0.9856)
        val inst = Solve.crossing(chart.sky::sun, targetLon.mod360(), approx.addDays(-12.0), approx.addDays(12.0))
        return DayContext(inst, chart.place, panchang).weekdayLord
    }

    /** Value in virupas of the aspect of a graha at angular distance [d] (target minus aspecting graha, 0..360). */
    fun aspectValue(g: Graha, d: Double): Double {
        var v = when {
            d < 30 -> 0.0; d < 60 -> (d - 30) / 2; d < 90 -> d - 45; d < 120 -> (120 - d) / 2 + 30; d < 150 -> 150 - d
            d < 180 -> (d - 150) * 2; d < 300 -> (300 - d) / 2; else -> 0.0
        }
        // special full aspects: Mars 4th and 8th (90, 210), Jupiter 5th and 9th (120, 240), Saturn 3rd and 10th (60, 270)
        val special = when (g) { Graha.Mars -> listOf(90.0, 210.0); Graha.Jupiter -> listOf(120.0, 240.0); Graha.Saturn -> listOf(60.0, 270.0); else -> emptyList() }
        for (s in special) if (abs(d - s) < 15) v = maxOf(v, 60.0 - abs(d - s) * 2)
        return v
    }
    private fun drikBala(chart: Chart, benefic: Set<Graha>): Map<Graha, Double> {
        val out = HashMap<Graha, Double>()
        for (target in Graha.seven) {
            var sum = 0.0
            for (src in Graha.seven) if (src != target) {
                val v = aspectValue(src, (chart[target].lon - chart[src].lon).mod360())
                sum += if (src in benefic) v else -v
            }
            out[target] = sum / 4
        }
        return out
    }
}

/** Bhava bala: strength of the twelve houses = lord's shadbala + direction strength of the house's sign type + aspects on the cusp. */
object BhavaBala {
    data class Result(val adhipati: Double, val dig: Double, val drishti: Double) { val total get() = adhipati + dig + drishti }

    /** Sign types: 0 human (nara), 1 water (jalachara), 2 quadruped (chatushpada), 3 insect (keeta). Sagittarius and Capricorn are split at 15 degrees. */
    private fun signType(lon: Double): Int {
        val s = floor(lon / 30).toInt(); val first = lon - s * 30 < 15
        return when (s) { 2, 5, 6, 10 -> 0; 8 -> if (first) 0 else 2; 3, 11 -> 1; 9 -> if (first) 2 else 1; 0, 1, 4 -> 2; else -> 3 }
    }
    /** Full strength: human in the 7th, water in the 4th, quadruped in the 10th, insect in the 1st. */
    private val strongHouse = intArrayOf(7, 4, 10, 1)

    fun compute(chart: Chart, shadbala: Map<Graha, ShadbalaResult>, shad: Shadbala): List<Result> = (1..12).map { h ->
        val cusp = chart.houses.cusps[h - 1]
        val lord = Rules.signLord[floor(cusp / 30).toInt()]
        val adhipati = shadbala.getValue(lord).total
        val centre = (chart.lagna + (strongHouse[signType(cusp)] - 1) * 30.0).mod360()   // middle of the strong house
        val dig = (180 - abs(Solve.wrap180((cusp + 15.0) - centre))) / 3
        var drishti = 0.0
        for (src in Graha.seven) {
            val v = shad.aspectValue(src, (cusp - chart[src].lon).mod360()) / 4
            drishti += if (src == Graha.Jupiter || src == Graha.Venus || src == Graha.Mercury || (src == Graha.Moon && (chart[Graha.Moon].lon - chart[Graha.Sun].lon).mod360() < 180)) v else -v
        }
        Result(adhipati, dig, drishti)
    }
}
