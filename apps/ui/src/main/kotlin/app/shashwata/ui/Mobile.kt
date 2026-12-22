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
    data class Checklist(val entry: DateEntry) : Route
    data class Entry(val kind: String, val id: String) : Route
    object BirthStar : Route
    object Settings : Route
    object About : Route
}

/** All state of the phone app. It outlives a rotation; what the person chose is in [store], private to the app. */
class MobileState(val store: KeyValueStore, private val systemLang: Lang = Lang.En) {
    val settings = Settings(store); val people = People(store); val ticks = Checklists(store)
    var setupDone by mutableStateOf(settings.setupDone)
    var lang by mutableStateOf(if (store.get("lang") == null) systemLang else settings.lang); var placeId by mutableStateOf(settings.placeId); var theme by mutableStateOf(settings.theme)
    var remind by mutableStateOf(settings.remindObservances); var hour by mutableStateOf(settings.reminderHour)
    var now by mutableStateOf(System.currentTimeMillis())
    var tab by mutableStateOf("today"); val stack = mutableStateListOf<Route>()
    var date by mutableStateOf<Triple<Int, Int, Int>?>(null); var asMonth by mutableStateOf(false); var year by mutableStateOf(0); var month by mutableStateOf(0)
    val city get() = Content.city(placeId)
    fun today() = todayIn(city.place(), now)

    fun chooseLang(l: Lang) { lang = l; settings.lang = l }
    fun choosePlace(c: City) { placeId = c.id; settings.placeId = c.id }
    fun chooseTheme(t: String) { theme = t; settings.theme = t }
    fun chooseRemind(on: Boolean) { remind = on; settings.remindObservances = on }
    fun chooseHour(h: Int) { hour = h; settings.reminderHour = h }
    fun finishSetup() { settings.lang = lang; settings.placeId = placeId; settings.setupDone = true; setupDone = true }

    fun go(t: String) { if (t == tab) { stack.clear(); if (t == "today") date = null } else { stack.clear(); tab = t } }
    fun open(r: Route) { stack.add(r) }
    val canGoBack get() = stack.isNotEmpty() || tab != "today" || date != null
    /** One step back: out of a page, back to today's date, then to the first tab. */
    fun back() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) else if (tab != "today") tab = "today" else date = null }
    /** Opens the checklist a tapped reminder was about; anything else opens the people list or today. */
    fun openReminder(key: String) { stack.clear(); val p = key.split('/')
        when { p.size == 3 && p[0] == "obs" -> { tab = "today"; date = null; open(Route.Checklist(DateEntry(p[2], p[1], "festival", Content.observance(p[1], lang)))) }
            p.size >= 2 && p[0] == "person" -> tab = "people"; else -> tab = "today" } }
}

/** What only the phone itself can do for the shared screens. */
interface MobileHost {
    val version: String
    /** False when the person or the system has turned this app's notifications off. */
    val notificationsOn: Boolean
    fun askForNotifications()
    fun openNotificationSettings()
    /** Opens an address outside the app; false when nothing on the phone can. */
    fun open(url: String): Boolean
    /** Works the reminders out again after a change to place, language, hour, switch or people. */
    fun replan()
}

private val TABS = listOf("today", "dates", "people", "guide", "more")

/**
 * The free phone app: five words at the foot of a phone, the same five down the side of a tablet. [insets] keeps clear of the system bars;
 * [typing] keeps the page above the keyboard.
 */
@Composable fun MobileApp(s: MobileState, host: MobileHost, insets: Modifier = Modifier, typing: Modifier = Modifier) {
    ExplainHost(s.lang) {
        Box(Modifier.fillMaxSize().background(Shashwata.colors.ground)) { Box(insets.fillMaxSize()) {
            if (!s.setupDone) SetupScreen(s.lang, { s.lang = it }, s.placeId, { s.placeId = it.id }, s.remind, { s.chooseRemind(it); if (it) host.askForNotifications() }, { s.finishSetup(); host.replan() }, typing)
            else BoxWithConstraints(Modifier.fillMaxSize()) {
                OnBack(s.canGoBack) { s.back() }
                if (maxWidth >= 600.dp) Row(Modifier.fillMaxSize()) { Tabs(s, side = true); Box(Modifier.weight(1f).fillMaxHeight().then(typing)) { Screen(s, host) } }
                else Column(Modifier.fillMaxSize()) { Box(Modifier.weight(1f).fillMaxWidth().then(typing)) { Screen(s, host) }; Rule(); Tabs(s, side = false) }
            }
        } }
    }
}

@Composable private fun Tabs(s: MobileState, side: Boolean) {
    val c = Shashwata.colors
    @Composable fun tab(t: String, m: Modifier) { val on = s.tab == t
        Column(m.selectable(on, role = Role.Tab) { s.go(t) }.heightIn(min = 56.dp).padding(horizontal = if (side) 24.dp else 2.dp), horizontalAlignment = if (side) Alignment.Start else Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(Modifier.width(24.dp).height(2.dp).background(if (on) c.accent else c.ground)); Spacer(Modifier.height(6.dp))
            Text(ui(if (t == "people") "people_tab" else t), style = Type.label, color = if (on) c.text else c.muted, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
    CappedText { if (side) Column(Modifier.fillMaxHeight().width(168.dp).padding(top = 24.dp).selectableGroup()) { TABS.forEach { tab(it, Modifier.fillMaxWidth()) } }
    else Row(Modifier.fillMaxWidth().selectableGroup()) { TABS.forEach { tab(it, Modifier.weight(1f)) } } }
}

@Composable private fun Screen(s: MobileState, host: MobileHost) {
    val holder = rememberSaveableStateHolder(); val top = s.stack.lastOrNull(); val alm = remember(s.placeId, s.lang) { Almanac(s.city.place(s.lang), s.lang) }
    var cannotOpen by remember { mutableStateOf(false) }
    val talk: (String) -> Unit = { cannotOpen = !host.open(Whatsapp.url(it)) }
    if (top != null) Column(Modifier.fillMaxSize()) {
        QuietButton(ui("back"), { s.back() }, Modifier.padding(start = 24.dp, top = 4.dp))
        holder.SaveableStateProvider("${s.stack.size}/$top") { when (top) {
            is Route.Checklist -> ChecklistScreen(top.entry, s.ticks)
            is Route.Entry -> EntryScreen(top.kind, top.id, onTalk = talk)
            Route.BirthStar -> BirthStarScreen(s.settings, nowMillis = s.now)
            Route.Settings -> MobileSettings(s, host)
            Route.About -> AboutScreen(host.version)
        } }
    } else holder.SaveableStateProvider(s.tab) { when (s.tab) {
        "today" -> TodayScreen(alm, s.now, date = s.date, onDate = { s.date = it }, onPlace = { s.open(Route.Settings) }, onOpenChecklist = { s.open(Route.Checklist(it)) })
        "dates" -> { val t = s.today(); val y = if (s.year == 0) t.first else s.year; val m = if (s.month == 0) t.second else s.month
            val header: @Composable () -> Unit = { Choice(listOf(false to ui("list"), true to ui("calendar")), s.asMonth, { s.asMonth = it }) }
            if (s.asMonth) MonthScreen(alm, y, m, { ny, nm -> if (ny in 1900..2099) { s.year = ny; s.month = nm } }, today = t, onDay = { d -> s.date = Triple(y, m, d); s.tab = "today" }, header = header)
            else DatesScreen(alm, y, todayIso = isoOf(t), onYear = { s.year = it; if (s.month == 0) s.month = t.second }, header = header, onOpen = { s.open(Route.Checklist(it)) }) }
        "people" -> PeopleScreen(s.people, s.settings, s.now, { host.replan() }, onRemind = { if (!host.notificationsOn) host.askForNotifications() })
        "guide" -> GuideScreen(onOpen = { s.open(Route.Entry(it.kind, it.id)) }, onTalk = talk)
        else -> Page { H1(ui("more")); Column { OpenRow(ui("birth_star")) { s.open(Route.BirthStar) }; OpenRow(ui("settings"), s.city.label(s.lang)) { s.open(Route.Settings) }; TalkRow("", talk); OpenRow(ui("about")) { s.open(Route.About) } }
            Small(ui("no_network")) }
    } }
    if (cannotOpen) NoticeDialog(ui("no_whatsapp") + "\n+$WHATSAPP_NUMBER") { cannotOpen = false }
}

@Composable private fun MobileSettings(s: MobileState, host: MobileHost) {
    Page(gap = 20) {
        H1(ui("settings"))
        Column { Label(ui("language")); LanguageChoice(s.lang) { s.chooseLang(it); host.replan() }; if (s.lang.review.startsWith("native")) Small(ui("fallback_long")) }
        CityPicker(s.placeId, { s.choosePlace(it); s.date = null; host.replan() })
        SwitchRow(ui("remind_obs"), s.remind, { s.chooseRemind(it); if (it) host.askForNotifications(); host.replan() })
        Column { Label(ui("remind_hour")); Choice((5..9).map { it to hhmm(it * 60, LocalClock24.current) }, s.hour, { s.chooseHour(it); host.replan() }) }
        if (!host.notificationsOn && (s.remind || s.people.all().any { it.remind })) Column { Body(ui("remind_blocked")); QuietButton(ui("remind_open"), { host.openNotificationSettings() }) }
        Column { Label(ui("appearance")); Choice(listOf("system" to ui("system"), "light" to ui("light"), "dark" to ui("dark")), s.theme, { s.chooseTheme(it) }) }
    }
}
