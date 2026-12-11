package app.shashwata.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*

/** Local clock time of an instant at a place, with "+1" or "-1" when it falls on another civil day than [base]. */
fun localHm(place: Place, t: AstroTime, base: Triple<Int, Int, Int>): String {
    val mins = Math.floorMod(t.epochMillis / 60000 + place.offsetMinutes(t), 1440L).toInt()
    val d = place.civilDate(t); val diff = (Civil.daysFromCivil(d.first, d.second, d.third) - Civil.daysFromCivil(base.first, base.second, base.third)).toInt()
    return hhmm(mins) + if (diff > 0) " +$diff" else if (diff < 0) " $diff" else ""
}
fun todayIn(place: Place, nowMillis: Long): Triple<Int, Int, Int> = place.civilDate(AstroTime.fromEpochMillis(nowMillis))

/** The five limbs of the day with the time each one ends. */
@Composable fun Limbs(p: PanchangDay, place: Place) {
    val lang = LocalLang.current; val base = Triple(p.y, p.m, p.d)
    val untilWord = ui("until")
    fun ends(t: AstroTime) = "$untilWord " + localHm(place, t, base)
    Column {
        Row2({ Term("vara", ui("vara")) }, { Body(Content.vara(p.weekday, lang)) })
        Row2({ Term("tithi", ui("tithi")) }, { Column { Body(Content.tithi(p.tithi.num, lang)); Small(ends(p.tithi.end)) } })
        Row2({ Term("nakshatra", ui("nakshatra")) }, { Column { Body(Content.nakshatra(p.nakshatra.idx, lang) + " · " + p.nakshatra.pada); Small(ends(p.nakshatra.end)) } })
        Row2({ Term("yoga_panchang", ui("yoga")) }, { Column { Body(Names.YOGA[p.yoga.idx]); Small(ends(p.yoga.end)) } })
        Row2({ Term("karana", ui("karana")) }, { Column { Body(Names.karana(p.karana.idx)); Small(ends(p.karana.end)) } })
    }
}

@Composable fun UpcomingList(entries: List<DateEntry>, modifier: Modifier = Modifier, onOpen: ((DateEntry) -> Unit)? = null) {
    Column(modifier) { entries.forEach { e -> Row2({ Small(e.date) }, { Column(Modifier.let { m -> if (onOpen != null) m.clickable { onOpen(e) } else m }) { Body(e.label); if (e.detail.isNotEmpty()) Small(e.detail) } }) } }
}

@Composable fun TodayScreen(alm: Almanac, nowMillis: Long, modifier: Modifier = Modifier, onOpenChecklist: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current; val (y, m, d) = todayIn(alm.place, nowMillis)
    val p = remember(y, m, d, alm.place) { alm.day(y, m, d) }; val next = remember(y, m, d, alm.place, lang) { alm.next(y, m, d, 3) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        H1(Content.vara(p.weekday, lang) + " · " + Civil.isoDate(y, m, d)); Small(alm.place.name)
        DayLineView(dayLine(p, alm.place, nowMillis))
        Limbs(p, alm.place)
        Row2({ Term("rashi_${p.moonRashi + 1}", ui("moon_sign")) }, { Body(Content.rashi(p.moonRashi, lang)) })
        Row2({ Term("lunar_month", ui("month_l")) }, { Body(Content.month(p.month.idx, lang) + if (p.month.adhik) " (${ui("adhik")})" else "") })
        H2(ui("next_three")); UpcomingList(next, onOpen = onOpenChecklist)
    }
}

@Composable fun MonthScreen(alm: Almanac, year: Int, month: Int, onMonth: (Int, Int) -> Unit, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; val days = remember(year, month, alm.place, lang) { alm.month(year, month) }
    val lead = ((Civil.daysFromCivil(year, month, 1) + 4).mod(7L)).toInt()    // 1970-01-01 was a Thursday; Sunday first
    val c = Shashwata.colors
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            QuietButton("‹", { if (month == 1) onMonth(year - 1, 12) else onMonth(year, month - 1) }); H2("%04d-%02d".format(year, month))
            QuietButton("›", { if (month == 12) onMonth(year + 1, 1) else onMonth(year, month + 1) })
        }
        Row(Modifier.fillMaxWidth()) { (0..6).forEach { Box(Modifier.weight(1f)) { Label(Content.vara(it, lang).take(3)) } } }
        Rule()
        val cells = List(lead) { null } + days; cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) { for (i in 0 until 7) Box(Modifier.weight(1f).padding(vertical = 6.dp)) { week.getOrNull(i)?.let { d ->
                Column { Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Body(d.d.toString()); Small(if (d.tithi == 30) "30" else (if (d.tithi > 15) d.tithi - 15 else d.tithi).toString()) }
                    if (d.marks.isNotEmpty()) Text("•", color = c.accent) } } } }
            Rule()
        }
        H2(ui("dates")); days.filter { it.marks.isNotEmpty() }.forEach { d -> Row2({ Small("%04d-%02d-%02d".format(year, month, d.d)) }, { Column { d.marks.forEach { Body(it) } } }) }
    }
}

@Composable fun DatesScreen(alm: Almanac, year: Int, modifier: Modifier = Modifier, onOpen: ((DateEntry) -> Unit)? = null) {
    val lang = LocalLang.current; val e = remember(year, alm.place, lang) { alm.entries(year, 1, 1, 366) }
    var kind by remember { mutableStateOf("all") }
    val kinds = listOf("all" to ui("all_topics"), "festival" to ui("dates"), "vrata" to ui("vrata"), "sankranti" to Content.observance("sankranti", lang), "pitru" to Content.observance("shraddha", lang), "eclipse" to Content.generic("lunar", lang) + "/" + Content.generic("solar", lang))
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("dates") + " " + year); Choice(kinds, kind, { kind = it }); UpcomingList(e.filter { kind == "all" || it.kind == kind }, onOpen = onOpen)
    }
}

@Composable fun ChecklistScreen(entry: DateEntry, ticks: Checklists, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; val (items, fell) = remember(entry.id, lang) { Content.checklist(entry.id, lang) }
    var version by remember { mutableStateOf(0) }; val done = remember(version, entry) { ticks.ticked(entry.id, entry.date) }
    val c = Shashwata.colors
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
        H1(entry.label); Small(entry.date); if (fell) FallbackNotice(); Spacer(Modifier.height(12.dp))
        items.forEachIndexed { i, text -> Row(Modifier.fillMaxWidth().clickable { ticks.set(entry.id, entry.date, i, i !in done); version++ }.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
            Checkbox(i in done, { ticks.set(entry.id, entry.date, i, it); version++ }, colors = CheckboxDefaults.colors(checkedColor = c.accent)); Body(text, Modifier.padding(top = 12.dp)) }; Rule() }
    }
}

@Composable fun PeopleScreen(people: People, settings: Settings, nowMillis: Long, onChanged: () -> Unit, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; var version by remember { mutableStateOf(0) }
    val list = remember(version) { people.all() }; val cities = Content.cities.associateBy { it.id }
    var name by remember { mutableStateOf("") }; var kind by remember { mutableStateOf("birth") }; var date by remember { mutableStateOf("") }; var time by remember { mutableStateOf("06:00") }; var place by remember { mutableStateOf(settings.placeId) }; var err by remember { mutableStateOf<String?>(null) }
    val checkInput = ui("check_input")
    val year = todayIn((cities[settings.placeId] ?: Content.cities.first()).place(), nowMillis).first
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("people")); Small(ui("no_network"))
        list.forEach { p -> val city = cities[p.placeId] ?: return@forEach
            val r = remember(p, year) { TithiAnniversaries().find(p.y, p.m, p.d, p.hh, p.mm, city.place(), year, if (p.kind == "death") "aparahna" else "sunrise") }
            Row2({ Column { Body(p.name); Small(if (p.kind == "death") ui("death_anniv") else ui("birthday")) } }, { Column { Body(Content.tithi(r.tithi, lang)); r.dates.forEach { Small(it.date) }
                QuietButton(ui("delete"), { people.remove(p.id); version++; onChanged() }) } }) }
        H2(ui("add")); Field(ui("name"), name, { name = it }, Modifier.fillMaxWidth())
        Choice(listOf("birth" to ui("birthday"), "death" to ui("death_anniv")), kind, { kind = it })
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Field(ui("date") + " YYYY-MM-DD", date, { date = it }, Modifier.weight(1f)); Field(ui("time") + " HH:MM", time, { time = it }, Modifier.weight(1f)) }
        CityPicker(place, { place = it.id }, Modifier.fillMaxWidth())
        err?.let { Small(it) }
        AccentButton(ui("save"), {
            val d = date.split('-').mapNotNull { it.toIntOrNull() }; val t = time.split(':').mapNotNull { it.toIntOrNull() }
            if (name.isBlank() || d.size != 3 || t.size != 2 || d[1] !in 1..12 || d[2] !in 1..31 || t[0] !in 0..23 || t[1] !in 0..59) err = checkInput else {
                people.add(Person(java.util.UUID.randomUUID().toString(), name.trim(), kind, d[0], d[1], d[2], t[0], t[1], place)); name = ""; date = ""; err = null; version++; onChanged() } })
    }
}

@Composable fun LicenceScreen(status: LicenceStatus, onEnter: (String) -> LicenceStatus, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }; var result by remember { mutableStateOf<LicenceStatus?>(null) }; val shown = result ?: status
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("licence"))
        when (shown) {
            is LicenceStatus.Licensed -> Body(ui("licensed_to").replace("{n}", shown.licence.holder))
            is LicenceStatus.Trial -> Body(ui("trial_days").replace("{n}", shown.daysLeft.toString()))
            LicenceStatus.TrialEnded -> Body(ui("trial_over"))
            is LicenceStatus.Invalid -> Body(ui("licence_bad").replace("{why}", shown.reason))
        }
        Field(ui("licence_enter"), text, { text = it }, Modifier.fillMaxWidth().height(160.dp), singleLine = false)
        AccentButton(ui("licence_enter"), { result = onEnter(text) })
    }
}

@Composable fun GuideScreen(modifier: Modifier = Modifier) {
    val lang = LocalLang.current; var q by remember { mutableStateOf("") }; var open by remember { mutableStateOf<String?>(null) }
    val hits = remember(q, lang) { if (q.isBlank()) Content.guide.map { Search.Hit("guide", it.id, it.title(lang), it.section("one", lang)?.text ?: "") } else Search.search(q, lang) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("guide")); Field(ui("search"), q, { q = it }, Modifier.fillMaxWidth())
        if (hits.isEmpty()) Body(ui("no_results"))
        hits.forEach { h -> Column(Modifier.fillMaxWidth().clickable { open = if (open == h.id) null else h.id }) {
            Row2({ Body(h.title) }, { Small(h.one) })
            if (open == h.id) GuideDetail(h) } }
    }
}
@Composable private fun GuideDetail(h: Search.Hit) {
    val lang = LocalLang.current
    Column(Modifier.padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val g = Content.guide.firstOrNull { it.id == h.id }; val t = Content.terms[h.id]
        t?.definition(lang)?.let { Body(it.text); if (it.fellBack) FallbackNotice() }
        g?.let { for (k in listOf("what", "say")) it.section(k, lang)?.let { s -> Body(s.text); if (s.fellBack) FallbackNotice() }
            for (k in listOf("myths", "ask", "flags")) it.list(k, lang)?.let { (items, _) -> items.forEach { i -> Body("— $i") } }
            if (it.sources.isNotEmpty()) Small(it.sources.joinToString("; ")) }
    }
}

/** "Ask what this means": retrieval only. It lists what the guide already says. It never writes an answer. */
@Composable fun AskScreen(onTalk: (String) -> Unit, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; var q by remember { mutableStateOf("") }
    val hits = remember(q, lang) { Search.search(q, lang, 6) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("ask")); Field(ui("ask"), q, { q = it }, Modifier.fillMaxWidth())
        if (q.isNotBlank() && hits.isEmpty()) Body(ui("no_results"))
        hits.forEach { h -> Column { Body(h.title); Small(h.one); Content.terms[h.id]?.definition(lang)?.let { Small(it.text) }; Rule() } }
        QuietButton(ui("talk"), { onTalk(q) })
    }
}

@Composable fun BirthStarScreen(settings: Settings, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; var date by remember { mutableStateOf("") }; var time by remember { mutableStateOf("06:00") }; var place by remember { mutableStateOf(settings.placeId) }
    val checkInput = ui("check_input"); var out by remember { mutableStateOf<BirthStar?>(null) }; var err by remember { mutableStateOf<String?>(null) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        H1(ui("birth_star"))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { Field(ui("date") + " YYYY-MM-DD", date, { date = it }, Modifier.weight(1f)); Field(ui("time") + " HH:MM", time, { time = it }, Modifier.weight(1f)) }
        CityPicker(place, { place = it.id }, Modifier.fillMaxWidth()); err?.let { Small(it) }
        AccentButton(ui("go"), { val d = date.split('-').mapNotNull { it.toIntOrNull() }; val t = time.split(':').mapNotNull { it.toIntOrNull() }
            if (d.size != 3 || t.size != 2) err = checkInput else runCatching { out = BirthStar.compute(d[0], d[1], d[2], t[0], t[1], Content.cities.first { it.id == place }.place()); err = null }.onFailure { err = checkInput } })
        out?.let { b ->
            Row2({ Term("nakshatra", ui("nakshatra")) }, { Body(Content.nakshatra(b.nakshatra, lang) + " · " + b.pada) })
            Row2({ Term("rashi_${b.rashi + 1}", ui("moon_sign")) }, { Body(Content.rashi(b.rashi, lang)) })
            Row2({ Term("vimshottari", ui("dasha")) }, { Column { b.periods.forEach { Body(it.first + "  " + it.second + " → " + it.third) } } })
        }
    }
}
