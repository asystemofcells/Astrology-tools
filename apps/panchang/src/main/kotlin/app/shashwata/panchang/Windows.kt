package app.shashwata.panchang

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*
import app.shashwata.ui.*

/** Shown in About and in the package's own details. */
const val VERSION = "1.0.0"

/** What opens from the tray: the day line, the five limbs with their end times, and the next three observances. Nothing else. */
@Composable fun Popover(state: AppState, onOpenMain: () -> Unit, onClose: () -> Unit) {
    val lang = state.lang; val today = state.today(); val alm = state.almanac; val (y, m, d) = today
    val data = computed(today, state.placeId, lang) { alm.day(y, m, d) to alm.next(y, m, d, 3) }
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column { H2(Content.fullDate(isoOf(today), lang)); Small(alm.place.name) }
        data?.let { (p, next) ->
            DayLineView(dayLine(p, alm.place, state.now)); Limbs(p, alm.place)
            H2(ui("next_three")); UpcomingList(next) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { AccentButton(ui("open"), onOpenMain); QuietButton(ui("close"), onClose) }
    }
}

@Composable fun MainWindow(state: AppState) {
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground)) {
        if (!state.setupDone) { SetupScreen(state.lang, { state.lang = it }, state.placeId, { state.placeId = it.id }, state.remind, { state.remind = it },
            { state.settings.lang = state.lang; state.settings.placeId = state.placeId; state.settings.remindObservances = state.remind; state.settings.setupDone = true; state.setupDone = true }); return@Column }
        var licence by remember { mutableStateOf(state.licence()) }; val ended = licence is LicenceStatus.TrialEnded; val sold = licence !is LicenceStatus.NotOffered
        var tab by remember { mutableStateOf("today") }; val today = state.today(); var date by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
        var year by remember { mutableStateOf(today.first) }; var month by remember { mutableStateOf(today.second) }; var checklist by remember { mutableStateOf<DateEntry?>(null) }
        val tabs = listOf("today", "month", "dates", "people", "guide", "birth_star", "settings", "about") + if (sold) listOf("licence") else emptyList()
        val enter: (String) -> LicenceStatus = { Licensing.enter(state.store, it, PRODUCT, Licensing.PUBLIC_KEY_BASE64, state.todayIso()).also { licence = state.licence() } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Choice(if (ended) listOf("licence" to ui("licence")) else tabs.map { it to ui(it) }, if (ended) "licence" else tab, { tab = it; checklist = null; if (it == "today") date = null }, Modifier.weight(1f))
            when (val l = licence) { is LicenceStatus.Trial -> Small(ui("trial_days").replace("{n}", l.daysLeft.toString())); is LicenceStatus.Licensed -> Small(ui("licensed_to").replace("{n}", l.licence.holder)); else -> {} }
        }
        Rule()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val c = checklist
            if (ended) LicenceScreen(licence, enter)
            else if (c != null) Column { QuietButton(ui("back"), { checklist = null }, Modifier.padding(start = 24.dp)); ChecklistScreen(c, state.ticks) }
            else when (tab) {
                "today" -> TodayScreen(state.almanac, state.now, date = date, onDate = { date = it }, onPlace = { tab = "settings" }, onOpenChecklist = { checklist = it })
                "month" -> MonthScreen(state.almanac, year, month, { y, m -> if (y in 1900..2099) { year = y; month = m } }, today = today, onDay = { d -> date = Triple(year, month, d); tab = "today" })
                "dates" -> DatesScreen(state.almanac, year, todayIso = isoOf(today), onYear = { year = it }, onOpen = { checklist = it })
                "people" -> PeopleScreen(state.people, state.settings, state.now, { state.peopleVersion++ })
                "guide" -> GuideScreen()
                "birth_star" -> BirthStarScreen(state.settings, nowMillis = state.now)
                "about" -> AboutScreen(VERSION)
                "settings" -> SettingsPane(state)
                else -> LicenceScreen(licence, enter)
            }
        }
    }
}

@Composable fun SettingsPane(state: AppState) {
    var login by remember { mutableStateOf(launchOn()) }
    Page(gap = 20) {
        H1(ui("settings"))
        Column { Label(ui("language")); LanguageChoice(state.lang) { state.lang = it; state.settings.lang = it }; if (state.lang.review.startsWith("native")) Small(ui("fallback_long")) }
        CityPicker(state.placeId, { state.placeId = it.id; state.settings.placeId = it.id })
        SwitchRow(ui("remind_obs"), state.remind, { state.remind = it; state.settings.remindObservances = it })
        Column { Label(ui("remind_hour")); Choice((5..9).map { it to hhmm(it * 60) }, state.hour, { state.hour = it; state.settings.reminderHour = it }) }
        Column { Label(ui("appearance")); Choice(listOf("system" to ui("system"), "light" to ui("light"), "dark" to ui("dark")), state.theme, { state.theme = it; state.settings.theme = it }) }
        SwitchRow(ui("launch_login"), login, { setLaunch(it); login = launchOn() })
        Small(ui("no_network"))
    }
}
