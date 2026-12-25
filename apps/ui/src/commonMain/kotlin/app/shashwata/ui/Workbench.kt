package app.shashwata.ui

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*
import app.shashwata.shared.ChartLayout.Style

fun styleOf(id: String) = Style.entries.firstOrNull { it.id == id } ?: Style.North

/**
 * All state of the Jyotish Workbench on every system. Charts are in an encrypted file on [disk]; settings and licence in a small file beside it.
 * Nothing is sent anywhere. What a person was looking at (varga, second chart, transit moment, dasha system) is kept here until the app is locked.
 */
class WbState(val disk: Disk, val store: KeyValueStore, systemLang: Lang = Lang.En, val file: String = "charts.shv") {
    val settings = Settings(store)
    var vault by mutableStateOf<EncryptedVault?>(null); var charts by mutableStateOf<List<ChartRecord>>(emptyList())
    var lang by mutableStateOf(if (store.get("lang") == null) systemLang else settings.lang); var theme by mutableStateOf(settings.theme)
    var wb by mutableStateOf(WorkbenchSettings.from(settings)); var style by mutableStateOf(settings.chartStyle); var degrees by mutableStateOf(store.get("degrees") == "1")
    var selectedId by mutableStateOf<String?>(null); val selected get() = charts.firstOrNull { it.id == selectedId }
    var tab by mutableStateOf("charts"); /** A page inside the part on screen: "edit", "new" or a name under More. */ var page by mutableStateOf<String?>(null); var editing by mutableStateOf<ChartRecord?>(null)
    var second by mutableStateOf("d9"); var transit by mutableStateOf<Long?>(null); var system by mutableStateOf("vimshottari"); var now by mutableStateOf(nowMillis()); var used = nowMillis()
    var groom by mutableStateOf<String?>(null); var bride by mutableStateOf<String?>(null); var backupAt by mutableStateOf(settings.lastBackup)
    /** Who prints the reports and signs the greetings: one entry for both. Before there were greetings only a name and one line were kept. */
    var me: Sender get() = GreetingBook(store).sender.let { if (it == Sender()) Sender(settings.reportName, "", settings.reportContact) else it }; set(v) { GreetingBook(store).sender = v; settings.reportName = v.name; settings.reportContact = v.contact }
    /** The people a card can be addressed to: each name once, without the charts of questions and the example. */
    fun people(): List<Client> = charts.filter { it.group !in Lang.entries.map { l -> Content.ui("prashna", l) } && it.name != "Example" }.sortedBy { it.name.lowercase() }.distinctBy { it.name.trim().lowercase() }.map { Client(it.id, it.name) }
    val fresh get() = !disk.has(file)

    /** Opens the chart file, or makes it the first time. False when the passphrase does not fit. */
    fun unlock(pass: String): Boolean = try { val v = EncryptedVault(disk, file, pass); if (fresh) v.changePassphrase(pass) else v.unlock(); vault = v; charts = v.list(); used = nowMillis(); true } catch (e: EncryptedVault.WrongPassphrase) { false }
    /** The version before the last change is kept beside the file; it can be opened when the file itself cannot. */
    val hasEarlier get() = disk.has("$file.bak")
    fun openEarlier(pass: String): Boolean = disk.read("$file.bak")?.let { openInstead(it, pass) } ?: false
    /** Opens [other] in place of a file that will not open. The old file is kept under another name; when [pass] does not fit, everything stays as it was. */
    fun openInstead(other: ByteArray, pass: String): Boolean { try { EncryptedVault(MemoryDisk().also { it.write("b", other) }, "b", pass).unlock() } catch (e: EncryptedVault.WrongPassphrase) { return false }; setAside(); disk.write(file, other); return unlock(pass) }
    /** Moves a file that will not open out of the way without losing it. Throws when the copy could not be made; then nothing is removed. */
    fun setAside() { val old = disk.read(file) ?: return; val name = "$file.kept-${nowMillis()}"; disk.write(name, old); check(disk.read(name)?.contentEquals(old) == true) { "copy failed" }; disk.delete(file) }
    fun lock() { vault = null; charts = emptyList(); selectedId = null; page = null; editing = null; groom = null; bride = null; transit = null; tab = "charts" }
    /** True when it was saved; when the disk refuses, the list on screen still shows what is really in the file. */
    fun merge(cs: List<ChartRecord>, mark: String): EncryptedVault.Merged = try { vault!!.merge(cs, mark) } finally { charts = vault?.list() ?: emptyList() }
    fun save(cs: List<ChartRecord>): Boolean = try { vault!!.putAll(cs); true } catch (e: Exception) { false }.also { charts = vault?.list() ?: emptyList() }
    fun save(c: ChartRecord) = save(listOf(c))
    fun delete(id: String): Boolean = try { vault!!.delete(id); true } catch (e: Exception) { false }.also { charts = vault?.list() ?: emptyList(); if (selectedId == id) selectedId = null }
    /** Another client on the page that is open. */
    fun turnTo(c: ChartRecord) { selectedId = c.id; transit = null; save(c.copy(opened = nowMillis())) }
    fun open(c: ChartRecord) { selectedId = c.id; transit = null; page = null; tab = "reading"; save(c.copy(opened = nowMillis())) }
    fun apply(w: WorkbenchSettings) { wb = w; settings.ayanamsa = w.ayanamsa; settings.trueNode = w.trueNode; settings.houseSystem = w.houseSystem }
    fun chooseLang(l: Lang) { lang = l; settings.lang = l }
    fun chooseStyle(st: String) { style = st; settings.chartStyle = st }
    fun chooseDegrees(on: Boolean) { degrees = on; store.put("degrees", if (on) "1" else "0") }
    fun backedUp() { settings.lastBackup = nowMillis(); backupAt = settings.lastBackup }
    val canGoBack get() = page != null || tab != "charts"
    fun back() { if (page != null) { page = null; editing = null } else tab = "charts" }
    fun go(t: String) { page = null; editing = null; tab = t }
}

private val WIDE = listOf("charts", "reading", "dasha", "matching", "muhurta", "report", "greetings", "more"); private val NARROW = listOf("charts", "reading", "dasha", "matching", "more")

/** The Workbench: the same parts on a phone, a tablet and a computer. [licence] is there only on a computer. */
@Composable fun WorkbenchApp(s: WbState, host: Host, insets: Modifier = Modifier, typing: Modifier = Modifier, licence: LicenceStatus? = null, onLicence: ((String) -> LicenceStatus)? = null) {
    var method by remember { mutableStateOf<String?>(null) }
    ExplainHost(s.lang, onMethod = { method = it }) { CompositionLocalProvider(LocalMethod provides { method = it }) {
        // any touch or key counts as use; the app locks itself after a quarter of an hour without
        val used = Modifier.watched { s.used = nowMillis() }
        Box(used.fillMaxSize().background(Shashwata.colors.ground)) { Box(insets.fillMaxSize()) {
            if (licence is LicenceStatus.TrialEnded && onLicence != null) LicenceScreen(licence, onLicence)
            else if (s.vault == null) Unlock(s, host, typing) else BoxWithConstraints(Modifier.fillMaxSize()) { val side = maxWidth >= 760.dp
                OnBack(s.canGoBack) { s.back() }
                val body: @Composable () -> Unit = { WbScreen(s, host, side, licence, onLicence) }
                val slim = maxWidth < 1000.dp; if (side) Row(Modifier.fillMaxSize()) { TabBar(WIDE, s.tab, true, s::go, slim) { Box(Modifier.fillMaxWidth().padding(start = if (slim) 0.dp else 20.dp, bottom = 16.dp), contentAlignment = if (slim) Alignment.Center else Alignment.CenterStart) { QuietButton(ui("lock"), { s.lock() }) } }; Box(Modifier.width(1.dp).fillMaxHeight().background(Shashwata.colors.rule)); Box(Modifier.weight(1f).fillMaxHeight().then(typing)) { CompositionLocalProvider(LocalSide provides true) { body() } } }
                else Column(Modifier.fillMaxSize()) { Box(Modifier.weight(1f).fillMaxWidth().then(typing)) { body() }; Rule(); TabBar(NARROW, if (s.tab in NARROW) s.tab else "more", false, s::go) }
            }
        } }
    } }
    method?.let { m -> CompositionLocalProvider(LocalLang provides s.lang) { MethodDialog(m) { method = null } } }
}
/** Opens the page that says how a table is worked out. */
val LocalMethod = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable private fun WbScreen(s: WbState, host: Host, side: Boolean, licence: LicenceStatus?, onLicence: ((String) -> LicenceStatus)?) {
    val holder = rememberSaveableStateHolder(); var cannotOpen by remember { mutableStateOf(false) }; var note by remember { mutableStateOf<String?>(null) }; val sel = s.selected; val say: (String) -> Unit = { note = it }
    val edit = s.page == "new" || s.page == "edit"
    Column(Modifier.fillMaxSize()) {
        if (s.page != null) Row(Modifier.padding(start = 24.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) { QuietButton(ui("back"), { s.back() }); if (s.page == "greetings") H2(ui("greetings"), Modifier.padding(start = 16.dp)) }
        if (sel != null && if (s.page != null) s.page in listOf("strength", "kp", "lal", "report") else s.tab in listOf("reading", "dasha", "report")) ClientBar(s, sel)
        Box(Modifier.weight(1f)) { holder.SaveableStateProvider(s.tab + "/" + (s.page ?: "") + "/" + (if (edit) s.editing?.id ?: "" else if (s.tab in listOf("reading", "dasha", "report")) s.selectedId ?: "" else "")) { when {
            edit -> EditChart(s, s.editing, say)
            s.page == "strength" && sel != null -> StrengthScreen(s, sel)
            s.page == "kp" && sel != null -> TablesScreen(s, sel, listOf("kp", "kpcusps", "kphouses"), "panel_kp")
            s.page == "lal" && sel != null -> LalKitabScreen(s, sel)
            s.page == "settings" -> WbSettings(s, host, say)
            s.page == "about" -> AboutScreen(host.version, contactDetail = ui("contact_wb")) { cannotOpen = !host.open(Whatsapp.url("Jyotish Workbench")) }
            s.page == "licence" && licence != null && onLicence != null -> LicenceScreen(licence, onLicence)
            s.page == "report" && sel != null -> ReportScreen(s, sel, host, say)
            s.page == "muhurta" || s.tab == "muhurta" -> MuhurtaScreen(s)
            s.page == "greetings" || s.tab == "greetings" -> { val city = Content.city(s.settings.placeId); GreetingsScreen(remember(s.lang, city) { Almanac(city.place(s.lang), s.lang) }, todayIn(city.place(), s.now), remember { GreetingBook(s.store) }, host, say, clients = s.people(), who = s.me, headed = s.page == "greetings", sendWords = true) }
            s.tab == "charts" -> Clients(s, host, say)
            s.tab == "matching" -> MatchingScreen(s, host, say)
            s.tab == "more" -> MorePage(s, side, licence)
            sel == null -> Page { Body(ui(if (s.charts.isEmpty()) "first_chart" else "choose_client")); AccentButton(ui("clients"), { s.go("charts") }) }
            s.tab == "reading" -> ReadingScreen(s, sel)
            s.tab == "dasha" -> DashaScreen(s, sel)
            s.tab == "report" -> ReportScreen(s, sel, host, say)
        } } }
    }
    if (cannotOpen) NoWhatsappDialog(host) { cannotOpen = false }
    note?.let { NoticeDialog(it) { note = null } }
}

@Composable private fun MorePage(s: WbState, side: Boolean, licence: LicenceStatus?) = Page {
    H1(ui("more")); s.selected?.let { Small(it.name) }
    Column {
        if (s.selected != null) { if (s.selected!!.timeKnown) { OpenRow(ui("strength"), ui("strength_p")) { s.page = "strength" }; OpenRow(ui("panel_kp"), ui("kp_p")) { s.page = "kp" }; OpenRow(ui("lal_kitab")) { s.page = "lal" } }; if (!side) OpenRow(ui("report")) { s.page = "report" } } else Small(ui("choose_client_more"), Modifier.padding(vertical = 8.dp))
        if (!side) { OpenRow(ui("muhurta")) { s.page = "muhurta" }; OpenRow(ui("greetings"), ui("greetings_p")) { s.page = "greetings" } }
        OpenRow(ui("settings"), s.wb.line(s.lang)) { s.page = "settings" }
        if (licence != null && licence !is LicenceStatus.NotOffered) OpenRow(ui("licence")) { s.page = "licence" }
        OpenRow(ui("about")) { s.page = "about" }; if (!side) OpenRow(ui("lock")) { s.lock() }
    }
}

/** Whose chart this is, on every page about one person, with a way to another. */
@Composable private fun ClientBar(s: WbState, rec: ChartRecord) = Column { var other by remember { mutableStateOf(false) }; if (other) OtherClient(s, rec) { other = false }
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Column(Modifier.weight(1f)) { H2(rec.name); Small(rec.line(s.lang, LocalClock24.current)) }; QuietButton(ui("edit"), { s.editing = rec; s.page = "edit" }, end = true); if (s.charts.size > 1) QuietButton(ui("other_client"), { other = true }, end = true) }; Rule() }
/** Turns the open page to another client: type part of a name and choose. */
@Composable private fun OtherClient(s: WbState, rec: ChartRecord, onClose: () -> Unit) { var q by remember { mutableStateOf("") }; val n = Search.normalise(q); val h24 = LocalClock24.current
    AlertDialog(onDismissRequest = onClose, containerColor = Shashwata.colors.ground, title = { H2(ui("other_client")) }, confirmButton = { QuietButton(ui("cancel"), onClose, pad = 12) }, text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) { Field(ui("find_client"), q, { q = it }, Modifier.fillMaxWidth())
        val hits = s.charts.filter { it.id != rec.id && (n.isEmpty() || Search.normalise(it.name).contains(n)) }.sortedByDescending { it.opened }.take(20); hits.forEach { c -> OpenRow(c.name, c.line(s.lang, h24)) { s.turnTo(c); onClose() } }; if (hits.isEmpty()) Body(ui("no_results")) } }) }

/** Opens the chart file. The first time it asks for the passphrase twice, because a slip here would lock the charts for good; a backup can be brought in instead. */
@Composable fun Unlock(s: WbState, host: Host, modifier: Modifier = Modifier) {
    var pass by remember { mutableStateOf("") }; var again by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }; var fresh by remember { mutableStateOf(s.fresh) }; var backup by remember { mutableStateOf<ByteArray?>(null) }; var busy by remember { mutableStateOf(false) }
    // a file that will not open: the version before the last change, a backup, or a new beginning, each of which keeps the old file
    var stuck by remember { mutableStateOf(false) }; var kept by remember { mutableStateOf<String?>(null) }; var earlier by remember { mutableStateOf(false) }; var anew by remember { mutableStateOf(false) }
    val tooShort = ui("pass_short"); val differ = ui("pass_differ"); val wrong = ui("wrong_pass"); val noBackup = ui("not_backup"); val failed = ui("save_failed")
    fun enter() { val b = backup; err = when { b != null -> try { if (s.openInstead(b, pass)) null else wrong } catch (e: Exception) { failed }
        earlier -> try { if (s.openEarlier(pass)) null else wrong } catch (e: Exception) { failed }
        fresh && pass.length < 8 -> tooShort; fresh && pass != again -> differ; else -> try { if (s.unlock(pass)) null else wrong } catch (e: Exception) { failed } } }
    if (busy) LaunchedEffect(Unit) { androidx.compose.runtime.withFrameNanos { }; androidx.compose.runtime.withFrameNanos { }; enter(); busy = false }
    val go = { if (!busy) busy = true }; val ask = fresh && backup == null
    fun other(f: () -> Unit) { pass = ""; again = ""; err = null; backup = null; earlier = false; kept = null; f() }
    val savedAs = ui("saved_as"); val way = backup != null || earlier; val field = remember { FocusRequester() }
    // choosing a way out begins a new page: from its top, with the cursor in the password
    key(way) { Page(modifier, wide = 568) { if (way) LaunchedEffect(Unit) { field.requestFocus() }
        Toran(); Display("Jyotish Workbench"); Ornament(); Body(ui(if (backup != null) "restore_pass" else if (earlier) "earlier_p" else if (fresh) "create_vault" else "unlock_p")); if (ask) Small(ui("pass_note"))
        Field(ui("passphrase"), pass, { pass = it; err = null }, Modifier.fillMaxWidth().focusRequester(field), secret = true, onEnter = if (ask) null else go)
        if (ask) Field(ui("pass_again"), again, { again = it; err = null }, Modifier.fillMaxWidth(), secret = true, onEnter = go)
        Fault(err); AccentButton(ui(if (busy) "calculating" else if (ask) "create" else if (earlier) "open_earlier_do" else "unlock"), go, enabled = !busy)
        val fromBackup = { host.pick { _, b -> if (EncryptedVault.isBackup(b)) other { backup = b } else err = noBackup } }
        if (fresh) QuietButton(ui("restore"), fromBackup)
        else if (way) QuietButton(ui("other_ways"), { other { stuck = true } })
        else if (!stuck) QuietButton(ui("cannot_open"), { stuck = true })
        else Column { H2(ui("cannot_open"), Modifier.padding(top = 8.dp)); Small(ui("cannot_open_p"), Modifier.padding(vertical = 4.dp))
            if (s.hasEarlier) OpenRow(ui("open_earlier"), ui("open_earlier_p")) { other { earlier = true } }
            OpenRow(ui("restore"), ui("restore_p")) { fromBackup() }; OpenRow(ui("keep_file"), ui("keep_file_p")) { kept = null; try { val b = s.disk.read(s.file); if (b == null) kept = failed else host.save("workbench-old-file.shv", b) { n -> if (n != null) kept = savedAs.replace("{n}", n) } } catch (e: Exception) { kept = failed } }; kept?.let { Body(it, Modifier.padding(vertical = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }) }; OpenRow(ui("start_anew"), ui("start_anew_p")) { anew = true } }
        LanguageChoice(s.lang) { s.chooseLang(it) }; Small(ui("no_network"))
    } }
    if (anew) ConfirmDialog(ui("start_anew_q"), ui("start_anew"), { try { s.setAside(); other { fresh = true; stuck = false } } catch (e: Exception) { err = failed } }, { anew = false })
}

@Composable private fun WbSettings(s: WbState, host: Host, say: (String) -> Unit) { val lang = s.lang; val book = remember { GreetingBook(s.store) }; var me by remember { mutableStateOf(s.me) }
    var p1 by remember { mutableStateOf("") }; var p2 by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }; val short = ui("pass_short"); val differ = ui("pass_differ"); val changed = ui("pass_changed"); val failed = ui("save_failed"); val h24 = LocalClock24.current
    Page(gap = 16) {
        H1(ui("settings")); Column { Label(ui("language")); LanguageChoice(lang) { s.chooseLang(it) } }; LabelledChoice(ui("appearance"), listOf("system" to ui("system"), "light" to ui("light"), "dark" to ui("dark")), s.theme, { s.theme = it; s.settings.theme = it })
        H2(ui("calculation"))
        LabelledChoice(ui("ayanamsa"), WorkbenchSettings.AYANAMSAS.map { it to ((Content.terms[it] ?: Content.terms[it + "_ayanamsa"])?.label(lang) ?: it) }, s.wb.ayanamsa, { s.apply(s.wb.copy(ayanamsa = it)) })
        LabelledChoice(ui("node"), listOf(false to ui("mean_node"), true to ui("true_node")), s.wb.trueNode, { s.apply(s.wb.copy(trueNode = it)) })
        LabelledChoice(ui("house_system"), HouseSystem.entries.map { it.name to ui("hs_" + it.name.lowercase()) }, s.wb.houseSystem, { s.apply(s.wb.copy(houseSystem = it)) }); Small(ui("settings_all"))
        LabelledChoice(ui("style"), Style.entries.map { it.id to ui(it.id) }, s.style, s::chooseStyle); SwitchRow(ui("show_degrees"), s.degrees, s::chooseDegrees)
        H2(ui("report_name")); Small(ui("report_name_p")); SenderFields(me, { me = it; s.me = it }, book, host, say)
        H2(ui("backup")); BackupRow(s, host, say)
        H2(ui("change_pass")); Field(ui("new_pass"), p1, { p1 = it; err = null }, Modifier.fillMaxWidth(), secret = true); Field(ui("pass_again"), p2, { p2 = it; err = null }, Modifier.fillMaxWidth(), secret = true); Fault(err)
        QuietButton(ui("change_pass"), { err = if (p1.length < 8) short else if (p1 != p2) differ else try { s.vault!!.changePassphrase(p1); p1 = ""; p2 = ""; say(changed); null } catch (e: Exception) { failed } })
        host.ExtraSettings(); Small(ui("no_network"))
    }
}

/** The encrypted copy first; the plain file for other programs comes with a sentence about what it is. */
@Composable fun BackupRow(s: WbState, host: Host, say: (String) -> Unit) { val saved = ui("saved_as"); val failed = ui("save_failed"); val lang = s.lang; var plain by remember { mutableStateOf(false) }; var pick by remember { mutableStateOf<ByteArray?>(null) }; val added = ui("charts_added"); val same = ui("charts_same"); val both = ui("charts_both"); val mark = ui("from_backup")
    fun told(m: EncryptedVault.Merged) = listOfNotNull(added.replace("{n}", m.added.toString()).takeIf { m.added > 0 || m.same + m.both == 0 }, same.replace("{n}", m.same.toString()).takeIf { m.same > 0 }, both.replace("{n}", m.both.toString()).replace("{m}", mark).takeIf { m.both > 0 }).joinToString(" ")
    val age = if (s.backupAt == 0L) -1 else ((s.now - s.backupAt) / 86_400_000L).toInt()
    Column { Small(if (age < 0) ui("backup_never") else ui("backup_last").replace("{n}", isoNow("Asia/Kolkata", s.backupAt).let { val (y, m, d) = dayOf(it); Content.longDate(y, m, d, lang) }))
        if (s.charts.isNotEmpty()) QuietButton(ui("backup_now"), { try { host.save("workbench-backup.shv", s.vault!!.backup()) { n -> if (n != null) { s.backedUp(); say(saved.replace("{n}", n)) } } } catch (e: Exception) { say(failed) } })
        QuietButton(ui("restore_or_import"), { host.pick { _, b -> if (EncryptedVault.isBackup(b)) pick = b else try { say(told(s.merge(ChartFormat.import(b.decodeToString()), mark))) } catch (e: Readable) { say(e.text(lang)) } catch (e: Exception) { say(failed) } } })
        if (s.charts.isNotEmpty()) QuietButton(ui("export"), { plain = true }) }
    if (plain) ConfirmDialog(ui("export_warn"), ui("export"), { try { host.save("charts.json", ChartFormat.export(s.charts).encodeToByteArray()) { n -> if (n != null) say(saved.replace("{n}", n)) } } catch (e: Exception) { say(failed) } }, { plain = false })
    pick?.let { b -> var pass by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }; val wrong = ui("wrong_pass")
        AlertDialog(onDismissRequest = { pick = null }, containerColor = Shashwata.colors.ground, title = { H2(ui("restore")) }, text = { Column { Body(ui("restore_pass")); Field(ui("passphrase"), pass, { pass = it; err = null }, Modifier.fillMaxWidth(), secret = true); Fault(err) } }, dismissButton = { QuietButton(ui("cancel"), { pick = null }, pad = 12) },
            confirmButton = { QuietButton(ui("open"), { err = try { val n = s.vault!!.restore(b, pass, mark); s.charts = s.vault!!.list(); pick = null; say(told(n)); null } catch (e: EncryptedVault.WrongPassphrase) { wrong } catch (e: Exception) { failed } }, pad = 12) }) }
}

@Composable fun MethodDialog(slugOrTerm: String, onClose: () -> Unit) {
    val slug = if (MethodDocs.load(slugOrTerm) != null) slugOrTerm else MethodDocs.slugs().firstOrNull { slugOrTerm.contains(it) || it.contains(slugOrTerm) }
    val text = slug?.let { MethodDocs.load(it) } ?: ui("no_results"); val c = Shashwata.colors
    AlertDialog(onDismissRequest = onClose, containerColor = c.ground, confirmButton = { QuietButton(ui("close"), onClose, pad = 12) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()).widthIn(min = 280.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { Markdown(text) } })
}
