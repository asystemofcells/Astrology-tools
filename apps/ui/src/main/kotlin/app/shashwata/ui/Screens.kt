package app.shashwata.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*

/** Local clock time of an instant at a place, followed by the date when it falls on another civil day than [base]. */
fun localHm(place: Place, t: AstroTime, base: Triple<Int, Int, Int>, lang: Lang = Lang.En, h24: Boolean = true): String {
    val mins = Math.floorMod(t.epochMillis / 60000 + place.offsetMinutes(t), 1440L).toInt(); val d = place.civilDate(t)
    return hhmm(mins, h24) + if (d != base) ", " + Content.shortDate(d.second, d.third, lang) else ""
}
fun todayIn(place: Place, nowMillis: Long): Triple<Int, Int, Int> = place.civilDate(AstroTime.fromEpochMillis(nowMillis))
fun plusDays(t: Triple<Int, Int, Int>, n: Int): Triple<Int, Int, Int> = Civil.civilFromDays(Civil.daysFromCivil(t.first, t.second, t.third) + n)
fun isoOf(t: Triple<Int, Int, Int>) = Civil.isoDate(t.first, t.second, t.third)

/** "until 2:32 AM, 11 Dec" in the order the language uses. */
@Composable private fun untilText(p: PanchangDay, place: Place, t: AstroTime): String {
    val lang = LocalLang.current; val at = localHm(place, t, Triple(p.y, p.m, p.d), lang, LocalClock24.current); val word = ui("until")
    return if (lang == Lang.En) "$word $at" else "$at $word"
}

/** The five limbs of the day with the time each one ends. */
@Composable fun Limbs(p: PanchangDay, place: Place, withTithi: Boolean = true) {
    val lang = LocalLang.current
    Column {
        Row2({ Term("vara", ui("vara")) }, { Body(Content.vara(p.weekday, lang)) })
        if (withTithi) Row2({ Term("tithi", ui("tithi")) }, { Column { Body(Content.tithi(p.tithi.num, lang)); Small(untilText(p, place, p.tithi.end)) } })
        Row2({ Term("nakshatra", ui("nakshatra")) }, { Column { Body(Content.nakshatra(p.nakshatra.idx, lang) + " · " + ui("b_pada") + " " + p.nakshatra.pada); Small(untilText(p, place, p.nakshatra.end)) } })
        Row2({ Term("yoga_panchang", ui("yoga")) }, { Column { Body(Content.yogaName(p.yoga.idx, lang)); Small(untilText(p, place, p.yoga.end)) } })
        Row2({ Term("karana", ui("karana")) }, { Column { Body(Content.karana(p.karana.idx, lang)); Small(untilText(p, place, p.karana.end)) } })
    }
}

/** Dates as rows. With [onOpen] a row opens its checklist. */
@Composable fun UpcomingList(entries: List<DateEntry>, modifier: Modifier = Modifier, onOpen: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current
    Column(modifier) { entries.forEach { e -> val (y, m, d) = e.date.split('-').map { it.toInt() }
        val open = if (onOpen != null && e.kind != "eclipse") ({ onOpen(e) }) else null
        Row2({ Column { Body(Content.shortDate(m, d, lang)); Small(Content.weekdayShort(Civil.weekday(Civil.daysFromCivil(y, m, d)), lang)) } },
            { Column { Body(e.label); if (e.detail.isNotEmpty()) Small(e.detail) } }, onClick = open) } }
}

private class DayData(val date: Triple<Int, Int, Int>, val place: Place, val day: PanchangDay, val next: List<DateEntry>, val moonrise: AstroTime?)

/** The windows a traditional panchang also prints. Closed at first: most people come for the tithi and Rahu Kaal. */
@Composable private fun MoreTimes(p: PanchangDay, place: Place, moonrise: AstroTime?) {
    val lang = LocalLang.current; val h24 = LocalClock24.current; val base = Triple(p.y, p.m, p.d)
    @Composable fun window(term: String, label: String, w: Window, avoid: Boolean) = Row2({ Term(term, ui(label)) }, { Column { Body(localHm(place, w.start, base, lang, h24) + " – " + localHm(place, w.end, base, lang, h24)); Small(ui(if (avoid) "avoid" else "favourable")) } })
    window("brahma_muhurta", "brahma", p.brahmaMuhurta, false); window("yamagandam", "yamaganda", p.yamaganda, true); window("gulika", "gulika", p.gulika, true)
    if (moonrise != null) Row2({ Term("moonrise", ui("moonrise")) }, { Body(localHm(place, moonrise, base, lang, h24)) })
}

/**
 * One day: the tithi first, then the line of the day, the other limbs, and what is coming. [date] is null for today. On a wide window the
 * limbs stand beside the day instead of under it, so the whole day is seen at once.
 */
@Composable fun TodayScreen(alm: Almanac, nowMillis: Long, modifier: Modifier = Modifier, date: Triple<Int, Int, Int>? = null, onDate: ((Triple<Int, Int, Int>?) -> Unit)? = null,
                            onPlace: (() -> Unit)? = null, onOpenChecklist: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current; val today = todayIn(alm.place, nowMillis); val shown = date ?: today; var more by rememberSaveable { mutableStateOf(false) }
    val data = computed(shown, alm.place, lang) { val (y, m, d) = shown; DayData(shown, alm.place, alm.day(y, m, d), alm.next(y, m, d, 3), alm.moonrise(y, m, d)) }
    BoxWithConstraints(modifier.fillMaxSize()) { val two = maxWidth >= 780.dp
        Page(wide = if (two) 1080 else 720) {
            Toran()
            val (y, m, d) = shown; val w = Civil.weekday(Civil.daysFromCivil(y, m, d))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).let { if (onPlace != null) it.clickable(onClickLabel = ui("change"), role = Role.Button, onClick = onPlace) else it }) {
                    H2(Content.weekday(w, lang) + ", " + Content.longDate(y, m, d, lang)); Small(alm.place.name) }
                if (onDate != null) { StepButton(false, ui("prev_day"), { onDate(plusDays(shown, -1)) }); StepButton(true, ui("next_day"), { onDate(plusDays(shown, 1)) }) }
            }
            if (onDate != null && shown != today) QuietButton(ui("back_today"), { onDate(null) })
            if (data == null) { Small(ui("calculating")); return@Page }
            val p = data.day; val place = data.place; val falls = data.next.filter { it.date == isoOf(data.date) }
            val first: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    MoonPhase(p.tithi.num, ui("moon_phase") + ": " + Content.tithi(p.tithi.num, lang), Modifier.size(64.dp))
                    Column(Modifier.weight(1f)) { Term("tithi", ui("tithi"), style = Type.small); Display(Content.tithi(p.tithi.num, lang)); Small(untilText(p, place, p.tithi.end)) }
                }
                falls.forEach { e -> val say = ui(if (shown == today) "today_is" else "this_day").replace("{n}", e.label); if (onOpenChecklist != null && e.kind != "eclipse") OpenRow(say) { onOpenChecklist(e) } else Body(say) }
                DayLineView(dayLine(p, place, if (shown == today) nowMillis else null))
            }
            val limbs: @Composable () -> Unit = { Column {
                Limbs(p, place, withTithi = false)
                Row2({ Term("rashi_${p.moonRashi + 1}", ui("moon_sign")) }, { Body(Content.rashi(p.moonRashi, lang)) })
                Row2({ Term("lunar_month", ui("month_l")) }, { Body(Content.month(p.month.idx, lang) + if (p.month.adhik) " (${ui("adhik")})" else "") })
                if (more) MoreTimes(p, place, data.moonrise)
                QuietButton(ui(if (more) "less_times" else "more_times"), { more = !more })
            } }
            val coming: @Composable () -> Unit = { H2(ui("next_three"), Modifier.padding(top = 8.dp)); UpcomingList(data.next, onOpen = onOpenChecklist) }
            if (two) Row(horizontalArrangement = Arrangement.spacedBy(56.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) { first(); coming() }; Column(Modifier.weight(1f)) { limbs() }
            } else { first(); limbs(); coming() }
        }
    }
}

/** A month as a grid. Each day carries its tithi number; a dot says something falls on it. With [onDay] a day opens. */
@Composable fun MonthScreen(alm: Almanac, year: Int, month: Int, onMonth: (Int, Int) -> Unit, modifier: Modifier = Modifier, today: Triple<Int, Int, Int>? = null, onDay: ((Int) -> Unit)? = null, header: (@Composable () -> Unit)? = null) {
    val lang = LocalLang.current; val days = computed(year, month, alm.place, lang) { alm.month(year, month).let { Triple(year, month, it) } }
    val lead = Civil.weekday(Civil.daysFromCivil(year, month, 1)); val c = Shashwata.colors
    Page(modifier, gap = 12) {
        header?.invoke()
        Row(verticalAlignment = Alignment.CenterVertically) {
            H1(Content.civilMonth(month, lang) + " " + year, Modifier.weight(1f), plain = true)
            StepButton(false, ui("prev_month"), { if (month == 1) onMonth(year - 1, 12) else onMonth(year, month - 1) }); StepButton(true, ui("next_month"), { if (month == 12) onMonth(year + 1, 1) else onMonth(year, month + 1) })
        }
        CappedText(1f) { Row(Modifier.fillMaxWidth()) { (0..6).forEach { Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(Content.weekdayShort(it, lang), style = Type.small, color = c.muted, maxLines = 1) } } } }
        val ready = days?.takeIf { it.first == year && it.second == month }?.third
        if (ready == null) { Small(ui("calculating")); return@Page }
        Column { (List(lead) { null } + ready).chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) { for (i in 0 until 7) { val d = week.getOrNull(i); if (d == null) Spacer(Modifier.weight(1f)) else {
                val isToday = today == Triple(year, month, d.d); val say = (listOf(Content.longDate(year, month, d.d, lang), d.tithiName) + d.marks).joinToString(", ")
                Column(Modifier.weight(1f).heightIn(min = 60.dp).let { if (onDay != null) it.clickable { onDay(d.d) } else it }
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

/** Every observance of a year by month. For the current year it starts from today; the earlier part opens on request. */
@Composable fun DatesScreen(alm: Almanac, year: Int, modifier: Modifier = Modifier, todayIso: String? = null, onYear: ((Int) -> Unit)? = null, header: (@Composable () -> Unit)? = null, onOpen: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current; val e = computed(year, alm.place, lang) { year to alm.entries(year, 1, 1, Civil.daysFromCivil(year + 1, 1, 1).minus(Civil.daysFromCivil(year, 1, 1)).toInt() - 1) }
    var kind by rememberSaveable { mutableStateOf("all") }; var earlier by rememberSaveable { mutableStateOf(false) }
    val kinds = listOf("all" to ui("all"), "festival" to ui("festivals"), "vrata" to ui("vrata"), "sankranti" to Content.sankranti(lang), "pitru" to Content.observance("shraddha", lang), "eclipse" to ui("eclipses"))
    Page(modifier, gap = 12) {
        header?.invoke()
        Row(verticalAlignment = Alignment.CenterVertically) { H1(year.toString(), Modifier.weight(1f), plain = true)
            if (onYear != null) { StepButton(false, ui("prev_year"), { onYear((year - 1).coerceAtLeast(1900)) }); StepButton(true, ui("next_year"), { onYear((year + 1).coerceAtMost(2099)) }) } }
        Choice(kinds, kind, { kind = it })
        val all = e?.takeIf { it.first == year }?.second
        if (all == null) { Small(ui("calculating")); return@Page }
        val past = todayIso != null && todayIso.startsWith("$year-")
        if (past && !earlier) QuietButton(ui("earlier"), { earlier = true })
        val list = all.filter { (kind == "all" || it.kind == kind) && (!past || earlier || it.date >= todayIso!!) }
        if (list.isEmpty()) Body(ui("no_results"))
        list.groupBy { it.date.substring(5, 7).toInt() }.forEach { (m, es) -> H2(Content.civilMonth(m, lang), Modifier.padding(top = 12.dp)); UpcomingList(es, onOpen = onOpen) }
        Small(ui("practice_varies"))
    }
}

@Composable fun ChecklistScreen(entry: DateEntry, ticks: Checklists, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; val (items, fell) = remember(entry.id, lang) { Content.checklist(entry.id, lang) }
    var version by remember { mutableStateOf(0) }; val done = remember(version, entry) { ticks.ticked(entry.id, entry.date) }; val c = Shashwata.colors
    Page(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { H1(entry.label, plain = true); Small(Content.fullDate(entry.date, lang)); Ornament(Modifier.padding(top = 4.dp)) }
        Column { items.forEachIndexed { i, text ->
            Row(Modifier.fillMaxWidth().toggleable(i in done, role = Role.Checkbox) { ticks.set(entry.id, entry.date, i, it); version++ }.heightIn(min = 56.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Checkbox(i in done, null, colors = CheckboxDefaults.colors(checkedColor = c.accent, uncheckedColor = c.muted, checkmarkColor = c.onAccent)); Body(text, Modifier.weight(1f)) }; Rule() } }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { Small(ui("practice_varies")); if (fell) FallbackNotice(); ReviewNote(Content.checklistReviewed(lang)) }
    }
}

/** The next time this person's tithi comes round, on or after [today]. */
fun nextAnniversary(p: Person, today: Triple<Int, Int, Int>, finder: TithiAnniversaries = TithiAnniversaries()): Pair<Int, String?> {
    val rule = if (p.kind == "death") "aparahna" else "sunrise"; val place = Content.city(p.placeId).place(); var tithi = 1
    for (y in today.first..today.first + 1) { val r = finder.find(p.y, p.m, p.d, p.hh, p.mm, place, y, rule); tithi = r.tithi; r.dates.firstOrNull { it.date >= isoOf(today) }?.let { return tithi to it.date } }
    return tithi to null
}

/** Saved people with the next date for each, and a way to add one. */
@Composable fun PeopleScreen(people: People, settings: Settings, nowMillis: Long, onChanged: () -> Unit, modifier: Modifier = Modifier, onRemind: () -> Unit = {}) {
    val lang = LocalLang.current; var version by remember { mutableStateOf(0) }; val list = remember(version) { people.all() }
    var adding by rememberSaveable { mutableStateOf(false) }; var removing by remember { mutableStateOf<Person?>(null) }
    val today = todayIn(Content.city(settings.placeId).place(), nowMillis)
    OnBack(adding) { adding = false }
    if (adding) { AddPerson(settings, modifier, { adding = false }) { people.add(it); adding = false; version++; onChanged(); if (it.remind) onRemind() }; return }
    val next = computed(list, today) { val f = TithiAnniversaries(); list.associate { it.id to nextAnniversary(it, today, f) } }
    Page(modifier) {
        H1(ui("people")); Body(ui("people_p"), muted = true)
        Column { list.sortedBy { next?.get(it.id)?.second ?: "9" }.forEach { p -> val n = next?.get(p.id)
            Row2({ Column { Body(p.name); Small(ui(if (p.kind == "death") "death_anniv" else "birthday")) } },
                { Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { if (n == null) Small(ui("calculating")) else { Body(n.second?.let { Content.fullDate(it, lang) } ?: Content.generic("none", lang)); Small(Content.tithi(n.first, lang)) } }
                    QuietButton(ui("delete"), { removing = p }) } }) } }
        AccentButton(ui("add_person"), { adding = true })
        Small(ui("no_network"))
    }
    removing?.let { p -> ConfirmDialog(ui("delete_q").replace("{n}", p.name), ui("delete"), { people.remove(p.id); version++; onChanged() }, { removing = null }) }
}

@Composable private fun AddPerson(settings: Settings, modifier: Modifier, onCancel: () -> Unit, onSave: (Person) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }; var kind by rememberSaveable { mutableStateOf("birth") }; val at = rememberDateInput()
    var place by rememberSaveable { mutableStateOf(settings.placeId) }; var remind by rememberSaveable { mutableStateOf(true) }; var bad by rememberSaveable { mutableStateOf(false) }
    Page(modifier) {
        H1(ui("add_person")); Field(ui("name"), name, { name = it }, Modifier.fillMaxWidth())
        Choice(listOf("birth" to ui("birthday"), "death" to ui("death_anniv")), kind, { kind = it })
        DateFields(at); TimeFields(at); Small(ui("time_unknown"))
        CityPicker(place, { place = it.id }); SwitchRow(ui("remind_person"), remind, { remind = it })
        if (bad) Body(ui("check_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            AccentButton(ui("save"), { val d = at.date(); val t = at.time()
                if (name.isBlank() || d == null || t == null) bad = true else onSave(Person(java.util.UUID.randomUUID().toString(), name.trim(), kind, d.first, d.second, d.third, t.first, t.second, place, remind)) })
            QuietButton(ui("cancel"), onCancel) }
    }
}

@Composable fun LicenceScreen(status: LicenceStatus, onEnter: (String) -> LicenceStatus, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }; var result by remember { mutableStateOf<LicenceStatus?>(null) }; val shown = result ?: status
    Page(modifier) {
        H1(ui("licence"))
        when (shown) {
            is LicenceStatus.Licensed -> Body(ui("licensed_to").replace("{n}", shown.licence.holder))
            is LicenceStatus.Trial -> Body(ui("trial_days").replace("{n}", shown.daysLeft.toString()))
            LicenceStatus.TrialEnded -> Body(ui("trial_over"))
            is LicenceStatus.Invalid -> Body(ui("licence_bad").replace("{why}", shown.reason))
            LicenceStatus.NotOffered -> { Body(ui("preview_build")); return@Page }        // no key in this build: nothing to enter
        }
        Field(ui("licence_enter"), text, { text = it }, Modifier.fillMaxWidth().height(160.dp), singleLine = false)
        AccentButton(ui("licence_enter"), { result = onEnter(text) })
    }
}

/** The guide and the terms in one searchable list. "Ask what this means" is this search: retrieval only, it never writes an answer. */
@Composable fun GuideScreen(modifier: Modifier = Modifier, onOpen: ((Search.Hit) -> Unit)? = null, onTalk: ((String) -> Unit)? = null) {
    val lang = LocalLang.current; var q by rememberSaveable { mutableStateOf("") }; var inner by remember { mutableStateOf<Search.Hit?>(null) }
    OnBack(inner != null) { inner = null }
    inner?.let { h -> Column(modifier) { QuietButton(ui("back"), { inner = null }, Modifier.padding(start = 24.dp, top = 8.dp)); EntryScreen(h.kind, h.id) }; return }
    val open: (Search.Hit) -> Unit = onOpen ?: { inner = it }
    val hits = computed(q, lang) { if (q.isBlank()) Content.guide.map { Search.Hit("guide", it.id, it.title(lang), it.section("one", lang)?.text ?: "") } else Search.search(q, lang, 12) }
    Page(modifier) {
        H1(ui("guide")); Field(ui("ask"), q, { q = it }, Modifier.fillMaxWidth()); Small(ui("ask_p"))
        if (hits != null && hits.isEmpty()) Body(ui("no_results"))
        Column { hits?.forEach { h -> OpenRow(h.title, h.one) { open(h) } } }
        if (onTalk != null) TalkRow(q, onTalk)
    }
}
@Composable fun TalkRow(topic: String, onTalk: (String) -> Unit) = OpenRow(ui("talk"), ui("talk_p")) { onTalk(topic) }

/** One guide entry or term on a page of its own, with the headings the guide was written under. */
@Composable fun EntryScreen(kind: String, id: String, modifier: Modifier = Modifier, onTalk: ((String) -> Unit)? = null) {
    val lang = LocalLang.current; val t = if (kind == "term") Content.terms[id] else null; val g = Content.guide.firstOrNull { it.id == if (t == null) id else t.guide }
    val title = t?.label(lang) ?: g?.title(lang) ?: id
    val texts = listOf("what" to "g_what", "say" to "g_say", "stat" to "g_stat").mapNotNull { (k, h) -> g?.text(k, lang)?.let { h to it } }
    val lists = listOf("myths" to "g_myths", "ask" to "g_ask", "flags" to "g_flags").mapNotNull { (k, h) -> g?.items(k, lang)?.let { h to it } }
    val fell = t?.definition(lang)?.fellBack == true || texts.any { it.second.fellBack } || lists.any { it.second.second }
    Page(modifier) {
        H1(title)
        if (t != null) Body(t.definition(lang).text)
        if (g != null) {
            if (t != null) H2(g.title(lang), Modifier.padding(top = 8.dp)) else g.section("one", lang)?.let { Body(it.text, muted = true) }
            texts.forEach { (h, s) -> Column { H2(ui(h)); Body(s.text, Modifier.padding(top = 4.dp)) } }
            lists.forEach { (h, l) -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { H2(ui(h)); l.first.forEach { i -> Bullet(i) } } }
            if (g.sources.isNotEmpty()) Column { H2(ui("g_src")); g.sources.forEach { Small(it) } }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { if (fell) FallbackNotice(); ReviewNote((t == null || Content.termReviewed(id, lang)) && (g == null || Content.guideReviewed(g.id, lang))) }
        if (onTalk != null) TalkRow(title, onTalk)
    }
}
@Composable private fun Bullet(text: String) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Body("–", Modifier.clearAndSetSemantics { }); Body(text, Modifier.weight(1f)) }

/** "Ask what this means" on a screen of its own (the phone app uses the guide's own search). */
@Composable fun AskScreen(onTalk: (String) -> Unit, modifier: Modifier = Modifier) = GuideScreen(modifier, onTalk = onTalk)

@Composable fun BirthStarScreen(settings: Settings, modifier: Modifier = Modifier, nowMillis: Long = System.currentTimeMillis()) {
    val lang = LocalLang.current; val at = rememberDateInput(); var place by rememberSaveable { mutableStateOf(settings.placeId) }
    var asked by rememberSaveable { mutableStateOf<List<Int>?>(null) }; var bad by rememberSaveable { mutableStateOf(false) }
    Page(modifier) {
        H1(ui("birth_star")); DateFields(at); TimeFields(at); CityPicker(place, { place = it.id; asked = null })
        if (bad) Body(ui("check_input"))
        AccentButton(ui("go"), { val d = at.date(); val t = at.time(); bad = d == null || t == null; asked = if (bad) null else listOf(d!!.first, d.second, d.third, t!!.first, t.second) })
        asked?.let { a ->
            val b = computed(a, place) { BirthStar.compute(a[0], a[1], a[2], a[3], a[4], Content.city(place).place()) }
            if (b == null) Small(ui("calculating")) else Column {
                Row2({ Term("nakshatra", ui("nakshatra")) }, { Body(Content.nakshatra(b.nakshatra, lang) + " · " + ui("b_pada") + " " + b.pada) })
                Row2({ Term("rashi_${b.rashi + 1}", ui("moon_sign")) }, { Body(Content.rashi(b.rashi, lang)) })
                val today = isoOf(todayIn(Content.city(place).place(), nowMillis))
                Term("vimshottari", ui("b_dasha"), Modifier.padding(top = 16.dp), Type.h2)
                b.periods.forEach { (lord, from, to) -> val live = today >= from && today < to
                    Row2({ Column { Body(Content.lord(lord, lang)); if (live) Small(ui("dasha_now")) } }, { Body(monthYear(from, lang) + " – " + monthYear(to, lang), muted = !live) }) }
            }
        }
        Small(ui("accuracy"))
    }
}
private fun monthYear(iso: String, l: Lang): String { val (y, m, _) = iso.split('-').map { it.toInt() }; return Content.civilMonth(m, l) + " " + y }

/** The first screen a new person sees: language, place, reminders. Nothing to sign up for, and every answer already has a sensible value. */
@Composable fun SetupScreen(lang: Lang, onLang: (Lang) -> Unit, placeId: String, onPlace: (City) -> Unit, remind: Boolean, onRemind: (Boolean) -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier, title: String = "Panchang") {
    Page(modifier, gap = 20) {
        Toran()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { Display(title); Ornament(); Body(ui("welcome_p"), muted = true) }
        Column { Label(ui("language")); LanguageChoice(lang, onLang); if (lang.review.startsWith("native")) Small(ui("fallback_long")) }
        CityPicker(placeId, onPlace); SwitchRow(ui("remind_obs"), remind, onRemind)
        AccentButton(ui("begin"), onDone); Small(ui("no_network"))
    }
}

/** What the app is, what it does with a person's data, and whose work it stands on. */
@Composable fun AboutScreen(version: String, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; var open by rememberSaveable { mutableStateOf(false) }
    Page(modifier) {
        H1(Brand.full(lang)); Body(ui("brand_role")); Body(ui("accuracy")); Body(ui("no_network")); Body(ui("talk_p")); Small(ui("about_disc")); Small(ui("version") + " " + version)
        OpenRow(ui("sources")) { open = !open }
        if (open) Small(remember { Content.notices() })
    }
}
