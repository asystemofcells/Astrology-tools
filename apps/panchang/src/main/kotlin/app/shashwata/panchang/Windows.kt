package app.shashwata.panchang

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*
import app.shashwata.ui.*

/** What opens from the tray: the day line, the five limbs with their end times, and the next three observances. Nothing else. */
@Composable fun Popover(state: AppState, onOpenMain: () -> Unit, onClose: () -> Unit) {
    val lang = state.lang; val (y, m, d) = state.today(); val alm = state.almanac
    val p = remember(y, m, d, state.placeId) { alm.day(y, m, d) }; val next = remember(y, m, d, state.placeId, lang) { alm.next(y, m, d, 3) }
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H2(Content.vara(p.weekday, lang) + " · " + app.shashwata.engine.Civil.isoDate(y, m, d)); Small(alm.place.name)
        DayLineView(dayLine(p, alm.place, state.now)); Limbs(p, alm.place)
        H2(ui("next_three")); UpcomingList(next)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { AccentButton(ui("open"), onOpenMain); QuietButton(ui("close"), onClose) }
    }
}

@Composable fun MainWindow(state: AppState) {
    val lang = state.lang; val status = state.licence()
    var tab by remember { mutableStateOf("today") }; var licence by remember { mutableStateOf(status) }
    val ended = licence is LicenceStatus.TrialEnded
    val (ty, tm, _) = state.today(); var year by remember { mutableStateOf(ty) }; var month by remember { mutableStateOf(tm) }
    var checklist by remember { mutableStateOf<DateEntry?>(null) }
    Column(Modifier.fillMaxSize().background(Shashwata.colors.ground)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Choice(if (ended) listOf("licence" to ui("licence")) else listOf("today" to ui("today"), "month" to ui("month"), "dates" to ui("dates"), "people" to ui("people"), "settings" to ui("settings"), "licence" to ui("licence")), if (ended) "licence" else tab, { tab = it; checklist = null })
            val l = licence; Small(when (l) { is LicenceStatus.Trial -> ui("trial_days").replace("{n}", l.daysLeft.toString()); is LicenceStatus.Licensed -> ui("licensed_to").replace("{n}", l.licence.holder); else -> "" })
        }
        Rule()
        Box(Modifier.fillMaxSize()) {
            if (ended) LicenceScreen(licence, { Licensing.enter(state.store, it, PRODUCT, Licensing.PUBLIC_KEY_BASE64, state.todayIso()).also { s -> licence = state.licence() } })
            else if (checklist != null) Column { QuietButton("‹ " + ui("back"), { checklist = null }); ChecklistScreen(checklist!!, state.ticks) }
            else when (tab) {
                "today" -> TodayScreen(state.almanac, state.now, onOpenChecklist = { checklist = it })
                "month" -> MonthScreen(state.almanac, year, month, { y, m -> year = y; month = m })
                "dates" -> DatesScreen(state.almanac, year, onOpen = { checklist = it })
                "people" -> PeopleScreen(state.people, state.settings, state.now, { state.peopleVersion++ })
                "settings" -> SettingsPane(state)
                else -> LicenceScreen(licence, { Licensing.enter(state.store, it, PRODUCT, Licensing.PUBLIC_KEY_BASE64, state.todayIso()).also { s -> licence = state.licence() } })
            }
        }
    }
}

@Composable fun SettingsPane(state: AppState) {
    var login by remember { mutableStateOf(LaunchAtLogin.isOn(LaunchAtLogin.Os.current(), java.io.File(System.getProperty("user.home")), APP_ID)) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        H1(ui("settings")); Label(ui("language")); LanguageChoice(state.lang) { state.lang = it; state.settings.lang = it }
        if (state.lang.review.startsWith("native")) Small(ui("notice_fallback"))
        Choice(listOf(false to "Light", true to ui("dark")), state.dark, { state.dark = it; state.settings.dark = it })
        CityPicker(state.placeId, { state.placeId = it.id; state.settings.placeId = it.id }, Modifier.fillMaxWidth())
        Label(ui("remind")); Choice((5..9).map { it to "%02d:00".format(it) }, state.settings.reminderHour, { state.settings.reminderHour = it; state.peopleVersion++ })
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { androidx.compose.material3.Checkbox(login, { login = it; setLaunch(it) }); Body(ui("launch_login")) }
        Small(ui("no_network"))
    }
}
