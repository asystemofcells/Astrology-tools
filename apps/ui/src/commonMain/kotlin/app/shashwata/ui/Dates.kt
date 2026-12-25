package app.shashwata.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.shashwata.engine.*
import app.shashwata.shared.*

/** A month as a grid. Each day carries its tithi number; a dot says something falls on it. With [onDay] a day opens. */
@Composable fun MonthScreen(alm: Almanac, year: Int, month: Int, onMonth: (Int, Int) -> Unit, modifier: Modifier = Modifier, today: Day? = null, onDay: ((Int) -> Unit)? = null, header: (@Composable () -> Unit)? = null) {
    val lang = LocalLang.current; val days = computed(year, month, alm.place, lang) { alm.month(year, month).let { Triple(year, month, it) } }
    val lead = Civil.weekday(Civil.daysFromCivil(year, month, 1)); val c = Shashwata.colors
    Page(modifier, gap = 12) {
        header?.invoke()
        Row(verticalAlignment = Alignment.CenterVertically) {
            H1(Content.civilMonth(month, lang) + " " + year, Modifier.weight(1f), plain = true)
            StepButton(false, ui("prev_month"), { if (month == 1) onMonth(year - 1, 12) else onMonth(year, month - 1) }); StepButton(true, ui("next_month"), { if (month == 12) onMonth(year + 1, 1) else onMonth(year, month + 1) })
        }
        CappedText(1f) { Row(Modifier.fillMaxWidth()) { (0..6).forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(Content.weekdayShort(it, lang), style = if (lang == Lang.Bn) Type.small.copy(fontSize = 11.sp) else Type.small, color = c.muted, maxLines = 1) } } } }
        val ready = days?.takeIf { it.first == year && it.second == month }?.third
        if (ready == null) { Small(ui("calculating")); return@Page }
        Column { (List(lead) { null } + ready).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) { for (i in 0 until 7) { val d = week.getOrNull(i); if (d == null) Spacer(Modifier.weight(1f)) else {
                val isToday = today == Triple(year, month, d.d); val say = (listOf(Content.longDate(year, month, d.d, lang), d.tithiName) + d.marks).joinToString(", ")
                Column(Modifier.weight(1f).let { if (onDay != null) it.tap { onDay(d.d) } else it }.heightIn(min = 60.dp)
                    .clearAndSetSemantics { contentDescription = say; if (onDay != null) { role = Role.Button; onClick { onDay(d.d); true } } }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(d.d.toString(), style = Type.bodyText.copy(fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal), color = if (isToday) c.accent else c.text)
                    Text(tithiNumber(d.tithi), style = Type.small, color = c.muted)
                    Box(Modifier.padding(top = 2.dp).size(5.dp).let { if (d.marks.isNotEmpty()) it.background(c.accent, CircleShape) else it })
                } } } }
            Rule()
        } }
        Small(ui("month_key"))
        ready.filter { it.marks.isNotEmpty() }.forEach { d -> Row2({ Body(Content.shortDate(month, d.d, lang)) }, { Column { d.marks.forEach { Body(it) } } }, onClick = onDay?.let { f -> { f(d.d) } }) }
    }
}
private fun tithiNumber(t: Int) = (if (t == 30) 30 else if (t > 15) t - 15 else t).toString()

/** Every observance of a year by month, the main festivals first. The search answers "when is Diwali" for this year and the next. */
@Composable fun DatesScreen(alm: Almanac, year: Int, modifier: Modifier = Modifier, todayIso: String, onYear: ((Int) -> Unit)? = null, header: (@Composable () -> Unit)? = null, onOpen: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current; val e = computed(year, alm.place, lang) { year to alm.entries(year, 1, 1, (Civil.daysFromCivil(year + 1, 1, 1) - Civil.daysFromCivil(year, 1, 1)).toInt() - 1, minor = true) }
    var kind by rememberSaveable { mutableStateOf("main") }; var earlier by rememberSaveable { mutableStateOf(false) }; var q by rememberSaveable { mutableStateOf("") }
    val kinds = listOf("main" to ui("main_dates"), "vrata" to ui("vrata"), "all" to ui("all"), "pitru" to Content.observance("shraddha", lang), "eclipse" to ui("eclipses"))
    val found = computed(q, alm.place, lang) { q to if (q.isBlank()) emptyList() else alm.find(q, dayOf(todayIso)) }
    Page(modifier, gap = 12) {
        header?.invoke()
        Field(ui("find_date"), q, { q = it }, Modifier.fillMaxWidth())
        if (q.isNotBlank()) { val f = found?.takeIf { it.first == q }?.second; if (f == null) Small(ui("calculating")) else if (f.isEmpty()) Body(ui("no_results")) else Column { f.forEach { x -> val t = dayOf(x.date); OpenRow(x.label, Content.fullDate(x.date, lang) + " · " + distance(dayOf(todayIso), t, lang)) { onOpen?.invoke(x) } } }; return@Page }
        Row(verticalAlignment = Alignment.CenterVertically) { H1(year.toString(), Modifier.weight(1f), plain = true)
            if (onYear != null) { StepButton(false, ui("prev_year"), { onYear((year - 1).coerceAtLeast(1900)) }); StepButton(true, ui("next_year"), { onYear((year + 1).coerceAtMost(2099)) }) } }
        Choice(kinds, kind, { kind = it })
        val all = e?.takeIf { it.first == year }?.second
        if (all == null) { Small(ui("calculating")); return@Page }
        val past = todayIso.startsWith("$year-")
        if (past && !earlier) QuietButton(ui("earlier"), { earlier = true })
        fun fits(x: DateEntry) = when (kind) { "all" -> true; "main" -> !x.minor && (x.kind == "festival" || x.kind == "sankranti"); else -> x.kind == kind }
        val list = all.filter { fits(it) && (!past || earlier || it.date >= todayIso) }
        if (list.isEmpty()) { val ahead = if (past && !earlier) computed(alm, todayIso) { val (y, m, d) = dayOf(todayIso); alm.entries(y, m, d, 200, minor = true).filter { it.date >= "${year + 1}" } } else emptyList()
            if (ahead == null) Small(ui("calculating")) else { val l = ahead.filter { fits(it) }.take(5); if (l.isEmpty()) Body(ui("no_results")) else { H2((year + 1).toString(), Modifier.padding(top = 12.dp)); UpcomingList(l, onOpen = onOpen) } } }
        list.groupBy { dayOf(it.date).second }.forEach { (m, es) -> H2(Content.civilMonth(m, lang), Modifier.padding(top = 12.dp)); UpcomingList(es, onOpen = onOpen) }
        if (onYear != null && year < 2099) QuietButton(ui("go_year").replace("{n}", (year + 1).toString()), { onYear(year + 1) })
        Small(ui("practice_varies"))
    }
}

/** One observance: when it is, the times that belong to it, why this day, and the list to prepare by. */
@Composable fun ObservanceScreen(entry: DateEntry, alm: Almanac, ticks: Checklists, modifier: Modifier = Modifier, today: Day? = null, onGuide: ((String) -> Unit)? = null, onGreet: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current; val h24 = LocalClock24.current; val (items, fell) = remember(entry.id, lang) { Content.checklist(entry.id, lang) }; val prepares = entry.kind != "eclipse"
    var version by remember { mutableStateOf(0) }; val done = remember(version, entry) { ticks.ticked(entry.id, entry.date) }; val c = Shashwata.colors
    // a page opened from a reminder or a widget knows only the name and the date
    val full = computed(entry, alm.place, lang) { val f = if (entry.rule.isEmpty()) alm.entry(entry.id, entry.date) ?: entry else entry; Triple(f, runCatching { alm.times(f, h24) }.getOrDefault(emptyList()), alm.nextOf(f)) to runCatching { alm.notes(f, h24) }.getOrDefault(emptyList()) }
    Page(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { H1(entry.label, plain = true); Body(Content.fullDate(entry.date, lang) + (today?.let { " · " + distance(it, dayOf(entry.date), lang) } ?: "")); if (entry.kind == "eclipse") Small(entry.detail); Ornament(Modifier.padding(top = 4.dp)) }
        if (full == null) Small(ui("calculating")) else { val (e, times, again) = full.first
            Column { times.forEach { t -> val term = t.term; Row2({ if (term != null && term in Content.terms) Term(term, ui(t.key)) else Body(ui(t.key)) }, { Body(t.text) }) } }
            e.alt?.let { Body(ui("vaishnava_line").replace("{n}", Content.fullDate(it, lang))) }
            val why = if (e.kind == "eclipse") (if (e.seen) "why_ecl_seen" else "why_ecl_unseen") else "why_" + e.rule.replace("+", "_"); if (e.rule == "ekadashi") Small((full.second + ui("practice_varies")).joinToString(" ")) else { full.second.forEach { Body(it) }; ui(why).takeIf { it != why }?.let { Small(it + if (e.kind == "eclipse") "" else " " + ui("practice_varies")) } }
            if (prepares) {
                Row(verticalAlignment = Alignment.Bottom) { H2(ui("prepare"), Modifier.weight(1f)); Small(ui("n_of").replace("{n}", done.size.toString()).replace("{m}", items.size.toString())) }
                Column { items.forEachIndexed { i, text ->
                    Row(Modifier.fillMaxWidth().toggleable(i in done, role = Role.Checkbox) { ticks.set(entry.id, entry.date, i, it); version++ }.heightIn(min = 56.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Checkbox(i in done, null, colors = CheckboxDefaults.colors(checkedColor = c.accent, uncheckedColor = c.muted, checkmarkColor = c.onAccent)); Body(text, Modifier.weight(1f)) }; Rule() } }
            }
            val g = remember(entry.id) { guideFor(entry) }; if (g != null && onGuide != null) OpenRow(ui("read_guide")) { onGuide(g) }
            if (onGreet != null && remember(e) { Greetings.offered(e, alm) }) OpenRow(ui("make_greeting")) { onGreet(e) }
            again?.let { Small(ui("next_time") + ": " + Content.fullDate(it, lang)) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { if (prepares && fell) FallbackNotice(); if (prepares) ReviewNote(Content.checklistReviewed(lang)) }
    }
}
private fun guideFor(e: DateEntry): String? { val ids = Content.guide.map { it.id }.toSet(); return listOf(ReminderChoice.bellId(e.id), if (e.kind == "pitru") "shraddha" else e.kind, if (e.kind == "eclipse") "eclipse" else "", "grahan").firstOrNull { it in ids } }
/** An observance as a message: its name, its date and its times. */
fun shareText(e: DateEntry, alm: Almanac, h24: Boolean): String = (listOf(e.label, Content.fullDate(e.date, alm.lang) + ", " + alm.place.name) + runCatching { alm.times(e, h24) }.getOrDefault(emptyList()).map { Content.ui(it.key, alm.lang) + ": " + it.text }).joinToString("\n")
