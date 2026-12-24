package app.shashwata.shared

import app.shashwata.engine.*

/** The calculation choices the Workbench lets a person change. Defaults are the Drik-compatible ones: Lahiri, mean node, whole-sign houses. */
data class WorkbenchSettings(val ayanamsa: String = "lahiri", val trueNode: Boolean = false, val houseSystem: String = "WholeSign") {
    fun chartSettings() = ChartSettings(Ayanamsa.byId(ayanamsa), trueNode, HouseSystem.entries.firstOrNull { it.name == houseSystem } ?: HouseSystem.WholeSign)
    companion object { fun from(s: Settings) = WorkbenchSettings(s.ayanamsa, s.trueNode, s.houseSystem)
        val AYANAMSAS = listOf("lahiri", "raman", "krishnamurti", "true_chitrapaksha") }
}

fun ChartRecord.instant(): ResolvedLocalTime = LocalTime.resolve(tz, y, m, d, hh, mm, ss)
fun ChartRecord.place() = Place(placeName, lat, lon, tz)
fun ChartRecord.chart(s: WorkbenchSettings = WorkbenchSettings()) = Chart(instant().instant, place(), s.chartSettings())
fun ChartRecord.panels(s: WorkbenchSettings, lang: Lang) = ChartPanels(chart(s), lang, timeKnown = timeKnown)
/** The birth as one line: "17 May 1990, 06:30 (about, 15 min) · Indore". */
fun ChartRecord.line(l: Lang, h24: Boolean = true) = Content.longDate(y, m, d, l) + ", " + (when (time) { "unknown" -> Content.ui("time_not_known", l); "about" -> hhmm(hh * 60 + mm, h24) + " (" + Content.ui("time_about", l) + ", ±\u00A0$give)"; else -> hhmm(hh * 60 + mm, h24) + if (ss > 0) ":%02d".fmt(ss) else "" }) + " · " + placeIn(l)
/** The place in the reader's language when it is one of the listed cities; a typed place stays as it was typed. */
private fun ChartRecord.placeIn(l: Lang) = if (l == Lang.En) placeName else Content.cities.firstOrNull { it.lat == lat && it.lon == lon && it.name == placeName }?.label(l) ?: placeName
/** The signs the lagna may stand in when the time is only known to within [give] minutes. */
fun ChartRecord.lagnaRange(s: WorkbenchSettings): List<Int> { val t = instant().instant; return listOf(-give, 0, give).map { Chart(t.addDays(it / 1440.0), place(), s.chartSettings()).lagnaSign }.distinct() }
/** The calculation choices in words, for the foot of a chart and a report. */
fun WorkbenchSettings.line(l: Lang) = listOf((Content.terms[ayanamsa] ?: Content.terms[ayanamsa + "_ayanamsa"])?.label(l) ?: ayanamsa, Content.ui(if (trueNode) "true_node_l" else "mean_node_l", l), Content.ui("hs_" + houseSystem.lowercase(), l)).joinToString(" · ")

object TransitView {
    /** Where the grahas are at [millis], drawn against the natal lagna: sign index to short labels. */
    fun occupants(natal: Chart, millis: Long, s: WorkbenchSettings, lang: Lang = Lang.En): Pair<Int, Map<Int, List<String>>> {
        val t = Chart(AstroTime.fromEpochMillis(millis), natal.place, s.chartSettings())
        val (_, occ) = ChartPanels(t, lang).occupants(1, marks = true); return natal.lagnaSign to occ
    }
    /** Transit rows: each graha now, its sign, and the house it occupies counted from the natal lagna and from the natal Moon. */
    fun rows(natal: Chart, millis: Long, s: WorkbenchSettings, lang: Lang): List<List<String>> {
        val t = Chart(AstroTime.fromEpochMillis(millis), natal.place, s.chartSettings()); val moon = natal[Graha.Moon].sign
        return Graha.entries.map { g -> val sg = t[g].sign
            listOf(Content.graha(g, lang), Content.rashi(sg, lang), dms(t[g].degreeInSign), (((sg - natal.lagnaSign + 12) % 12) + 1).toString(), (((sg - moon + 12) % 12) + 1).toString()) }
    }
}

object MatchingView {
    /** The name of a koota or a porutham in the chosen language, from the term entries (koota_gana, porutham_dina, ...). */
    fun koota(name: String, lang: Lang) = Content.terms["koota_" + name.lowercase().replace(' ', '_')]?.label(lang) ?: name
    fun porutham(name: String, lang: Lang) = Content.terms["porutham_" + name.lowercase().replace(' ', '_')]?.label(lang) ?: name
    /** Each koota with its score and, where points are lost and a tradition allows an exception, a line that says so. The number itself is never changed. */
    fun rows(r: Result, lang: Lang) = r.ashtakoot.koota.map { listOf(koota(it.name, lang), "%.1f".fmt(it.score), "%.0f".fmt(it.max), if (it.score < it.max) exception(it.name, r, lang) else "") }
    private fun exception(k: String, r: Result, lang: Lang): String { val lords = Rules.signLord; val a = r.boyMoon; val b = r.girlMoon; val sa = (a / 30).toInt(); val sb = (b / 30).toInt(); val na = (a / (360.0 / 27)).toInt(); val nb = (b / (360.0 / 27)).toInt()
        return if (k.startsWith("Bhakoot") && (lords[sa] == lords[sb])) Content.ui("ex_lord", lang) else if (k.startsWith("Nadi") && sa == sb && na != nb) Content.ui("ex_rashi", lang) else if (k.startsWith("Nadi") && na == nb && sa != sb) Content.ui("ex_star", lang) else "" }
    class Result(val boyMoon: Double, val girlMoon: Double, val ashtakoot: Matching.Ashtakoot, val dashakoot: List<Matching.Porutham>, val boyMangal: Matching.MangalDosha, val girlMangal: Matching.MangalDosha)
    fun compute(boy: Chart, girl: Chart) = Result(boy[Graha.Moon].lon, girl[Graha.Moon].lon, Matching.ashtakoot(Matching.Person(boy[Graha.Moon].lon), Matching.Person(girl[Graha.Moon].lon)),
        Matching.dashakoot(Matching.Person(boy[Graha.Moon].lon), Matching.Person(girl[Graha.Moon].lon)), Matching.mangalDosha(boy), Matching.mangalDosha(girl))
}

object MuhurtaView {
    /** Tara and Chandra bala belong to the star and the sign of the moment, so [taras] and [moons] list each with the time it holds. */
    class Day(val choghadiya: List<Muhurta.Slot>, val horas: List<Muhurta.HoraSlot>, val panchang: PanchangDay, val tara: Muhurta.Tara?, val chandrabala: Boolean?, val limbs: DayLimbs, val taras: List<Pair<Limb, Muhurta.Tara>>, val moons: List<Pair<Limb, Boolean>>, val lagnas: List<Limb>)
    fun day(place: Place, y: Int, m: Int, d: Int, natal: Chart? = null, panchang: Panchang = Panchang()): Day {
        val p = panchang.compute(y, m, d, place); val ctx = DayContext(p.sunrise.addDays(0.001), place, panchang); val limbs = panchang.limbs(p)
        return Day(Muhurta.choghadiya(ctx), Muhurta.horas(ctx), p,
            natal?.let { Muhurta.tarabala(Vimshottari.janma(it[Graha.Moon].lon).nakshatra, p.nakshatra.idx) },
            natal?.let { Muhurta.chandrabala(it[Graha.Moon].sign, p.moonRashi) }, limbs, natal?.let { n -> val b = Vimshottari.janma(n[Graha.Moon].lon).nakshatra; limbs.nakshatras.map { it to Muhurta.tarabala(b, it.idx) } } ?: emptyList(),
            natal?.let { n -> limbs.moonSigns.map { it to Muhurta.chandrabala(n[Graha.Moon].sign, it.idx) } } ?: emptyList(), lagnas(place, p.sunrise, p.nextSunrise))
    }
    /** The rising signs from one sunrise to the next, each with its times. */
    fun lagnas(place: Place, from: AstroTime, to: AstroTime, a: Ayanamsa = Ayanamsa.Lahiri): List<Limb> { fun sign(t: AstroTime) = (Houses.sidereal(HouseSystem.Equal, t, place.lat, place.lon, a).ascendant / 30).toInt() % 12
        val out = ArrayList<Limb>(); var t = from; var start = from; var s = sign(t); while (t.ut < to.ut) { val n = t.addDays(10.0 / 1440); val x = sign(n); if (x != s) { val b = Solve.bisect(t, n, 5.0) { if (sign(it) == s) -1.0 else 1.0 }; out += Limb(s, start, b); start = b; s = x }; t = n }
        out += Limb(s, start, to); return out }

    /** What a day must have to be listed. [marriage] and the like are left to the astrologer: these are only the general conditions, each of them shown. */
    data class Wish(val noRikta: Boolean = true, val noBhadra: Boolean = true, val tara: Boolean = true, val chandra: Boolean = true, val waxing: Boolean = false, /** the Sun in Dhanu or Meena, when many families hold no wedding and enter no new house */ val noKharmas: Boolean = true, val noAdhik: Boolean = true, val nakshatras: Set<Int> = emptySet(), val weekdays: Set<Int> = emptySet())
    fun kharmas(p: PanchangDay) = p.sunRashi == 8 || p.sunRashi == 11
    /** A day that fits, with the reasons, the limb it was judged by standing at sunrise. */
    class Found(val date: Triple<Int, Int, Int>, val weekday: Int, val tithi: Int, val nakshatra: Int, val nakshatraEnds: AstroTime, val tara: Muhurta.Tara?, val bhadra: List<Window>)
    fun find(place: Place, from: Triple<Int, Int, Int>, days: Int, wish: Wish, natal: Chart?, panchang: Panchang = Panchang()): List<Found> { val birth = natal?.let { Vimshottari.janma(it[Graha.Moon].lon).nakshatra }; val moon = natal?.get(Graha.Moon)?.sign
        return (0 until days).mapNotNull { k -> val (y, m, d) = plusDays(from, k); val p = panchang.compute(y, m, d, place); val inP = p.tithi.inPaksha; val limbs = panchang.limbs(p); val bhadra = limbs.bhadra; val tara = birth?.let { Muhurta.tarabala(it, p.nakshatra.idx) }
            val ok = (!wish.noRikta || (inP !in listOf(4, 9, 14) && p.tithi.num != 30)) && (!wish.noBhadra || bhadra.none { it.start.ut < p.sunset.ut }) && (!wish.tara || tara == null || (tara.favourable && tara.name != "Janma")) && (!wish.chandra || moon == null || Muhurta.chandrabala(moon, p.moonRashi)) &&
                (!wish.waxing || p.tithi.num <= 15) && (!wish.noKharmas || !kharmas(p)) && (!wish.noAdhik || !p.month.adhik) && (wish.nakshatras.isEmpty() || p.nakshatra.idx in wish.nakshatras) && (wish.weekdays.isEmpty() || p.weekday in wish.weekdays)
            if (ok) Found(Triple(y, m, d), p.weekday, p.tithi.num, p.nakshatra.idx, p.nakshatra.end, tara, bhadra) else null } }
}

/** The method pages (the docs/methods folder) as bundled with the app. */
object MethodDocs {
    fun load(slug: String): String? = Bundled.text("methods/$slug.md")
    fun slugs(): List<String> = listOf("ephemeris", "ayanamsa", "time", "houses", "panchang", "vargas", "dashas", "vimshottari", "ashtakavarga", "shadbala", "vimshopaka", "yogas", "kp", "matching", "sade-sati", "lal-kitab", "karakas", "muhurta", "festivals", "tithi-anniversary", "chart-format", "chart-styles")
}
