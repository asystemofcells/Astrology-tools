package app.shashwata.engine

/** Saturn's passage over the 12th, 1st and 2nd signs from the natal Moon (Sade Sati), and the 4th and 8th (small panoti). Windows come from sidereal ingresses. */
object SadeSati {
    enum class Phase { Rising, Peak, Setting, Fourth, Eighth }
    data class Window(val phase: Phase, val from: AstroTime, val to: AstroTime, val sign: Int)

    fun phaseOf(moonSign: Int, saturnSign: Int): Phase? = when (((saturnSign - moonSign + 12) % 12) + 1) { 12 -> Phase.Rising; 1 -> Phase.Peak; 2 -> Phase.Setting; 4 -> Phase.Fourth; 8 -> Phase.Eighth; else -> null }

    /** Consecutive windows between [from] and [to]; retrograde re-entries produce separate windows, which is how Saturn actually moves. */
    fun windows(moonSign: Int, from: AstroTime, to: AstroTime, transits: Transits = Transits()): List<Window> {
        val sky = transits.sky
        val ing = transits.ingresses(Body.Saturn, from, to)
        val bounds = ArrayList<Pair<AstroTime, Int>>()
        bounds += from to (kotlin.math.floor(sky.sidereal(Body.Saturn, from) / 30).toInt())
        ing.forEach { bounds += it.time to it.to }
        val out = ArrayList<Window>()
        for (i in bounds.indices) {
            val end = if (i + 1 < bounds.size) bounds[i + 1].first else to
            phaseOf(moonSign, bounds[i].second)?.let { out += Window(it, bounds[i].first, end, bounds[i].second) }
        }
        return out
    }
}
