package app.shashwata.shared

import app.shashwata.engine.*

typealias Day = Triple<Int, Int, Int>

/** Clock text for minutes since midnight: "14:05", or "2:05 PM" on a 12-hour clock. */
fun hhmm(min: Int, h24: Boolean = true): String { val m = min.mod(1440); val h = m / 60
    return if (h24) "%02d:%02d".fmt(h, m % 60) else "%d:%02d %s".fmt(if (h % 12 == 0) 12 else h % 12, m % 60, if (h < 12) "AM" else "PM") }

/** Local clock time of an instant at a place, followed by the date when it falls on another civil day than [base]. The one place an instant becomes clock text. */
fun localHm(place: Place, t: AstroTime, base: Day?, lang: Lang = Lang.En, h24: Boolean = true): String {
    val mins = (t.epochMillis / 60000 + place.offsetMinutes(t)).mod(1440L).toInt(); val d = place.civilDate(t)
    return hhmm(mins, h24) + if (base != null && d != base) ", " + Content.shortDate(d.second, d.third, lang) else ""
}
/** "1:40 – 3:01 PM": AM or PM once when both ends share it. */
fun localSpan(place: Place, w: Window, base: Day?, lang: Lang, h24: Boolean): String { val a = localHm(place, w.start, base, lang, h24); val b = localHm(place, w.end, base, lang, h24)
    // the date once when both ends fall on the same other day, AM or PM once when both share it
    val c = place.civilDate(w.start).takeIf { base != null && it != base && it == place.civilDate(w.end) }?.let { a.substringBefore(", ") } ?: a; val e = b.substringBefore(", ")
    val cut = !c.contains(", ") && listOf(" AM", " PM").any { c.endsWith(it) && e.endsWith(it) }; return (if (cut) c.dropLast(3) else c) + " – " + b }

fun dayOf(iso: String): Day = iso.split('-').map { it.toInt() }.let { Triple(it[0], it[1], it[2]) }
fun isoOf(t: Day) = Civil.isoDate(t.first, t.second, t.third)
fun plusDays(t: Day, n: Int): Day = Civil.civilFromDays(Civil.daysFromCivil(t.first, t.second, t.third) + n)
fun daysBetween(a: Day, b: Day) = (Civil.daysFromCivil(b.first, b.second, b.third) - Civil.daysFromCivil(a.first, a.second, a.third)).toInt()
fun todayIn(place: Place, nowMillis: Long): Day = place.civilDate(AstroTime.fromEpochMillis(nowMillis))
/** A date as yyyy-mm-dd at the clock of [tz]; for licence and backup dates. */
fun isoNow(tz: String, nowMillis: Long = nowMillis()) = isoOf(todayIn(Place("", 0.0, 0.0, tz), nowMillis))
/** "Today", "In 10 days", "3 days ago". */
fun distance(from: Day, to: Day, l: Lang): String = when (val n = daysBetween(from, to)) { 0 -> Content.ui("today", l); 1 -> Content.ui("tomorrow", l); -1 -> Content.ui("yesterday", l)
    else -> if (n > 0) Content.ui("in_days", l).replace("{n}", n.toString()) else Content.ui("days_ago", l).replace("{n}", (-n).toString()) }
