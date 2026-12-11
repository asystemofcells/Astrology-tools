package app.shashwata.engine

/**
 * Ashtakavarga after Brihat Parashara Hora Shastra chapter 66. For each of seven grahas, eight contributors (the seven grahas
 * and the lagna) give a benefic point to the signs at the listed distances (1 = the contributor's own sign).
 * The point totals are fixed by the text and are checked in the tests: Sun 48, Moon 49, Mars 39, Mercury 54, Jupiter 56, Venus 52, Saturn 39 (337).
 */
object Ashtakavarga {
    // contributor order: Sun, Moon, Mars, Mercury, Jupiter, Venus, Saturn, Lagna
    private val table: Map<Graha, List<IntArray>> = mapOf(
        Graha.Sun to listOf(intArrayOf(1, 2, 4, 7, 8, 9, 10, 11), intArrayOf(3, 6, 10, 11), intArrayOf(1, 2, 4, 7, 8, 9, 10, 11), intArrayOf(3, 5, 6, 9, 10, 11, 12), intArrayOf(5, 6, 9, 11), intArrayOf(6, 7, 12), intArrayOf(1, 2, 4, 7, 8, 9, 10, 11), intArrayOf(3, 4, 6, 10, 11, 12)),
        Graha.Moon to listOf(intArrayOf(3, 6, 7, 8, 10, 11), intArrayOf(1, 3, 6, 7, 10, 11), intArrayOf(2, 3, 5, 6, 9, 10, 11), intArrayOf(1, 3, 4, 5, 7, 8, 10, 11), intArrayOf(1, 4, 7, 8, 10, 11, 12), intArrayOf(3, 4, 5, 7, 9, 10, 11), intArrayOf(3, 5, 6, 11), intArrayOf(3, 6, 10, 11)),
        Graha.Mars to listOf(intArrayOf(3, 5, 6, 10, 11), intArrayOf(3, 6, 11), intArrayOf(1, 2, 4, 7, 8, 10, 11), intArrayOf(3, 5, 6, 11), intArrayOf(6, 10, 11, 12), intArrayOf(6, 8, 11, 12), intArrayOf(1, 4, 7, 8, 9, 10, 11), intArrayOf(1, 3, 6, 10, 11)),
        Graha.Mercury to listOf(intArrayOf(5, 6, 9, 11, 12), intArrayOf(2, 4, 6, 8, 10, 11), intArrayOf(1, 2, 4, 7, 8, 9, 10, 11), intArrayOf(1, 3, 5, 6, 9, 10, 11, 12), intArrayOf(6, 8, 11, 12), intArrayOf(1, 2, 3, 4, 5, 8, 9, 11), intArrayOf(1, 2, 4, 7, 8, 9, 10, 11), intArrayOf(1, 2, 4, 6, 8, 10, 11)),
        Graha.Jupiter to listOf(intArrayOf(1, 2, 3, 4, 7, 8, 9, 10, 11), intArrayOf(2, 5, 7, 9, 11), intArrayOf(1, 2, 4, 7, 8, 10, 11), intArrayOf(1, 2, 4, 5, 6, 9, 10, 11), intArrayOf(1, 2, 3, 4, 7, 8, 10, 11), intArrayOf(2, 5, 6, 9, 10, 11), intArrayOf(3, 5, 6, 12), intArrayOf(1, 2, 4, 5, 6, 7, 9, 10, 11)),
        Graha.Venus to listOf(intArrayOf(8, 11, 12), intArrayOf(1, 2, 3, 4, 5, 8, 9, 11, 12), intArrayOf(3, 5, 6, 9, 11, 12), intArrayOf(3, 5, 6, 9, 11), intArrayOf(5, 8, 9, 10, 11), intArrayOf(1, 2, 3, 4, 5, 8, 9, 10, 11), intArrayOf(3, 4, 5, 8, 9, 10, 11), intArrayOf(1, 2, 3, 4, 5, 8, 9, 11)),
        Graha.Saturn to listOf(intArrayOf(1, 2, 4, 7, 8, 10, 11), intArrayOf(3, 6, 11), intArrayOf(3, 5, 6, 10, 11, 12), intArrayOf(6, 8, 9, 10, 11, 12), intArrayOf(5, 6, 11, 12), intArrayOf(6, 11, 12), intArrayOf(3, 5, 6, 11), intArrayOf(1, 3, 4, 6, 10, 11)),
    )
    val expectedTotals = mapOf(Graha.Sun to 48, Graha.Moon to 49, Graha.Mars to 39, Graha.Mercury to 54, Graha.Jupiter to 56, Graha.Venus to 52, Graha.Saturn to 39)

    class Result(val bhinna: Map<Graha, IntArray>, val sarva: IntArray)

    /** Benefic points per sign (index 0 = Mesha) for each of the seven grahas, and the Sarvashtakavarga. */
    fun compute(chart: Chart): Result {
        val contributorSigns = Graha.seven.map { chart[it].sign } + chart.lagnaSign
        val bhinna = LinkedHashMap<Graha, IntArray>()
        for (g in Graha.seven) {
            val pts = IntArray(12)
            table.getValue(g).forEachIndexed { c, houses -> for (h in houses) pts[(contributorSigns[c] + h - 1) % 12]++ }
            bhinna[g] = pts
        }
        val sarva = IntArray(12) { s -> bhinna.values.sumOf { it[s] } }
        return Result(bhinna, sarva)
    }

    fun totals(): Map<Graha, Int> = table.mapValues { (_, v) -> v.sumOf { it.size } }

    /** Trikona Shodhana: in each trine of signs subtract the smallest figure from all three. Trines: 0-4-8, 1-5-9, 2-6-10, 3-7-11. */
    fun trikonaShodhana(points: IntArray): IntArray {
        val r = points.copyOf()
        for (a in 0 until 4) { val t = intArrayOf(a, a + 4, a + 8); val m = t.minOf { points[it] }; for (i in t) r[i] = points[i] - m }
        return r
    }

    enum class VacantRule { SubtractOccupied, ReduceToOccupied }

    /**
     * Ekadhipatya Shodhana on a trikona-reduced array. Pairs of signs with one lord: Mars 0 and 7, Venus 1 and 6, Mercury 2 and 5,
     * Jupiter 8 and 11, Saturn 9 and 10. Both occupied: no change. Both vacant: both become the smaller figure, or both zero if equal.
     * One occupied: the occupied is unchanged and the vacant is reduced by the vacant rule. See docs/methods/ashtakavarga.md.
     */
    fun ekadhipatyaShodhana(points: IntArray, occupiedSigns: Set<Int>, rule: VacantRule = VacantRule.SubtractOccupied): IntArray {
        val r = points.copyOf()
        for ((a, b) in listOf(0 to 7, 1 to 6, 2 to 5, 8 to 11, 9 to 10)) {
            val oa = a in occupiedSigns; val ob = b in occupiedSigns
            when {
                oa && ob -> {}
                !oa && !ob -> { if (points[a] == points[b]) { r[a] = 0; r[b] = 0 } else { val m = minOf(points[a], points[b]); r[a] = m; r[b] = m } }
                else -> {
                    val (occ, vac) = if (oa) a to b else b to a
                    r[vac] = when (rule) { VacantRule.SubtractOccupied -> maxOf(points[vac] - points[occ], 0); VacantRule.ReduceToOccupied -> minOf(points[vac], points[occ]) }
                }
            }
        }
        return r
    }

    fun reduced(chart: Chart, points: IntArray, rule: VacantRule = VacantRule.SubtractOccupied): IntArray =
        ekadhipatyaShodhana(trikonaShodhana(points), Graha.seven.map { chart[it].sign }.toSet(), rule)
}
