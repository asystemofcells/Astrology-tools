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

object TransitView {
    /** Where the grahas are at [millis], drawn against the natal lagna: sign index to short labels. */
    fun occupants(natal: Chart, millis: Long, s: WorkbenchSettings, lang: Lang = Lang.En): Pair<Int, Map<Int, List<String>>> {
        val t = Chart(AstroTime.fromEpochMillis(millis), natal.place, s.chartSettings())
        val (_, occ) = ChartPanels(t, lang).occupants(); return natal.lagnaSign to occ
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
    class Result(val ashtakoot: Matching.Ashtakoot, val dashakoot: List<Matching.Porutham>, val boyMangal: Matching.MangalDosha, val girlMangal: Matching.MangalDosha)
    fun compute(boy: Chart, girl: Chart) = Result(Matching.ashtakoot(Matching.Person(boy[Graha.Moon].lon), Matching.Person(girl[Graha.Moon].lon)),
        Matching.dashakoot(Matching.Person(boy[Graha.Moon].lon), Matching.Person(girl[Graha.Moon].lon)), Matching.mangalDosha(boy), Matching.mangalDosha(girl))
}

object MuhurtaView {
    class Day(val choghadiya: List<Muhurta.Slot>, val horas: List<Muhurta.HoraSlot>, val panchang: PanchangDay, val tara: Muhurta.Tara?, val chandrabala: Boolean?)
    fun day(place: Place, y: Int, m: Int, d: Int, natal: Chart? = null, panchang: Panchang = Panchang()): Day {
        val p = panchang.compute(y, m, d, place); val ctx = DayContext(p.sunrise.addDays(0.001), place, panchang)
        return Day(Muhurta.choghadiya(ctx), Muhurta.horas(ctx), p,
            natal?.let { Muhurta.tarabala(Vimshottari.janma(it[Graha.Moon].lon).nakshatra, p.nakshatra.idx) },
            natal?.let { Muhurta.chandrabala(it[Graha.Moon].sign, p.moonRashi) })
    }
}

/** The method pages (the docs/methods folder) as bundled with the app. */
object MethodDocs {
    fun load(slug: String): String? = MethodDocs::class.java.getResourceAsStream("/methods/$slug.md")?.readBytes()?.toString(Charsets.UTF_8)
    fun slugs(): List<String> = listOf("ephemeris", "ayanamsa", "time", "houses", "panchang", "vargas", "dashas", "vimshottari", "ashtakavarga", "shadbala", "vimshopaka", "yogas", "kp", "matching", "sade-sati", "lal-kitab", "muhurta", "festivals", "tithi-anniversary", "chart-format", "chart-styles")
}
