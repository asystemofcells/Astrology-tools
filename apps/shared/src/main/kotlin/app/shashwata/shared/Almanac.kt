package app.shashwata.shared

import app.shashwata.engine.*

/** One line in a list of dates: a festival, a monthly vrata, a Sankranti, Pitru Paksha or an eclipse. */
data class DateEntry(val date: String, val id: String, val kind: String, val label: String, val detail: String = "")

/** Everything the screens show about days, for one place. Pure calculation over the engine: no clock, no network. */
class Almanac(val place: Place, private val lang: Lang, private val festivals: Festivals = Festivals()) {
    private val panchang get() = festivals.panchang
    fun day(y: Int, m: Int, d: Int): PanchangDay = panchang.compute(y, m, d, place)

    /** The first moonrise after local midnight, or null when the Moon does not rise that day. */
    fun moonrise(y: Int, m: Int, d: Int): AstroTime? = panchang.moonrise(place.midnight(y, m, d), place, 1.0)

    private fun millis(y: Int, m: Int, d: Int) = AstroTime.fromEpochMillis(Civil.daysFromCivil(y, m, d) * 86_400_000L)
    private fun plus(y: Int, m: Int, d: Int, n: Int): Triple<Int, Int, Int> = Civil.civilFromDays(Civil.daysFromCivil(y, m, d) + n)

    /** An ekadashi carries its own name as well: "Ekadashi · Mokshada". */
    private fun label(o: Observance): String = Content.observance(o.id, lang) + (o.name?.let { " · " + Content.ekadashi(it, lang) } ?: "")

    /** Observances from [fromDate] (inclusive) for the next [days] days, in date order. */
    fun entries(y: Int, m: Int, d: Int, days: Int, withEclipses: Boolean = true): List<DateEntry> {
        val (ey, em, ed) = plus(y, m, d, days)
        val a = millis(y, m, d); val b = millis(ey, em, ed)
        val from = Civil.isoDate(y, m, d); val to = Civil.isoDate(ey, em, ed)
        val out = ArrayList<DateEntry>()
        festivals.between(a, b, place).forEach { out += DateEntry(it.date, it.id, "festival", label(it)) }
        festivals.monthly(a, b, place).forEach { out += DateEntry(it.date, it.id, "vrata", label(it)) }
        festivals.sankrantis(a, b, place).forEach { out += DateEntry(it.date, "sankranti", "sankranti", Content.sankranti(lang) + " · " + Content.rashi(it.rashi, lang)) }
        val yrs = (y..ey).toList()
        for (yr in yrs) festivals.pitruPaksha(yr, place).forEach { p -> p.date?.let { out += DateEntry(it, "shraddha", "pitru", Content.observance("shraddha", lang), p.label) } }
        if (withEclipses) {
            val e = Eclipses()
            (e.lunar(a, b, place) + e.solar(a, b, place)).forEach { x ->
                val (cy, cm, cd) = place.civilDate(x.peak)
                out += DateEntry(Civil.isoDate(cy, cm, cd), if (x.solar) "solar_eclipse" else "lunar_eclipse", "eclipse", Content.generic(if (x.solar) "solar" else "lunar", lang), Content.ui("ecl_" + x.kind.name.lowercase(), lang) + if (x.visible) "" else " · " + Content.generic("notVisible", lang))
            }
        }
        return out.filter { it.date in from..to }.distinct().sortedWith(compareBy({ it.date }, { it.kind }))
    }

    /** The raw observances (festivals and monthly vratas) in a window, for planning reminders. */
    fun observances(y: Int, m: Int, d: Int, days: Int): List<Observance> {
        val (ey, em, ed) = plus(y, m, d, days); val a = millis(y, m, d); val b = millis(ey, em, ed)
        return (festivals.between(a, b, place) + festivals.monthly(a, b, place)).sortedBy { it.date }
    }

    /** The next [count] observances from this date, searching ahead up to a year. */
    fun next(y: Int, m: Int, d: Int, count: Int = 3): List<DateEntry> {
        var span = 45
        while (span <= 400) { val e = entries(y, m, d, span, withEclipses = false); if (e.size >= count) return e.take(count); span *= 2 }
        return entries(y, m, d, 400, withEclipses = false).take(count)
    }

    class MonthDay(val d: Int, val tithi: Int, val tithiName: String, val nakshatra: String, val marks: List<String>)
    /** A month grid: the tithi at sunrise for each day and the observances falling on it. */
    fun month(y: Int, m: Int): List<MonthDay> {
        val n = (Civil.daysFromCivil(if (m == 12) y + 1 else y, if (m == 12) 1 else m + 1, 1) - Civil.daysFromCivil(y, m, 1)).toInt()
        val es = entries(y, m, 1, n, withEclipses = true).groupBy { it.date }
        return (1..n).map { d ->
            val p = day(y, m, d)
            MonthDay(d, p.tithi.num, Content.tithi(p.tithi.num, lang), Content.nakshatra(p.nakshatra.idx, lang), es[Civil.isoDate(y, m, d)].orEmpty().map { it.label })
        }
    }
}

/** Birth star (Moon's nakshatra and pada) and the Vimshottari mahadashas from birth, for the free apps' "Birth star" screen. */
class BirthStar(val nakshatra: Int, val pada: Int, val rashi: Int, val periods: List<Triple<String, String, String>>) {
    companion object {
        fun compute(y: Int, m: Int, d: Int, hh: Int, mm: Int, place: Place, settings: ChartSettings = ChartSettings()): BirthStar {
            val r = LocalTime.resolve(place.tzId, y, m, d, hh, mm); val chart = Chart(r.instant, place, settings)
            val moon = chart[Graha.Moon].lon; val jm = Vimshottari.janma(moon)
            val tree = Dashas.vimshottari(r.instant, moon, 1)
            return BirthStar(jm.nakshatra, jm.pada, jm.rashi, tree.map { Triple(it.lord, place.localText(it.start).take(10), place.localText(it.end).take(10)) })
        }
    }
}
