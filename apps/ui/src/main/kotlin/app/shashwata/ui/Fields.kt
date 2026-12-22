package app.shashwata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/** A line to write on, not a box. */
@Composable fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, singleLine: Boolean = true, number: Boolean = false, secret: Boolean = false) {
    val c = Shashwata.colors
    TextField(value, onChange, modifier, label = { Text(label, style = Type.label) }, singleLine = singleLine, textStyle = Type.bodyText,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else if (number) KeyboardType.Number else KeyboardType.Text),
        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = c.accent, unfocusedIndicatorColor = c.muted,
            focusedTextColor = c.text, unfocusedTextColor = c.text, cursorColor = c.accent, focusedLabelColor = c.muted, unfocusedLabelColor = c.muted))
}

/** What the person has typed into the date and time fields. Kept as text so nothing is corrected under their fingers. */
class DateInput(d: String = "", m: String = "", y: String = "", hh: String = "06", mm: String = "00") {
    var d by mutableStateOf(d); var m by mutableStateOf(m); var y by mutableStateOf(y); var hh by mutableStateOf(hh); var mm by mutableStateOf(mm)
    /** The date if it exists in the calendar and lies in the years the engine is checked for. */
    fun date(): Triple<Int, Int, Int>? {
        val dd = d.trim().toIntOrNull() ?: return null; val mo = m.trim().toIntOrNull() ?: return null; val yy = y.trim().toIntOrNull() ?: return null
        if (yy !in 1900..2100) return null
        return try { java.time.LocalDate.of(yy, mo, dd); Triple(yy, mo, dd) } catch (e: java.time.DateTimeException) { null }
    }
    fun time(): Pair<Int, Int>? { val h = hh.trim().toIntOrNull(); val n = mm.trim().toIntOrNull(); return if (h != null && n != null && h in 0..23 && n in 0..59) h to n else null }
    fun clear() { d = ""; m = ""; y = ""; hh = "06"; mm = "00" }
}
@Composable fun rememberDateInput(d: String = "", m: String = "", y: String = ""): DateInput =
    rememberSaveable(saver = listSaver({ listOf(it.d, it.m, it.y, it.hh, it.mm) }, { DateInput(it[0], it[1], it[2], it[3], it[4]) })) { DateInput(d, m, y) }

private fun digits(s: String, n: Int) = s.filter { it.isDigit() }.take(n)
@Composable fun DateFields(s: DateInput, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Field(ui("day"), s.d, { s.d = digits(it, 2) }, Modifier.weight(1f), number = true); Field(ui("month_n"), s.m, { s.m = digits(it, 2) }, Modifier.weight(1f), number = true)
    Field(ui("year"), s.y, { s.y = digits(it, 4) }, Modifier.weight(1.3f), number = true)
}
@Composable fun TimeFields(s: DateInput, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Field(ui("hour"), s.hh, { s.hh = digits(it, 2) }, Modifier.weight(1f), number = true); Field(ui("minute"), s.mm, { s.mm = digits(it, 2) }, Modifier.weight(1f), number = true)
}

/** The chosen city with a way to change it: type part of a name in any of the scripts and tap one. Coordinates and time zone come with the city. */
@Composable fun CityPicker(selectedId: String, onSelect: (City) -> Unit, modifier: Modifier = Modifier, openAtFirst: Boolean = false) {
    var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableStateOf(openAtFirst) }; val lang = LocalLang.current
    val sel = remember(selectedId) { Content.city(selectedId) }; val shown = computed(q) { Content.findCities(q) } ?: emptyList()
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { Label(ui("city")); Body(sel.label(lang)); if (sel.where.isNotEmpty()) Small(sel.where) }
            if (!open) QuietButton(ui("change"), { open = true })
        }
        if (open) {
            Field(ui("city_search"), q, { q = it }, Modifier.fillMaxWidth())
            shown.forEach { c -> OpenRow(c.label(lang), c.where) { onSelect(c); q = ""; open = false } }
            if (q.isNotBlank() && shown.isEmpty()) Body(ui("no_results"), Modifier.padding(top = 8.dp))
            Small(ui("city_near"), Modifier.padding(top = 8.dp))
        }
    }
}

/** Each language in its own script and, on the desktop, its own bundled font. */
@Composable fun LanguageChoice(lang: Lang, onChange: (Lang) -> Unit) {
    val faces = LocalFaces.current; val base = Type.bodyText
    Choice(Lang.entries.map { it to it.label }, lang, onChange, styleFor = { base.copy(fontFamily = faces.body(it)) })
}
