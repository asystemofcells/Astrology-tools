package app.shashwata.engine

import kotlin.math.floor

data class KpLords(val star: Graha, val sub: Graha, val subSub: Graha)

/** Krishnamurti Paddhati: star lord, sub lord and sub-sub lord from the Vimshottari subdivision of each nakshatra. */
object Kp {
    private val order = listOf(Graha.Ketu, Graha.Venus, Graha.Sun, Graha.Moon, Graha.Mars, Graha.Rahu, Graha.Jupiter, Graha.Saturn, Graha.Mercury)
    private val years = mapOf(Graha.Ketu to 7.0, Graha.Venus to 20.0, Graha.Sun to 6.0, Graha.Moon to 10.0, Graha.Mars to 7.0, Graha.Rahu to 18.0, Graha.Jupiter to 16.0, Graha.Saturn to 19.0, Graha.Mercury to 17.0)
    private const val NAK = 360.0 / 27

    fun lords(lon: Double): KpLords {
        val l = lon.mod360(); val n = floor(l / NAK).toInt(); var pos = (l - n * NAK) / NAK     // fraction through the nakshatra
        val star = order[n % 9]
        fun pick(start: Graha, p: Double): Pair<Graha, Double> {
            var i = order.indexOf(start); var acc = 0.0
            while (true) {
                val w = years.getValue(order[i % 9]) / 120.0
                if (p < acc + w || i - order.indexOf(start) == 8) return order[i % 9] to ((p - acc) / w).coerceIn(0.0, 0.999999999999)
                acc += w; i++
            }
        }
        val (sub, inner) = pick(star, pos)
        val (subSub, _) = pick(sub, inner)
        return KpLords(star, sub, subSub)
    }

    /** Houses (1..12) a planet signifies: those of its star lord (occupied then owned), then its own (occupied then owned). Cusp lords by sign of the cusp. */
    fun planetSignifies(chart: Chart, g: Graha): List<Int> {
        val star = lords(chart[g].lon).star
        val res = LinkedHashSet<Int>()
        res += occupiedHouse(chart, star); res += ownedHouses(chart, star); res += occupiedHouse(chart, g); res += ownedHouses(chart, g)
        return res.toList().sorted()
    }
    /** Significators of a house in KP order of strength: A planets in the star of occupants, B occupants, C planets in the star of the house lord, D the house lord. */
    fun houseSignificators(chart: Chart, house: Int): Map<String, List<Graha>> {
        val occupants = Graha.entries.filter { occupiedHouse(chart, it) == house }
        val lord = Rules.signLord[floor(chart.houses.cusps[house - 1] / 30).toInt()]
        val inStarOf = { s: List<Graha> -> Graha.entries.filter { lords(chart[it].lon).star in s } }
        return linkedMapOf("A" to inStarOf(occupants), "B" to occupants, "C" to inStarOf(listOf(lord)), "D" to listOf(lord))
    }
    /** House occupied by a graha, by cusp longitudes (Placidus in KP). */
    fun occupiedHouse(chart: Chart, g: Graha): Int {
        val lon = chart[g].lon; val c = chart.houses.cusps
        for (h in 0 until 12) { val a = c[h]; val b = c[(h + 1) % 12]; val span = (b - a).mod360(); if ((lon - a).mod360() < span) return h + 1 }
        return 12
    }
    fun ownedHouses(chart: Chart, g: Graha): List<Int> = (1..12).filter { Rules.signLord[floor(chart.houses.cusps[it - 1] / 30).toInt()] == g }
}
