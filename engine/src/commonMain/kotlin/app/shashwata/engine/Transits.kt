package app.shashwata.engine

import kotlin.math.floor

data class Ingress(val body: Body, val time: AstroTime, val from: Int, val to: Int, val retrograde: Boolean)

/** Sidereal sign changes of the slow planets and the nodes. Port of reference/src/sky.js `ingresses`. */
class Transits(val sky: Sky = Sky()) {
    fun ingresses(body: Body, from: AstroTime, to: AstroTime, stepDays: Double = 5.0): List<Ingress> {
        val out = ArrayList<Ingress>()
        fun sign(t: AstroTime) = floor(sky.sidereal(body, t) / 30).toInt()
        var t0 = from; var s0 = sign(t0)
        var t = from.ut + stepDays
        while (t <= to.ut + stepDays) {
            val t1 = AstroTime(t); val s1 = sign(t1)
            if (s1 != s0) {
                var a = t0.ut; var b = t1.ut; var i = 0
                while (i++ < 60 && (b - a) * 86400 > 1.0) { val m = (a + b) / 2; if (sign(AstroTime(m)) == s0) a = m else b = m }
                out += Ingress(body, AstroTime((a + b) / 2), s0, s1, ((s1 - s0 + 12) % 12) == 11)
            }
            t0 = t1; s0 = s1; t += stepDays
        }
        return out
    }
}
