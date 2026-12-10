package app.shashwata.engine

import kotlin.math.*

data class Tithi(val num: Int, val inPaksha: Int, val paksha: String, val name: String, val start: AstroTime, val end: AstroTime)
data class NakshatraInfo(val idx: Int, val name: String, val pada: Int, val lord: String, val start: AstroTime, val end: AstroTime)
data class YogaInfo(val idx: Int, val name: String, val end: AstroTime)
data class KaranaInfo(val idx: Int, val name: String, val end: AstroTime, val vishti: Boolean)
data class Window(val start: AstroTime, val end: AstroTime)
data class LunarMonth(val idx: Int, val name: String, val adhik: Boolean, val start: AstroTime, val end: AstroTime, val sunRashiAtStart: Int)

data class PanchangDay(
    val y: Int, val m: Int, val d: Int, val weekday: Int, val vara: String,
    val sunrise: AstroTime, val sunset: AstroTime, val nextSunrise: AstroTime,
    val tithi: Tithi, val nakshatra: NakshatraInfo, val yoga: YogaInfo, val karana: KaranaInfo,
    val moonRashi: Int, val sunRashi: Int, val month: LunarMonth,
    val rahuKaal: Window, val yamaganda: Window, val gulika: Window, val abhijit: Window?, val brahmaMuhurta: Window,
    val dayLengthDays: Double,
)

/**
 * The five limbs (tithi, vara, nakshatra, yoga, karana), lunar months and the day's windows.
 * Port of reference/src/panchang.js. Rahu Kaal, Yamaganda and Gulika divide the day (sunrise to sunset) into eight parts.
 */
class Panchang(val sky: Sky = Sky()) {
    private val riseSet = RiseSet(sky.eph)

    fun sunDay(y: Int, m: Int, d: Int, place: Place) = riseSet.sunDay(y, m, d, place)
    fun moonrise(from: AstroTime, place: Place, limitDays: Double = 1.2) = riseSet.search(Body.Moon, place, +1, from, limitDays)

    private fun nextBoundary(f: (AstroTime) -> Double, step: Double, t: AstroTime): AstroTime {
        val v = f(t); val k = floor(v / step) + 1; val target = (k * step) % 360.0
        return Solve.nextAngle(f, target, t, 1.0, 4.0) ?: error("no boundary found")
    }
    private fun prevBoundary(f: (AstroTime) -> Double, step: Double, t: AstroTime): AstroTime {
        val v = f(t); val k = floor(v / step); val target = (k * step) % 360.0
        return Solve.prevAngle(f, target, t, 1.0, 4.0) ?: error("no boundary found")
    }

    fun tithiAt(t: AstroTime): Tithi {
        val f = sky::elongation
        val n = floor(f(t) / 12).toInt()
        val start = prevBoundary(f, 12.0, t); val end = nextBoundary(f, 12.0, t)
        val k = n % 15
        val name = if (n == 14) "Purnima" else if (n == 29) "Amavasya" else Names.TITHI[k]
        return Tithi(n + 1, k + 1, if (n < 15) "Shukla" else "Krishna", name, start, end)
    }
    fun nakshatraAt(t: AstroTime): NakshatraInfo {
        val step = 360.0 / 27; val l = sky.moon(t); val n = floor(l / step).toInt()
        val start = prevBoundary(sky::moon, step, t); val end = nextBoundary(sky::moon, step, t)
        val pada = floor((l % step) / (step / 4)).toInt() + 1
        return NakshatraInfo(n, Names.NAKSHATRA[n], pada, Names.NAKSHATRA_LORD[n % 9], start, end)
    }
    fun yogaAt(t: AstroTime): YogaInfo {
        val step = 360.0 / 27; val n = floor(sky.yogaLongitude(t) / step).toInt()
        return YogaInfo(n, Names.YOGA[n], nextBoundary(sky::yogaLongitude, step, t))
    }
    fun karanaAt(t: AstroTime): KaranaInfo {
        val k = floor(sky.elongation(t) / 6).toInt()
        return KaranaInfo(k, Names.karana(k), nextBoundary(sky::elongation, 6.0, t), Names.karana(k) == "Vishti")
    }

    /** Amanta lunar month containing [t], with Adhik detection: a lunation with no solar sankranti inside it. */
    fun lunarMonth(t: AstroTime): LunarMonth {
        val el = sky::elongation
        val n0 = Solve.prevAngle(el, 0.0, t.addDays(0.001), 6.0, 31.0, 0.5) ?: error("no new moon")
        val n1 = Solve.nextAngle(el, 0.0, n0.addDays(20.0), 6.0, 15.0, 0.5) ?: error("no new moon")
        var s = n0; var e = n1
        if (e.ut <= t.ut) { s = e; e = Solve.nextAngle(el, 0.0, s.addDays(20.0), 6.0, 15.0, 0.5) ?: error("no new moon") }
        val r0 = floor(sky.sun(s) / 30).toInt(); val r1 = floor(sky.sun(e) / 30).toInt()
        val idx = (r0 + 1) % 12
        return LunarMonth(idx, Names.MONTH[idx], r0 == r1, s, e, r0)
    }

    fun compute(y: Int, m: Int, d: Int, place: Place): PanchangDay {
        val sd = sunDay(y, m, d, place) ?: error("Sun does not rise on this date at ${place.name}")
        val rise = sd.rise
        val wd = Civil.weekday(Civil.daysFromCivil(y, m, d))
        val dayLen = sd.set.ut - rise.ut; val part = dayLen / 8
        fun seg(n: Int) = Window(rise.addDays(part * (n - 1)), rise.addDays(part * n))
        val rk = intArrayOf(8, 2, 7, 5, 6, 4, 3)[wd]; val yk = intArrayOf(5, 4, 3, 2, 1, 7, 6)[wd]; val gk = intArrayOf(7, 6, 5, 4, 3, 2, 1)[wd]
        val mu = dayLen / 15
        return PanchangDay(y, m, d, wd, Names.VARA[wd], rise, sd.set, sd.nextRise,
            tithiAt(rise), nakshatraAt(rise), yogaAt(rise), karanaAt(rise),
            floor(sky.moon(rise) / 30).toInt(), floor(sky.sun(rise) / 30).toInt(), lunarMonth(rise),
            seg(rk), seg(yk), seg(gk),
            if (wd == 3) null else Window(rise.addDays(mu * 7), rise.addDays(mu * 8)),   // Drik omits Abhijit on Wednesday
            Window(rise.addDays(-96.0 / 1440), rise.addDays(-48.0 / 1440)), dayLen)
    }

    /** Sankranti: instant the Sun enters sidereal sign [rashi] after [t]. */
    fun sankrantiAfter(t: AstroTime, rashi: Int): AstroTime =
        Solve.crossing(sky::sun, rashi * 30.0, t, t.addDays(370.0))
}
