package app.shashwata.workbench

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*
import app.shashwata.shared.ChartLayout.Style
import app.shashwata.ui.*
import java.awt.FileDialog
import java.io.File

private fun styleOf(id: String) = Style.entries.firstOrNull { it.id == id } ?: Style.North

@Composable fun WorkbenchRoot(s: WbState) {
    if (s.vault == null) { Unlock(s); return }
    var licence by remember { mutableStateOf(s.licence()) }; val ended = licence is LicenceStatus.TrialEnded; val sold = licence !is LicenceStatus.NotOffered
    var tab by remember { mutableStateOf("charts") }
    val tabs = listOf("charts" to ui("charts"), "chart" to ui("planets_tab"), "panels" to ui("panels"), "dasha" to ui("dasha_tree"), "transit" to ui("transit"), "matching" to ui("matching"), "muhurta" to ui("muhurta"), "lal" to ui("lal_kitab"), "report" to ui("report"),
        "settings" to ui("settings"), "about" to ui("about")) + if (sold) listOf("licence" to ui("licence")) else emptyList()
    val enter: (String) -> LicenceStatus = { Licensing.enter(s.store, it, PRODUCT, Licensing.PUBLIC_KEY_BASE64, s.todayIso()).also { licence = s.licence() } }
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Choice(if (ended) listOf("licence" to ui("licence")) else tabs, if (ended) "licence" else tab, { tab = it }, Modifier.weight(1f))
            when (val l = licence) { is LicenceStatus.Trial -> Small(ui("trial_days").replace("{n}", l.daysLeft.toString())); is LicenceStatus.Licensed -> Small(ui("licensed_to").replace("{n}", l.licence.holder)); else -> {} }
        }
        Rule()
        val sel = s.selected
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                ended || tab == "licence" -> LicenceScreen(licence, enter)
                tab == "charts" -> Library(s) { tab = "chart" }
                tab == "settings" -> SettingsView(s)
                tab == "about" -> AboutScreen(VERSION)
                tab == "matching" -> MatchingScreen(s)
                tab == "muhurta" -> MuhurtaScreen(s)
                sel == null -> Column(Modifier.padding(24.dp)) { Body(ui("first_chart")); QuietButton(ui("charts"), { tab = "charts" }) }
                tab == "chart" -> ChartScreen(s, sel)
                tab == "panels" -> PanelsScreen(s, sel)
                tab == "dasha" -> DashaScreen(s, sel)
                tab == "transit" -> TransitScreen(s, sel)
                tab == "lal" -> LalKitabScreen(s, sel)
                tab == "report" -> ReportScreen(s, sel)
            }
        }
    }
    MethodRequest.current?.let { MethodDialog(it) { MethodRequest.current = null } }
}

/** Opens the chart file. The first time it asks for the passphrase twice, because a slip here would lock the charts for good. */
@Composable fun Unlock(s: WbState) {
    var pass by remember { mutableStateOf("") }; var again by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }; val fresh = remember { !s.vaultExists }
    val tooShort = ui("pass_short"); val differ = ui("pass_differ"); val wrong = ui("wrong_pass")
    Box(Modifier.fillMaxSize().background(Shashwata.colors.ground)) { Page { Column(Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Display("Jyotish Workbench"); Body(ui(if (fresh) "create_vault" else "unlock")); if (fresh) Small(ui("pass_note"))
        Field(ui("passphrase"), pass, { pass = it }, Modifier.fillMaxWidth(), secret = true)
        if (fresh) Field(ui("pass_again"), again, { again = it }, Modifier.fillMaxWidth(), secret = true)
        err?.let { Body(it) }
        AccentButton(ui(if (fresh) "save" else "unlock"), { err = if (fresh && pass.length < 8) tooShort else if (fresh && pass != again) differ else if (s.unlock(pass.toCharArray()) != null) wrong else null })
        LanguageChoice(s.lang) { s.lang = it; s.settings.lang = it }; Small(ui("no_network"))
    } } }
}

@Composable fun Library(s: WbState, onOpen: () -> Unit) {
    val lang = s.lang; var name by remember { mutableStateOf("") }; val at = rememberDateInput(); var place by remember { mutableStateOf(s.settings.placeId) }; var err by remember { mutableStateOf<String?>(null) }
    var exact by remember { mutableStateOf(false) }; var pn by remember { mutableStateOf("") }; var lat by remember { mutableStateOf("") }; var lon by remember { mutableStateOf("") }; var tz by remember { mutableStateOf("Asia/Kolkata") }
    var msg by remember { mutableStateOf<String?>(null) }; var removing by remember { mutableStateOf<ChartRecord?>(null) }
    val checkInput = ui("check_input"); val checkPlace = ui("place_check"); val exportT = ui("export"); val importT = ui("import"); val saved = ui("saved_as")
    Page {
        H1(ui("charts")); if (s.charts.isEmpty()) Body(ui("first_chart"))
        Column { s.charts.forEach { c -> Row2({ Column { Body(c.name); if (s.selected?.id == c.id) Small(ui("open")) } },
            { Row(verticalAlignment = Alignment.CenterVertically) { Small("%s, %02d:%02d · %s".fmt(Content.longDate(c.y, c.m, c.d, lang), c.hh, c.mm, c.placeName), Modifier.weight(1f)); QuietButton(ui("delete"), { removing = c }) } }, onClick = { s.selected = c; onOpen() }) } }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (s.charts.isNotEmpty()) QuietButton(ui("export"), { val f = FileDialog(null as java.awt.Frame?, exportT, FileDialog.SAVE).apply { file = "charts.json"; isVisible = true }
                if (f.file != null) msg = runCatching { SafeFile.write(File(f.directory, f.file), ChartFormat.export(s.charts).toByteArray()); saved.replace("{n}", f.file) }.getOrElse { it.message } })
            QuietButton(ui("import"), { val f = FileDialog(null as java.awt.Frame?, importT, FileDialog.LOAD).apply { isVisible = true }
                if (f.file != null) msg = runCatching { val c = ChartFormat.import(File(f.directory, f.file).readText()); c.forEach { s.save(it.copy(id = java.util.UUID.randomUUID().toString())) }; importT + ": " + c.size }.getOrElse { it.message } })
        }
        msg?.let { Small(it) }
        H2(ui("new_chart"), Modifier.padding(top = 16.dp)); Field(ui("name"), name, { name = it }, Modifier.fillMaxWidth())
        DateFields(at); TimeFields(at)
        if (!exact) CityPicker(place, { place = it.id }) else {
            Field(ui("place"), pn, { pn = it }, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { Field(ui("place_lat"), lat, { lat = it }, Modifier.weight(1f)); Field(ui("place_lon"), lon, { lon = it }, Modifier.weight(1f)); Field(ui("tz"), tz, { tz = it }, Modifier.weight(1.4f)) } }
        SwitchRow(ui("exact_place"), exact, { exact = it })
        err?.let { Body(it) }
        AccentButton(ui("save"), {
            val d = at.date(); val t = at.time(); val c = Content.city(place)
            val where = if (exact) placeFrom(pn, lat, lon, tz) else ExactPlace(c.name, c.lat, c.lon, c.tz)
            if (name.isBlank() || d == null || t == null) err = checkInput else if (where == null) err = checkPlace else {
                val rec = ChartRecord(java.util.UUID.randomUUID().toString(), name.trim(), d.first, d.second, d.third, t.first, t.second, 0, where.name, where.lat, where.lon, where.tz)
                s.save(rec); s.selected = rec; if (!exact) s.settings.placeId = place; name = ""; at.clear(); err = null; onOpen() } })
    }
    removing?.let { c -> ConfirmDialog(ui("delete_q").replace("{n}", c.name), ui("delete"), { s.delete(c.id) }, { removing = null }) }
}
data class ExactPlace(val name: String, val lat: Double, val lon: Double, val tz: String)
/** A place typed as coordinates, or null when it cannot be one (or lies where the Sun may not rise every day). */
fun placeFrom(name: String, lat: String, lon: String, tz: String): ExactPlace? {
    val a = lat.trim().toDoubleOrNull() ?: return null; val o = lon.trim().toDoubleOrNull() ?: return null
    if (a !in -66.0..66.0 || o !in -180.0..180.0 || tz.trim() !in java.time.ZoneId.getAvailableZoneIds()) return null
    return ExactPlace(name.trim().ifEmpty { "%.4f, %.4f".fmt(a, o) }, a, o, tz.trim())
}

/** A table whose heading and each row can be explained. */
@Composable fun PanelTable(p: Panel, lang: Lang) {
    val colW = 1f / p.header.size
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { p.header.forEach { h -> Box(Modifier.weight(colW)) { Label(Content.ui("h_$h", lang).let { if (it.startsWith("h_")) h else it }) } } }
        Rule(); p.rows.forEach { r -> Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) { r.forEach { c -> Box(Modifier.weight(colW)) { Body(c) } } }; Rule() }
    }
}
@Composable fun PanelBlock(title: String, p: Panel, lang: Lang) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Heading(title, p.term, p.method, small = true)
        PanelTable(p, lang); RulesNote(p.id)
    }
}
/** A heading with the two controls every calculation has: what it means, and how it is worked out. */
@Composable fun Heading(title: String, term: String, method: String?, small: Boolean = false) { val explain = LocalExplain.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { if (small) H2(title) else H1(title); QuietButton(ui("explain"), { explain(term) }); if (method != null) QuietButton(ui("method"), { MethodRequest.open(method) }) } }
/** The one place that says a table's rules still need checking against a printed source. */
@Composable fun RulesNote(panel: String) { if (!Content.rulesChecked(panel)) Small(ui("rules_pending")) }

@Composable fun ChartScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val chart = remember(rec, s.wb) { rec.chart(s.wb) }; val panels = remember(chart, lang) { ChartPanels(chart, lang) }
    var varga by remember { mutableStateOf(9) }
    val (l1, o1) = remember(panels) { panels.occupants(1) }; val (l2, o2) = remember(panels, varga) { panels.occupants(varga) }
    val resolved = remember(rec) { rec.instant() }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        H1(rec.name); Small("%s, %02d:%02d · %s · %s".fmt(Content.longDate(rec.y, rec.m, rec.d, lang), rec.hh, rec.mm, rec.placeName, rec.tz))
        if (resolved.status != LocalTimeStatus.Normal) Small(Content.generic(if (resolved.status == LocalTimeStatus.Gap) "gap" else "ambiguous", lang))
        Choice(Style.entries.map { it to ui(it.id) }, styleOf(s.style), { s.style = it.id; s.settings.chartStyle = it.id })
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f)) { Label("D1"); ChartCanvas(styleOf(s.style), l1, o1) }
            Column(Modifier.weight(1f)) { Label("D$varga"); ChartCanvas(styleOf(s.style), l2, o2) }
        }
        Choice(listOf(2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60).map { it to "D$it" }, varga, { varga = it })
        Row2({ Term("graha", ui("lagna")) }, { Body(panels.lagnaRow().drop(1).joinToString(" ")) })
        PanelBlock(ui("panel_planets"), panels.planets(), lang)
    }
}

@Composable fun PanelsScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val chart = remember(rec, s.wb) { rec.chart(s.wb) }; val panels = remember(chart, lang) { ChartPanels(chart, lang) }
    
    val now = remember { AstroTime.fromEpochMillis(System.currentTimeMillis()) }
    val list = remember(panels) { panels.all(now).filter { it.id != "planets" } + panels.vimshopaka(Vimshopaka.SHADVARGA) + panels.sadeSati(now, now.addDays(365.25 * 30)) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        H1(ui("panels")); list.forEach { p -> PanelBlock(Content.ui("panel_${p.id}", lang).let { if (it.startsWith("panel_")) p.id else it }, p, lang) }
    }
}

@Composable fun DashaScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val chart = remember(rec, s.wb) { rec.chart(s.wb) }; val tree = remember(chart) { ChartPanels(chart, lang).vimshottari(5) }
    val now = remember { AstroTime.fromEpochMillis(System.currentTimeMillis()) }; val running = remember(tree) { Dashas.running(tree, now).map { it.lord + it.start.ut } }.toSet()
    val place = chart.place
    @Composable fun Node(p: DashaPeriod, depth: Int) {
        var open by remember { mutableStateOf(depth == 0 && (p.lord + p.start.ut) in running) }; val live = (p.lord + p.start.ut) in running
        Column { Row(Modifier.fillMaxWidth().clickable(enabled = p.sub.isNotEmpty()) { open = !open }.padding(start = (depth * 20).dp, top = 6.dp, bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Body(if (p.sub.isEmpty()) "" else if (open) "–" else "+", Modifier.width(16.dp)); Body(Content.lord(p.lord, lang), Modifier.width(120.dp)); Small(place.localText(p.start).take(10) + " – " + place.localText(p.end).take(10)); if (live) Small(ui("dasha_now")) }
            if (open) p.sub.forEach { Node(it, depth + 1) } }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
        Heading(ui("dasha_tree"), "vimshottari", "dashas")
        tree.forEach { Node(it, 0); Rule() }
    }
}

@Composable fun TransitScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val natal = remember(rec, s.wb) { rec.chart(s.wb) }
    val start = remember { LocalTime.resolve(rec.tz, rec.y, rec.m, rec.d, 12, 0).instant.epochMillis / 86_400_000L }; val today = remember { System.currentTimeMillis() / 86_400_000L }
    var day by remember { mutableStateOf(today.toFloat()) }
    val millis = day.toLong() * 86_400_000L + 43_200_000L; val (lag, occ) = remember(day, natal) { TransitView.occupants(natal, millis, s.wb) }
    val rows = remember(day, natal, lang) { TransitView.rows(natal, millis, s.wb, lang) }
    val (y, m, d) = natal.place.civilDate(AstroTime.fromEpochMillis(millis))
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading(ui("transit"), "transit", null)
        H2(Content.longDate(y, m, d, lang)); Slider(day, { day = it }, valueRange = (today - 365 * 40).toFloat()..(today + 365 * 40).toFloat(), colors = SliderDefaults.colors(thumbColor = Shashwata.colors.accent, activeTrackColor = Shashwata.colors.accent, inactiveTrackColor = Shashwata.colors.rule))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { QuietButton("−1 y", { day -= 365.25f }); QuietButton("−1 m", { day -= 30f }); QuietButton(ui("today"), { day = today.toFloat() }); QuietButton("+1 m", { day += 30f }); QuietButton("+1 y", { day += 365.25f }) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { Column(Modifier.weight(1f)) { Label(ui("transit")); ChartCanvas(styleOf(s.style), lag, occ) }
            Column(Modifier.weight(1f)) { PanelTable(Panel("transit", "transit", "ephemeris", listOf("graha", "sign", "degree", "house", "from_moon"), rows), lang) } }
    }
}

@Composable fun MatchingScreen(s: WbState) {
    val lang = s.lang; var a by remember { mutableStateOf(s.charts.getOrNull(0)) }; var b by remember { mutableStateOf(s.charts.getOrNull(1)) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading(ui("matching"), "gunmilan", "matching"); RulesNote("matching")
        if (s.charts.size < 2) { Body(ui("need_two")); return@Column }
        Label(ui("partner_a")); Choice(s.charts.map { it to it.name }, a, { a = it }); Label(ui("partner_b")); Choice(s.charts.map { it to it.name }, b, { b = it })
        val x = a; val y = b
        if (x != null && y != null) { val r = remember(x, y, s.wb) { MatchingView.compute(x.chart(s.wb), y.chart(s.wb)) }
            val yes = ui("yes"); val no = ui("no"); H2("${"%.1f".fmt(r.ashtakoot.total)} / ${"%.0f".fmt(r.ashtakoot.max)}")
            PanelTable(Panel("ashtakoot", "gunmilan", "matching", listOf("name", "score", "max"), r.ashtakoot.koota.map { listOf(it.name, "%.1f".fmt(it.score), "%.0f".fmt(it.max)) }), lang)
            H2("Dashakoot"); PanelTable(Panel("dashakoot", "gunmilan", "matching", listOf("name", "ok"), r.dashakoot.map { listOf(it.name, if (it.ok) Content.generic("ok", lang) else Content.generic("no", lang)) }), lang)
            H2(ui("panel_mangal")); Small(listOf(ui("lagna"), Content.graha(Graha.Moon, lang), Content.graha(Graha.Venus, lang)).joinToString(" / ")); Row2({ Body(x.name) }, { Body(listOf(r.boyMangal.fromLagna, r.boyMangal.fromMoon, r.boyMangal.fromVenus).joinToString(" / ") { if (it) yes else no }) }); Row2({ Body(y.name) }, { Body(listOf(r.girlMangal.fromLagna, r.girlMangal.fromMoon, r.girlMangal.fromVenus).joinToString(" / ") { if (it) yes else no }) }) }
    }
}

@Composable fun MuhurtaScreen(s: WbState) {
    val lang = s.lang; val t0 = remember { s.todayIso().split('-') }; val at = rememberDateInput(t0[2], t0[1], t0[0]); var place by remember { mutableStateOf(s.settings.placeId) }; val natal = s.selected
    val d = at.date(); val city = Content.city(place)
    val day = remember(d, place, natal, s.wb) { if (d != null) runCatching { MuhurtaView.day(city.place(), d.first, d.second, d.third, natal?.chart(s.wb)) }.getOrNull() else null }
    fun hm(t: AstroTime) = hhmm(Math.floorMod(t.epochMillis / 60000 + city.place().offsetMinutes(t), 1440L).toInt())
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading(ui("muhurta"), "muhurta", "muhurta")
        DateFields(at, Modifier.widthIn(max = 420.dp)); CityPicker(place, { place = it.id })
        if (day == null) Body(ui("check_input")) else {
            DayLineView(dayLine(day.panchang, city.place(), null)); Limbs(day.panchang, city.place())
            if (natal != null) { Row2({ Term("tarabala", ui("tarabala")) }, { Body(day.tara?.let { it.name + " · " + ui(if (it.favourable) "favourable" else "avoid") } ?: "") }); Row2({ Term("chandrabala", ui("chandrabala")) }, { Body(ui(if (day.chandrabala == true) "favourable" else "avoid")) }) }
            val night = Content.generic("night", lang); H2(ui("choghadiya")); day.choghadiya.forEach { Row2({ Column { Body(Content.terms["choghadiya_" + it.name.lowercase()]?.label(lang) ?: it.name); Small(Content.generic(Muhurta.CHOGHADIYA_NATURE.getValue(it.name), lang)) } }, { Small(hm(it.start) + " – " + hm(it.end) + if (it.night) " · " + night else "") }) }
            H2(ui("hora")); day.horas.forEach { Row2({ Body(Content.graha(it.lord, lang)) }, { Small(hm(it.start) + " – " + hm(it.end)) }) }
        }
    }
}

@Composable fun LalKitabScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val chart = remember(rec, s.wb) { rec.chart(s.wb) }; val panels = remember(chart, lang) { ChartPanels(chart, lang) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PanelBlock(ui("panel_lalkitab"), panels.lalKitab(), lang)
        Graha.entries.forEach { g -> val h = LalKitab.houseOf(chart, g); Row2({ Body(Content.graha(g, lang) + " · $h") }, { Small(LalKitab.reading(g, h, lang.code)) }) }
        ReviewNote(false)      // the house themes are drafted in the engine and carry no approval yet
    }
}

@Composable fun ReportScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val pdfT = ui("make_pdf"); val saved = ui("saved_as"); var rl by remember { mutableStateOf(lang) }; var msg by remember { mutableStateOf<String?>(null) }
    val all = listOf("planets", "varga9", "dasha", "ashtakavarga", "shadbala", "bhavabala", "yogas", "kp", "lalkitab", "mangal"); var chosen by remember { mutableStateOf(setOf("planets", "varga9", "dasha")) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("report")); Body(ui("report_note")); Label(ui("language")); LanguageChoice(rl) { rl = it }; if (rl.review.startsWith("native")) Small(ui("notice_fallback"))
        H2(ui("choose_sections")); all.forEach { id -> Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(id in chosen, { chosen = if (it) chosen + id else chosen - id }); Body(ui("panel_$id")) } }
        AccentButton(ui("make_pdf"), {
            val f = FileDialog(null as java.awt.Frame?, pdfT, FileDialog.SAVE).apply { file = rec.name.replace(Regex("[^\\p{L}\\p{N}]+"), "-") + ".pdf"; isVisible = true }
            if (f.file != null) { val chart = rec.chart(s.wb); val doc = Report.build(rec, ChartPanels(chart, rl), rl, all.filter { it in chosen }, AstroTime.fromEpochMillis(System.currentTimeMillis()))
                msg = runCatching { PdfReport.write(doc, File(f.directory, f.file)); saved.replace("{n}", f.directory + f.file) }.getOrElse { it.message } } }, enabled = chosen.isNotEmpty())
        msg?.let { Small(it) }; Small(ui("pdf_note"))
    }
}

@Composable fun SettingsView(s: WbState) {
    val lang = s.lang
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        H1(ui("settings")); Label(ui("language")); LanguageChoice(lang) { s.lang = it; s.settings.lang = it }; Label(ui("appearance")); Choice(listOf("system" to ui("system"), "light" to ui("light"), "dark" to ui("dark")), s.theme, { s.theme = it; s.settings.theme = it })
        Label(ui("ayanamsa")); Choice(WorkbenchSettings.AYANAMSAS.map { it to it.replace('_', ' ') }, s.wb.ayanamsa, { s.apply(s.wb.copy(ayanamsa = it)) })
        Label(ui("node")); Choice(listOf(false to ui("mean_node"), true to ui("true_node")), s.wb.trueNode, { s.apply(s.wb.copy(trueNode = it)) })
        Label(ui("house_system")); Choice(HouseSystem.entries.map { it.name to ((Content.terms[it.id] ?: Content.terms[it.id + "_house"])?.label(lang) ?: it.name.replace(Regex("([a-z])([A-Z])"), "$1 $2")) }, s.wb.houseSystem, { s.apply(s.wb.copy(houseSystem = it)) })
        Label(ui("style")); Choice(Style.entries.map { it.id to ui(it.id) }, s.style, { s.style = it; s.settings.chartStyle = it })
        Small(ui("no_network"))
    }
}

@Composable fun MethodDialog(slugOrTerm: String, onClose: () -> Unit) {
    val slug = if (MethodDocs.load(slugOrTerm) != null) slugOrTerm else MethodDocs.slugs().firstOrNull { slugOrTerm.contains(it) || it.contains(slugOrTerm) }
    val text = slug?.let { MethodDocs.load(it) } ?: ui("no_results"); val c = Shashwata.colors
    AlertDialog(onDismissRequest = onClose, containerColor = c.ground, confirmButton = { QuietButton(ui("close"), onClose) }, title = { H2(slug ?: slugOrTerm) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()).widthIn(min = 600.dp)) { Text(text, style = Type.small, color = c.text) } })
}
