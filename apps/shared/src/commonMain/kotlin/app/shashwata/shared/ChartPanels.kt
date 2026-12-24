package app.shashwata.shared

import app.shashwata.engine.*
import kotlin.math.floor
import kotlin.math.roundToLong

/** A table the Workbench shows. [term] opens the explanation (content/terms.json), [method] opens docs/methods/<method>.md. */
data class Panel(val id: String, val term: String, val method: String, val header: List<String>, val rows: List<List<String>>)

fun dms(deg: Double): String { var t = (deg * 3600.0).roundToLong(); val d = t / 3600; t %= 3600; return "%d°%02d′%02d″".fmt(d, t / 60, t % 60) }

/**
 * Every Workbench panel, computed directly from the engine and nothing else, so the panel and the engine cannot disagree.
 * Tests compare these rows to direct engine calls.
 */
class ChartPanels(val chart: Chart, val lang: Lang, private val shad: Shadbala = Shadbala(), /** false when the birth time is not known: then the Moon's sign stands for the lagna and nothing that needs the time is given */ val timeKnown: Boolean = true) {
    /** The sign counted as the first house: the lagna, or the Moon's sign when the time is not known. */
    val firstSign get() = if (timeKnown) chart.lagnaSign else chart[Graha.Moon].sign
    private fun houseOf(g: Graha) = (chart[g].sign - firstSign + 12) % 12 + 1
    private fun rashi(i: Int) = Content.rashi(i, lang)
    private fun gr(g: Graha) = Content.graha(g, lang)
    /** An instant on the clock of the birthplace, written for a person. */
    private fun at(t: AstroTime, time: Boolean = true) = Content.stamp(chart.place.localText(t), lang, time)

    fun planets() = Panel("planets", "graha", "ephemeris", listOf("graha", "sign", "degree", "nakshatra", "pada", "house", "dignity", "motion"),
        (if (timeKnown) listOf(lagnaRow()) else emptyList()) + Graha.entries.map { g ->
            val p = chart[g]; val nak = floor(p.lon / (360.0 / 27)).toInt(); val pada = floor((p.lon % (360.0 / 27)) / (360.0 / 108)).toInt() + 1
            listOf(gr(g), rashi(p.sign), dms(p.degreeInSign), Content.nakshatra(nak, lang), pada.toString(), houseOf(g).toString(), dignityLabel(chart.dignity(g)), listOfNotNull(if (p.retrograde) Content.ui("retro", lang) else null, if (combust(g)) Content.ui("combust", lang) else null).joinToString(", "))
        })
    /** Dignity as a word in the chosen language, from the term entries (dignity_own, dignity_great_friend, ...). */
    fun dignityLabel(d: Dignity): String { val id = "dignity_" + d.name.replace(Regex("([a-z])([A-Z])"), "$1_$2").lowercase(); return Content.terms[id]?.label(lang) ?: d.name }
    private fun lagnaRow() = chart.lagna.let { l -> listOf(Content.ui("lagna_w", lang), rashi(chart.lagnaSign), dms(l - chart.lagnaSign * 30.0), Content.nakshatra(floor(l / (360.0 / 27)).toInt(), lang), (floor((l % (360.0 / 27)) / (360.0 / 108)).toInt() + 1).toString(), "1", "", "") }

    fun varga(n: Int): Panel { val (lag, signs) = Vargas.chart(chart, n)
        return Panel("varga$n", "varga", "vargas", listOf("graha", "sign"), listOf(listOf(Content.ui("lagna", lang), rashi(lag))) + Graha.entries.map { listOf(gr(it), rashi(signs.getValue(it))) }) }

    fun vimshottari(levels: Int = 5): List<DashaPeriod> = Dashas.vimshottari(chart.instant, chart[Graha.Moon].lon, levels)
    fun dashaPanel(at: AstroTime, depth: Int = 3): Panel {
        val tree = vimshottari(5); val run = Dashas.running(tree, at).take(depth)
        return Panel("dasha", "vimshottari", "dashas", listOf("level", "lord", "start", "end"), run.mapIndexed { i, p -> listOf((i + 1).toString(), Content.lord(p.lord, lang), at(p.start), at(p.end)) })
    }
    fun ashtakavarga(): Panel { val r = Ashtakavarga.compute(chart)
        return Panel("ashtakavarga", "ashtakavarga", "ashtakavarga", listOf("graha") + (1..12).map { it.toString() } + listOf("total"),
            Graha.seven.map { g -> val a = r.bhinna.getValue(g); listOf(gr(g)) + a.map { it.toString() } + a.sum().toString() } +
                listOf(listOf(Content.ui("sum_w", lang)) + r.sarva.map { it.toString() } + r.sarva.sum().toString())) }
    fun shadbala(): Panel { val r = shad.compute(chart)
        return Panel("shadbala", "shadbala", "shadbala", listOf("graha", "sthana", "dig", "kala", "cheshta", "naisargika", "drik", "rupas", "needed", "enough"),
            Graha.seven.map { g -> val s = r.getValue(g); listOf(gr(g)) + listOf(s.sthana, s.dig, s.kala, s.cheshta, s.naisargika, s.drik).map { "%.2f".fmt(it) } + "%.2f".fmt(s.rupas) + Shadbala.required.getValue(g).let { n -> listOf("%.1f".fmt(n / 60), Content.ui(if (s.total >= n) "enough" else "less", lang)) } }) }
    fun bhavabala(): Panel { val r = BhavaBala.compute(chart, shad.compute(chart), shad)
        return Panel("bhavabala", "shadbala", "shadbala", listOf("house", "adhipati", "dig", "drishti", "total"), r.mapIndexed { i, b -> listOf((i + 1).toString()) + listOf(b.adhipati, b.dig, b.drishti, b.total).map { "%.2f".fmt(it) } }) }
    fun vimshopaka(weights: Map<Int, Double>): Panel { val r = Vimshopaka.compute(chart, weights)
        return Panel("vimshopaka", "vimshopaka", "vimshopaka", listOf("graha", "points"), Graha.entries.filter { it in r }.map { listOf(gr(it), "%.2f".fmt(r.getValue(it))) }) }
    /** The name of a yoga, with the grahas it is about where the rule says "any planet". */
    fun yogaName(d: YogaDef) = (if (lang == Lang.Hi) d.nameHi else d.nameEn) + Yogas.who(chart, d).let { w -> if (w.isEmpty()) "" else w.joinToString(", ", " (", ")") { gr(it) } }
    fun yogas(): Panel = Panel("yogas", "yoga", "yogas", listOf("yoga", "category"), Yogas.present(chart).map { listOf(yogaName(it.def), Content.ui("yogakind_" + it.def.category, lang)) })
    /** For a report that a client takes home: only names from the classical texts, each with its plain sentence, and none of the names that sound like a verdict. */
    fun yogasPlain(): Panel = Panel("yogas", "yoga", "yogas", listOf("yoga", "means"), Yogas.present(chart).filter { it.def.sourceText != "Later usage" && it.def.id !in NOT_ON_PAPER }.map { listOf(yogaName(it.def), if (lang == Lang.Hi) it.def.plainHi else it.def.plainEn) })
    /** KP has settings of its own: the Krishnamurti ayanamsa and Placidus cusps, whatever is chosen for the other pages. */
    val kpChart by lazy { Chart(chart.instant, chart.place, ChartSettings(Ayanamsa.Krishnamurti, chart.settings.trueNode, HouseSystem.Placidus)) }
    fun kp(): Panel = Panel("kp", "kp", "kp", listOf("graha", "star", "sub", "subsub", "signifies"),
        Graha.entries.map { g -> val l = Kp.lords(kpChart[g].lon); listOf(gr(g), gr(l.star), gr(l.sub), gr(l.subSub), Kp.planetSignifies(kpChart, g).joinToString(", ")) })
    fun kpCusps(): Panel = Panel("kpcusps", "kp", "kp", listOf("house", "sign", "degree", "star", "sub", "subsub"),
        kpChart.houses.cusps.mapIndexed { i, c -> val l = Kp.lords(c); val s = floor(c / 30).toInt(); listOf((i + 1).toString(), rashi(s), dms(c - s * 30), gr(l.star), gr(l.sub), gr(l.subSub)) })
    fun kpHouses(): Panel = Panel("kphouses", "kp", "kp", listOf("house", "sig_a", "sig_b", "sig_c", "sig_d"),
        (1..12).map { h -> val m = Kp.houseSignificators(kpChart, h); listOf(h.toString()) + listOf("A", "B", "C", "D").map { k -> m[k].orEmpty().joinToString(", ") { short(it) }.ifEmpty { "–" } } })
    /** Within these many degrees of the Sun a graha is counted as combust (Surya Siddhanta limits; the smaller one when retrograde). */
    fun combust(g: Graha): Boolean { val p = chart[g]; val limit = when (g) { Graha.Moon -> 12.0; Graha.Mars -> 17.0; Graha.Mercury -> if (p.retrograde) 12.0 else 14.0; Graha.Jupiter -> 11.0; Graha.Venus -> if (p.retrograde) 8.0 else 10.0; Graha.Saturn -> 15.0; else -> return false }
        val d = kotlin.math.abs(p.lon - chart[Graha.Sun].lon) % 360; return minOf(d, 360 - d) < limit }
    /** The seven chara karakas: the grahas from the Sun to Saturn in the order of the degrees they have gone in their sign. */
    fun karakas(): Panel = Panel("karakas", "karaka", "karakas", listOf("karaka", "graha", "degree"), Graha.seven.sortedByDescending { chart[it].degreeInSign }.mapIndexed { i, g -> listOf(Content.ui("karaka_${i + 1}", lang), gr(g), dms(chart[g].degreeInSign)) })
    /** Bhava chalit: the house each graha stands in when the houses are cut at the middle points between the cusps (Sripati), beside the house by sign. */
    fun chalit(): Panel { val c = Chart(chart.instant, chart.place, chart.settings.copy(houseSystem = HouseSystem.Sripati)); val k = c.houses.cusps; val mids = List(12) { i -> val a = k[(i + 11) % 12]; val span = ((k[i] - a) % 360 + 360) % 360; (a + span / 2) % 360 }
        return Panel("chalit", "bhava_chalit", "houses", listOf("graha", "house", "chalit_house"), Graha.entries.map { g -> val l = chart[g].lon; val h = (0 until 12).first { i -> val a = mids[i]; val span = ((mids[(i + 1) % 12] - a) % 360 + 360) % 360; ((l - a) % 360 + 360) % 360 < span } + 1; listOf(gr(g), houseOf(g).toString(), h.toString()) }) }
    fun lalKitab(): Panel = Panel("lalkitab", "lalkitab", "lal-kitab", listOf("house", "grahas"), LalKitab.layout(chart).map { (h, gs) -> listOf(h.toString(), gs.joinToString(", ") { gr(it) }) })
    /** The same layout for drawing: house 1 to 12 (as index 0 to 11) to the short labels of the grahas in it. */
    fun lalKitabOccupants(): Map<Int, List<String>> = LalKitab.layout(chart).entries.associate { (h, gs) -> h - 1 to gs.map { short(it) } }
    fun mangal(): Panel { val m = Matching.mangalDosha(chart); val why = mangalReasons(m, lang, timeKnown)
        return Panel("mangal", "mangal", "matching", listOf("from", "present"), (if (timeKnown) listOf(listOf(Content.ui("lagna", lang), yesNo(m.fromLagna))) else emptyList()) +
            listOf(listOf(gr(Graha.Moon), yesNo(m.fromMoon)), listOf(gr(Graha.Venus), yesNo(m.fromVenus))) + why.map { listOf(Content.ui("mangal_cancel", lang), it) }) }
    private fun yesNo(b: Boolean) = Content.ui(if (b) "yes" else "no", lang)
    fun sadeSati(from: AstroTime, to: AstroTime): Panel = Panel("sadesati", "sade_sati", "sade-sati", listOf("phase", "from", "to"),
        SadeSati.windows(chart[Graha.Moon].sign, from, to).map { listOf(Content.ui("phase_" + it.phase.name.lowercase(), lang), at(it.from, false), at(it.to, false)) })
    /** Every table there is for this birth. Without the time: only those that hang on neither the lagna nor the hour. */
    fun all(now: AstroTime): List<Panel> = if (!timeKnown) listOf(planets(), dashaPanel(now, 1), karakas(), mangal()) else listOf(planets(), varga(9), dashaPanel(now), ashtakavarga(), shadbala(), bhavabala(), yogas(), kp(), kpCusps(), kpHouses(), karakas(), chalit(), lalKitab(), mangal())
    /** What was left of the first mahadasha at birth, in years, months and days of the dasha year. */
    private fun dashaLeft(): String { val j = Vimshottari.janma(chart[Graha.Moon].lon); val y = floor(j.balanceYears).toInt(); val m = floor((j.balanceYears - y) * 12).toInt(); val d = floor(((j.balanceYears - y) * 12 - m) * Vimshottari.YEAR_DAYS / 12).toInt()
        return Content.lord(j.lord, lang) + ", " + listOf(y to "n_years", m to "n_months", d to "n_days_left").filter { it.first > 0 }.joinToString(" ") { (n, k) -> Content.ui(k, lang).replace("{n}", n.toString()) } }
    /** The panchang of the birth: weekday, tithi, nakshatra, yoga and karana at that moment. */
    fun birthDay(): Panel { val p = Panchang(); val t = chart.instant; val day = runCatching { DayContext(t, chart.place, p) }.getOrNull(); val n = p.nakshatraAt(t)
    fun r(k: String, v: String) = listOf(Content.ui(k, lang), v)
        return Panel("birthday", "panchang", "panchang", listOf("limb", "value"), listOfNotNull(day?.let { r("vara", Content.vara(it.weekday, lang)) }, r("tithi", Content.tithi(p.tithiAt(t).num, lang)), r("nakshatra", Content.nakshatra(n.idx, lang) + if (timeKnown) " · " + Content.ui("b_pada", lang) + " " + n.pada else ""),
            r("moon_sign", rashi(chart[Graha.Moon].sign)), if (timeKnown) r("yoga", Content.yogaName(p.yogaAt(t).idx, lang)) else null, if (timeKnown) r("karana", Content.karana(p.karanaAt(t).idx, lang)) else null, if (timeKnown) r("dasha_left", dashaLeft()) else null)) }
    /** The nine mahadashas of a life, and the antardashas of the one running [now]. */
    fun mahadashas(): Panel = Panel("mahadashas", "vimshottari", "dashas", listOf("lord", "start", "end"), vimshottari(1).map { listOf(Content.lord(it.lord, lang), at(it.start, false), at(it.end, false)) })
    fun antardashas(now: AstroTime): Panel { val m = vimshottari(2).firstOrNull { now.ut >= it.start.ut && now.ut < it.end.ut }; return Panel("antardashas", "vimshottari", "dashas", listOf("lord", "start", "end"), m?.sub.orEmpty().map { listOf(Content.lord(m!!.lord, lang) + " / " + Content.lord(it.lord, lang), at(it.start, false), at(it.end, false)) }) }
    fun dasha(system: String, levels: Int): List<DashaPeriod> = when (system) { "yogini" -> Dashas.yogini(chart.instant, chart[Graha.Moon].lon, minOf(levels, 3)); "ashtottari" -> Dashas.ashtottari(chart.instant, chart[Graha.Moon].lon, minOf(levels, 3)); else -> vimshottari(levels) }

    /** Grahas per sign for drawing a chart in D1 or any varga (labels short, e.g. "Su", "Mo"). */
    fun occupants(varga: Int = 1, marks: Boolean = false, degrees: Boolean = false): Pair<Int, Map<Int, List<String>>> {
        val (lag, signs) = if (varga == 1) firstSign to Graha.entries.associateWith { chart[it].sign } else Vargas.chart(chart, varga)
        val m = LinkedHashMap<Int, MutableList<String>>()
        Graha.entries.forEach { g -> val p = chart[g]; m.getOrPut(signs.getValue(g)) { mutableListOf() } += short(g) + (if (marks && p.retrograde && g != Graha.Rahu && g != Graha.Ketu) (if (lang == Lang.Hi) "(व)" else "(R)") else "") + (if (degrees && varga == 1) " " + p.degreeInSign.toInt() + "°" else "") }
        return lag to m
    }
    /** The label inside a chart. Hindi has its own settled short forms; Bengali and Odia keep the Latin ones until a native speaker gives theirs. */
    private fun short(g: Graha) = if (lang == Lang.Hi) when (g) { Graha.Sun -> "सू"; Graha.Moon -> "चं"; Graha.Mars -> "मं"; Graha.Mercury -> "बु"; Graha.Jupiter -> "गु"; Graha.Venus -> "शु"; Graha.Saturn -> "श"; Graha.Rahu -> "रा"; Graha.Ketu -> "के" }
        else when (g) { Graha.Sun -> "Su"; Graha.Moon -> "Mo"; Graha.Mars -> "Ma"; Graha.Mercury -> "Me"; Graha.Jupiter -> "Ju"; Graha.Venus -> "Ve"; Graha.Saturn -> "Sa"; Graha.Rahu -> "Ra"; Graha.Ketu -> "Ke" }
    companion object {
        /** Yogas whose very name reads as a verdict on a person. They stay on the astrologer's screen and off the paper a client takes home. */
        val NOT_ON_PAPER = setOf("dainya", "daridra_11", "papa_kartari", "debilitated_many", "kemadruma", "shakata", "sarpa_dala", "chandra_grahana_ketu", "lagna_lord_dusthana", "sula", "pasa")
        fun lagnaMark(l: Lang) = if (l == Lang.Hi) "ल" else "As"
        /** Why Mangal dosha is counted as cancelled, in the reader's language. */
        fun mangalReasons(m: Matching.MangalDosha, l: Lang, timeKnown: Boolean = true): List<String> = m.cancellations.filter { timeKnown || !it.startsWith("Mars is in a sign") }.map { Content.ui(when { it.startsWith("Mars is in its own") -> "mc_own"; it.startsWith("Mars is in a sign") -> "mc_listed"; it.startsWith("Jupiter is in") -> "mc_with"; else -> "mc_aspect" }, l) }
        /** One plain line about a person: none, or from which counts, and whether a rule cancels it. Without the birth time the lagna is not counted. */
        fun mangalLine(m: Matching.MangalDosha, l: Lang, timeKnown: Boolean = true): String { val from = listOfNotNull(if (m.fromLagna && timeKnown) "mf_lagna" else null, if (m.fromMoon) "mf_moon" else null, if (m.fromVenus) "mf_venus" else null).map { Content.ui(it, l) }
            if (from.isEmpty()) return Content.ui("mangal_none", l); val n = if (from.size == 1) from[0] else from.dropLast(1).joinToString(", ") + " " + Content.ui("and", l) + " " + from.last()
            return Content.ui(if (mangalReasons(m, l, timeKnown).isEmpty()) "mangal_there" else "mangal_cancelled", l).replace("{n}", n) }
        /** Sade Sati or Dhaiya now, or the next one, as a sentence that cannot be taken for the other. */
        fun sadeSatiLine(w: SadeSati.Window?, nowMillis: Long, place: Place, l: Lang): String { if (w == null) return Content.ui("ss_none", l); val ph = Content.ui("phase_" + w.phase.name.lowercase(), l); val n = if (w.phase == SadeSati.Phase.Fourth || w.phase == SadeSati.Phase.Eighth) ph else Content.ui("panel_sadesati", l) + ", " + ph
            val now = w.from.epochMillis <= nowMillis + 1000; return Content.ui(if (now) "ss_now" else "ss_next", l).replace("{n}", n).replace("{d}", Content.stamp(place.localText(if (now) w.to else w.from), l, false)) }
        /** A chart spoken house by house, for people who hear the screen. */
        fun spoken(lagnaSign: Int, occupants: Map<Int, List<String>>, l: Lang) = (0 until 12).joinToString(". ") { h -> val s = (lagnaSign + h) % 12; Content.ui("house", l) + " ${h + 1}, " + Content.rashi(s, l) + (occupants[s]?.takeIf { it.isNotEmpty() }?.joinToString(", ", ": ") ?: "") }
    }
}
