package app.shashwata.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/** The language the screens speak. Set once at the top of each app. */
val LocalLang = staticCompositionLocalOf { Lang.En }
/** Opens the explanation for a term or guide id. Provided by [ExplainHost]. */
val LocalExplain = staticCompositionLocalOf<(String) -> Unit> { {} }

@Composable fun ui(key: String): String = Content.ui(key, LocalLang.current)

@Composable fun Rule(modifier: Modifier = Modifier) { val c = Shashwata.colors.rule; Box(modifier.fillMaxWidth().height(1.dp).background(c)) }

@Composable fun H1(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.h1, color = Shashwata.colors.text)
@Composable fun H2(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.h2, color = Shashwata.colors.text)
@Composable fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false) = Text(text, modifier, style = Type.bodyText, color = if (muted) Shashwata.colors.muted else Shashwata.colors.text)
@Composable fun Small(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.small, color = Shashwata.colors.muted)
@Composable fun Label(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.label, color = Shashwata.colors.muted)

/** A word with a dotted underline that explains itself when tapped. Plain words first, Sanskrit second: the caller passes both. */
@Composable fun Term(id: String, text: String, modifier: Modifier = Modifier, style: TextStyle = Type.bodyText) {
    val explain = LocalExplain.current; val c = Shashwata.colors
    ClickableText(AnnotatedString(text, SpanStyle(color = c.text, textDecoration = TextDecoration.Underline)), modifier.semantics { }, style = style) { explain(id) }
}
private fun Modifier.semantics(x: Any.() -> Unit) = this

/** Label on the left, value on the right, hairline below. The basic row of every list. */
@Composable fun Row2(label: @Composable () -> Unit, value: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.Top) {
            Box(Modifier.weight(0.38f)) { label() }; Box(Modifier.weight(0.62f)) { value() }
        }
        Rule()
    }
}

@Composable fun AccentButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = Shashwata.colors
    Button(onClick, modifier, enabled = enabled, shape = androidx.compose.foundation.shape.RoundedCornerShape(2.dp), colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.ground)) { Text(text, style = Type.label) }
}
@Composable fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick, modifier) { Text(text, style = Type.label, color = Shashwata.colors.indigo) }
}

/** Shown when a string is not yet written in the chosen language. */
@Composable fun FallbackNotice() { Small(ui("notice_fallback")) }

/** A chooser: a row of text options, the chosen one carrying the accent. */
@Composable fun <T> Choice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val c = Shashwata.colors
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        for ((v, label) in options) Text(label, Modifier.clickable { onSelect(v) }.drawBehind { if (v == selected) drawLine(c.accent, Offset(0f, size.height + 2), Offset(size.width, size.height + 2), 2f) }.padding(vertical = 4.dp),
            style = Type.bodyText, color = if (v == selected) c.text else c.muted)
    }
}

/** Wraps a screen: provides the language and the explanation dialog that every [Term] opens. */
@Composable fun ExplainHost(lang: Lang, onMethod: ((String) -> Unit)? = null, content: @Composable () -> Unit) {
    var open by remember { mutableStateOf<String?>(null) }
    CompositionLocalProvider(LocalLang provides lang, LocalExplain provides { open = it }) {
        content()
        open?.let { id -> ExplainDialog(id, lang, onMethod) { open = null } }
    }
}

@Composable fun ExplainDialog(id: String, lang: Lang, onMethod: ((String) -> Unit)?, onClose: () -> Unit) {
    val term = Content.terms[id]; val g = Content.guide.firstOrNull { it.id == id || it.id == term?.guide }
    val c = Shashwata.colors
    AlertDialog(onDismissRequest = onClose, containerColor = c.ground, shape = androidx.compose.foundation.shape.RoundedCornerShape(2.dp),
        confirmButton = { QuietButton(ui("close"), onClose) },
        dismissButton = onMethod?.let { m -> { QuietButton(ui("method"), { m(id) }) } },
        title = { H2(term?.label(lang) ?: g?.title(lang) ?: id) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            term?.definition(lang)?.let { Body(it.text); if (it.fellBack) FallbackNotice() }
            g?.section("one", lang)?.let { if (term == null) { Body(it.text); if (it.fellBack) FallbackNotice() } }
            g?.section("what", lang)?.let { Body(it.text) }
        } })
}
