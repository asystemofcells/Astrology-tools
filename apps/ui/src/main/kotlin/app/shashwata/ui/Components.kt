package app.shashwata.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/** The language the screens speak. Set once at the top of each app. */
val LocalLang = staticCompositionLocalOf { Lang.En }
/** Opens the explanation for a term or guide id. Provided by [ExplainHost]. */
val LocalExplain = staticCompositionLocalOf<(String) -> Unit> { {} }
/** True for a 24-hour clock. The phone app follows the phone's own setting. */
val LocalClock24 = staticCompositionLocalOf { true }

@Composable fun ui(key: String): String = Content.ui(key, LocalLang.current)

@Composable fun Rule(modifier: Modifier = Modifier) { val c = Shashwata.colors.rule; Box(modifier.fillMaxWidth().height(1.dp).background(c)) }

@Composable fun Display(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { heading() }, style = Type.display, color = Shashwata.colors.head)
/** The title of a page. [plain] leaves out the ornament, for a title that shares its line with something else. */
@Composable fun H1(text: String, modifier: Modifier = Modifier, plain: Boolean = false) = Column(modifier) { Text(text, Modifier.semantics { heading() }, style = Type.h1, color = Shashwata.colors.head); if (!plain) Ornament(Modifier.padding(top = 8.dp)) }
@Composable fun H2(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { heading() }, style = Type.h2, color = Shashwata.colors.head)
@Composable fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false) = Text(text, modifier, style = Type.bodyText, color = if (muted) Shashwata.colors.muted else Shashwata.colors.text)
@Composable fun Small(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.small, color = Shashwata.colors.muted)
@Composable fun Label(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.label, color = Shashwata.colors.muted)

/** The scrolling body of a screen: one column, never wider than a comfortable line, centred on a large screen. */
@Composable fun Page(modifier: Modifier = Modifier, gap: Int = 16, wide: Int = 720, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = wide.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(gap.dp), content = content)
    }
}

/** For words in cells of a fixed width (the tabs, the head of the calendar): they grow with the phone's text size, but only until they still fit. */
@Composable fun CappedText(max: Float = 1.2f, content: @Composable () -> Unit) { val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(max)), content = content) }

/** A word with an underline that explains itself when tapped. Plain words first, Sanskrit second: the caller passes both. */
@Composable fun Term(id: String, text: String, modifier: Modifier = Modifier, style: TextStyle = Type.bodyText) {
    val explain = LocalExplain.current; val action = ui("explain")
    Text(text, modifier.clickable(onClickLabel = action, role = Role.Button) { explain(id) }.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically), style = style.copy(textDecoration = TextDecoration.Underline), color = Shashwata.colors.text)
}

/** Label on the left, value on the right, hairline below. The basic row of every list. */
@Composable fun Row2(label: @Composable () -> Unit, value: @Composable () -> Unit, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }.heightIn(min = 56.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.weight(0.38f)) { label() }; Box(Modifier.weight(0.62f)) { value() }
        }
        Rule()
    }
}

/** A full-width row that opens something. */
@Composable fun OpenRow(title: String, detail: String? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) { Body(title); if (!detail.isNullOrEmpty()) Small(detail) }
            Chevron()
        }
        Rule()
    }
}
/** A drawn arrowhead, so it does not depend on a font having the character. */
@Composable private fun Chevron() { val c = Shashwata.colors.muted
    Canvas(Modifier.size(10.dp, 16.dp)) { val w = 1.6.dp.toPx(); drawLine(c, Offset(size.width * .2f, size.height * .1f), Offset(size.width * .8f, size.height / 2), w); drawLine(c, Offset(size.width * .8f, size.height / 2), Offset(size.width * .2f, size.height * .9f), w) } }

/** Previous or next: a drawn arrow with a spoken name. */
@Composable fun StepButton(forward: Boolean, name: String, onClick: () -> Unit, modifier: Modifier = Modifier) { val c = Shashwata.colors.head
    Box(modifier.size(48.dp).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = name }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(10.dp, 18.dp)) { val w = 2.dp.toPx(); val a = if (forward) .1f else .9f; val b = 1 - a
            drawLine(c, Offset(size.width * a, 0f), Offset(size.width * b, size.height / 2), w); drawLine(c, Offset(size.width * b, size.height / 2), Offset(size.width * a, size.height), w) } } }

@Composable fun AccentButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = Shashwata.colors
    Button(onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = RoundedCornerShape(24.dp), colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)) { Text(text, style = Type.bodyText, color = c.onAccent) }
}
/** A word that does something. It starts exactly where the text around it starts; [pad] is for dialogs, where two stand side by side. */
@Composable fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, pad: Int = 0) {
    Box(modifier.clickable(role = Role.Button, onClick = onClick).heightIn(min = 48.dp).padding(horizontal = pad.dp), contentAlignment = Alignment.CenterStart) { Text(text, style = Type.label, color = Shashwata.colors.head) }
}

/** Shown when a string is not yet written in the chosen language. */
@Composable fun FallbackNotice() { Small(ui("notice_fallback")) }

/** The one place that says a text is still a draft. Every screen that shows interpretive text calls it with the review state read from the data. */
@Composable fun ReviewNote(reviewed: Boolean) { if (!reviewed) Small(ui("review_pending").let { Brand.fill(it, LocalLang.current) }) }

/** A chooser: a line of text options, the chosen one underlined with the accent. Wraps when it does not fit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable fun <T> Choice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier, styleFor: (@Composable (T) -> TextStyle)? = null) {
    val c = Shashwata.colors
    FlowRow(modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        for ((v, label) in options) { val on = v == selected
            Box(Modifier.heightIn(min = 48.dp).selectable(on, role = Role.RadioButton) { onSelect(v) }, contentAlignment = Alignment.Center) {
                Text(label, Modifier.drawBehind { if (on) { val y = size.height + 3.dp.toPx(); drawLine(c.accent, Offset(0f, y), Offset(size.width, y), 2.dp.toPx()) } }, style = styleFor?.invoke(v) ?: Type.bodyText, color = if (on) c.text else c.muted) } }
    }
}

/** A labelled chooser: the label belongs to the options under it, so they stand close together. */
@Composable fun <T> LabelledChoice(label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) = Column { Label(label); Choice(options, selected, onSelect) }

/** A line with a box to tick; the whole line is the target. */
@Composable fun TickRow(text: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) { val c = Shashwata.colors
    Row(modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox, onValueChange = onChange).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Checkbox(on, null, colors = CheckboxDefaults.colors(checkedColor = c.accent, uncheckedColor = c.muted, checkmarkColor = c.onAccent)); Body(text, Modifier.weight(1f)) } }

/** A sentence with a switch at its end; the whole line is the target. */
@Composable fun SwitchRow(text: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = Shashwata.colors
    Row(modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Body(text, Modifier.weight(1f))
        Switch(on, null, colors = SwitchDefaults.colors(checkedTrackColor = c.accent, checkedThumbColor = c.onAccent, uncheckedTrackColor = c.ground, uncheckedThumbColor = c.muted, uncheckedBorderColor = c.muted))
    }
}

/** Asks once before something is lost. */
@Composable fun ConfirmDialog(question: String, yes: String, onYes: () -> Unit, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, containerColor = Shashwata.colors.ground, shape = RoundedCornerShape(4.dp), text = { Body(question) },
        confirmButton = { QuietButton(yes, { onYes(); onClose() }, pad = 12) }, dismissButton = { QuietButton(ui("cancel"), onClose, pad = 12) })
}

@Composable fun NoticeDialog(text: String, onClose: () -> Unit) {
    AlertDialog(onDismissRequest = onClose, containerColor = Shashwata.colors.ground, shape = RoundedCornerShape(4.dp), text = { Body(text) }, confirmButton = { QuietButton(ui("close"), onClose, pad = 12) })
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
    AlertDialog(onDismissRequest = onClose, containerColor = c.ground, shape = RoundedCornerShape(4.dp),
        confirmButton = { QuietButton(ui("close"), onClose, pad = 12) },
        dismissButton = onMethod?.let { m -> { QuietButton(ui("method"), { m(id) }, pad = 12) } },
        title = { H2(term?.label(lang) ?: g?.title(lang) ?: id) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val texts = listOfNotNull(term?.definition(lang), if (term == null) g?.section("one", lang) else null, g?.section("what", lang))
            texts.forEach { Body(it.text) }
            if (texts.any { it.fellBack }) FallbackNotice()
            ReviewNote((term == null || Content.termReviewed(id, lang)) && (g == null || Content.guideReviewed(g.id, lang)))
        } })
}
