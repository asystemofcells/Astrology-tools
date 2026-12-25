package app.shashwata.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/** A line to write on, not a box: the label above, the line below, both starting where the rest of the page starts. */
@Composable fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, singleLine: Boolean = true, number: Boolean = false, secret: Boolean = false, /** "name" begins every word with a capital, "phone" opens the number keys */ kind: String = "", onEnter: (() -> Unit)? = null) {
    val c = Shashwata.colors; val touch = remember { MutableInteractionSource() }; val on by touch.collectIsFocusedAsState()
    BasicTextField(value, onChange, modifier.semantics(mergeDescendants = true) { }, singleLine = singleLine, textStyle = Type.bodyText.copy(color = c.text), cursorBrush = SolidColor(c.accent), interactionSource = touch,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardActions = KeyboardActions(onDone = onEnter?.let { f -> { f() } }), keyboardOptions = KeyboardOptions(imeAction = if (onEnter != null) ImeAction.Done else ImeAction.Default, keyboardType = if (secret) KeyboardType.Password else if (number) KeyboardType.Number else if (kind == "phone") KeyboardType.Phone else KeyboardType.Text, capitalization = if (kind == "name") KeyboardCapitalization.Words else if (singleLine || secret) KeyboardCapitalization.None else KeyboardCapitalization.Sentences),
        decorationBox = { inner -> Column(Modifier.heightIn(min = 60.dp)) {
            Text(label, style = Type.label, color = if (on) c.accent else c.muted); Box(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp).heightIn(min = 26.dp)) { inner() }
            Box(Modifier.fillMaxWidth().height(if (on) 2.dp else 1.dp).background(if (on) c.accent else c.muted)) } })
}

/** What the person has typed into the date and time fields. Kept as text so nothing is corrected under their fingers. */
class DateInput(d: String = "", m: String = "", y: String = "", hh: String = "", mm: String = "") {
    var d by mutableStateOf(d); var m by mutableStateOf(m); var y by mutableStateOf(y); var hh by mutableStateOf(hh); var mm by mutableStateOf(mm)
    /** The date if it exists in the calendar and lies in the years the engine is checked for. */
    fun date(): Triple<Int, Int, Int>? {
        val dd = d.trim().toIntOrNull() ?: return null; val mo = m.trim().toIntOrNull() ?: return null; val yy = y.trim().toIntOrNull() ?: return null
        if (yy !in 1900..2100) return null
        return try { kotlinx.datetime.LocalDate(yy, mo, dd); Triple(yy, mo, dd) } catch (e: IllegalArgumentException) { null }
    }
    var ss by mutableStateOf("")
    fun seconds(): Int? = if (ss.isBlank()) 0 else ss.trim().toIntOrNull()?.takeIf { it in 0..59 }
    fun time(): Pair<Int, Int>? { val h = hh.trim().toIntOrNull(); val n = mm.trim().toIntOrNull(); return if (h != null && n != null && h in 0..23 && n in 0..59) h to n else null }
    fun clear() { d = ""; m = ""; y = ""; hh = ""; mm = ""; ss = "" }
}
@Composable fun rememberDateInput(d: String = "", m: String = "", y: String = "", hh: String = "", mm: String = "", key: Any? = null): DateInput =
    rememberSaveable(key, saver = listSaver({ listOf(it.d, it.m, it.y, it.hh, it.mm, it.ss) }, { l -> DateInput(l[0], l[1], l[2], l[3], l[4]).also { it.ss = l[5] } })) { DateInput(d, m, y, hh, mm) }

private fun digits(s: String, n: Int) = s.filter { it.isDigit() }.take(n)
@Composable fun DateFields(s: DateInput, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Field(ui("day"), s.d, { s.d = digits(it, 2) }, Modifier.weight(1f), number = true); Field(ui("month_n"), s.m, { s.m = digits(it, 2) }, Modifier.weight(1f), number = true)
    Field(ui("year"), s.y, { s.y = digits(it, 4) }, Modifier.weight(1.3f), number = true)
}
@Composable fun TimeFields(s: DateInput, modifier: Modifier = Modifier, seconds: Boolean = false) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
    Field(ui("hour"), s.hh, { s.hh = digits(it, 2) }, Modifier.weight(1f), number = true); Field(ui("minute"), s.mm, { s.mm = digits(it, 2) }, Modifier.weight(1f), number = true)
    if (seconds) Field(ui("second"), s.ss, { s.ss = digits(it, 2) }, Modifier.weight(1f), number = true)
}

/** The chosen city with a way to change it: type part of a name in any of the scripts and tap one. Coordinates and time zone come with the city. */
@Composable fun CityPicker(selectedId: String, onSelect: (City) -> Unit, modifier: Modifier = Modifier, openAtFirst: Boolean = false) {
    var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableStateOf(openAtFirst) }; val lang = LocalLang.current
    val sel = remember(selectedId) { Content.city(selectedId) }; val shown = computed(q) { Content.findCities(q) } ?: emptyList()
    Column(modifier.widthIn(max = 480.dp).fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { Label(ui("city")); Body(sel.label(lang)); sel.whereIn(lang).let { if (it.isNotEmpty()) Small(it) } }
            if (!open) QuietButton(ui("change"), { open = true }, end = true)
        }
        if (open) {
            Field(ui("city_search"), q, { q = it }, Modifier.fillMaxWidth())
            shown.forEach { c -> OpenRow(c.label(lang), c.whereIn(lang)) { onSelect(c); q = ""; open = false } }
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
