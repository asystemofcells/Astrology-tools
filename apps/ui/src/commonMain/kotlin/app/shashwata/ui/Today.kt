package app.shashwata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*

/** "until 2:32 AM, 11 Dec" in the order the language uses. */
@Composable private fun untilText(place: Place, base: Day, t: AstroTime): String {
    val lang = LocalLang.current; val at = localHm(place, t, base, lang, LocalClock24.current); val word = ui("until")
    return if (lang == Lang.En) "$word $at" else "$at $word"
}
@Composable private fun hm(v: DayView, t: AstroTime) = localHm(v.place, t, v.date, LocalLang.current, LocalClock24.current)
@Composable private fun span(v: DayView, w: Window) = localSpan(v.place, w, v.date, LocalLang.current, LocalClock24.current)

/** One limb: every one met from sunrise to sunrise with the time it ends; the one running now is set in stronger type. */
@Composable private fun LimbRow(v: DayView, term: String, label: String, list: List<Limb>, name: (Int) -> String) { val at = v.running(list)
    Row2({ Term(term, label) }, { Column(Modifier.semantics(mergeDescendants = true) { }, verticalArrangement = Arrangement.spacedBy(2.dp)) { list.forEachIndexed { i, l -> val ends = l.end.ut < v.day.nextSunrise.ut || i == list.lastIndex
        Column { Text(name(l.idx) + if (i == at && list.size > 1) " · " + ui("now") else "", style = if (i == at) Type.bodyText.copy(fontWeight = FontWeight.Medium) else Type.bodyText, color = Shashwata.colors.text); if (ends) Small(untilText(v.place, v.date, l.end)) } } } }) }

/** The limbs of the day with the time each one ends. */
@Composable fun Limbs(v: DayView, withTithi: Boolean = true) { val lang = LocalLang.current
    Column {
        if (withTithi) LimbRow(v, "tithi", ui("tithi"), v.limbs.tithis) { Content.tithi(it, lang) }
        LimbRow(v, "nakshatra", ui("nakshatra"), v.limbs.nakshatras) { Content.nakshatra(it, lang) }
        LimbRow(v, "yoga_panchang", ui("yoga"), v.limbs.yogas) { Content.yogaName(it, lang) }
        LimbRow(v, "karana", ui("karana"), v.limbs.karanas) { Content.karana(it, lang) }
    }
}

/** Dates as rows. With [onOpen] a row opens its page. */
@Composable fun UpcomingList(entries: List<DateEntry>, modifier: Modifier = Modifier, onOpen: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current
    Column(modifier) { entries.forEach { e -> val (y, m, d) = dayOf(e.date)
        Row2({ Column { Body(Content.shortDate(m, d, lang)); Small(Content.weekdayShort(Civil.weekday(Civil.daysFromCivil(y, m, d)), lang)) } },
            { Column { Body(e.label); if (e.detail.isNotEmpty()) Small(e.detail) } }, onClick = onOpen?.let { f -> { f(e) } }) } }
}

/** The windows a traditional panchang also prints, Choghadiya and Hora. Closed at first: most people come for the tithi and Rahu Kaal. */
@Composable private fun MoreTimes(v: DayView, months: String) { val lang = LocalLang.current; val p = v.day; var hora by rememberSaveable { mutableStateOf(false) }
    @Composable fun window(term: String, label: String, w: Window, avoid: Boolean) = Row2({ Term(term, ui(label)) }, { Column { Body(span(v, w)); Small(ui(if (avoid) "avoid" else "favourable")) } })
    window("brahma_muhurta", "brahma", p.brahmaMuhurta, false); window("yamagandam", "yamaganda", p.yamaganda, true); window("gulika", "gulika", p.gulika, true)
    if (p.abhijit == null) Row2({ Term("abhijit", ui("abhijit")) }, { Small(ui("abhijit_wed")) })
    Row2({ Term("moonrise", ui("moonrise")) }, { Body(v.moonrise?.let { hm(v, it) } ?: ui("no_moonrise")) }); v.moonset?.let { t -> Row2({ Body(ui("moonset")) }, { Body(hm(v, t)) }) }
    Row2({ Term("vikram_samvat", ui("samvat")) }, { Column { Body(ui("vikram") + " " + v.names.vikram + " · " + ui("shaka") + " " + v.names.shaka); Small(ui(if (months == "amanta") "purnimanta" else "amanta") + ": " + v.month(lang, if (months == "amanta") "purnimanta" else "amanta")) } })
    H2(ui("choghadiya"), Modifier.padding(top = 16.dp))
    v.choghadiya.forEach { s -> val on = v.now?.let { it.ut >= s.start.ut && it.ut < s.end.ut } ?: false; val name = Content.terms["choghadiya_" + s.name.lowercase()]?.label(lang) ?: s.name
        Row2({ Column { Text(name, style = Type.bodyText.copy(fontWeight = if (on) FontWeight.Medium else FontWeight.Normal), color = Shashwata.colors.text); Small(Content.generic(Muhurta.CHOGHADIYA_NATURE.getValue(s.name), lang)) } }, { Column { Body(span(v, Window(s.start, s.end))); if (on) Small(ui("now")) else if (s.night) Small(Content.generic("night", lang)) } }) }
    QuietButton(ui(if (hora) "hide_hora" else "show_hora"), { hora = !hora })
    if (hora) v.horas.forEach { s -> val on = v.now?.let { it.ut >= s.start.ut && it.ut < s.end.ut } ?: false; Row2({ Body(Content.graha(s.lord, lang)) }, { Column { Body(span(v, Window(s.start, s.end))); if (on) Small(ui("now")) } }) }
}

/** Any day, typed. */
@Composable private fun GoToDate(from: Day, onClose: () -> Unit, onGo: (Day) -> Unit) { val at = rememberDateInput(from.third.toString(), from.second.toString(), from.first.toString()); var tried by remember { mutableStateOf(false) }
    androidx.compose.material3.AlertDialog(onDismissRequest = onClose, containerColor = Shashwata.colors.ground, title = { H2(ui("choose_date")) }, text = { Column { DateFields(at); if (tried && at.date() == null) Fault(ui("bad_date")) } }, dismissButton = { QuietButton(ui("cancel"), onClose, pad = 12) },
        confirmButton = { QuietButton(ui("go"), { tried = true; at.date()?.let { onGo(it); onClose() } }, pad = 12) }) }
/** The lunar month the family's way, with the half of the month and the year: "Pausha Krishna · Vikram Samvat 2083". */
@Composable fun monthLine(v: DayView, months: String): String { val lang = LocalLang.current; return v.month(lang, months) + " " + Content.paksha(v.day.tithi.num <= 15, lang) + " · " + ui("vikram") + " " + v.names.vikram }

/**
 * One day: what falls on it, the tithi running now, the line of the day, the other limbs, and what is coming. [date] is null for today. On a wide
 * window the limbs stand beside the day instead of under it, so the whole day is seen at once.
 */
@Composable fun TodayScreen(alm: Almanac, nowMillis: Long, modifier: Modifier = Modifier, date: Day? = null, onDate: ((Day?) -> Unit)? = null, onPlace: (() -> Unit)? = null, onOpen: ((DateEntry) -> Unit)? = null, onShare: ((String) -> Unit)? = null,
                            months: String = "purnimanta", onMonths: (() -> Unit)? = null) {
    val lang = LocalLang.current; val h24 = LocalClock24.current; val today = todayIn(alm.place, nowMillis); val shown = date ?: today; var more by rememberSaveable { mutableStateOf(false) }; val isToday = shown == today
    val view = computed(shown, alm.place, lang, if (isToday) nowMillis / 60_000 else 0L) { runCatching { DayView(alm, shown, if (isToday) nowMillis else null) }.getOrNull().let { listOfNotNull(it) } }
    val next = computed(shown, alm.place, lang) { val (y, m, d) = shown; shown to runCatching { alm.next(y, m, d, 6) }.getOrDefault(emptyList()) }
    var picking by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxSize()) { val two = maxWidth >= 780.dp
        Page(wide = if (two) 1080 else 720) {
            Toran()
            val (y, m, d) = shown; val w = Civil.weekday(Civil.daysFromCivil(y, m, d))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Column(Modifier.fillMaxWidth().let { if (onDate != null) it.tap(ui("choose_date")) { picking = true } else it }.heightIn(min = 48.dp)) { Small(if (isToday) ui("today") else distance(today, shown, lang)); H2(Content.weekday(w, lang) + ", " + Content.longDate(y, m, d, lang)) }
                    if (onPlace != null) QuietButton(alm.place.name, onPlace) else Small(alm.place.name) }
                if (onDate != null) { StepButton(false, ui("prev_day"), { onDate(plusDays(shown, -1)) }); StepButton(true, ui("next_day"), { onDate(plusDays(shown, 1)) }) }
            }
            if (picking && onDate != null) GoToDate(shown, { picking = false }) { onDate(it) }
            if (onDate != null && !isToday) AccentButton(ui("back_today"), { onDate(null) })
            if (view == null) { Small(ui("calculating")); return@Page }
            val v = view.firstOrNull(); if (v == null) { Body(ui("no_sunrise")); return@Page }
            val coming = next?.takeIf { it.first == shown }?.second.orEmpty(); val falls = coming.filter { it.date == isoOf(shown) }
            val first: @Composable () -> Unit = {
                if (falls.isNotEmpty()) Column { Rule(); falls.forEach { e -> if (onOpen != null) OpenRow(e.label, e.detail) { onOpen(e) } else Body(e.label) } }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    MoonPhase(v.tithi.num, ui("moon_phase") + ": " + Content.tithi(v.tithi.num, lang), Modifier.size(64.dp))
                    Column(Modifier.weight(1f)) { Term("tithi", ui(if (isToday) "tithi_now" else "tithi_rise"), style = Type.small); Display(Content.tithi(v.tithi.num, lang)); Body(untilText(v.place, v.date, v.tithi.end))
                        val follow = v.limbs.tithis.getOrNull(1); if (isToday && v.tithi.num != v.day.tithi.num) Small(ui("at_sunrise") + ": " + Content.tithi(v.day.tithi.num, lang) + ", " + untilText(v.place, v.date, v.day.tithi.end))
                        else if (follow != null && v.tithi.num == v.day.tithi.num) Small(ui("then") + " " + Content.tithi(follow.idx, lang)) }
                }
                DayLineView(remember(v, lang, h24) { dayLine(v, lang, h24) })
            }
            val limbs: @Composable () -> Unit = { Column {
                Limbs(v, withTithi = v.limbs.tithis.size > 2)          // with one or two, the head of the page has said it all
                Row2({ Term("lunar_month", ui("month_l")) }, { Body(monthLine(v, months)) }, onClick = onMonths)
                LimbRow(v, "rashi_${v.limbs.moonSigns.first().idx + 1}", ui("moon_sign"), v.limbs.moonSigns) { Content.rashi(it, lang) }
                v.limbs.bhadra.forEach { b -> Row2({ Term("vishti", ui("bhadra")) }, { Column { Body(span(v, b)); Small(ui("bhadra_p")) } }) }
                v.limbs.panchak?.let { b -> Row2({ Term("panchaka", ui("panchak")) }, { Column { Body(span(v, b)); Small(ui("panchak_p")) } }) }
                if (more) MoreTimes(v, months)
                QuietButton(ui(if (more) "less_times" else "more_times"), { more = !more }); if (onShare != null) QuietButton(ui("share_day"), { onShare(v.shareText(lang, h24)) })
            } }
            val after: @Composable () -> Unit = { H2(ui("next_three"), Modifier.padding(top = 8.dp)); UpcomingList(coming.filter { it !in falls }.take(3), onOpen = onOpen) }
            if (two) Row(horizontalArrangement = Arrangement.spacedBy(56.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) { first(); after() }; Column(Modifier.weight(1f)) { limbs() }
            } else { first(); limbs(); after() }
        }
    }
}
