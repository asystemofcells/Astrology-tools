package app.shashwata.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/** What a page inside a tab is showing. The tabs themselves are the five words at the foot of the screen. */
sealed interface Route {
    data class Observance(val entry: DateEntry) : Route
    data class Entry(val kind: String, val id: String) : Route
    data class OnePerson(val id: String) : Route
    /** [id] null: someone new. */
    data class EditPerson(val id: String?) : Route
    /** [entry] null: opened by itself. */
    data class Greeting(val entry: DateEntry?) : Route
    object BirthStar : Route
    object Settings : Route
    object City : Route
    object About : Route
    object Licence : Route
}

/** All state of the Panchang app on every system. It outlives a rotation; what the person chose is in [store], private to the app. */
class MobileState(val store: KeyValueStore, private val systemLang: Lang = Lang.En) {
    val settings = Settings(store); val people = People(store); val ticks = Checklists(store); val bells = Bells(store)
    var setupDone by mutableStateOf(settings.setupDone)
    var lang by mutableStateOf(if (store.get("lang") == null) systemLang else settings.lang); var placeId by mutableStateOf(settings.placeId); var theme by mutableStateOf(settings.theme)
    /** False until a place has been chosen on the first screen. */
    var placeChosen by mutableStateOf(store.get("place") != null)
    var choice by mutableStateOf(ReminderChoice.from(settings, bells)); var months by mutableStateOf(settings.months)
    var now by mutableStateOf(nowMillis()); var family by mutableStateOf(people.all())
    var tab by mutableStateOf("today"); val stack = mutableStateListOf<Route>()
    var date by mutableStateOf<Day?>(null); var asMonth by mutableStateOf(false); var year by mutableStateOf(0); var month by mutableStateOf(0); private var left = 0L
    val city get() = Content.city(placeId)
    fun today() = todayIn(city.place(), now)

    fun chooseLang(l: Lang) { lang = l; settings.lang = l }
    fun choosePlace(c: City) { placeId = c.id; settings.placeId = c.id; placeChosen = true }
    fun chooseTheme(t: String) { theme = t; settings.theme = t }
    fun chooseMonths(m: String) { months = m; settings.months = m }
    fun remindFestivals(on: Boolean) { settings.remindObservances = on; reread() }
    fun remindEkadashi(on: Boolean) { settings.remindEkadashi = on; reread() }
    fun remindVrata(on: Boolean) { settings.remindVrata = on; reread() }
    fun remindOther(on: Boolean) { settings.remindOther = on; reread() }
    fun remindWhen(w: String) { settings.remindWhen = w; reread() }
    fun remindHour(h: Int) { settings.reminderHour = h; reread() }
    fun bell(id: String, on: Boolean) { bells.set(id, on); reread() }
    private fun reread() { choice = ReminderChoice.from(settings, bells) }
    fun savePerson(p: Person) { people.add(p); family = people.all() }
    fun removePerson(id: String) { people.remove(id); family = people.all() }
    fun finishSetup() { settings.lang = lang; settings.placeId = placeId; placeChosen = true; settings.setupDone = true; setupDone = true }

    fun go(t: String) { if (t == tab) { stack.clear(); if (t == "today") date = null } else { stack.clear(); tab = t } }
    fun open(r: Route) { stack.add(r) }
    val canGoBack get() = stack.isNotEmpty() || tab != "today" || date != null
    /** One step back: out of a page, back to today's date, then to the first tab. */
    fun back() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) else if (tab != "today") tab = "today" else date = null }
    /** Opens the page a tapped reminder or widget was about; anything else opens the person or today. */
    fun openReminder(key: String) { stack.clear(); val p = key.split('/')
        when { p.size >= 3 && p[0] == "obs" && p[2].length == 10 -> { tab = "today"; date = null; open(Route.Observance(DateEntry(p[2], p[1], "festival", Content.observance(p[1], lang)))) }
            p.size >= 2 && p[0] == "person" -> { tab = "people"; if (family.any { it.id == p[1] }) open(Route.OnePerson(p[1])) }; else -> { tab = "today"; date = null } } }
    /** Called when the app leaves the screen and when it comes back: after four hours, or on another day, it opens on today again. */
    fun leaving() { left = nowMillis() }
    fun returning() { val before = todayIn(city.place(), if (left == 0L) now else left); now = nowMillis(); if (left != 0L && (now - left > 4 * 3_600_000L || today() != before) && stack.none { it is Route.EditPerson }) { stack.clear(); tab = "today"; date = null }; left = 0L }
}

private val TABS = listOf("today", "dates", "people", "guide", "more")
private fun tabWord(t: String) = when (t) { "people" -> "people_tab"; "charts" -> "clients"; else -> t }

/** The names of the main parts, at the foot of a phone or down the side of a wide window ([slim]: the word under the symbol, for a tablet). Shared by both apps. */
@Composable fun TabBar(tabs: List<String>, tab: String, side: Boolean, onGo: (String) -> Unit, slim: Boolean = false, foot: (@Composable () -> Unit)? = null) {
    val c = Shashwata.colors
    @Composable fun one(t: String, m: Modifier) { val on = tab == t; val tint = if (on) c.accent else c.muted
        if (side && !slim) Row(m.selectable(on, role = Role.Tab) { onGo(t) }.heightIn(min = 52.dp).padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Glyph(t, tint, on, Modifier.size(22.dp)); Text(ui(tabWord(t)), style = Type.bodyText, color = if (on) c.text else c.muted, maxLines = 2) }
        else Column(m.selectable(on, role = Role.Tab) { onGo(t) }.heightIn(min = 60.dp).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.width(24.dp).height(2.dp).background(if (on) c.accent else c.ground)); Spacer(Modifier.height(5.dp)); Glyph(t, tint, on, Modifier.size(22.dp)); Spacer(Modifier.height(2.dp))
            Text(ui(tabWord(t)), style = Type.label, color = if (on) c.text else c.muted, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
    CappedText { if (side) Column(Modifier.fillMaxHeight().width(if (slim) 104.dp else 196.dp).padding(top = 20.dp).selectableGroup()) { tabs.forEach { one(it, Modifier.fillMaxWidth()) }; if (foot != null) { Spacer(Modifier.weight(1f)); foot() } }
    else Row(Modifier.fillMaxWidth().selectableGroup()) { tabs.forEach { one(it, Modifier.weight(1f)) } } }
}

/**
 * The Panchang app: five parts at the foot of a phone, the same five down the side of a tablet or a computer. [insets] keeps clear of the system
 * bars; [typing] keeps the page above the keyboard. [licence] is there only on a computer, and only in a build that is sold.
 */
@Composable fun MobileApp(s: MobileState, host: Host, insets: Modifier = Modifier, typing: Modifier = Modifier, licence: LicenceStatus? = null, onLicence: ((String) -> LicenceStatus)? = null) {
    ExplainHost(s.lang) {
        Box(Modifier.watched().fillMaxSize().background(Shashwata.colors.ground)) { Box(insets.fillMaxSize()) {
            if (!s.setupDone) SetupScreen(s.lang, { s.lang = it }, if (s.placeChosen) s.placeId else null, { s.placeId = it.id; s.placeChosen = true }, if (host.canRemind) s.choice.festivals else null, { s.remindFestivals(it); if (it) host.askForNotifications() }, { s.finishSetup(); host.replan() }, typing)
            else if (licence is LicenceStatus.TrialEnded && onLicence != null) LicenceScreen(licence, onLicence)
            else BoxWithConstraints(Modifier.fillMaxSize()) {
                OnBack(s.canGoBack) { s.back() }; val wide = maxWidth
                if (maxWidth >= 600.dp) Row(Modifier.fillMaxSize()) { TabBar(TABS, s.tab, side = true, s::go, slim = wide < 1000.dp); Box(Modifier.width(1.dp).fillMaxHeight().background(Shashwata.colors.rule)); Box(Modifier.weight(1f).fillMaxHeight().then(typing)) { CompositionLocalProvider(LocalSide provides true) { Screen(s, host, licence, onLicence) } } }
                else Column(Modifier.fillMaxSize()) { Box(Modifier.weight(1f).fillMaxWidth().then(typing)) { Screen(s, host, licence, onLicence) }; Rule(); TabBar(TABS, s.tab, side = false, s::go) }
            }
        } }
    }
}

@Composable private fun Screen(s: MobileState, host: Host, licence: LicenceStatus?, onLicence: ((String) -> LicenceStatus)?) {
    val holder = rememberSaveableStateHolder(); val top = s.stack.lastOrNull(); val alm = remember(s.placeId, s.lang) { Almanac(s.city.place(s.lang), s.lang) }; val today = s.today(); val h24 = LocalClock24.current
    var cannotOpen by remember { mutableStateOf(false) }; var note by remember { mutableStateOf<String?>(null) }; var removing by remember { mutableStateOf<Person?>(null) }
    val talk: (String) -> Unit = { cannotOpen = !host.open(Whatsapp.url(it)) }; val copied = ui("copied")
    val share: (String) -> Unit = { if (!host.share(it)) { host.copy(it); note = copied } }; val observe: (DateEntry) -> Unit = { s.open(Route.Observance(it)) }
    if (top != null) Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) { QuietButton(ui("back"), { s.back() }); if (top is Route.Greeting && !LocalSide.current) H2(ui("greetings"), Modifier.padding(start = 16.dp)); Spacer(Modifier.weight(1f))
            if (top is Route.Observance) { val e = top.entry
                if (e.rule != "person" && e.kind != "pitru") { val on = s.choice.wants(if (e.rule.isEmpty()) remember(e, alm) { alm.entry(e.id, e.date) ?: e } else e); if (host.canRemind) IconButton("bell", ui("remind") + ": " + ui(if (on) "on" else "off"), { s.bell(e.id, !on); if (!on) host.askForNotifications(); host.replan() }, on) }
                IconButton("share", ui("share"), { share(shareText(e, alm, h24)) }) } }
        Box(Modifier.weight(1f)) { holder.SaveableStateProvider("${s.stack.size}/$top") { when (top) {
            is Route.Observance -> ObservanceScreen(top.entry, alm, s.ticks, today = today, onGuide = { s.open(Route.Entry("guide", it)) }, onGreet = { s.open(Route.Greeting(it)) })
            is Route.Greeting -> GreetingsScreen(alm, today, remember { GreetingBook(s.store) }, host, { note = it }, start = top.entry, headed = !LocalSide.current)
            is Route.Entry -> EntryScreen(top.kind, top.id, onTalk = talk)
            is Route.OnePerson -> s.family.firstOrNull { it.id == top.id }?.let { p -> PersonScreen(p, s.city.place(), today, s.months, { s.savePerson(p.copy(remind = it)); if (it) host.askForNotifications(); host.replan() }, { s.open(Route.EditPerson(p.id)) }, { removing = p }, observe, share, host.canRemind) }
            is Route.EditPerson -> EditPerson(s.family.firstOrNull { it.id == top.id }, s.placeId, today, s.months, host.canRemind, { s.back() }, { p -> s.savePerson(p); s.back(); if (top.id == null) s.open(Route.OnePerson(p.id)); if (p.remind) host.askForNotifications(); host.replan() })
            Route.BirthStar -> BirthStarScreen(s.settings, nowMillis = s.now)
            Route.Settings -> MobileSettings(s, host) { note = it }
            Route.City -> Page { H1(ui("city")); CityPicker(s.placeId, { s.choosePlace(it); s.date = null; host.replan(); s.back() }, openAtFirst = true) }
            Route.About -> AboutScreen(host.version, onContact = { talk("") })
            Route.Licence -> if (licence != null && onLicence != null) LicenceScreen(licence, onLicence)
        } } }
    } else holder.SaveableStateProvider(s.tab) { when (s.tab) {
        "today" -> TodayScreen(alm, s.now, date = s.date, onDate = { s.date = it }, onPlace = { s.open(Route.City) }, onOpen = observe, onShare = share, months = s.months, onMonths = { s.open(Route.Settings) })
        "dates" -> { val y = if (s.year == 0) today.first else s.year; val m = if (s.month == 0) today.second else s.month
            val header: @Composable () -> Unit = { Choice(listOf(false to ui("list"), true to ui("calendar")), s.asMonth, { s.asMonth = it }) }
            if (s.asMonth) MonthScreen(alm, y, m, { ny, nm -> if (ny in 1900..2099) { s.year = ny; s.month = nm } }, today = today, onDay = { d -> s.date = Triple(y, m, d); s.tab = "today" }, header = header)
            else DatesScreen(alm, y, todayIso = isoOf(today), onYear = { s.year = it; if (s.month == 0) s.month = today.second }, header = header, onOpen = observe) }
        "people" -> PeopleScreen(s.family, s.city.place(), today, { s.open(Route.OnePerson(it.id)) }, { s.open(Route.EditPerson(null)) }, damaged = s.store.get("people.damaged") != null && s.family.isEmpty())
        "guide" -> GuideScreen(onOpen = { s.open(Route.Entry(it.kind, it.id)) })
        else -> Page { H1(ui("more")); Column { OpenRow(ui("greetings"), ui("greetings_p")) { s.open(Route.Greeting(null)) }; OpenRow(ui("birth_star")) { s.open(Route.BirthStar) }; OpenRow(ui("settings"), s.city.label(s.lang)) { s.open(Route.Settings) }
            if (licence != null && licence !is LicenceStatus.NotOffered) OpenRow(ui("licence")) { s.open(Route.Licence) }; ContactRow { talk("") }; OpenRow(ui("about")) { s.open(Route.About) } }
            Small(ui("no_network")) }
    } }
    if (cannotOpen) NoWhatsappDialog(host) { cannotOpen = false }
    note?.let { NoticeDialog(it) { note = null } }
    removing?.let { p -> ConfirmDialog(ui("delete_q").replace("{n}", p.name), ui("delete"), { while (s.stack.isNotEmpty()) s.back(); s.removePerson(p.id); host.replan() }, { removing = null }) }
}

@Composable private fun MobileSettings(s: MobileState, host: Host, say: (String) -> Unit) { val lang = s.lang; val saved = ui("saved_as"); val failed = ui("save_failed"); val added = ui("people_added")
    Page(gap = 20) {
        H1(ui("settings"))
        CityPicker(s.placeId, { s.choosePlace(it); s.date = null; host.replan() })
        Column { Label(ui("language")); LanguageChoice(s.lang) { s.chooseLang(it); host.replan() }; if (s.lang.review.startsWith("native")) Small(ui("fallback_long")) }
        LabelledChoice(ui("month_names"), listOf("purnimanta" to ui("purnimanta"), "amanta" to ui("amanta")), s.months, { s.chooseMonths(it); host.replan() }); Small(ui(if (s.months == "amanta") "amanta_p" else "purnimanta_p"))
        if (host.canRemind) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { H2(ui("reminders")); fun set(on: Boolean, f: (Boolean) -> Unit) { f(on); if (on) host.askForNotifications(); host.replan() }
            if (!host.notificationsOn && (s.choice.let { it.festivals || it.ekadashi || it.vrata || it.other } || s.family.any { it.remind })) Column { Fault(ui("remind_blocked")); QuietButton(ui("remind_open"), { host.openNotificationSettings() }) }
            Column { SwitchRow(ui("festivals"), s.choice.festivals, { set(it, s::remindFestivals) }); SwitchRow(Content.observance("ekadashi_s", lang), s.choice.ekadashi, { set(it, s::remindEkadashi) }); SwitchRow(ui("remind_vrata"), s.choice.vrata, { set(it, s::remindVrata) }); SwitchRow(ui("remind_other"), s.choice.other, { set(it, s::remindOther) }) }
            LabelledChoice(ui("remind_when"), listOf("both" to ui("when_both"), "eve" to ui("when_eve"), "day" to ui("when_day")), s.choice.whenWord, { s.remindWhen(it); host.replan() })
            LabelledChoice(ui("remind_hour"), (5..9).map { it to hhmm(it * 60, LocalClock24.current) }, s.choice.hour, { s.remindHour(it); host.replan() }); Small(ui("remind_late")) }
        LabelledChoice(ui("appearance"), listOf("system" to ui("system"), "light" to ui("light"), "dark" to ui("dark")), s.theme, { s.chooseTheme(it) })
        host.ExtraSettings()
        Column { H2(ui("keep_copy")); Small(ui("keep_copy_p"), Modifier.padding(top = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                if (s.family.isNotEmpty()) QuietButton(ui("save_copy"), { try { host.save("panchang-family.json", s.people.export().encodeToByteArray()) { n -> if (n != null) say(saved.replace("{n}", n)) } } catch (e: Exception) { say(failed) } })
                QuietButton(ui("open_copy"), { host.pick { _, b -> try { val n = s.people.import(b.decodeToString()); s.family = s.people.all(); host.replan(); say(added.replace("{n}", n.toString())) } catch (e: Readable) { say(e.text(lang)) } catch (e: Exception) { say(failed) } } }) } }
    }
}
