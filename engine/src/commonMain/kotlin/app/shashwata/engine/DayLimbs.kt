package app.shashwata.engine

import kotlin.math.floor

/** One limb while it lasts: [idx] is the tithi (1..30), nakshatra, yoga or karana-in-the-month number, or the Moon's sign. It may have begun before the day and end after it. */
data class Limb(val idx: Int, val start: AstroTime, val end: AstroTime) { fun holds(t: AstroTime) = t.ut >= start.ut && t.ut < end.ut }

/** Every limb met between one sunrise and the next, in order. The first of each is the one at sunrise, which names the day. */
class DayLimbs(val sunrise: AstroTime, val nextSunrise: AstroTime, val tithis: List<Limb>, val nakshatras: List<Limb>, val yogas: List<Limb>, val karanas: List<Limb>, val moonSigns: List<Limb>) {
    /** Bhadra: the parts of this day under the Vishti karana. */
    val bhadra: List<Window> get() = karanas.filter { Names.karana(it.idx) == "Vishti" }.map { clip(it.start, it.end) }
    /** The part of this day in which the Moon stands between 300 and 360 degrees (Kumbha and Meena), which is how the published Panchak times are given. */
    val panchak: Window? get() = moonSigns.filter { it.idx >= 10 }.let { l -> if (l.isEmpty()) null else clip(l.first().start, l.last().end) }
    private fun clip(a: AstroTime, b: AstroTime) = Window(if (a.ut > sunrise.ut) a else sunrise, if (b.ut < nextSunrise.ut) b else nextSunrise)
}

/** The year and month names a family uses for a lunar date. */
data class LunarNames(val vikram: Int, val shaka: Int, /** month that ends at the new moon, 0 = Chaitra */ val amanta: Int, /** month that ends at the full moon, as in north India */ val purnimanta: Int, val adhik: Boolean)

fun Panchang.limbs(sunrise: AstroTime, nextSunrise: AstroTime): DayLimbs {
    fun walk(step: Double, base: Int, f: (AstroTime) -> Double): List<Limb> {
        val out = ArrayList<Limb>(); var t = sunrise; var start: AstroTime? = null; val parts = kotlin.math.round(360.0 / step).toInt()
        while (t.ut < nextSunrise.ut && out.size < 6) {
            val k = floor(f(if (start == null) t else t.addDays(1.0 / 86400)) / step).toInt() % parts
            val from = start ?: Solve.prevAngle(f, k * step, t, 1.0, 4.0) ?: t
            val to = Solve.nextAngle(f, ((k + 1) * step) % 360.0, t.addDays(1.0 / 86400), 1.0, 4.0) ?: break
            out += Limb(k + base, from, to); start = to; t = to
        }
        return out
    }
    return DayLimbs(sunrise, nextSunrise, walk(12.0, 1, sky::elongation), walk(360.0 / 27, 0, sky::moon), walk(360.0 / 27, 0, sky::yogaLongitude), walk(6.0, 0, sky::elongation), walk(30.0, 0, sky::moon))
}
fun Panchang.limbs(day: PanchangDay) = limbs(day.sunrise, day.nextSunrise)

/** Names of the lunar month [mon] on a day whose sunrise tithi is [tithi30]. Vikram years begin with Chaitra Shukla 1, as in north India; the Shaka year is 135 less. */
fun lunarNames(mon: LunarMonth, tithi30: Int): LunarNames {
    val (y, m, _) = Civil.civilFromDays(floor(mon.start.epochMillis / 86_400_000.0).toLong())
    val vikram = if (mon.idx >= 9 && m <= 4) y + 56 else y + 57
    return LunarNames(vikram, vikram - 135, mon.idx, if (tithi30 > 15 && !mon.adhik) (mon.idx + 1) % 12 else mon.idx, mon.adhik)
}
