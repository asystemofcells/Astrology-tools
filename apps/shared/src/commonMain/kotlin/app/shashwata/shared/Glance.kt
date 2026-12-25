package app.shashwata.shared

import app.shashwata.engine.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** The words of one moment on a home screen widget. Everything is ready to draw: the widget itself calculates nothing. [until] is when the next one takes over. */
@Serializable data class Glance(val from: Long, val until: Long, val date: String, val paksha: String, val tithi: String, val ends: String, val rahuLabel: String, val rahu: String, val rahuNow: Boolean, val nakshatra: String,
    val sun: String, val nextLabel: String, val next: String, val nextId: String, val nextDate: String, val observance: String, val place: String, val tithiNumber: Int, val spoken: String)
/** What the iPhone app leaves for its widget: every moment of the coming weeks, and the few words the widget needs for itself. No field may have a default here: a default is left out of the file, and Swift then reads nothing. */
@Serializable data class GlanceFile(val version: Int, val lang: String, val made: Long, val moments: List<Glance>, val stale: String, val nakshatraLabel: String)

object Glances {
    /** What a widget needs of one civil day: from midnight to midnight, cut at sunrise, at each change of tithi and nakshatra, and at the start and end of Rahu Kaal. */
    fun day(alm: Almanac, date: Day, h24: Boolean, months: String = "purnimanta"): List<Glance> {
        val lang = alm.lang; val place = alm.place; val (y, m, d) = date; val t0 = place.midnight(y, m, d); val nx = plusDays(date, 1); val t1 = place.midnight(nx.first, nx.second, nx.third)
        val v = DayView(alm, date, null); val p = v.day; val here = alm.entries(y, m, d, 0, withEclipses = false).filter { !it.minor && it.kind != "pitru" }; val ahead = alm.next(nx.first, nx.second, nx.third, 1).firstOrNull()
        val before = alm.tithiAt(t0.addDays(1.0 / 86400)); val cuts = (listOf(t0, p.sunrise, p.rahuKaal.start, p.rahuKaal.end, before.end) + v.limbs.tithis.map { it.end } + v.limbs.nakshatras.map { it.end }).filter { it.ut >= t0.ut && it.ut < t1.ut }.map { it.epochMillis }.distinct().sorted()
        val festival = here.firstOrNull { it.kind == "festival" } ?: here.firstOrNull()
        fun hm(t: AstroTime) = localHm(place, t, date, lang, h24)
        fun until(t: AstroTime) = if (lang == Lang.En) Content.ui("until", lang) + " " + hm(t) else hm(t) + " " + Content.ui("until", lang)
        return cuts.mapIndexed { i, from -> val at = AstroTime.fromEpochMillis(from + 1500); val t = alm.tithiAt(at); val n = alm.nakshatraAt(at)
            val state = if (at.ut < p.rahuKaal.start.ut) "rahu" else if (at.ut < p.rahuKaal.end.ut) "rahu_now" else "rahu_over"; val span = localSpan(place, p.rahuKaal, date, lang, h24); val name = Content.tithi(t.num, lang); val plain = t.num == 15 || t.num == 30
            val nak = Content.nakshatra(n.idx, lang) + ", " + until(n.end)
            Glance(from, cuts.getOrNull(i + 1) ?: t1.epochMillis, Content.weekdayShort(p.weekday, lang) + " " + Content.shortDate(m, d, lang), if (plain) "" else Content.paksha(t.num < 15, lang), if (plain) name else Content.tithiName(if (t.num > 15) t.num - 15 else t.num, lang), until(t.end),
                Content.ui(state, lang), span, state == "rahu_now", nak, Content.ui("sun_word", lang) + " " + hm(p.sunrise) + " – " + hm(p.sunset), Content.ui("next_word", lang),
                ahead?.let { val e = dayOf(it.date); Content.shortDate(e.second, e.third, lang) + " · " + it.label } ?: "", ahead?.id ?: "", ahead?.date ?: "", festival?.label ?: "", place.name, t.num,
                listOf(Content.fullDate(isoOf(date), lang), (festival?.label ?: ""), name + " " + until(t.end), Content.ui(state, lang) + " " + span).filter { it.isNotEmpty() }.joinToString(". ")) } }
    /** [days] days from [from], as the file the iPhone widget reads. */
    fun file(alm: Almanac, from: Day, days: Int, h24: Boolean, nowMillis: Long, months: String = "purnimanta"): String =
        Json.encodeToString(GlanceFile(1, alm.lang.code, nowMillis, (0 until days).flatMap { day(alm, plusDays(from, it), h24, months) }, Content.ui("widget_stale", alm.lang), Content.ui("nakshatra", alm.lang)))
}
