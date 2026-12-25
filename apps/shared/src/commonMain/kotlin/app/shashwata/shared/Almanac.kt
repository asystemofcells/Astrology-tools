package app.shashwata.shared

import app.shashwata.engine.*

/**
 * One line in a list of dates: a festival, a monthly vrata, a Sankranti, Pitru Paksha or an eclipse. [from] and [to] are the tithi (or the
 * eclipse) in UTC milliseconds, 0 when there is none; [rule] chose the day; [alt] is the Vaishnava day of an Ekadashi when it is another one;
 * [name] is an Ekadashi's own name; [sign] the sign a Sankranti enters, 0 to 11; [month] the lunar month, 0 for Chaitra, to its new moon.
 */
data class DateEntry(val date: String, val id: String, val kind: String, val label: String, val detail: String = "", val rule: String = "", val from: Long = 0, val to: Long = 0,
    val alt: String? = null, val minor: Boolean = false, val seen: Boolean = true, val name: String? = null, val sign: Int = -1, val month: Int = -1)

/** A line of a page about one observance: an interface key for the label and the time it stands for. [term] explains it when tapped. */
data class TimeLine(val key: String, val text: String, val term: String? = null)

/** Everything the screens show about days, for one place. Pure calculation over the engine: no clock, no network. */
class Almanac(val place: Place, val lang: Lang, private val festivals: Festivals = Festivals()) {
    private val panchang get() = festivals.panchang
    fun day(y: Int, m: Int, d: Int): PanchangDay = panchang.compute(y, m, d, place)
    fun limbs(p: PanchangDay): DayLimbs = panchang.limbs(p)
    /** The tithi, nakshatra and so on running at an instant, whatever civil day it is. */
    fun tithiAt(t: AstroTime) = panchang.tithiAt(t)
    fun nakshatraAt(t: AstroTime) = panchang.nakshatraAt(t)
    fun context(p: PanchangDay) = DayContext(p.sunrise.addDays(0.001), place, panchang)

    /** The first moonrise after local midnight, or null when the Moon does not rise that day. */
    fun moonrise(y: Int, m: Int, d: Int): AstroTime? = panchang.moonrise(place.midnight(y, m, d), place, 1.0)
    fun moonset(y: Int, m: Int, d: Int): AstroTime? = RiseSet(panchang.sky.eph).search(Body.Moon, place, -1, place.midnight(y, m, d), 1.0)

    private fun millis(y: Int, m: Int, d: Int) = AstroTime.fromEpochMillis(Civil.daysFromCivil(y, m, d) * 86_400_000L)

    /** An Ekadashi carries its own name as well: "Ekadashi · Mokshada". */
    private fun label(o: Observance): String = Content.observance(o.id, lang) + (o.name?.let { " · " + Content.ekadashi(it, lang) } ?: "")
    private fun entry(o: Observance, kind: String) = DateEntry(o.date, o.id, kind, label(o), o.alt?.let { val (_, m, d) = dayOf(it); Content.ui("vaishnava_on", lang).replace("{n}", Content.shortDate(m, d, lang)) } ?: "",
        o.rule, o.window.start.epochMillis, o.window.end.epochMillis, o.alt, o.minor, name = o.name, month = o.amantaIdx)

    /** Observances from this date (inclusive) for the next [days] days, in date order. [minor] adds those kept by some families or regions. */
    fun entries(y: Int, m: Int, d: Int, days: Int, withEclipses: Boolean = true, minor: Boolean = false): List<DateEntry> {
        val (ey, em, ed) = plusDays(Triple(y, m, d), days)
        val a = millis(y, m, d); val b = millis(ey, em, ed)
        val from = Civil.isoDate(y, m, d); val to = Civil.isoDate(ey, em, ed)
        val out = ArrayList<DateEntry>()
        festivals.between(a, b, place).forEach { out += entry(it, "festival") }
        // Dev Uthani is a festival of its own: it stands once, not beside the Ekadashi that it is
        festivals.monthly(a, b, place).forEach { if (it.name?.startsWith("Prabodhini") != true) out += entry(it, "vrata") }
        if (minor) festivals.shravanaMondays(a, b, place).forEach { out += entry(it, "vrata") }
        festivals.sankrantis(a, b, place).forEach { out += DateEntry(it.date, "sankranti", "sankranti", Content.sankranti(lang) + " · " + Content.rashi(it.rashi, lang), rule = "sankranti", from = it.instant.epochMillis, minor = it.rashi != 9, sign = it.rashi) }
        for (yr in y..ey) festivals.pitruPaksha(yr, place).forEach { p -> p.date?.let { out += DateEntry(it, "shraddha", "pitru", pitruLabel(p.label), "", "aparahna", p.window.start.epochMillis, p.window.end.epochMillis) } }
        if (withEclipses) {
            val e = Eclipses(panchang.sky)
            (e.lunar(a, b, place) + e.solar(a, b, place)).forEach { x ->
                val (cy, cm, cd) = place.civilDate(x.seen?.start ?: x.peak)
                out += DateEntry(Civil.isoDate(cy, cm, cd), if (x.solar) "solar_eclipse" else "lunar_eclipse", "eclipse", Content.generic(if (x.solar) "solar" else "lunar", lang), Content.ui("ecl_" + x.kind.name.lowercase(), lang) + if (x.seen != null) "" else " · " + Content.generic("notVisible", lang),
                    "eclipse", x.peak.epochMillis, seen = x.seen != null)
            }
        }
        return out.filter { it.date in from..to && (minor || !it.minor || it.kind == "sankranti") }.distinct().sortedWith(compareBy({ it.date }, { it.kind }))
    }
    /** "Shraddha · Dwitiya", with the last day under its own name. */
    private fun pitruLabel(p: String): String = if (p == "Amavasya") Content.observance("sarvapitru", lang) else Content.observance("shraddha", lang) + " · " + if (p == "Purnima") Content.tithi(15, lang) else Content.tithiName(p.toInt(), lang)

    /** The entry a reminder or a widget names, found again on its date. */
    fun entry(id: String, date: String): DateEntry? { val (y, m, d) = dayOf(date); return entries(y, m, d, 0, minor = true).firstOrNull { it.id == id } }

    /** The next [count] observances from this date, searching ahead up to a year. */
    fun next(y: Int, m: Int, d: Int, count: Int = 3): List<DateEntry> {
        var span = 45
        while (span <= 400) { val e = entries(y, m, d, span, withEclipses = false).filter { !it.minor }; if (e.size >= count) return e.take(count); span *= 2 }
        return entries(y, m, d, 400, withEclipses = false).filter { !it.minor }.take(count)
    }
    /** The next date this observance falls on after [date]; for "Next year". */
    fun nextOf(e: DateEntry): String? { if (e.kind != "festival") return null; val (y, m, d) = dayOf(e.date); val a = plusDays(Triple(y, m, d), 300)
        return festivals.between(millis(a.first, a.second, a.third), millis(a.first, a.second, a.third).addDays(120.0), place).firstOrNull { it.id == e.id }?.date }

    private fun at(t: AstroTime, base: Day, h24: Boolean) = localHm(place, t, base, lang, h24)
    /**
     * The times that belong to one observance: when its tithi begins and ends, the window its worship is kept in, moonrise, Bhadra where the day
     * depends on it, and for an Ekadashi the time in which the fast is broken (parana): after the next sunrise, after Ekadashi itself and the first quarter of
     * Dwadashi (Hari Vasara), and before Dwadashi ends.
     */
    fun times(e: DateEntry, h24: Boolean = true): List<TimeLine> {
        val base = dayOf(e.date); val (y, m, d) = base; val out = ArrayList<TimeLine>(); fun T(ms: Long) = AstroTime.fromEpochMillis(ms)
        if (e.kind == "eclipse") { val a = T(e.from).addDays(-1.0); val b = T(e.from).addDays(1.0); val ec = Eclipses(panchang.sky)
            val x = (if (e.id == "solar_eclipse") ec.solar(a, b, place) else ec.lunar(a, b, place)).firstOrNull() ?: return out
            x.contact?.let { out += TimeLine("ecl_begins", at(it.start, base, h24)) }; out += TimeLine(if (x.solar && x.seen == null) "ecl_world" else "ecl_middle", at(x.greatest, base, h24)); x.contact?.let { out += TimeLine("ecl_ends", at(it.end, base, h24)) }
            x.seen?.let { out += TimeLine("ecl_seen", localSpan(place, it, base, lang, h24)) }; x.sutak?.let { out += TimeLine("sutak", at(it.start, base, h24), "sutak") }; return out }
        if (e.id == "sankranti") { out += TimeLine("sankranti_at", at(T(e.from), base, h24)); return out }
        val day = festivals.dayInfo(y, m, d, place); val p = day(y, m, d); val own = e.id != "holi"
        if (e.to > 0 && e.rule != "weekday" && own) { out += TimeLine("tithi_begins", at(T(e.from), base, h24), "tithi"); out += TimeLine("tithi_ends", at(T(e.to), base, h24), "tithi") }
        fun meet(w: Window) = Window(if (w.start.epochMillis > e.from) w.start else T(e.from), if (w.end.epochMillis < e.to) w.end else T(e.to)).takeIf { it.end.ut - it.start.ut > 5.0 / 1440 } ?: w
        when (if (own) e.rule else "") { "pradosh" -> out += TimeLine("w_pradosh", localSpan(place, meet(day.pradosh), base, lang, h24), "pradosh"); "nishita" -> out += TimeLine("w_nishita", localSpan(place, day.nishita, base, lang, h24))
            "madhyahna" -> out += TimeLine("w_madhyahna", localSpan(place, meet(day.madhyahna), base, lang, h24)); "aparahna" -> out += TimeLine("w_aparahna", localSpan(place, meet(day.aparahna), base, lang, h24))
            "purvahna" -> out += TimeLine("w_purvahna", localSpan(place, meet(day.purvahna), base, lang, h24)) }
        if (e.rule == "moonrise" || e.id == "karwachauth" || e.id == "kajariteej") panchang.moonrise(day.rise, place, 1.2)?.let { out += TimeLine("moonrise", at(it, base, h24), "moonrise") }
        if (e.id == "chhath") { out += TimeLine("sunset", at(day.set, base, h24)); out += TimeLine("next_sunrise", at(day.nextRise, base, h24)) }
        if (e.id == "rakshabandhan" || e.id == "holika") { val b = panchang.limbs(p).bhadra; b.forEach { out += TimeLine("bhadra", localSpan(place, it, base, lang, h24), "bhadra") } }
        if (e.rule == "ekadashi") { val w = parana(e, day.nextRise); out += if (w == null) TimeLine("parana_after", at(day.nextRise, base, h24), "parana") else TimeLine("parana_time", localSpan(place, w, base, lang, h24), "parana") }
        if (out.isEmpty()) out += TimeLine("sunrise", at(day.rise, base, h24))
        return out
    }

    /** Dwadashi begins where Ekadashi ends; its first quarter is Hari Vasara. Null when Dwadashi is over before the sunrise after the fast: then the fast ends with that sunrise. */
    private fun parana(e: DateEntry, nextRise: AstroTime): Window? { val a = AstroTime.fromEpochMillis(e.to); val end = panchang.tithiAt(a.addDays(0.01)).end; val hari = a.addDays((end.ut - a.ut) / 4)
        val from = if (hari.ut > nextRise.ut) hari else nextRise; return if (end.ut - from.ut > 5.0 / 1440) Window(from, end) else null }
    /** Kept by the night or the evening here, and by the tithi at sunrise in many families and lists; each with the sentence that says so. */
    private val TWO_DAYS = mapOf("janmashtami" to "other_janmashtami", "sharadpurnima" to "other_sharad", "kartikpurnima" to "other_kartik", "gurupurnima" to "other_day")
    /** The Bhadra that covers the whole of Pradosh on this evening, if one does. */
    private fun bhadraOver(d: Day): Window? { val day = festivals.dayInfo(d.first, d.second, d.third, place)
        return panchang.limbs(day(d.first, d.second, d.third)).bhadra.firstOrNull { it.start.ut <= day.pradosh.start.ut + 5.0 / 1440 && it.end.ut >= day.pradosh.end.ut - 5.0 / 1440 } }
    /** True when that Bhadra runs on past the middle of the night: then panchangs differ about the evening of the fire, and so about Holi. */
    private fun late(w: Window, d: Day) = w.end.ut > festivals.dayInfo(d.first, d.second, d.third, place).nishita.start.ut
    /** What makes this year's day or time unusual, as whole sentences. */
    fun notes(e: DateEntry, h24: Boolean = true): List<String> { if (e.rule != "ekadashi" && e.id != "holika" && e.id != "holi" && e.id !in TWO_DAYS) return emptyList(); val date = dayOf(e.date); val out = ArrayList<String>()
        fun day(k: Int) = plusDays(date, k).let { festivals.dayInfo(it.first, it.second, it.third, place) }
        fun said(k: Int) = plusDays(date, k).let { Content.longDate(it.first, it.second, it.third, lang) }
        when { e.rule == "ekadashi" -> { val day = day(0); out += Content.ui(if (e.from <= day.rise.epochMillis) "why_ekadashi" else if (e.to > day.nextRise.epochMillis) "why_ekadashi_early" else "why_ekadashi_short", lang)
                val a = AstroTime.fromEpochMillis(e.to); val end = panchang.tithiAt(a.addDays(0.01)).end; val hari = a.addDays((end.ut - a.ut) / 4)
                if (hari.ut > day.nextRise.ut) out += Content.ui("hari_vasara", lang).replace("{n}", localHm(place, hari, date, lang, h24)) }
            e.id in TWO_DAYS -> if (e.from > 0) for (k in listOf(-1, 1)) if (day(k).rise.epochMillis in e.from until e.to)
                out += Content.ui(if (k == 1) TWO_DAYS.getValue(e.id) else "other_day", lang).replace("{n}", said(k)).replace("{t}", Content.tithi(panchang.tithiAt(AstroTime.fromEpochMillis((e.from + e.to) / 2)).num, lang))
            e.id == "holika" -> bhadraOver(date)?.let { w -> out += if (late(w, date)) Content.ui("holika_late", lang).replace("{n}", said(1)) else Content.ui("holika_after", lang).replace("{t}", localHm(place, w.end, date, lang, h24)) }
            else -> plusDays(date, -1).let { eve -> bhadraOver(eve)?.let { if (late(it, eve)) out += Content.ui("holi_other", lang).replace("{n}", said(1)) } } }
        return out }

    class MonthDay(val d: Int, val tithi: Int, val tithiName: String, val nakshatra: String, val marks: List<String>, val entries: List<DateEntry>)
    /** A month grid: the tithi at sunrise for each day and the observances falling on it. */
    fun month(y: Int, m: Int): List<MonthDay> {
        val n = (Civil.daysFromCivil(if (m == 12) y + 1 else y, if (m == 12) 1 else m + 1, 1) - Civil.daysFromCivil(y, m, 1)).toInt()
        val es = entries(y, m, 1, n, withEclipses = true).groupBy { it.date }
        return (1..n).map { d ->
            val p = day(y, m, d); val on = es[Civil.isoDate(y, m, d)].orEmpty()
            MonthDay(d, p.tithi.num, Content.tithi(p.tithi.num, lang), Content.nakshatra(p.nakshatra.idx, lang), on.map { it.label }, on)
        }
    }
    /** Every observance whose name has [q] in it, with its next date from [today], for "when is Diwali". */
    fun find(q: String, today: Day): List<DateEntry> { val n = Search.normalise(q); if (n.length < 2) return emptyList()
        val en = if (lang == Lang.En) emptyMap() else entriesNames
        return entries(today.first, today.second, today.third, 760, minor = true).filter { e -> Search.normalise(e.label).contains(n) || en[e.id]?.contains(n) == true }.let { l -> val seen = HashMap<String, Int>(); l.filter { e -> val k = seen.getOrElse(e.label) { 0 }; seen[e.label] = k + 1; k < 2 } }.sortedBy { !(Search.normalise(it.label).startsWith(n) || en[it.id]?.startsWith(n) == true) }.take(12) }
    private val entriesNames by lazy { (festivals.defs.map { it.id } + festivals.monthlyDefs.map { it.id }).associateWith { Search.normalise(Content.observance(it, Lang.En)) } }
}

/** What a screen, a widget or a shared message says about one day, worked out once. [nowMillis] is null for a day that is not today. */
class DayView(val alm: Almanac, val date: Day, val nowMillis: Long?) {
    val place get() = alm.place
    val day = alm.day(date.first, date.second, date.third); val limbs = alm.limbs(day); val names = lunarNames(day.month, day.tithi.num)
    val moonrise = alm.moonrise(date.first, date.second, date.third); val moonset = alm.moonset(date.first, date.second, date.third)
    val now = nowMillis?.let(AstroTime::fromEpochMillis)
    /** The tithi running at this moment (also before sunrise, when it still belongs to the day before); on another day the one at sunrise. */
    val tithi: Tithi = if (now != null && now.ut < day.nextSunrise.ut) alm.tithiAt(now) else day.tithi
    fun running(l: List<Limb>): Int = now?.let { t -> l.indexOfFirst { it.holds(t) } } ?: -1
    val choghadiya by lazy { Muhurta.choghadiya(alm.context(day)) }
    val horas by lazy { Muhurta.horas(alm.context(day)) }

    fun month(l: Lang, style: String): String = Content.month(if (style == "amanta") names.amanta else names.purnimanta, l) + if (names.adhik) " (${Content.ui("adhik", l)})" else ""
    /** The day as a message a person can send: plain words and times, nothing about the sender. */
    fun shareText(l: Lang, h24: Boolean): String { val b = date
    fun hm(t: AstroTime) = localHm(place, t, b, l, h24)
        fun chain(list: List<Limb>, name: (Int) -> String) = list.take(2).joinToString(", ") { name(it.idx) + if (it.end.ut < day.nextSunrise.ut) " (" + (if (l == Lang.En) Content.ui("until", l) + " " + hm(it.end) else hm(it.end) + " " + Content.ui("until", l)) + ")" else "" }
        return listOf(Content.fullDate(isoOf(date), l) + ", " + place.name, Content.ui("tithi", l) + ": " + chain(limbs.tithis) { Content.tithi(it, l) }, Content.ui("nakshatra", l) + ": " + chain(limbs.nakshatras) { Content.nakshatra(it, l) },
            Content.ui("sunrise", l) + " " + hm(day.sunrise) + ", " + Content.ui("sunset", l) + " " + hm(day.sunset), Content.ui("rahu", l) + ": " + localSpan(place, day.rahuKaal, b, l, h24)).joinToString("\n") }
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
