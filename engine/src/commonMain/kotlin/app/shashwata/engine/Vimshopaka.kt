package app.shashwata.engine

/**
 * Vimshopaka bala: strength by dignity across a set of vargas, out of 20 (BPHS chapter 16).
 * Weights are in docs/methods/vimshopaka.md. Dignity inside a varga uses the varga sign, the natural friendship, and the
 * temporary friendship measured between varga signs.
 */
object Vimshopaka {
    val SHADVARGA = mapOf(1 to 6.0, 2 to 2.0, 3 to 4.0, 9 to 5.0, 12 to 2.0, 30 to 1.0)
    val SAPTAVARGA = mapOf(1 to 5.0, 2 to 2.0, 3 to 3.0, 7 to 2.5, 9 to 4.5, 12 to 2.0, 30 to 1.0)
    val DASHAVARGA = mapOf(1 to 3.0, 2 to 1.5, 3 to 1.5, 7 to 1.5, 9 to 1.5, 10 to 1.5, 12 to 1.5, 16 to 1.5, 30 to 1.5, 60 to 5.0)

    /** Points of a placement of 20 for each dignity. */
    fun points(d: Dignity) = when (d) {
        Dignity.Exalted, Dignity.Moolatrikona, Dignity.Own -> 20.0
        Dignity.GreatFriend -> 18.0; Dignity.Friend -> 15.0; Dignity.Neutral -> 10.0; Dignity.Enemy -> 7.0
        Dignity.GreatEnemy -> 5.0; Dignity.Debilitated -> 5.0
    }

    /** Dignity of [g] when it stands in [sign] of a varga whose signs for all grahas are [signs]. */
    fun dignityInSign(g: Graha, sign: Int, signs: Map<Graha, Int>): Dignity {
        if (g.isNode) return Dignity.Neutral
        if (Rules.exaltation.getValue(g).first == sign) return Dignity.Exalted
        if (Rules.debilitationSign.getValue(g) == sign) return Dignity.Debilitated
        if (sign in Rules.ownSigns.getValue(g)) return Dignity.Own
        val lord = Rules.signLord[sign]
        return when (Rules.compound(g, signs.getValue(g), lord, signs.getValue(lord))) { 2 -> Dignity.GreatFriend; 1 -> Dignity.Friend; 0 -> Dignity.Neutral; -1 -> Dignity.Enemy; else -> Dignity.GreatEnemy }
    }

    fun compute(chart: Chart, weights: Map<Int, Double>): Map<Graha, Double> {
        val perVarga = weights.keys.associateWith { Vargas.chart(chart, it).second }
        return Graha.seven.associateWith { g ->
            weights.entries.sumOf { (n, w) -> val signs = perVarga.getValue(n); points(dignityInSign(g, signs.getValue(g), signs)) * w / 20.0 }
        }
    }
}
