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
    var licence by remember { mutableStateOf(s.licence()) }; val ended = licence is LicenceStatus.TrialEnded
    var tab by remember { mutableStateOf("charts") }
    val tabs = listOf("charts" to ui("charts"), "chart" to ui("planets_tab"), "panels" to ui("panels"), "dasha" to ui("dasha_tree"), "transit" to ui("transit"), "matching" to ui("matching"), "muhurta" to ui("muhurta"), "lal" to ui("lal_kitab"), "report" to ui("report"), "settings" to ui("settings"), "licence" to ui("licence"))
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Choice(if (ended) listOf("licence" to ui("licence")) else tabs, if (ended) "licence" else tab, { tab = it })
            val l = licence; Small(when (l) { is LicenceStatus.Trial -> ui("trial_days").replace("{n}", l.daysLeft.toString()); is LicenceStatus.Licensed -> ui("licensed_to").replace("{n}", l.licence.holder); else -> "" })
        }
        Rule()
        val sel = s.selected
        Box(Modifier.fillMaxSize()) {
            when {
                ended || tab == "licence" -> LicenceScreen(licence, { Licensing.enter(s.store, it, PRODUCT, Licensing.PUBLIC_KEY_BASE64, s.todayIso()).also { licence = s.licence() } })
                tab == "charts" -> Library(s) { tab = "chart" }
                tab == "settings" -> SettingsView(s)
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

@Composable fun Unlock(s: WbState) {
    var pass by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }; val tooShort = ui("pass_short")
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground).padding(48.dp).widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1("Jyotish Workbench"); Body(if (s.vaultExists) ui("unlock") else ui("create_vault")); Small(ui("no_network")); if (!s.vaultExists) Small(ui("pass_note"))
        Field(ui("passphrase"), pass, { pass = it }, Modifier.fillMaxWidth())
        err?.let { Small(it) }
        AccentButton(ui("unlock"), { if (pass.length < 4) err = tooShort else err = s.unlock(pass.toCharArray()) })
        LanguageChoice(s.lang) { s.lang = it; s.settings.lang = it }
    }
}

@Composable fun Library(s: WbState, onOpen: () -> Unit) {
    var name by remember { mutableStateOf("") }; var date by remember { mutableStateOf("") }; var time by remember { mutableStateOf("06:00") }; var place by remember { mutableStateOf(s.settings.placeId) }; var err by remember { mutableStateOf<String?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }; val checkInput = ui("check_input"); val exportT = ui("export"); val importT = ui("import")
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("charts")); if (s.charts.isEmpty()) Body(ui("first_chart"))
        s.charts.forEach { c -> Row2({ Column(Modifier.clickable { s.selected = c; onOpen() }) { Body(c.name); if (s.selected?.id == c.id) Small("✓") } },
            { Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Small("%04d-%02d-%02d %02d:%02d · %s".format(c.y, c.m, c.d, c.hh, c.mm, c.placeName)); QuietButton(ui("delete"), { s.delete(c.id) }) } }) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuietButton(ui("export"), { val f = FileDialog(null as java.awt.Frame?, exportT, FileDialog.SAVE).apply { file = "charts.json"; isVisible = true }
                if (f.file != null) { File(f.directory, f.file).writeText(ChartFormat.export(s.charts)); msg = f.file } })
            QuietButton(ui("import"), { val f = FileDialog(null as java.awt.Frame?, importT, FileDialog.LOAD).apply { isVisible = true }
                if (f.file != null) msg = try { val c = ChartFormat.import(File(f.directory, f.file).readText()); c.forEach { s.save(it.copy(id = java.util.UUID.randomUUID().toString())) }; "${c.size} ✓" } catch (e: IllegalArgumentException) { e.message } })
        }
        msg?.let { Small(it) }
        H2(ui("new_chart")); Field(ui("name"), name, { name = it }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Field(ui("date") + " YYYY-MM-DD", date, { date = it }, Modifier.weight(1f)); Field(ui("time") + " HH:MM", time, { time = it }, Modifier.weight(1f)) }
        CityPicker(place, { place = it.id }, Modifier.fillMaxWidth()); err?.let { Small(it) }
        AccentButton(ui("save"), {
            val d = date.split('-').mapNotNull { it.toIntOrNull() }; val t = time.split(':').mapNotNull { it.toIntOrNull() }
            if (name.isBlank() || d.size != 3 || t.size != 2 || d[1] !in 1..12 || d[2] !in 1..31 || t[0] !in 0..23 || t[1] !in 0..59) err = checkInput else {
                val c = Content.cities.first { it.id == place }; val rec = ChartRecord(java.util.UUID.randomUUID().toString(), name.trim(), d[0], d[1], d[2], t[0], t[1], 0, c.name, c.lat, c.lon, c.tz)
                s.save(rec); s.selected = rec; s.settings.placeId = place; name = ""; date = ""; err = null; onOpen() } })
    }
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { H2(title); QuietButton(ui("explain"), { LocalExplainBridge.explain?.invoke(p.term) }); QuietButton(ui("method"), { MethodRequest.open(p.method) }) }
        PanelTable(p, lang)
    }
}
object LocalExplainBridge { var explain: ((String) -> Unit)? = null }

@Composable fun ChartScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val chart = remember(rec, s.wb) { rec.chart(s.wb) }; val panels = remember(chart, lang) { ChartPanels(chart, lang) }
    var varga by remember { mutableStateOf(9) }; val explain = LocalExplain.current; LocalExplainBridge.explain = explain
    val (l1, o1) = remember(panels) { panels.occupants(1) }; val (l2, o2) = remember(panels, varga) { panels.occupants(varga) }
    val resolved = remember(rec) { rec.instant() }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        H1(rec.name); Small("%04d-%02d-%02d %02d:%02d · %s · %s".format(rec.y, rec.m, rec.d, rec.hh, rec.mm, rec.placeName, rec.tz))
        if (resolved.status != LocalTimeStatus.Normal) Small(Content.generic(if (resolved.status == LocalTimeStatus.Gap) "gap" else "ambiguous", lang))
        Choice(Style.entries.map { it to ui(it.id) }, styleOf(s.style), { s.style = it.id; s.settings.chartStyle = it.id })
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f)) { Label("D1"); ChartCanvas(styleOf(s.style), l1, o1) }
            Column(Modifier.weight(1f)) { Label("D$varga"); ChartCanvas(styleOf(s.style), l2, o2) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listOf(2, 3, 4, 7, 9, 10, 12, 16, 20, 24, 27, 30, 40, 45, 60).forEach { n -> Text("D$n", Modifier.clickable { varga = n }, style = Type.label, color = if (n == varga) Shashwata.colors.accent else Shashwata.colors.muted) } }
        Row2({ Term("graha", ui("lagna")) }, { Body(panels.lagnaRow().drop(1).joinToString(" ")) })
        PanelBlock(ui("panel_planets"), panels.planets(), lang)
    }
}

@Composable fun PanelsScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val chart = remember(rec, s.wb) { rec.chart(s.wb) }; val panels = remember(chart, lang) { ChartPanels(chart, lang) }
    val explain = LocalExplain.current; LocalExplainBridge.explain = explain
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
            Body((if (p.sub.isEmpty()) "  " else if (open) "▾ " else "▸ ") + p.lord, Modifier.width(160.dp)); Small(place.localText(p.start).take(10) + " → " + place.localText(p.end).take(10)); if (live) Small("●") }
            if (open) p.sub.forEach { Node(it, depth + 1) } }
    }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { H1(ui("dasha_tree")); QuietButton(ui("explain"), { LocalExplainBridge.explain?.invoke("vimshottari") }); QuietButton(ui("method"), { MethodRequest.open("dashas") }) }
        tree.forEach { Node(it, 0); Rule() }
    }
}

@Composable fun TransitScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val natal = remember(rec, s.wb) { rec.chart(s.wb) }
    val start = remember { LocalTime.resolve(rec.tz, rec.y, rec.m, rec.d, 12, 0).instant.epochMillis / 86_400_000L }; val today = remember { System.currentTimeMillis() / 86_400_000L }
    var day by remember { mutableStateOf(today.toFloat()) }
    val millis = day.toLong() * 86_400_000L + 43_200_000L; val (lag, occ) = remember(day, natal) { TransitView.occupants(natal, millis, s.wb) }
    val rows = remember(day, natal, lang) { TransitView.rows(natal, millis, s.wb, lang) }
    val (y, m, d) = natal.place.civilDate(AstroTime.fromEpochMillis(millis)); LocalExplainBridge.explain = LocalExplain.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { H1(ui("transit")); QuietButton(ui("explain"), { LocalExplainBridge.explain?.invoke("transit") }) }
        H2(Civil.isoDate(y, m, d)); Slider(day, { day = it }, valueRange = (today - 365 * 40).toFloat()..(today + 365 * 40).toFloat(), colors = SliderDefaults.colors(thumbColor = Shashwata.colors.accent, activeTrackColor = Shashwata.colors.accent, inactiveTrackColor = Shashwata.colors.rule))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { QuietButton("−1 y", { day -= 365.25f }); QuietButton("−1 m", { day -= 30f }); QuietButton(ui("today"), { day = today.toFloat() }); QuietButton("+1 m", { day += 30f }); QuietButton("+1 y", { day += 365.25f }) }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) { Column(Modifier.weight(1f)) { Label(ui("transit")); ChartCanvas(styleOf(s.style), lag, occ) }
            Column(Modifier.weight(1f)) { PanelTable(Panel("transit", "transit", "ephemeris", listOf("graha", "sign", "degree", "house", "from_moon"), rows), lang) } }
    }
}

@Composable fun MatchingScreen(s: WbState) {
    val lang = s.lang; var a by remember { mutableStateOf(s.charts.getOrNull(0)) }; var b by remember { mutableStateOf(s.charts.getOrNull(1)) }
    LocalExplainBridge.explain = LocalExplain.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { H1(ui("matching")); QuietButton(ui("explain"), { LocalExplainBridge.explain?.invoke("gunmilan") }); QuietButton(ui("method"), { MethodRequest.open("matching") }) }
        if (s.charts.size < 2) { Body(ui("need_two")); return@Column }
        Label(ui("partner_a")); Choice(s.charts.map { it to it.name }, a, { a = it }); Label(ui("partner_b")); Choice(s.charts.map { it to it.name }, b, { b = it })
        val x = a; val y = b
        if (x != null && y != null) { val r = remember(x, y, s.wb) { MatchingView.compute(x.chart(s.wb), y.chart(s.wb)) }
            H2("${"%.1f".format(r.ashtakoot.total)} / ${"%.0f".format(r.ashtakoot.max)}")
            PanelTable(Panel("ashtakoot", "gunmilan", "matching", listOf("name", "score", "max"), r.ashtakoot.koota.map { listOf(it.name, "%.1f".format(it.score), "%.0f".format(it.max)) }), lang)
            H2("Dashakoot"); PanelTable(Panel("dashakoot", "gunmilan", "matching", listOf("name", "ok"), r.dashakoot.map { listOf(it.name, if (it.ok) Content.generic("ok", lang) else Content.generic("no", lang)) }), lang)
            H2(ui("panel_mangal")); Row2({ Body(x.name) }, { Body(listOf(r.boyMangal.fromLagna, r.boyMangal.fromMoon, r.boyMangal.fromVenus).joinToString(" / ") { it.toString() }) }); Row2({ Body(y.name) }, { Body(listOf(r.girlMangal.fromLagna, r.girlMangal.fromMoon, r.girlMangal.fromVenus).joinToString(" / ") { it.toString() }) }) }
    }
}

@Composable fun MuhurtaScreen(s: WbState) {
    val lang = s.lang; var date by remember { mutableStateOf(s.todayIso()) }; var place by remember { mutableStateOf(s.settings.placeId) }; val natal = s.selected
    LocalExplainBridge.explain = LocalExplain.current
    val d = date.split('-').mapNotNull { it.toIntOrNull() }; val city = Content.cities.first { it.id == place }
    val day = remember(date, place, natal, s.wb) { if (d.size == 3 && d[1] in 1..12 && d[2] in 1..31) runCatching { MuhurtaView.day(city.place(), d[0], d[1], d[2], natal?.chart(s.wb)) }.getOrNull() else null }
    fun hm(t: AstroTime) = hhmm(Math.floorMod(t.epochMillis / 60000 + city.place().offsetMinutes(t), 1440L).toInt())
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) { H1(ui("muhurta")); QuietButton(ui("explain"), { LocalExplainBridge.explain?.invoke("muhurta") }); QuietButton(ui("method"), { MethodRequest.open("muhurta") }) }
        Field(ui("date") + " YYYY-MM-DD", date, { date = it }, Modifier.width(240.dp)); CityPicker(place, { place = it.id }, Modifier.fillMaxWidth())
        if (day == null) Body(ui("check_input")) else {
            DayLineView(dayLine(day.panchang, city.place(), null)); Limbs(day.panchang, city.place())
            if (natal != null) { Row2({ Term("tarabala", ui("tarabala")) }, { Body(day.tara?.let { it.name + if (it.favourable) " ✓" else "" } ?: "") }); Row2({ Term("chandrabala", ui("chandrabala")) }, { Body(if (day.chandrabala == true) "✓" else "–") }) }
            H2(ui("choghadiya")); day.choghadiya.forEach { Row2({ Body(it.name) }, { Small(hm(it.start) + " – " + hm(it.end) + if (it.night) " ☾" else "") }) }
            H2(ui("hora")); day.horas.forEach { Row2({ Body(Content.graha(it.lord, lang)) }, { Small(hm(it.start) + " – " + hm(it.end)) }) }
        }
    }
}

@Composable fun LalKitabScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val chart = remember(rec, s.wb) { rec.chart(s.wb) }; val panels = remember(chart, lang) { ChartPanels(chart, lang) }; LocalExplainBridge.explain = LocalExplain.current
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PanelBlock(ui("panel_lalkitab"), panels.lalKitab(), lang)
        if (!LalKitab.VARSHFAL_ENABLED) Small(ui("varshfal_pending"))
        Graha.entries.forEach { g -> val h = LalKitab.houseOf(chart, g); Row2({ Body(Content.graha(g, lang) + " · $h") }, { Small(LalKitab.reading(g, h, lang.code)) }) }
    }
}

@Composable fun ReportScreen(s: WbState, rec: ChartRecord) {
    val lang = s.lang; val pdfT = ui("make_pdf"); var rl by remember { mutableStateOf(lang) }; var msg by remember { mutableStateOf<String?>(null) }
    val all = listOf("planets", "varga9", "dasha", "ashtakavarga", "shadbala", "bhavabala", "yogas", "kp", "lalkitab", "mangal"); var chosen by remember { mutableStateOf(setOf("planets", "varga9", "dasha")) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("report")); Body(ui("report_note")); Label(ui("language")); LanguageChoice(rl) { rl = it }; if (rl.review.startsWith("native")) Small(ui("notice_fallback"))
        H2(ui("choose_sections")); all.forEach { id -> Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(id in chosen, { chosen = if (it) chosen + id else chosen - id }); Body(Content.ui("panel_$id", rl)) } }
        AccentButton(ui("make_pdf"), {
            val f = FileDialog(null as java.awt.Frame?, pdfT, FileDialog.SAVE).apply { file = rec.name.replace(Regex("[^\\p{L}\\p{N}]+"), "-") + ".pdf"; isVisible = true }
            if (f.file != null) { val chart = rec.chart(s.wb); val doc = Report.build(rec, ChartPanels(chart, rl), rl, all.filter { it in chosen }, AstroTime.fromEpochMillis(System.currentTimeMillis()))
                PdfReport.write(doc, File(f.directory, f.file)); msg = f.directory + f.file } })
        msg?.let { Small(it) }; Small(ui("pdf_note"))
    }
}

@Composable fun SettingsView(s: WbState) {
    val lang = s.lang
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        H1(ui("settings")); Label(ui("language")); LanguageChoice(lang) { s.lang = it; s.settings.lang = it }; Choice(listOf(false to "Light", true to ui("dark")), s.dark, { s.dark = it; s.settings.dark = it })
        Label(ui("ayanamsa")); Choice(WorkbenchSettings.AYANAMSAS.map { it to it.replace('_', ' ') }, s.wb.ayanamsa, { s.apply(s.wb.copy(ayanamsa = it)) })
        Label(ui("node")); Choice(listOf(false to ui("mean_node"), true to ui("true_node")), s.wb.trueNode, { s.apply(s.wb.copy(trueNode = it)) })
        Label(ui("house_system")); Choice(HouseSystem.entries.map { it.name to it.name }, s.wb.houseSystem, { s.apply(s.wb.copy(houseSystem = it)) })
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
