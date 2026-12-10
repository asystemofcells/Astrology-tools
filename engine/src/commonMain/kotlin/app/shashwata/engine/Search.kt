package app.shashwata.engine

import kotlin.math.abs

/** Root finding helpers. All times are [AstroTime]; angle functions wrap at 360. */
object Solve {
    /** Signed difference a - b wrapped to (-180, 180]. */
    fun wrap180(x: Double): Double { var d = x % 360.0; if (d <= -180) d += 360.0; if (d > 180) d -= 360.0; return d }

    /** Bisection on [a, b] where g(a) < 0 <= g(b). Stops when the bracket is under [tolSeconds]. */
    fun bisect(a0: AstroTime, b0: AstroTime, tolSeconds: Double, g: (AstroTime) -> Double): AstroTime {
        var a = a0.ut; var b = b0.ut; val tol = tolSeconds / 86400.0
        var iter = 0
        while (b - a > tol && iter++ < 80) {
            val m = (a + b) / 2
            if (g(AstroTime(m)) >= 0) b = m else a = m
        }
        return AstroTime((a + b) / 2)
    }

    /** First time after [from] where the increasing angle function [f] reaches [target] (degrees). Steps of [stepHours]. */
    fun nextAngle(f: (AstroTime) -> Double, target: Double, from: AstroTime, stepHours: Double, limitDays: Double, tolSeconds: Double = 0.5): AstroTime? {
        val g = { t: AstroTime -> wrap180(f(t) - target) }
        var a = from; var ga = g(a)
        val step = stepHours / 24.0
        while (a.ut - from.ut <= limitDays) {
            val b = a.addDays(step); val gb = g(b)
            if (ga < 0 && gb >= 0 && gb - ga < 180) return bisect(a, b, tolSeconds, g)
            a = b; ga = gb
        }
        return null
    }

    /** Last time before [from] where the increasing angle function [f] was at [target]. */
    fun prevAngle(f: (AstroTime) -> Double, target: Double, from: AstroTime, stepHours: Double, limitDays: Double, tolSeconds: Double = 0.5): AstroTime? {
        val g = { t: AstroTime -> wrap180(f(t) - target) }
        var b = from; var gb = g(b)
        val step = stepHours / 24.0
        while (from.ut - b.ut <= limitDays) {
            val a = b.addDays(-step); val ga = g(a)
            if (ga < 0 && gb >= 0 && gb - ga < 180) return bisect(a, b, tolSeconds, g)
            b = a; gb = ga
        }
        return null
    }

    /** The prototype's `crossing`: bisection of an increasing wrapped function between two times, to about 0.5 s. */
    fun crossing(f: (AstroTime) -> Double, target: Double, a0: AstroTime, b0: AstroTime): AstroTime {
        var a = a0.epochMillis.toDouble(); var b = b0.epochMillis.toDouble()
        var fa = wrap180(f(a0) - target)
        for (i in 0 until 40) {
            val m = (a + b) / 2
            val fm = wrap180(f(AstroTime.fromEpochMillis(m.toLong())) - target)
            if ((fa < 0) == (fm < 0)) { a = m; fa = fm } else b = m
            if (b - a < 500) break
        }
        return AstroTime.fromEpochMillis(((a + b) / 2).toLong())
    }
    fun abs2(x: Double) = abs(x)
}
