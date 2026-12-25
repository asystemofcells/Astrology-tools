package app.shashwata.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*
import app.shashwata.shared.ChartLayout.Style

/**
 * A table whose columns are as wide as their words need. Each cell is spoken with the name of its column. On a narrow screen a wide table is pushed
 * sideways while its first column stays, instead of squeezing words. A column with nothing in it is left out.
 */
@Composable fun PanelTable(p0: Panel, lang: Lang = LocalLang.current) { val c = Shashwata.colors; val p = remember(p0) { val keep = p0.header.indices.filter { i -> i == 0 || p0.rows.any { it.getOrElse(i) { "" }.isNotBlank() } }; if (keep.size == p0.header.size) p0 else p0.copy(header = keep.map { p0.header[it] }, rows = p0.rows.map { r -> keep.map { r.getOrElse(it) { "" } } }) }
    val heads = remember(p, lang) { Report.heads(p, lang) }; val n = p.header.size; val style = if (n > 6) Type.small else Type.bodyText; val label = Type.label; val measure = androidx.compose.ui.text.rememberTextMeasurer(200); val density = androidx.compose.ui.platform.LocalDensity.current
    // least: the longest word of the column; want: its longest text on one line, to a limit
    val (least, want) = remember(p, heads, density, style) { fun w(t: String, st: androidx.compose.ui.text.TextStyle) = if (t.isBlank()) 0f else with(density) { measure.measure(t, st, maxLines = 1, softWrap = false).size.width.toDp().value }
        val cells = (0 until n).map { i -> p.rows.map { it.getOrElse(i) { "" } }.distinct() }
        (0 until n).map { i -> maxOf(cells[i].flatMap { it.split(' ') }.distinct().maxOfOrNull { w(it, style) } ?: 0f, heads[i].split(' ').maxOf { w(it, label) }) + 14 } to (0 until n).map { i -> minOf(maxOf(cells[i].maxOfOrNull { w(it, style) } ?: 0f, w(heads[i], label)) + 14, 420f) } }
    @Composable fun cell(i: Int, t: String, wide: Float) = Box(Modifier.width(wide.dp).padding(end = 10.dp).clearAndSetSemantics { contentDescription = heads[i] + ": " + t }) { Text(t, style = style, color = c.text) }
    BoxWithConstraints(Modifier.fillMaxWidth()) { val room = maxWidth.value; val sum = least.sum(); val push = room < sum; val extra = (0 until n).map { (want[it] - least[it]).coerceAtLeast(0f) }; val spare = (room - sum).coerceAtLeast(0f); val need = extra.sum()
        val widths = if (push) (0 until n).map { least[it] + minOf(extra[it], 40f) } else (0 until n).map { least[it] + if (need <= spare) extra[it] + minOf((spare - need) / n, 72f) else spare * extra[it] / need }
        // rows are measured once, as one row, so the column that stays and the part that moves keep the same heights
        val side = rememberScrollState()
        Column(Modifier.fillMaxWidth()) {
            @Composable fun line(tall: Boolean, content: @Composable (Int) -> Unit) = Row(Modifier.fillMaxWidth().heightIn(min = if (tall) 36.dp else 0.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { if (push) { content(0); Row(Modifier.weight(1f).horizontalScroll(side), verticalAlignment = Alignment.CenterVertically) { for (i in 1 until n) content(i) } } else for (i in 0 until n) content(i) }
            line(false) { i -> Box(Modifier.width(widths[i].dp).padding(end = 10.dp)) { Label(heads[i]) } }; Rule()
            p.rows.forEach { r -> line(true) { i -> cell(i, r.getOrElse(i) { "" }, widths[i]) }; Rule() }
        } }
}
@Composable fun panelTitle(id: String) = ui("panel_$id")
@Composable fun PanelBlock(p: Panel, modifier: Modifier = Modifier) = Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) { Heading(panelTitle(p.id), p.term, p.method, small = true); PanelTable(p); RulesNote(p.id) }
/** A heading with the two controls every calculation has: what it means, and how it is worked out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Heading(title: String, term: String, method: String?, small: Boolean = false) { val explain = LocalExplain.current; val how = LocalMethod.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { if (small) H2(title) else H1(title, plain = true) }; QuietButton(ui("explain"), { explain(term) }); if (method != null) QuietButton(ui("method"), { how(method) }) } }
/** The one place that says a table's rules still need checking against a printed source. */
@Composable fun RulesNote(panel: String) { if (!Content.rulesChecked(panel)) Small(ui("rules_pending")) }

/** A place typed as coordinates, or null when it cannot be one. Accepts 22.7196, 22N43 and 22°43′; a zone name or an offset such as +04:51 for births before standard time. */
data class ExactPlace(val name: String, val lat: Double, val lon: Double, val tz: String)
fun degreesFrom(s: String): Double? { val t = s.trim().uppercase().replace(',', '.'); t.toDoubleOrNull()?.let { return it }
    val sign = if (t.any { it == 'S' || it == 'W' } || t.startsWith("-")) -1 else 1; val n = Regex("\\d+(?:\\.\\d+)?").findAll(t).map { it.value.toDouble() }.toList(); if (n.isEmpty() || n.size > 3 || n.drop(1).any { it >= 60 } || t.any { it.isLetter() && it !in "NSEW" }) return null
    return sign * n.foldIndexed(0.0) { i, a, v -> a + v / (if (i == 0) 1.0 else if (i == 1) 60.0 else 3600.0) } }
fun placeFrom(name: String, lat: String, lon: String, tz: String): ExactPlace? { val a = degreesFrom(lat) ?: return null; val o = degreesFrom(lon) ?: return null; val z = tz.trim()
    if (!ChartFormat.validPlace(a, o) || z.isEmpty() || !ChartFormat.validZone(z)) return null
    return ExactPlace(name.trim().ifEmpty { "%.4f, %.4f".fmt(a, o) }, a, o, z) }

/** The people whose charts are kept: search at the top, the last opened first. */
@Composable fun Clients(s: WbState, host: Host, say: (String) -> Unit) { val lang = s.lang; val h24 = LocalClock24.current; var q by rememberSaveable { mutableStateOf("") }; var by by rememberSaveable { mutableStateOf("recent") }
    val groups = s.charts.map { it.group }.filter { it.isNotBlank() }.distinct().sorted()
    val shown = remember(s.charts, q, by) { val n = Search.normalise(q); s.charts.filter { c -> n.isEmpty() || listOf(c.name, c.placeName, c.notes, c.group).any { Search.normalise(it).contains(n) } }.filter { by == "recent" || by == "name" || it.group == by.drop(2) }.let { l -> if (by == "recent") l.sortedByDescending { it.opened } else l.sortedBy { it.name.lowercase() } } }
    Page(wide = 960) {
        Row(verticalAlignment = Alignment.CenterVertically) { H1(ui("clients"), Modifier.weight(1f)); AccentButton(ui("new_client"), { s.editing = null; s.page = "new" }) }
        val prashna = ui("prashna"); QuietButton(ui("prashna_now"), { val c = Content.city(s.settings.placeId); val t = AstroTime.fromEpochMillis(nowMillis()); val pl = c.place(); val (y, m, d) = pl.civilDate(t); val min = (t.epochMillis / 60000 + pl.offsetMinutes(t)).mod(1440L).toInt()
            val r = ChartRecord(newId(), prashna + " " + Content.shortDate(m, d, lang) + " " + hhmm(min, h24), y, m, d, min / 60, min % 60, ((t.epochMillis / 1000).mod(60L)).toInt(), c.name, c.lat, c.lon, c.tz, group = prashna, time = "exact"); if (s.save(r)) s.open(r) })
        if (s.charts.isEmpty()) { Body(ui("first_chart")); QuietButton(ui("sample"), { s.save(ChartRecord(newId(), "Example", 1990, 5, 17, 6, 30, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata")); s.charts.firstOrNull()?.let(s::open) }) }
        else { Field(ui("find_client"), q, { q = it }, Modifier.fillMaxWidth()); Choice(listOf("recent" to ui("recent"), "name" to ui("by_name")) + groups.map { "g:$it" to it }, by, { by = it }) }
        Column { shown.forEach { c -> OpenRow(c.name, c.line(lang, h24) + if (c.group.isBlank()) "" else " · " + c.group) { s.open(c) } } }
        if (q.isNotBlank() && shown.isEmpty()) Body(ui("no_results"))
        if (s.charts.isNotEmpty()) Small(ui("n_clients").replace("{n}", s.charts.size.toString())); BackupRow(s, host, say)
    }
}

/** A new client, or a change to one. How sure the birth time is has to be said, because the lagna and all that follows hang on it. */
@Composable fun EditChart(s: WbState, old: ChartRecord?, say: (String) -> Unit) { val lang = s.lang; val failed = ui("save_failed"); val known = old == null || old.timeKnown; var removing by remember { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf(old?.name ?: "") }; var group by rememberSaveable { mutableStateOf(old?.group ?: "") }; var notes by rememberSaveable { mutableStateOf(old?.notes ?: "") }
    val at = rememberDateInput(old?.d?.toString() ?: "", old?.m?.toString() ?: "", old?.y?.toString() ?: "", if (known) old?.hh?.toString() ?: "" else "", if (known) old?.let { "%02d".fmt(it.mm) } ?: "" else ""); LaunchedEffect(Unit) { if (known && old != null && old.ss > 0 && at.ss.isEmpty()) at.ss = old.ss.toString() }
    var sure by rememberSaveable { mutableStateOf(old?.time ?: "") }; var give by rememberSaveable { mutableStateOf(old?.give?.takeIf { it > 0 } ?: 15) }; var tried by rememberSaveable { mutableStateOf(false) }
    val listed = remember(old) { old?.let { o -> Content.cities.firstOrNull { it.lat == o.lat && it.lon == o.lon && it.tz == o.tz } } }
    var place by rememberSaveable { mutableStateOf(listed?.id ?: s.settings.placeId) }; var exact by rememberSaveable { mutableStateOf(old != null && listed == null) }
    var pn by rememberSaveable { mutableStateOf(old?.placeName ?: "") }; var lat by rememberSaveable { mutableStateOf(old?.lat?.toString() ?: "") }; var lon by rememberSaveable { mutableStateOf(old?.lon?.toString() ?: "") }; var tz by rememberSaveable { mutableStateOf(old?.tz ?: "Asia/Kolkata") }
    val d = at.date(); val t = at.time(); val sec = at.seconds(); val city = Content.city(place); val where = if (exact) placeFrom(pn, lat, lon, tz) else ExactPlace(city.name, city.lat, city.lon, city.tz)
    val timeOk = sure == "unknown" || (sure.isNotEmpty() && t != null && sec != null)
    val made = if (d == null || where == null || !timeOk) null else ChartRecord(old?.id ?: "", name.trim(), d.first, d.second, d.third, if (sure == "unknown") 12 else t!!.first, if (sure == "unknown") 0 else t!!.second, if (sure == "unknown") 0 else sec!!, where.name, where.lat, where.lon, where.tz, notes, group.trim(), sure, if (sure == "about") give else 0, old?.opened ?: 0)
    val live = computed(made?.copy(name = "", notes = "", group = ""), s.wb) { listOf(made?.takeIf { it.timeKnown }?.let { m -> runCatching { val c = m.chart(s.wb); Triple(c.lagna, if (m.time == "about") m.lagnaRange(s.wb) else listOf(c.lagnaSign), m.instant().status) }.getOrNull() }) }?.first()
    Page(wide = 640) {
        H1(ui(if (old == null) "new_client" else "edit")); Column { Field(ui("name"), name, { name = it }, Modifier.fillMaxWidth()); if (tried && name.isBlank()) Fault(ui("need_name")) }
        Column { DateFields(at); if (tried && d == null) Fault(ui("bad_date")) }
        LabelledChoice(ui("time_sure"), listOf("exact" to ui("time_exact"), "about" to ui("time_about"), "unknown" to ui("time_not_known")), sure, { sure = it }); if (tried && sure.isEmpty()) Fault(ui("say_time"))
        if (sure != "unknown") Column { TimeFields(at, seconds = true); if (tried && (t == null || sec == null)) Fault(ui("bad_time")) } else Small(ui("no_time_note"))
        if (sure == "about") LabelledChoice(ui("give_take"), listOf(5, 15, 30, 60).map { it to ui("n_min").replace("{n}", it.toString()) }, give, { give = it })
        if (!exact) CityPicker(place, { place = it.id }) else { Field(ui("place"), pn, { pn = it }, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Field(ui("place_lat"), lat, { lat = it }, Modifier.weight(1f)); Field(ui("place_lon"), lon, { lon = it }, Modifier.weight(1f)) }; Field(ui("tz"), tz, { tz = it }, Modifier.fillMaxWidth()); Small(ui("place_help")); if (tried && where == null) Fault(ui("place_check")) }
        SwitchRow(ui("exact_place"), exact, { exact = it })
        Field(ui("group"), group, { group = it }, Modifier.fillMaxWidth()); Field(ui("notes"), notes, { notes = it }, Modifier.fillMaxWidth(), singleLine = false)
        live?.let { (lagna, signs, status) -> Column { Rule(); Column(Modifier.padding(vertical = 10.dp)) { Body(ui("lagna") + ": " + Content.rashi((lagna / 30).toInt(), lang) + " " + dms(lagna % 30)); if (sure == "about") Small(if (signs.size == 1) ui("lagna_stays") else ui("lagna_may").replace("{n}", signs.joinToString(" / ") { Content.rashi(it, lang) }))
            if (status != LocalTimeStatus.Normal) Small(Content.generic(if (status == LocalTimeStatus.Gap) "gap" else "ambiguous", lang)) }; Rule() } }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) { AccentButton(ui("save_open"), { tried = true; if (made != null && name.isNotBlank()) { val r = if (old == null) made.copy(id = newId()) else made; if (s.save(r)) { if (!exact) s.settings.placeId = place; s.editing = null; s.open(r) } else say(failed) } }); QuietButton(ui("cancel"), { s.back() }) }
        if (old != null) QuietButton(ui("remove_n").replace("{n}", old.name), { removing = true }, Modifier.padding(top = 16.dp))
    }
    if (removing && old != null) ConfirmDialog(ui("delete_q").replace("{n}", old.name), ui("delete"), { if (s.delete(old.id)) s.go("charts") else say(failed) }, { removing = false })
}

private val VARGAS = listOf(2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60)
/** Everything for a consultation on one page: the birth chart, a second chart beside it, what is running now, and the planets under them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun ReadingScreen(s: WbState, rec: ChartRecord) { val lang = s.lang; val style = styleOf(s.style); val key = rec.copy(notes = "", opened = 0, name = "", group = ""); val h24 = LocalClock24.current
    var shift by rememberSaveable(rec.id) { mutableStateOf(0) }                                   // minutes added to the birth time, to see what moves; never saved by itself
    val moved = remember(key, shift) { if (shift == 0) key else { val t = key.place().let { p -> AstroTime.fromEpochMillis(key.instant().instant.epochMillis + shift * 60_000L).let { p to it } }; val (y, m, d) = t.first.civilDate(t.second); val min = (t.second.epochMillis / 60000 + t.first.offsetMinutes(t.second)).mod(1440L).toInt(); key.copy(y = y, m = m, d = d, hh = min / 60, mm = min % 60) } }
    val made = computed(moved, s.wb, lang) { listOf(runCatching { moved.panels(s.wb, lang) }.getOrNull()) }; if (made == null) { Page { Small(ui("calculating")) }; return }; val p = made.first(); if (p == null) { Page { Body(ui("cannot_calc")) }; return }
    val second = if (!rec.timeKnown && s.second.startsWith("d")) "transit" else s.second; val at = s.transit ?: s.now
    val now = computed(p, at / 60_000) { Triple(p.dashaPanel(AstroTime.fromEpochMillis(s.now), if (rec.timeKnown) 3 else 1), TransitView.occupants(p.chart, at, s.wb, lang).second, SadeSati.windows(p.chart[Graha.Moon].sign, AstroTime.fromEpochMillis(s.now), AstroTime.fromEpochMillis(s.now + 30L * 31_557_600_000L)).firstOrNull()) }
    @Composable fun first(m: Modifier) = Column(m, verticalArrangement = Arrangement.spacedBy(6.dp)) { Label(ui(if (rec.timeKnown) "chart_d1" else "moon_chart")); val (l, o) = p.occupants(1, true, s.degrees); ChartCanvas(style, l, o, lagnaMark = if (rec.timeKnown) ChartPanels.lagnaMark(lang) else ""); Small(s.wb.line(lang))
        if (rec.timeKnown) Column { FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) { QuietButton("−1 " + ui("min"), { shift-- }); Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) { Small(ui("birth_time") + " " + hhmm(moved.hh * 60 + moved.mm, h24)) }; QuietButton("+1 " + ui("min"), { shift++ }); if (shift != 0) QuietButton(ui("undo_shift"), { shift = 0 }) }; if (shift != 0) Small(ui("shift_note")) } }
    @Composable fun other(m: Modifier) = Column(m, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        when { second == "transit" -> { Label(ui("transit") + " · " + ui("transit_key")); val (l, o) = p.occupants(1, true); ChartCanvas(style, l, o, over = now?.second ?: emptyMap(), lagnaMark = if (rec.timeKnown) ChartPanels.lagnaMark(lang) else ""); Moment(s, at) }
            second == "moon" -> { Label(ui("moon_chart")); val (_, o) = p.occupants(1, true); ChartCanvas(style, p.chart[Graha.Moon].sign, o, lagnaMark = "") }
            else -> { val n = second.drop(1).toInt(); Label(Content.terms["varga_d$n"]?.label(lang) ?: "D$n"); val (l, o) = remember(p, n) { p.occupants(n, true) }; ChartCanvas(style, l, o) } } }
    @Composable fun side(m: Modifier) = Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        H2(ui("running_now")); Column { now?.first?.rows?.forEach { r -> Row2({ Body(r[1]) }, { Small(r[2].substringBefore(",") + " – " + r[3].substringBefore(",")) }, tall = 40) } }; if (!rec.timeKnown) Small(ui("approx"))
        now?.let { n -> Small(ChartPanels.sadeSatiLine(n.third, s.now, p.chart.place, lang)) }
        var note by rememberSaveable(rec.id) { mutableStateOf(rec.notes) }; Field(ui("notes"), note, { note = it }, Modifier.fillMaxWidth(), singleLine = false); if (note != rec.notes) QuietButton(ui("save"), { s.save(rec.copy(notes = note)) }) }
    val charts = listOf("transit" to ui("transit"), "moon" to ui("moon_chart")).let { if (rec.timeKnown) VARGAS.map { "d$it" to (Content.terms["varga_d$it"]?.label(lang) ?: "D$it") }.let { v -> listOf(v[4]) + it + v.filterIndexed { i, _ -> i != 4 } } else it }
    BoxWithConstraints(Modifier.fillMaxSize()) { val w = maxWidth; Page(wide = 1360, gap = 20) {
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { Box(Modifier.weight(1f, fill = false).widthIn(max = 320.dp)) { Picker(ui("second_chart"), charts, second, { s.second = it }) }; if (w > 640.dp) LabelledChoice(ui("style"), Style.entries.map { it.id to ui(it.id) }, s.style, s::chooseStyle) }
        if (w > 1080.dp) Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) { first(Modifier.weight(1f)); other(Modifier.weight(1f)); side(Modifier.weight(.8f)) }
        else if (w > 640.dp) { Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) { first(Modifier.weight(1f)); other(Modifier.weight(1f)) }; side(Modifier.fillMaxWidth()) }
        else { first(Modifier.fillMaxWidth()); other(Modifier.fillMaxWidth()); side(Modifier.fillMaxWidth()) }
        if (!rec.timeKnown) Row2({ Term("graha", ui("lagna")) }, { Body(ui("time_not_known")) })
        PanelBlock(p.planets()); if (s.second == "transit" && now != null) { val rows = remember(p, at) { TransitView.rows(p.chart, at, s.wb, lang).map { if (rec.timeKnown) it else it.filterIndexed { i, _ -> i != 3 } } }; PanelTable(Panel("transit", "transit", "ephemeris", if (rec.timeKnown) listOf("graha", "sign", "degree", "house", "from_moon") else listOf("graha", "sign", "degree", "from_moon"), rows)) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(56.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) { Box(Modifier.widthIn(max = 560.dp)) { PanelBlock(p.birthDay()) }; Box(Modifier.widthIn(max = 560.dp)) { PanelBlock(p.mangal()) } }
    } }
}
/** The moment a transit is drawn for: a date and time at the birthplace's clock, stepped or typed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Moment(s: WbState, at: Long) { val place = s.selected!!.place(); val lang = s.lang; val t = AstroTime.fromEpochMillis(at); val (y, m, d) = place.civilDate(t); var typing by remember { mutableStateOf(false) }; val day = 86_400_000L
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) { Small(Content.longDate(y, m, d, lang) + ", " + localHm(place, t, null, lang, LocalClock24.current), Modifier.weight(1f)); QuietButton(ui("choose_date"), { typing = !typing }) }
    fun step(n: Int, months: Int) { val (ny, nm) = ((y * 12 + m - 1 + months).let { it.floorDiv(12) to it.mod(12) + 1 }); s.transit = if (months == 0) at + n * day else { val last = (28..31).last { validDate(ny, nm, it) || it == 28 }; LocalTime.resolve(place.tzId, ny, nm, minOf(d, last), 12, 0).instant.epochMillis } }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) { val dy = ui("day"); val mo = ui("month_n"); val yr = ui("year"); QuietButton("−1 $yr", { step(0, -12) }); QuietButton("−1 $mo", { step(0, -1) }); QuietButton("−1 $dy", { step(-1, 0) }); QuietButton(ui("now"), { s.transit = null }); QuietButton("+1 $dy", { step(1, 0) }); QuietButton("+1 $mo", { step(0, 1) }); QuietButton("+1 $yr", { step(0, 12) }) }
    if (typing) { val f = rememberDateInput(d.toString(), m.toString(), y.toString(), "12", "00"); DateFields(f); TimeFields(f); val dd = f.date(); val tt = f.time(); QuietButton(ui("go"), { if (dd != null && tt != null) { s.transit = LocalTime.resolve(place.tzId, dd.first, dd.second, dd.third, tt.first, tt.second).instant.epochMillis; typing = false } }); if (dd == null || tt == null) Fault(ui("bad_date")) }
}

@Composable fun DashaScreen(s: WbState, rec: ChartRecord) { val lang = s.lang; val key = rec.copy(notes = "", opened = 0, name = "", group = ""); val now = AstroTime.fromEpochMillis(s.now)
    val data = computed(key, s.wb, s.system) { val c = key.chart(s.wb); Triple(ChartPanels(c, lang).dasha(s.system, if (rec.timeKnown) 5 else 2), c.place, Dashas.ashtottariApplicable(c)) }
    Page(gap = 0) {
        Heading(ui("dasha"), s.system.let { if (it in Content.terms) it else "vimshottari" }, "dashas")
        Choice(listOf("vimshottari", "yogini", "ashtottari").map { it to ui("dasha_$it") }, s.system, { s.system = it }); if (!rec.timeKnown) Small(ui("approx")); if (s.system == "ashtottari" && data != null && rec.timeKnown) Small(ui(if (data.third) "ashtottari_yes" else "ashtottari_no")); Spacer(Modifier.height(12.dp))
        if (data == null) Small(ui("calculating")) else data.first.forEach { DashaNode(it, 0, now, data.second); Rule() }
    }
}
@Composable private fun DashaNode(p: DashaPeriod, depth: Int, now: AstroTime, place: Place) { val lang = LocalLang.current; val live = now.ut >= p.start.ut && now.ut < p.end.ut; var open by rememberSaveable(p.lord + p.start.epochMillis) { mutableStateOf(depth == 0 && live) }; val word = ui(if (open) "is_open" else "is_closed")
    Column { Row(Modifier.fillMaxWidth().let { m -> if (p.sub.isNotEmpty()) m.tap { open = !open }.semantics { stateDescription = word } else m }.heightIn(min = 48.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.widthIn(min = 104.dp).padding(start = (depth * 8).dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { Text(if (p.sub.isEmpty()) "" else if (open) "–" else "+", Modifier.width(14.dp).clearAndSetSemantics { }, style = Type.bodyText, color = Shashwata.colors.muted); Body(Content.lord(p.lord, lang)) }; Column(Modifier.weight(1f)) { Body(Content.stamp(place.localText(p.start), lang, false) + " – " + Content.stamp(place.localText(p.end), lang, false), muted = !live); if (live) Label(ui("dasha_now")) } }
        if (open) p.sub.forEach { DashaNode(it, depth + 1, now, place) } } }

@Composable private fun tables(s: WbState, rec: ChartRecord): ChartPanels? = computed(rec.copy(notes = "", opened = 0, name = "", group = ""), s.wb, s.lang) { rec.panels(s.wb, s.lang) }
/** Tables of one chart, small ones beside each other. One that cannot be worked out for this birth (the Sun not rising that day) says so instead. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun TablesScreen(s: WbState, rec: ChartRecord, ids: List<String>, title: String) { val p = tables(s, rec); val now = AstroTime.fromEpochMillis(s.now)
    val list = if (p == null) null else computed(p, ids) { ids.map { id -> id to runCatching { when (id) { "yogas" -> null; "ashtakavarga" -> p.ashtakavarga(); "shadbala" -> p.shadbala(); "bhavabala" -> p.bhavabala(); "kp" -> p.kp(); "kpcusps" -> p.kpCusps(); "kphouses" -> p.kpHouses(); "karakas" -> p.karakas(); "chalit" -> p.chalit(); "vimshopaka" -> p.vimshopaka(Vimshopaka.SHADVARGA); else -> p.sadeSati(now, now.addDays(365.25 * 30)) } }.getOrNull() } }
    Page(wide = 1360, gap = 28) { H1(ui(title)); if (ids.first() == "kp") Small(ui("kp_basis")) else Small(s.wb.line(s.lang)); if (list == null) Small(ui("calculating")) else FlowRow(horizontalArrangement = Arrangement.spacedBy(48.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) { list.forEach { (id, t) -> if (id == "yogas") Yogas(p!!, Modifier.widthIn(max = 520.dp)) else Box(if (t != null && t.header.size <= 3) Modifier.widthIn(max = 380.dp) else if (t != null && t.header.size <= 6) Modifier.widthIn(max = 700.dp) else Modifier.fillMaxWidth()) { if (t == null) Column { H2(panelTitle(id)); Body(ui("cannot_calc")) } else PanelBlock(t) } } } }
}
/** The yogas of a chart. Pressing one opens what it is and what the texts say, so no name stands there without its sentence. */
@Composable private fun Yogas(p: ChartPanels, modifier: Modifier) { val lang = LocalLang.current; val hi = lang == Lang.Hi; val list = remember(p) { app.shashwata.engine.Yogas.present(p.chart).map { it.def } }; var open by rememberSaveable { mutableStateOf("") }; val shut = ui("is_closed"); val shown = ui("is_open")
    Column(modifier) { Heading(ui("panel_yogas"), "yoga", "yogas", small = true); if (list.isEmpty()) Body(ui("no_results"))
        list.forEach { d -> val on = open == d.id
            Row(Modifier.fillMaxWidth().tap { open = if (on) "" else d.id }.semantics { stateDescription = if (on) shown else shut }.heightIn(min = 48.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { Column(Modifier.weight(1f)) { Body(p.yogaName(d)); Small(ui("yogakind_" + d.category) + if (d.sourceText == "Later usage") " · " + ui("later_name") else "") }; Text(if (on) "–" else "+", Modifier.clearAndSetSemantics { }, style = Type.bodyText, color = Shashwata.colors.muted) }
            if (on) Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Body(if (hi) d.plainHi else d.plainEn); Body(if (hi) d.traditionHi else d.traditionEn, muted = true) }; Rule() }
        RulesNote("yogas"); ReviewNote(false) } }
@Composable fun StrengthScreen(s: WbState, rec: ChartRecord) = TablesScreen(s, rec, listOf("yogas", "karakas", "chalit", "shadbala", "bhavabala", "ashtakavarga", "vimshopaka", "sadesati"), "strength")

@Composable fun LalKitabScreen(s: WbState, rec: ChartRecord) { val lang = s.lang; val p = tables(s, rec)
    Page(gap = 12) { Heading(ui("panel_lalkitab"), "lal_kitab", "lal-kitab"); if (p == null) { Small(ui("calculating")); return@Page }
        // the Lal Kitab chart keeps the houses where they are and numbers them 1 to 12, whatever sign rises
        Column(Modifier.widthIn(max = 420.dp)) { ChartCanvas(Style.North, 0, remember(p) { p.lalKitabOccupants() }, lagnaMark = "") }; RulesNote("lalkitab")
        Graha.entries.forEach { g -> val h = LalKitab.houseOf(p.chart, g); Row2({ Body(Content.graha(g, lang) + " · $h") }, { Small(LalKitab.reading(g, h, lang.code)) }) }
        ReviewNote(false)      // the house themes are drafted in the engine and carry no approval yet
    }
}

/** Picks one saved chart by typing part of the name. */
@Composable private fun ChartPicker(label: String, all: List<ChartRecord>, id: String?, onPick: (String?) -> Unit, modifier: Modifier) { val sel = all.firstOrNull { it.id == id }; var q by rememberSaveable { mutableStateOf("") }; val lang = LocalLang.current; val h24 = LocalClock24.current
    Column(modifier) { if (sel != null) Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Label(label); Body(sel.name); Small(sel.line(lang, h24)) }; QuietButton(ui("change"), { onPick(null); q = "" }) }
        else { Field(label, q, { q = it }, Modifier.fillMaxWidth()); val n = Search.normalise(q); val hits = all.filter { n.isEmpty() || Search.normalise(it.name).contains(n) }.sortedByDescending { it.opened }.take(6); hits.forEach { c -> OpenRow(c.name, c.line(lang, h24)) { onPick(c.id) } }; if (hits.isEmpty()) Body(ui("no_results")) } } }

@Composable fun MatchingScreen(s: WbState, host: Host, say: (String) -> Unit) { val lang = s.lang; val h24 = LocalClock24.current; val a = s.charts.firstOrNull { it.id == s.groom }; val b = s.charts.firstOrNull { it.id == s.bride }
    Page(gap = 12, wide = 960) {
        Heading(ui("matching"), "gunmilan", "matching"); RulesNote("matching")
        if (s.charts.size < 2) { Body(ui("need_two")); return@Page }
        BoxWithConstraints { val one: @Composable (Modifier) -> Unit = { m -> ChartPicker(ui("groom"), s.charts.filter { it.id != s.bride }, s.groom, { s.groom = it }, m) }; val two: @Composable (Modifier) -> Unit = { m -> ChartPicker(ui("bride"), s.charts.filter { it.id != s.groom }, s.bride, { s.bride = it }, m) }
            if (maxWidth > 640.dp) Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { one(Modifier.weight(1f)); two(Modifier.weight(1f)) } else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { one(Modifier); two(Modifier) } }
        if (a == null || b == null) return@Page
        QuietButton(ui("swap"), { s.groom = b.id; s.bride = a.id })
        val r = computed(a.copy(opened = 0, notes = ""), b.copy(opened = 0, notes = ""), s.wb) { MatchingView.compute(a.chart(s.wb), b.chart(s.wb)) }; if (r == null) { Small(ui("calculating")); return@Page }
        Text(Content.terms.getValue("ashtakoot").label(lang) + "  ${"%.1f".fmt(r.ashtakoot.total)} / ${"%.0f".fmt(r.ashtakoot.max)}", style = Type.h1, color = Shashwata.colors.head); Small(ui("matching_note")); if (!a.timeKnown || !b.timeKnown) Small(ui("matching_no_time"))
        PanelTable(Panel("ashtakoot", "gunmilan", "matching", listOf("name", "score", "max", "why"), MatchingView.rows(r, lang)))
        H2(ui("panel_mangal")); listOf(a to r.boyMangal, b to r.girlMangal).forEach { (c, m) -> Row2({ Body(c.name) }, { Column { Body(ChartPanels.mangalLine(m, lang, c.timeKnown)); ChartPanels.mangalReasons(m, lang, c.timeKnown).forEach { Small(it) } } }) }; if (r.boyMangal.present && r.girlMangal.present) Body(ui("mangal_both"))
        H2(Content.terms.getValue("dashakoot").label(lang)); PanelTable(Panel("dashakoot", "gunmilan", "matching", listOf("name", "ok"), r.dashakoot.map { listOf(MatchingView.porutham(it.name, lang), Content.generic(if (it.ok) "ok" else "no", lang)) }))
        val by = s.me.name; PrintRow(host, s, { Report.matching(a, b, r, lang, by, s.wb.line(lang), h24).copy(from = s.me, logo = GreetingBook(s.store).photo, round = GreetingBook(s.store).round) }, say)
    }
}

/** Print, or save as PDF, whichever this system can do. */
@Composable fun PrintRow(host: Host, s: WbState, doc: () -> Report.Doc, say: (String) -> Unit, enabled: Boolean = true) { val saved = ui("saved_as"); val failed = ui("save_failed"); val pdf = host.savePdf; val print = host.print
    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
        if (pdf != null) AccentButton(ui("make_pdf"), { try { pdf(doc(), styleOf(s.style)) { n -> if (n != null) say(saved.replace("{n}", n)) } } catch (e: Exception) { say(failed) } }, enabled = enabled)
        if (print != null) { val go = { try { print(doc(), styleOf(s.style)) } catch (e: Exception) { say(failed) } }; if (pdf == null) AccentButton(ui("print_pdf"), go, enabled = enabled) else if (enabled) QuietButton(ui("print"), go) } }
}

@Composable fun MuhurtaScreen(s: WbState) { val lang = s.lang; val h24 = LocalClock24.current; var place by rememberSaveable { mutableStateOf(s.settings.placeId) }; val city = Content.city(place); val t0 = remember { todayIn(city.place(), s.now) }
    var mode by rememberSaveable { mutableStateOf("day") }; val at = rememberDateInput(t0.third.toString(), t0.second.toString(), t0.first.toString()); val d = at.date(); val natal = s.selected
    Page(gap = 12, wide = 960) {
        Heading(ui("muhurta"), "muhurta", "muhurta"); Choice(listOf("day" to ui("one_day"), "find" to ui("find_days")), mode, { mode = it })
        Row(Modifier.widthIn(max = 480.dp), verticalAlignment = Alignment.CenterVertically) { DateFields(at, Modifier.weight(1f)); if (d != null && mode == "day") { StepButton(false, ui("prev_day"), { plusDays(d, -1).let { at.y = it.first.toString(); at.m = it.second.toString(); at.d = it.third.toString() } }); StepButton(true, ui("next_day"), { plusDays(d, 1).let { at.y = it.first.toString(); at.m = it.second.toString(); at.d = it.third.toString() } }) } }; if (d == null) Fault(ui("bad_date"))
        CityPicker(place, { place = it.id }); Small(if (natal != null) ui("for_client").replace("{n}", natal.name) else ui("no_client_m")); if (d == null) return@Page
        if (mode == "find") FindDays(s, d, city.place(lang), natal) { x -> at.y = x.first.toString(); at.m = x.second.toString(); at.d = x.third.toString(); mode = "day" }
        else { val data = computed(d, place, natal?.id, s.wb, lang) { listOf(runCatching { val pl = city.place(lang); DayView(Almanac(pl, lang), d, null) to MuhurtaView.day(pl, d.first, d.second, d.third, natal?.chart(s.wb)) }.getOrNull()) }; if (data == null) { Small(ui("calculating")); return@Page }; val x = data.first(); if (x == null) { Body(ui("no_sunrise")); return@Page }; val (v, day) = x
            @Composable fun til(l: Limb) = ui("until") + " " + localHm(v.place, l.end, d, lang, h24)
            @Composable fun span(a: AstroTime, b: AstroTime) = localSpan(v.place, Window(a, b), d, lang, h24)
            DayLineView(dayLine(v, lang, h24)); Limbs(v); v.limbs.bhadra.forEach { b -> Row2({ Term("vishti", ui("bhadra")) }, { Body(span(b.start, b.end)) }) }; if (v.day.abhijit == null) Small(ui("abhijit_wed")); if (MuhurtaView.kharmas(v.day)) Small(ui("kharmas_p"))
            if (natal != null) { Row2({ Term("tarabala", ui("tarabala")) }, { Column { day.taras.forEach { (l, t) -> Body(ui("tara_" + t.name.lowercase().replace(' ', '_')) + " · " + ui(if (t.name == "Janma") "mixed" else if (t.favourable) "favourable" else "avoid")); Small(til(l)) } } }); Row2({ Term("chandrabala", ui("chandrabala")) }, { Column { day.moons.forEach { (l, ok) -> Body(Content.rashi(l.idx, lang) + " · " + ui(if (ok) "favourable" else "avoid")); Small(til(l)) } } }) }
            val night = Content.generic("night", lang); H2(ui("choghadiya")); day.choghadiya.forEach { Row2({ Column { Body(Content.terms["choghadiya_" + it.name.lowercase()]?.label(lang) ?: it.name); Small(Content.generic(Muhurta.CHOGHADIYA_NATURE.getValue(it.name), lang)) } }, { Small(span(it.start, it.end) + if (it.night) " · $night" else "") }) }
            H2(ui("lagna_table")); day.lagnas.forEach { Row2({ Body(Content.rashi(it.idx, lang)) }, { Small(span(it.start, it.end)) }) }
            H2(ui("hora")); day.horas.forEach { Row2({ Body(Content.graha(it.lord, lang)) }, { Small(span(it.start, it.end)) }) } }
    }
}
/** Goes through the days ahead and lists those that meet the conditions ticked, each with its reasons. Which conditions matter for what is the astrologer's to say. */
@Composable private fun FindDays(s: WbState, from: Day, place: Place, natal: ChartRecord?, onDay: (Day) -> Unit) { val lang = s.lang; val h24 = LocalClock24.current; var days by rememberSaveable { mutableStateOf(30) }
    var rikta by rememberSaveable { mutableStateOf(true) }; var bhadra by rememberSaveable { mutableStateOf(true) }; var tara by rememberSaveable { mutableStateOf(true) }; var chandra by rememberSaveable { mutableStateOf(true) }; var waxing by rememberSaveable { mutableStateOf(false) }; var khar by rememberSaveable { mutableStateOf(true) }; var adhik by rememberSaveable { mutableStateOf(true) }; var stars by remember { mutableStateOf(setOf<Int>()) }; var week by remember { mutableStateOf(setOf<Int>()) }; var all by rememberSaveable { mutableStateOf(false) }
    LabelledChoice(ui("look_ahead"), listOf(15, 30, 60).map { it to ui("n_days").replace("{n}", it.toString()) }, days, { days = it }); Small(ui("must_hold"))
    Column { TickRow(ui("w_rikta"), rikta, { rikta = it }); TickRow(ui("w_bhadra"), bhadra, { bhadra = it }); TickRow(ui("w_kharmas"), khar, { khar = it }); TickRow(ui("w_adhik"), adhik, { adhik = it }); TickRow(ui("w_waxing"), waxing, { waxing = it }); if (natal != null) { TickRow(ui("w_tara"), tara, { tara = it }); TickRow(ui("w_chandra"), chandra, { chandra = it }) } }
    QuietButton(ui(if (all) "less_choices" else "more_choices"), { all = !all }); if (all) { Label(ui("vara")); Many((0..6).map { it to Content.weekdayShort(it, lang) }, week) { week = it }; Label(ui("nakshatra")); Many((0..26).map { it to Content.nakshatra(it, lang) }, stars) { stars = it } }
    val wish = MuhurtaView.Wish(rikta, bhadra, tara, chandra, waxing, khar, adhik, stars, week); val found = computed(wish, from, days, place, natal?.id, s.wb) { runCatching { MuhurtaView.find(place, from, days, wish, natal?.chart(s.wb)) }.getOrDefault(emptyList()) }
    if (found == null) Small(ui("calculating")) else { H2(ui("n_found").replace("{n}", found.size.toString())); if (found.isEmpty()) Body(ui("none_found"))
        Column { found.forEach { f -> OpenRow(Content.weekday(f.weekday, lang) + ", " + Content.longDate(f.date.first, f.date.second, f.date.third, lang), listOfNotNull(Content.tithi(f.tithi, lang), Content.nakshatra(f.nakshatra, lang) + " " + ui("until") + " " + localHm(place, f.nakshatraEnds, f.date, lang, h24), f.tara?.let { ui("tarabala") + ": " + ui("tara_" + it.name.lowercase().replace(' ', '_')) }, f.bhadra.firstOrNull()?.let { ui("bhadra") + " " + localSpan(place, it, f.date, lang, h24) }).joinToString(" · ")) { onDay(f.date) } } }; Small(ui("finder_note")) } }
@OptIn(ExperimentalLayoutApi::class)
@Composable private fun Many(options: List<Pair<Int, String>>, on: Set<Int>, onChange: (Set<Int>) -> Unit) { val c = Shashwata.colors
    FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) { options.forEach { (v, t) -> val yes = v in on; Box(Modifier.tap(role = androidx.compose.ui.semantics.Role.Checkbox) { onChange(if (yes) on - v else on + v) }.heightIn(min = 44.dp), contentAlignment = Alignment.Center) { Text(if (yes) "✓ $t" else t, style = Type.bodyText, color = if (yes) c.accent else c.muted) } } } }

@Composable fun ReportScreen(s: WbState, rec: ChartRecord, host: Host, say: (String) -> Unit) { val lang = s.lang; val h24 = LocalClock24.current; var rl by rememberSaveable { mutableStateOf(lang) }; var chosen by rememberSaveable { mutableStateOf(Report.FIRST.toList()) }
    val all = if (rec.timeKnown) Report.SECTIONS else listOf("birthday", "planets", "mahadashas", "karakas", "mangal"); val by = s.me.name; val me = s.me; val logo = remember { GreetingBook(s.store).photo }; val round = remember { GreetingBook(s.store).round }
    val doc = computed(rec.copy(opened = 0), s.wb, rl, chosen, me) { Report.build(rec, rec.panels(s.wb, rl), rl, all.filter { it in chosen }, AstroTime.fromEpochMillis(s.now), by, s.wb.line(rl), h24).copy(from = me, logo = logo, round = round) }
    Page(gap = 12, wide = 960) {
        H1(ui("report")); Body(ui("report_note")); Column { Label(ui("language")); LanguageChoice(rl) { rl = it } }; if (rl.review.startsWith("native")) Small(ui("notice_fallback"))
        Small(if (by.isEmpty()) ui("report_no_name") else ui("report_by").replace("{n}", by)); H2(ui("choose_sections"))
        BoxWithConstraints { val half = if (maxWidth >= 640.dp) (all.size + 1) / 2 else all.size; Row(horizontalArrangement = Arrangement.spacedBy(40.dp)) { all.chunked(half).forEach { part -> Column(Modifier.weight(1f)) { part.forEach { id -> TickRow(ui("panel_$id") + if (Content.rulesChecked(id)) "" else " · " + ui("not_checked"), id in chosen, { chosen = if (it) chosen + id else chosen - id }) } } } } }
        PrintRow(host, s, { doc!! }, say, enabled = chosen.isNotEmpty() && doc != null); if (host.savePdf != null) Small(ui("pdf_note"))
        doc?.let { H2(ui("preview"), Modifier.padding(top = 16.dp)); Preview(it, styleOf(s.style)) }
    }
}
/** The report as it will read, on a sheet the colour of paper. */
@Composable private fun Preview(d: Report.Doc, style: Style) = CompositionLocalProvider(LocalTones provides LightTones, LocalLang provides d.lang) { Column(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Color.White).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    H1(d.title, plain = true); Small(d.subtitle); d.sections.forEach { x -> Rule(); H2(x.title); x.text?.let { Body(it) }; if (x.figures.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { x.figures.forEach { f -> Column(Modifier.weight(1f).widthIn(max = 300.dp)) { Small(f.title); ChartCanvas(style, f.lagnaSign, f.occupants) } } }; x.panel?.let { PanelTable(it, d.lang) } }
    Rule(); Small(listOf(d.basis, d.footer).filter { it.isNotEmpty() }.joinToString(" · ")) } }
