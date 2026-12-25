package app.shashwata.shared

import app.shashwata.engine.*

/** A tithi met on a civil day at a place, with the time it ends when that is within the day. */
data class TithiPart(val tithi: Int, val untilMinutes: Int?)

/** What the app works out for one saved person: the tithi, the lunar month, and the coming days. Birthplace and time only find the tithi; the day itself is that of [home], where the family lives. */
class FamilyDates(private val festivals: Festivals = Festivals()) {
    private val panchang get() = festivals.panchang

    /** The tithis of a civil day, midnight to midnight. Two of them mean that a missing time matters. */
    fun tithisOf(y: Int, m: Int, d: Int, place: Place): List<TithiPart> { val out = ArrayList<TithiPart>(); var t = place.midnight(y, m, d); val (ny, nm, nd) = plusDays(Triple(y, m, d), 1); val end = place.midnight(ny, nm, nd)
        while (t.ut < end.ut) { val x = panchang.tithiAt(t.addDays(1.0 / 1440)); val last = x.end.ut >= end.ut; out += TithiPart(x.num, if (last) null else ((x.end.epochMillis / 60000 + place.offsetMinutes(x.end)).mod(1440L)).toInt()); if (last) break; t = x.end }
        return out }

    /** The amanta month (0 = Chaitra) and the tithi (1..30) that the yearly day follows. */
    fun lunar(p: Person): Pair<Int, Int> { if (p.byTithi) return p.month to p.tithi
        val r = LocalTime.resolve(Content.city(p.placeId).tz, p.y, p.m, p.d, p.hh, p.mm).instant; return panchang.lunarMonth(r).idx to panchang.tithiAt(r).num }

    private val byYear = HashMap<Pair<Person, Int>, List<String>>()
    private fun rule(p: Person) = if (p.kind == "death") "aparahna" else "sunrise"
    /** The dates in one civil year: mostly one, sometimes none or two. When the tithi never meets the afternoon the sunrise day is given, so no year goes by without a day (D-008). */
    fun inYear(p: Person, year: Int, home: Place): List<String> = byYear.getOrPut(p to year) { val (month, tithi) = lunar(p); val out = ArrayList<String>()
        var from = AstroTime.fromEpochMillis(Civil.daysFromCivil(year - 1, 12, 1) * 86_400_000L)
        repeat(3) { val target = festivals.findMonth(month, from) ?: return@repeat; festivals.observedDay(tithi, festivals.tithiWindow(tithi, target), rule(p), home)?.let { if (it.day.y == year && it.day.date !in out) out += it.day.date }; from = target.end.addDays(20.0) }
        out }
    fun next(p: Person, today: Day, home: Place, count: Int = 1): List<String> { val t = isoOf(today); val out = ArrayList<String>(); var y = today.first
        while (out.size < count && y < today.first + count + 3) { out += inYear(p, y, home).filter { it >= t }; y++ }; return out.sorted().take(count) }
    /** The day of Pitru Paksha that keeps the same tithi: 1 to 14 by number, the full moon on Bhadrapada Purnima, the new moon on Sarva Pitru Amavasya. */
    fun pitru(p: Person, today: Day, home: Place): String? { if (p.kind != "death") return null; val (_, t) = lunar(p); val n = if (t == 15 || t == 30) t else (t - 1) % 15 + 1 + 15
        for (y in today.first..today.first + 1) festivals.pitruPaksha(y, home).firstOrNull { it.tithi == n }?.date?.let { if (it >= isoOf(today)) return it }; return null }
}
