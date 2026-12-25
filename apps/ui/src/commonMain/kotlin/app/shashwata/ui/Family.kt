package app.shashwata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*

@Composable private fun kindWord(p: Person) = ui(if (p.kind == "death") "death_anniv" else "birthday")
/** "Bhadrapada Krishna Navami" the way the family names months. */
fun lunarText(month: Int, tithi: Int, months: String, l: Lang): String = Content.month(if (months != "amanta" && tithi > 15) (month + 1) % 12 else month, l) + " " + Content.tithi(tithi, l)

/** Saved people with the next date for each, soonest first. */
@Composable fun PeopleScreen(people: List<Person>, home: Place, today: Day, onOpen: (Person) -> Unit, onAdd: () -> Unit, modifier: Modifier = Modifier, damaged: Boolean = false) {
    val lang = LocalLang.current; val next = computed(people, today, home) { val f = FamilyDates(); people.associate { it.id to runCatching { f.lunar(it).second to f.next(it, today, home).firstOrNull() }.getOrNull() } }
    Page(modifier) {
        H1(ui("people")); if (damaged) Fault(ui("people_damaged")); Body(ui(if (people.isEmpty()) "people_p" else "people_p2"), muted = true)
        Column { people.sortedBy { next?.get(it.id)?.second ?: "9" }.forEach { p -> val n = next?.get(p.id)
            OpenRow(p.name, if (next == null) ui("calculating") else listOfNotNull(kindWord(p), n?.second?.let { Content.fullDate(it, lang) + " · " + distance(today, dayOf(it), lang) }).joinToString(". ")) { onOpen(p) } } }
        AccentButton(ui("add_person"), onAdd)
        Small(ui("no_network"))
    }
}

/** One person: the next day, the day in Pitru Paksha for a shraddha, the years after, and everything that can be changed. */
@Composable fun PersonScreen(p: Person, home: Place, today: Day, months: String, onRemind: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onPrepare: ((DateEntry) -> Unit)?, onShare: (String) -> Unit, canRemind: Boolean, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; val data = computed(p, today, home) { val f = FamilyDates(); listOf(Triple(f.lunar(p), f.next(p, today, home, 4), f.pitru(p, today, home))) }?.first(); val kind = kindWord(p); val inPitru = ui("in_pitru")
    Page(modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { H1(p.name, plain = true); Body(kind, muted = true); Ornament(Modifier.padding(top = 4.dp)) }
        if (data == null) { Small(ui("calculating")); return@Page }
        val (lunar, dates, pitru) = data; val name = lunarText(lunar.first, lunar.second, months, lang)
        Column { Small(ui("next_word")); dates.firstOrNull()?.let { Display(Content.fullDate(it, lang)); Body(distance(today, dayOf(it), lang)) }; Body(name, muted = true) }
        if (p.byDate) Small(Content.longDate(p.y, p.m, p.d, lang) + (if (p.noTime) ", " + ui("time_not_known") else ", " + hhmm(p.hh * 60 + p.mm, LocalClock24.current)) + " · " + Content.city(p.placeId).label(lang))
        Column { pitru?.let { d -> Row2({ Body(inPitru) }, { Body(Content.fullDate(d, lang)) }) }; dates.drop(1).forEach { d -> Row2({ Body(dayOf(d).first.toString()) }, { Body(Content.fullDate(d, lang)) }) } }
        if (canRemind) SwitchRow(ui("remind_person"), p.remind, onRemind)
        Column { if (p.kind == "death" && onPrepare != null) dates.firstOrNull()?.let { d -> OpenRow(ui("prepare")) { onPrepare(DateEntry(d, "shraddha", "pitru", p.name + " · " + Content.observance("shraddha", lang), rule = "person")) } }
            OpenRow(ui("share")) { onShare((listOf(p.name + " · " + kind, name) + dates.take(3).map { Content.fullDate(it, lang) } + listOfNotNull(pitru?.let { inPitru + ": " + Content.fullDate(it, lang) })).joinToString("\n")) }; OpenRow(ui("edit"), onClick = onEdit) }
        Small(ui("practice_varies")); Spacer(Modifier.height(16.dp)); QuietButton(ui("remove_n").replace("{n}", p.name), onDelete)
    }
}

/** Adding someone, or changing them. Two ways in: the date, or the tithi alone when that is all the family knows. The answer is shown before anything is saved. */
@Composable fun EditPerson(old: Person?, homeId: String, today: Day, months: String, canRemind: Boolean, onCancel: () -> Unit, onSave: (Person) -> Unit, modifier: Modifier = Modifier) {
    val lang = LocalLang.current; val h24 = LocalClock24.current; val home = Content.city(homeId).place()
    var name by rememberSaveable { mutableStateOf(old?.name ?: "") }; var kind by rememberSaveable { mutableStateOf(old?.kind ?: "birth") }; var way by rememberSaveable { mutableStateOf(if (old?.byTithi == true) "tithi" else "date") }
    val at = rememberDateInput(old?.takeIf { it.byDate }?.d?.toString() ?: "", old?.takeIf { it.byDate }?.m?.toString() ?: "", old?.takeIf { it.byDate }?.y?.toString() ?: "", old?.takeIf { !it.noTime && it.byDate }?.hh?.toString() ?: "", old?.takeIf { !it.noTime && it.byDate }?.let { "%02d".fmt(it.mm) } ?: "")
    var knows by rememberSaveable { mutableStateOf(old != null && !old.noTime && old.byDate) }; var part by rememberSaveable { mutableStateOf(-1) }
    var place by rememberSaveable { mutableStateOf(old?.placeId ?: homeId) }; var remind by rememberSaveable { mutableStateOf(old?.remind ?: true) }; var tried by rememberSaveable { mutableStateOf(false) }
    // the tithi way keeps what the person picked, in their own month names: [half] 0 Shukla, 1 Krishna
    val t0 = old?.takeIf { it.byTithi }; var half by rememberSaveable { mutableStateOf(t0?.let { if (it.tithi > 15) 1 else 0 } ?: -1) }; var num by rememberSaveable { mutableStateOf(t0?.let { (it.tithi - 1) % 15 + 1 } ?: -1) }
    var month by rememberSaveable { mutableStateOf(t0?.let { if (months != "amanta" && it.tithi > 15) (it.month + 1) % 12 else it.month } ?: -1) }
    val d = at.date(); val clock = at.time()
    val parts = computed(d, place, way) { if (d == null || way != "date") emptyList() else runCatching { FamilyDates().tithisOf(d.first, d.second, d.third, Content.city(place).place()) }.getOrDefault(emptyList()) } ?: emptyList()
    val made: Person? = remember(name, kind, way, d, clock, knows, part, place, remind, half, num, month, parts) { val id = old?.id ?: ""
        if (way == "tithi") { if (half < 0 || num < 1 || month < 0) null else Person(id, name.trim(), kind, 0, 0, 0, 6, 0, homeId, remind, true, if (half == 1 && months != "amanta") (month + 11) % 12 else month, half * 15 + num) }
        else if (d == null) null else if (knows) clock?.let { Person(id, name.trim(), kind, d.first, d.second, d.third, it.first, it.second, place, remind) }
        else { val k = parts.getOrNull(part.coerceAtLeast(0)); val before = parts.getOrNull(part - 1)?.untilMinutes; val min = if (before != null) before + 2 else ((k?.untilMinutes ?: 720) / 2); Person(id, name.trim(), kind, d.first, d.second, d.third, min / 60, min % 60, place, remind, noTime = true) } }
    val answer = computed(made?.copy(name = "", remind = true), home, today) { listOf(made?.let { p -> runCatching { val f = FamilyDates(); val l = f.lunar(p); f.next(p, today, home).firstOrNull()?.let { l to it } }.getOrNull() }) }?.first()
    val noName = name.isBlank(); val ask = way == "date" && d != null && !knows && parts.size > 1
    Page(modifier) {
        H1(ui(if (old == null) "add_person" else "edit")); Column { Field(ui("name"), name, { name = it }, Modifier.fillMaxWidth()); if (tried && noName) Fault(ui("need_name")) }
        Choice(listOf("birth" to ui("birthday"), "death" to ui("death_anniv")), kind, { kind = it })
        LabelledChoice(ui("what_known"), listOf("date" to ui("the_date"), "tithi" to ui("tithi")), way, { way = it })
        if (way == "date") {
            Column { DateFields(at); if (tried && d == null) Fault(ui("bad_date")) }
            LabelledChoice(ui("time"), listOf(false to ui("time_not_known"), true to ui("time_known")), knows, { knows = it })
            if (knows) Column { TimeFields(at); if (tried && clock == null) Fault(ui("bad_time")) }
            else if (d != null && parts.size == 1) Small(ui("one_tithi"))
            if (ask) Column { Body(ui("two_tithis")); parts.forEachIndexed { i, t -> TickRow(Content.tithi(t.tithi, lang) + (t.untilMinutes?.let { ", " + if (lang == Lang.En) ui("until") + " " + hhmm(it, h24) else hhmm(it, h24) + " " + ui("until") } ?: ""), part == i || (part < 0 && i == 0), { part = i }) }; Small(ui("two_tithis_p")) }
            CityPicker(place, { place = it.id; part = -1 })
        } else {
            Picker(ui("month_l"), (0..11).map { it to Content.month(it, lang) }, month.takeIf { it >= 0 }, { month = it })
            LabelledChoice(ui("half"), listOf(0 to Content.paksha(true, lang), 1 to Content.paksha(false, lang)), half, { half = it })
            Picker(ui("tithi"), (1..15).map { it to if (it == 15) (if (half == 1) Content.tithi(30, lang) else Content.tithi(15, lang)) else Content.tithiName(it, lang) }, num.takeIf { it > 0 }, { num = it })
            Small(ui(if (months == "amanta") "amanta_p" else "purnimanta_p")); if (tried && made == null) Fault(ui("choose_three"))
        }
        answer?.let { (l, next) -> Column { Rule(); Column(Modifier.padding(vertical = 12.dp)) { Small(ui("next_word")); Text(Content.fullDate(next, lang), style = Type.strong, color = Shashwata.colors.text); Small(lunarText(l.first, l.second, months, lang)) }; Rule() } }
        if (canRemind) SwitchRow(ui("remind_person"), remind, { remind = it })
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            AccentButton(ui("save"), { tried = true; if (!noName && made != null) onSave(if (old == null) made.copy(id = newId()) else made) }); QuietButton(ui("cancel"), onCancel) }
    }
}
