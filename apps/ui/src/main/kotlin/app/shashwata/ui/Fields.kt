package app.shashwata.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

@Composable fun Field(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, singleLine: Boolean = true) {
    val c = Shashwata.colors
    OutlinedTextField(value, onChange, modifier, label = { Text(label, style = Type.label) }, singleLine = singleLine, textStyle = Type.bodyText, shape = androidx.compose.foundation.shape.RoundedCornerShape(2.dp),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = c.accent, unfocusedBorderColor = c.rule, focusedTextColor = c.text, unfocusedTextColor = c.text, cursorColor = c.accent,
            focusedLabelColor = c.muted, unfocusedLabelColor = c.muted))
}

/** Type to narrow the 200 cities; tap one to choose it. Latitude, longitude and time zone come with the city. */
@Composable fun CityPicker(selectedId: String, onSelect: (City) -> Unit, modifier: Modifier = Modifier) {
    var q by remember { mutableStateOf("") }
    val all = Content.cities; val sel = all.firstOrNull { it.id == selectedId }
    val shown = remember(q) { if (q.isBlank()) all.take(8) else all.filter { it.name.contains(q, ignoreCase = true) }.take(8) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Field(ui("city") + (sel?.let { ": ${it.name}" } ?: ""), q, { q = it }, Modifier.fillMaxWidth())
        Column { shown.forEach { c -> Text(c.name + "  ·  " + c.tz, Modifier.fillMaxWidth().clickable { onSelect(c); q = "" }.padding(vertical = 6.dp), style = Type.bodyText, color = if (c.id == selectedId) Shashwata.colors.accent else Shashwata.colors.text) } }
    }
}

@Composable fun LanguageChoice(lang: Lang, onChange: (Lang) -> Unit) = Choice(Lang.entries.map { it to it.label }, lang, onChange)
