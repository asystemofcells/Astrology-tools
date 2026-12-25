package app.shashwata.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/** The language the screens speak. Set once at the top of each app. */
val LocalLang = staticCompositionLocalOf { Lang.En }
/** Opens the explanation for a term or guide id. Provided by [ExplainHost]. */
val LocalExplain = staticCompositionLocalOf<(String) -> Unit> { {} }
/** True for a 24-hour clock. The phone app follows the phone's own setting. */
val LocalClock24 = staticCompositionLocalOf { true }

/** True while the person moves about with the keyboard. A finger or a mouse needs no outline to show where it is. */
private var byKeys by mutableStateOf(false)
/** Around a whole app: notices keys and touches. [used] is called for each. */
fun Modifier.watched(used: () -> Unit = {}): Modifier = pointerInput(Unit) { awaitPointerEventScope { while (true) { val e = awaitPointerEvent(PointerEventPass.Initial); if (e.type == PointerEventType.Press) byKeys = false; used() } } }
    .onPreviewKeyEvent { if (it.key == Key.Tab || it.key == Key.DirectionDown || it.key == Key.DirectionUp) byKeys = true; used(); false }
/** Something that can be pressed: the whole area reacts, and from a keyboard it carries a 2 dp outline while it is chosen. */
@Composable fun Modifier.tap(label: String? = null, role: Role = Role.Button, enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val touch = remember { MutableInteractionSource() }; val on by touch.collectIsFocusedAsState(); val c = Shashwata.colors.accent
    return (if (on && byKeys) this.border(2.dp, c, RoundedCornerShape(4.dp)) else this).clickable(touch, LocalIndication.current, enabled, label, role, onClick) }

@Composable fun ui(key: String): String = Content.ui(key, LocalLang.current)

@Composable fun Rule(modifier: Modifier = Modifier) { val c = Shashwata.colors.rule; Box(modifier.fillMaxWidth().height(1.dp).background(c)) }

@Composable fun Display(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { heading() }, style = Type.display, color = Shashwata.colors.head)
/** The title of a page. [plain] leaves out the ornament, for a title that shares its line with something else. */
@Composable fun H1(text: String, modifier: Modifier = Modifier, plain: Boolean = false) = Column(modifier) { Text(text, Modifier.semantics { heading() }, style = Type.h1, color = Shashwata.colors.head); if (!plain) Ornament(Modifier.padding(top = 8.dp)) }
@Composable fun H2(text: String, modifier: Modifier = Modifier) = Text(text, modifier.semantics { heading() }, style = Type.h2, color = Shashwata.colors.head)
@Composable fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false) = Text(text, modifier, style = Type.bodyText, color = if (muted) Shashwata.colors.muted else Shashwata.colors.text)
@Composable fun Small(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.small, color = Shashwata.colors.muted)
@Composable fun Label(text: String, modifier: Modifier = Modifier) = Text(text, modifier, style = Type.label, color = Shashwata.colors.muted)

/** True inside the pages that stand beside a list of the parts of the app. */
val LocalSide = staticCompositionLocalOf { false }
/** The scrolling body of a screen: one column, never wider than a comfortable line; centred, or beside the list of parts where there is one, so that titles stay in one place from page to page. */
@Composable fun Page(modifier: Modifier = Modifier, gap: Int = 16, wide: Int = 720, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = if (LocalSide.current) Alignment.TopStart else Alignment.TopCenter) {
        Column(Modifier.widthIn(max = wide.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(gap.dp), content = content)
    }
}

/** For words in cells of a fixed width (the tabs, the head of the calendar): they grow with the phone's text size, but only until they still fit. */
@Composable fun CappedText(max: Float = 1.2f, content: @Composable () -> Unit) { val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale.coerceAtMost(max)), content = content) }

/** A word with an underline that explains itself when tapped. Plain words first, Sanskrit second: the caller passes both. */
@Composable fun Term(id: String, text: String, modifier: Modifier = Modifier, style: TextStyle = Type.bodyText) {
    val explain = LocalExplain.current; val action = ui("explain")
    Text(text, modifier.tap(action) { explain(id) }.heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically), style = style.copy(textDecoration = TextDecoration.Underline), color = Shashwata.colors.text)
}

/** The column of labels in every list and in the line of the day: the same width everywhere, so that the values on a page stand under each other. */
fun Modifier.labels() = layout { m, c -> val w = minOf((c.maxWidth * .38f).toInt(), 200.dp.roundToPx()); val p = m.measure(c.copy(minWidth = w, maxWidth = w)); layout(w, p.height) { p.place(0, 0) } }
/** Label on the left, value on the right, hairline below. The basic row of every list. */
@Composable fun Row2(label: @Composable () -> Unit, value: @Composable () -> Unit, modifier: Modifier = Modifier, tall: Int = 56, onClick: (() -> Unit)? = null) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().let { if (onClick != null) it.tap(onClick = onClick) else it }.heightIn(min = tall.dp).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.labels()) { label() }; Box(Modifier.weight(1f)) { value() }
        }
        Rule()
    }
}

/** A full-width row that opens something. */
@Composable fun OpenRow(title: String, detail: String? = null, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().tap(onClick = onClick).heightIn(min = 56.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
    Box(modifier.size(48.dp).tap(onClick = onClick).semantics { contentDescription = name }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(10.dp, 18.dp)) { val w = 2.dp.toPx(); val a = if (forward) .1f else .9f; val b = 1 - a
            drawLine(c, Offset(size.width * a, 0f), Offset(size.width * b, size.height / 2), w); drawLine(c, Offset(size.width * b, size.height / 2), Offset(size.width * a, size.height), w) } } }

@Composable fun AccentButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val c = Shashwata.colors
    Button(onClick, modifier.heightIn(min = 48.dp), enabled = enabled, shape = RoundedCornerShape(24.dp), colors = ButtonDefaults.buttonColors(containerColor = c.accent, contentColor = c.onAccent)) { Text(text, style = Type.bodyText, color = c.onAccent) }
}
/** A word that does something. It starts exactly where the text around it starts; [pad] is for dialogs, where two stand side by side; [end] for one at the right edge. */
@Composable fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, pad: Int = 0, end: Boolean = false) {
    Box(modifier.tap(onClick = onClick).heightIn(min = 48.dp).widthIn(min = 48.dp).padding(horizontal = pad.dp), contentAlignment = if (end) Alignment.CenterEnd else Alignment.CenterStart) { Text(text, style = Type.action, color = Shashwata.colors.head) }
}

/** A drawn symbol to press, with a spoken name: share, bell. */
@Composable fun IconButton(kind: String, name: String, onClick: () -> Unit, on: Boolean = false, modifier: Modifier = Modifier) { val c = Shashwata.colors
    Box(modifier.size(48.dp).tap(onClick = onClick).semantics { contentDescription = name }, contentAlignment = Alignment.Center) { Glyph(kind, if (on) c.accent else c.head, on, Modifier.size(22.dp)) } }

/** The few symbols the apps use, drawn so that they look the same everywhere and need no icon font. */
@Composable fun Glyph(kind: String, color: androidx.compose.ui.graphics.Color, full: Boolean = false, modifier: Modifier = Modifier) = Canvas(modifier) {
    val u = size.minDimension / 24f; val pen = androidx.compose.ui.graphics.drawscope.Stroke(1.7f * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round); fun o(x: Float, y: Float) = Offset(x * u, y * u)
    fun line(vararg p: Float) { for (i in 0 until p.size / 2 - 1) drawLine(color, o(p[2 * i], p[2 * i + 1]), o(p[2 * i + 2], p[2 * i + 3]), pen.width, pen.cap) }
    fun box(x: Float, y: Float, w: Float, h: Float) = drawRect(color, o(x, y), androidx.compose.ui.geometry.Size(w * u, h * u), style = pen)
    fun ring(x: Float, y: Float, r: Float) = drawCircle(color, r * u, o(x, y), style = pen)
    fun dot(x: Float, y: Float, r: Float) = drawCircle(color, r * u, o(x, y))
    when (kind) {
        "today" -> { ring(12f, 12f, 4.5f); for (k in 0 until 8) { val a = k * kotlin.math.PI / 4; val s = kotlin.math.sin(a).toFloat(); val c = kotlin.math.cos(a).toFloat(); line(12 + 7.5f * c, 12 + 7.5f * s, 12 + 10f * c, 12 + 10f * s) } }
        "dates", "muhurta" -> { box(3.5f, 5f, 17f, 15.5f); line(3.5f, 10f, 20.5f, 10f); line(8f, 2.8f, 8f, 6.5f); line(16f, 2.8f, 16f, 6.5f); dot(12f, 15f, 1.6f) }
        "people", "charts" -> { ring(9f, 8f, 3.6f); ring(17f, 9.5f, 2.7f); val p = androidx.compose.ui.graphics.Path().apply { moveTo(2.5f * u, 20f * u); cubicTo(3f * u, 13f * u, 15f * u, 13f * u, 15.5f * u, 20f * u); moveTo(17.2f * u, 14.6f * u); cubicTo(20f * u, 14.6f * u, 21.4f * u, 16.8f * u, 21.6f * u, 19.5f * u) }; drawPath(p, color, style = pen) }
        "guide", "report" -> { line(12f, 6f, 12f, 20f); val p = androidx.compose.ui.graphics.Path().apply { moveTo(12f * u, 6f * u); cubicTo(9f * u, 4f * u, 6f * u, 4f * u, 3f * u, 5f * u); lineTo(3f * u, 18.5f * u); cubicTo(6f * u, 17.5f * u, 9f * u, 18f * u, 12f * u, 20f * u); cubicTo(15f * u, 18f * u, 18f * u, 17.5f * u, 21f * u, 18.5f * u); lineTo(21f * u, 5f * u); cubicTo(18f * u, 4f * u, 15f * u, 4f * u, 12f * u, 6f * u) }; drawPath(p, color, style = pen) }
        "reading" -> { box(3.5f, 3.5f, 17f, 17f); line(3.5f, 3.5f, 20.5f, 20.5f); line(20.5f, 3.5f, 3.5f, 20.5f); line(12f, 3.5f, 20.5f, 12f, 12f, 20.5f, 3.5f, 12f, 12f, 3.5f) }
        "dasha" -> { line(4f, 6f, 20f, 6f); line(7f, 12f, 20f, 12f); line(10f, 18f, 20f, 18f); dot(4f, 12f, 1.1f); dot(7f, 18f, 1.1f) }
        "matching" -> { ring(9f, 12f, 5.8f); ring(15f, 12f, 5.8f) }
        "more" -> { dot(5f, 12f, 1.9f); dot(12f, 12f, 1.9f); dot(19f, 12f, 1.9f) }
        "share" -> { ring(6f, 12f, 2.6f); ring(17.5f, 5.5f, 2.6f); ring(17.5f, 18.5f, 2.6f); line(8.4f, 10.7f, 15.1f, 6.9f); line(8.4f, 13.3f, 15.1f, 17.1f) }
        "bell" -> { val p = androidx.compose.ui.graphics.Path().apply { moveTo(5f * u, 17f * u); cubicTo(7f * u, 15f * u, 6f * u, 5f * u, 12f * u, 5f * u); cubicTo(18f * u, 5f * u, 17f * u, 15f * u, 19f * u, 17f * u); close() }; if (full) drawPath(p, color); drawPath(p, color, style = pen); line(10.3f, 20.3f, 13.7f, 20.3f); line(12f, 2.8f, 12f, 4.8f) }
        "greetings" -> { box(4f, 2.8f, 16f, 18.4f); for (k in 0 until 8) { val a = k * kotlin.math.PI / 4; val s = kotlin.math.sin(a).toFloat(); val c = kotlin.math.cos(a).toFloat(); line(12 + 1.6f * c, 9.5f + 1.6f * s, 12 + 4f * c, 9.5f + 4f * s) }; line(8f, 17.3f, 16f, 17.3f) }
        "lock" -> { box(5f, 11f, 14f, 9.5f); drawArc(color, 180f, 180f, false, o(8f, 4f), androidx.compose.ui.geometry.Size(8f * u, 13f * u), style = pen) }
        else -> dot(12f, 12f, 3f)
    }
}

/** A label with its value under it; pressing opens the list to choose from. For lists too long to lay out as words, such as the months. */
@Composable fun <T> Picker(label: String, options: List<Pair<T, String>>, selected: T?, onSelect: (T) -> Unit, modifier: Modifier = Modifier) { var open by remember { mutableStateOf(false) }; val c = Shashwata.colors
    Column(modifier.fillMaxWidth().tap(role = Role.DropdownList) { open = true }.heightIn(min = 60.dp)) { Label(label); Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Body(options.firstOrNull { it.first == selected }?.second ?: ui("choose"), Modifier.weight(1f), muted = selected == null); Chevron() }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.muted)) }
    if (open) AlertDialog(onDismissRequest = { open = false }, containerColor = c.ground, shape = RoundedCornerShape(4.dp), title = { H2(label) }, confirmButton = { QuietButton(ui("cancel"), { open = false }, pad = 12) },
        text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { options.forEach { (v, t) -> Box(Modifier.fillMaxWidth().tap { onSelect(v); open = false }.heightIn(min = 48.dp), contentAlignment = Alignment.CenterStart) { Text(t, style = Type.bodyText, color = if (v == selected) c.accent else c.text) } } } }) }

/** An error said beside what caused it; a screen reader hears it at once. */
@Composable fun Fault(text: String?, modifier: Modifier = Modifier) { if (text != null) Text(text, modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = Type.bodyText, color = Shashwata.colors.kumkum) }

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
            Box(Modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).selectable(on, role = Role.RadioButton) { onSelect(v) }, contentAlignment = Alignment.CenterStart) {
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
