package app.shashwata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/** [img] no wider or higher than [most], and [square] cut to its middle: a photograph from a phone is far larger than a card needs. */
private fun smaller(img: ImageBitmap, most: Int, square: Boolean = false): ImageBitmap { val k = minOf(1f, most.toFloat() / maxOf(if (square) 0 else maxOf(img.width, img.height), if (square) minOf(img.width, img.height) else 0)); val w = if (square) (minOf(img.width, img.height) * k).toInt() else (img.width * k).toInt(); val h = if (square) w else (img.height * k).toInt()
    val b = ImageBitmap(w.coerceAtLeast(1), h.coerceAtLeast(1)); CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(b), Size(b.width.toFloat(), b.height.toFloat())) { cover(img, Rect(0f, 0f, b.width.toFloat(), b.height.toFloat())) }; return b }

/** Only the picture of a design, for choosing. */
@Composable private fun DesignThumb(art: String, tone: GreetingTone, on: Boolean, onPick: () -> Unit) { val c = Shashwata.colors; val d = LocalDensity.current.density; val name = ui("art_$art")
    val img = remember(art, tone, d) { val w = (72 * d).toInt(); val h = (88 * d).toInt(); val b = ImageBitmap(w, h); val k = w / 1080f; CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(b), Size(w.toFloat(), h.toFloat())) { drawRect(tone.ground); scale(k, k, Offset.Zero) { greetingArt(art, tone, 1080f, if (art == "picture") Rect(0f, 0f, 1080f, 900f) else Rect(70f, 90f, 1010f, 1230f), null) } }; b }
    Column(Modifier.width(80.dp).selectable(on, role = Role.RadioButton, onClick = onPick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.border(if (on) 3.dp else 1.dp, if (on) c.accent else c.rule, RoundedCornerShape(6.dp)).padding(4.dp)) { Canvas(Modifier.size(72.dp, 88.dp).clip(RoundedCornerShape(3.dp))) { drawImage(img, dstSize = IntSize(size.width.toInt(), size.height.toInt())) } }
        CappedText { Text(name, Modifier.padding(top = 4.dp), style = Type.label, color = if (on) c.text else c.muted, maxLines = 2, textAlign = TextAlign.Center) } } }

/** The card as it will be sent. The picture is drawn once and kept; only the words are set again while someone types. */
@Composable fun CardPreview(lay: CardLayout, modifier: Modifier = Modifier) { val c = lay.card; val say = ui("greet_card_is") + ": " + listOf(c.title, c.under, c.second, c.dear, c.text, c.date, c.from.name, c.from.line).filter { it.isNotBlank() }.joinToString(", ")
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) { val r = c.shape.w.toFloat() / c.shape.h; val w = minOf(maxWidth, maxHeight * r); val px = with(LocalDensity.current) { w.roundToPx() }.coerceAtLeast(1)
        val ground = remember(c.art, c.tone, c.shape, c.photo, lay.art, px) { lay.render(px, words = false) }
        Canvas(Modifier.size(w, w / r).border(1.dp, Shashwata.colors.rule).semantics { contentDescription = say }) { drawImage(ground, dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt())); val k = size.width / c.shape.w; scale(k, k, Offset.Zero) { with(lay) { words() } } } } }

/** The name, work, phone and address that stand on a greeting card and at the head of a report, with a photo or logo. */
@OptIn(ExperimentalEncodingApi::class)
@Composable fun SenderFields(sender: Sender, onChange: (Sender) -> Unit, book: GreetingBook, host: Host, say: (String) -> Unit, onPortrait: (ImageBitmap?) -> Unit = {}) { var has by remember { mutableStateOf(book.photo != null) }; val bad = ui("not_a_picture"); val failed = ui("save_failed")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Field(ui("greet_name"), sender.name, { onChange(sender.copy(name = it.take(60))) }, Modifier.fillMaxWidth()); Field(ui("greet_line"), sender.line, { onChange(sender.copy(line = it.take(80))) }, Modifier.fillMaxWidth())
        Field(ui("greet_contact"), sender.contact, { onChange(sender.copy(contact = it.take(80))) }, Modifier.fillMaxWidth()); Field(ui("greet_place"), sender.place, { onChange(sender.copy(place = it.take(80))) }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { QuietButton(ui(if (!has) "greet_portrait" else "greet_portrait_change"), { host.pickPicture { _, b -> val i = runCatching { host.picture(b) }.getOrNull(); if (i == null) say(bad) else { val s = smaller(i, 320, square = true); onPortrait(s); try { book.photo = Base64.encode(host.png(s)); has = true } catch (e: Exception) { say(failed) } } } }); if (has) QuietButton(ui("greet_remove"), { onPortrait(null); has = false; runCatching { book.photo = null } }) } } }

/** Which day the card is for: the coming days first, a family's own days after them. */
@Composable private fun OccasionDialog(days: List<DateEntry>?, onClose: () -> Unit, onPick: (String, String) -> Unit) { val c = Shashwata.colors; val lang = LocalLang.current
    AlertDialog(onDismissRequest = onClose, containerColor = c.ground, shape = RoundedCornerShape(4.dp), title = { H2(ui("greet_for")) }, confirmButton = { QuietButton(ui("cancel"), onClose, pad = 12) }, text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
        Label(ui("greet_coming"), Modifier.padding(top = 4.dp)); if (days == null) Small(ui("calculating")) else days.forEach { e -> OpenRow(e.label, Content.fullDate(e.date, lang)) { onPick(Greetings.idOf(e.id), e.date) } }
        Label(ui("greet_own"), Modifier.padding(top = 16.dp)); Greetings.own.forEach { g -> OpenRow(g.title(lang)) { onPick(g.id, "") } } } }) }

/**
 * Greeting cards for auspicious days: a design, words that can be changed, and the sender's own name and picture. [start] is the day the page was
 * opened from. [clients] are names to address a card to; they go nowhere but on to the card.
 */
@OptIn(ExperimentalEncodingApi::class)
@Composable fun GreetingsScreen(alm: Almanac, today: Day, book: GreetingBook, host: Host, say: (String) -> Unit, modifier: Modifier = Modifier, start: DateEntry? = null, clients: List<String> = emptyList(), who: Sender = Sender()) {
    val lang = LocalLang.current; val h24 = LocalClock24.current
    val days = computed(alm.place, lang, today) { listOf(Greetings.upcoming(alm, today)) }?.first()
    var id by rememberSaveable { mutableStateOf(start?.let { Greetings.idOf(it.id) } ?: "") }; var date by rememberSaveable { mutableStateOf(start?.date ?: "") }
    // opened by itself, the page begins with the next festival, or the next vrata when no festival is near
    LaunchedEffect(days) { if (id.isEmpty() && days != null) { val e = days.firstOrNull { it.kind == "festival" && !it.minor && Greetings.within(it, today, 30) } ?: days.firstOrNull { it.kind == "festival" } ?: days.firstOrNull(); id = e?.let { Greetings.idOf(it.id) } ?: "any"; date = e?.date ?: "" } }
    if (id.isEmpty()) { Page(modifier) { H1(ui("greetings")); Small(ui("calculating")) }; return }
    val g = Greetings.card(id) ?: Greetings.card("any")!!
    var cl by rememberSaveable { mutableStateOf(book.lang ?: lang) }; var second by rememberSaveable { mutableStateOf(book.second) }; var shape by rememberSaveable { mutableStateOf(book.shape) }
    var art by rememberSaveable(id) { mutableStateOf(g.art) }; var tone by rememberSaveable(id) { mutableStateOf(g.tone) }
    var title by rememberSaveable(id, cl) { mutableStateOf(g.title(cl)) }; var under by rememberSaveable(id, cl) { mutableStateOf(g.under(cl)) }; var nth by rememberSaveable(id, cl) { mutableStateOf(0) }; var text by rememberSaveable(id, cl) { mutableStateOf(g.texts(cl).first()) }
    var to by rememberSaveable { mutableStateOf("") }; var withDate by rememberSaveable { mutableStateOf(false) }; var time by rememberSaveable(id, date) { mutableStateOf(-1) }
    var sender by remember { mutableStateOf(book.sender.let { if (it == Sender()) who else it }) }; fun from(s: Sender) { sender = s; runCatching { book.sender = s } }
    var portrait by remember { mutableStateOf(book.photo?.let { p -> runCatching { host.picture(Base64.decode(p)) }.getOrNull() }) }; var photo by remember { mutableStateOf<ImageBitmap?>(null) }
    var choosing by remember { mutableStateOf(false) }; var naming by remember { mutableStateOf(false) }
    // the date and the times in the language of the card, not of the app
    val times = if (date.isEmpty()) emptyList() else computed(id, date, cl, alm.place) { val a = Almanac(alm.place, cl); val e = a.entries(dayOf(date).first, dayOf(date).second, dayOf(date).third, 0, minor = true).firstOrNull { Greetings.idOf(it.id) == id }; listOf(if (e == null) emptyList() else runCatching { a.times(e, h24) }.getOrDefault(emptyList())) }?.first() ?: emptyList()
    val dateLine = listOfNotNull(if (withDate && date.isNotEmpty()) Content.fullDate(date, cl) else null, times.getOrNull(time)?.let { Content.ui(it.key, cl) + ": " + it.text + ", " + alm.place.name }).joinToString("\n")
    val m = LocalFontFamilyResolver.current.let { f -> remember(f) { TextMeasurer(f, Density(1f), LayoutDirection.Ltr, 16) } }; val faces = LocalFaces.current; val letters = remember(faces) { faces.forCards() }
    val card = GreetingCard(art, GreetingTone.of(tone), CardShape.of(shape), title, under, if (second && cl != Lang.En) g.title(Lang.En) else "", if (to.isBlank()) "" else Greetings.dear(to, cl), text, dateLine, sender, portrait, photo)
    val lay = remember(card, letters) { layoutCard(card, m, letters) }
    val bad = ui("not_a_picture"); val failed = ui("save_failed"); val copied = ui("copied"); val saved = ui("saved_as"); val inPictures = ui("saved_pictures")
    fun file() = "greeting-$id" + (if (date.isEmpty()) "" else "-$date") + ".png"
    fun make(then: (ByteArray) -> Unit) = try { then(host.png(lay.render())) } catch (e: Exception) { say(failed) }
    fun keep() = make { b -> host.savePicture(file(), b) { n -> if (n != null) say(if (n.isEmpty()) inPictures else saved.replace("{n}", n)) } }

    @Composable fun actions(center: Boolean) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, if (center) Alignment.CenterHorizontally else Alignment.Start), verticalAlignment = Alignment.CenterVertically) {
        if (host.canSharePicture) { AccentButton(ui("share"), { make { if (!host.sharePicture(file(), it)) keep() } }); QuietButton(ui("save_picture"), { keep() }) } else { AccentButton(ui("save_picture"), { keep() }); host.copyPicture?.let { f -> QuietButton(ui("copy_picture"), { make { b -> f(b); say(copied) } }) } } }
    @Composable fun form() {
        H1(ui("greetings"))
        OpenRow(days?.firstOrNull { Greetings.idOf(it.id) == id && it.date == date }?.label ?: if (g.own || g.on != null) g.title(lang) else Content.observance(id, lang), if (date.isEmpty()) ui("greet_own") else Content.fullDate(date, lang)) { choosing = true }
        Column { Label(ui("greet_design")); LazyRow(Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) { items(listOf(g.art) + GREETING_ART.filter { it != g.art }) { a -> DesignThumb(a, GreetingTone.of(tone), art == a) { art = a; if (a == "picture" && photo == null) host.pickPicture { _, b -> val i = runCatching { host.picture(b) }.getOrNull(); if (i == null) say(bad) else photo = smaller(i, 1600) } } } }
            if (art == "picture") QuietButton(ui("greet_photo"), { host.pickPicture { _, b -> val i = runCatching { host.picture(b) }.getOrNull(); if (i == null) say(bad) else photo = smaller(i, 1600) } }) }
        Column { Label(ui("greet_tone")); Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { GreetingTone.entries.forEach { t -> val on = t.id == tone; val name = ui("tone_" + t.id); Box(Modifier.size(48.dp).selectable(on, role = Role.RadioButton) { tone = t.id }.semantics { contentDescription = name }, contentAlignment = Alignment.Center) { Box(Modifier.size(38.dp).border(if (on) 3.dp else 1.dp, if (on) Shashwata.colors.accent else Shashwata.colors.muted, CircleShape).padding(5.dp).background(t.ground, CircleShape)) } } } }
        Column { Label(ui("greet_lang")); LanguageChoice(cl) { cl = it; runCatching { book.lang = it } }; if (cl != Lang.En) SwitchRow(ui("greet_second"), second, { second = it; runCatching { book.second = it } }) }
        Field(ui("greet_title"), title, { title = it.take(60) }, Modifier.fillMaxWidth()); Field(ui("greet_under"), under, { under = it.take(60) }, Modifier.fillMaxWidth())
        Column { Field(ui("greet_text"), text, { text = it.take(280) }, Modifier.fillMaxWidth(), singleLine = false); val all = g.texts(cl); if (all.size > 1) QuietButton(ui("greet_other"), { nth = (nth + 1) % all.size; text = all[nth] }) }
        Column { Field(ui("greet_to"), to, { to = it.take(60) }, Modifier.fillMaxWidth()); if (clients.isNotEmpty()) QuietButton(ui("choose_from_clients"), { naming = true }) }
        if (date.isNotEmpty()) Column { SwitchRow(ui("greet_date"), withDate, { withDate = it }); if (times.isNotEmpty()) LabelledChoice(ui("greet_time"), listOf(-1 to ui("greet_no_time")) + times.mapIndexed { i, t -> i to Content.ui(t.key, lang) }, time, { time = it }) }
        LabelledChoice(ui("greet_shape"), CardShape.entries.map { it.id to ui("shape_" + it.id) }, shape, { shape = it; runCatching { book.shape = it } })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { H2(ui("greet_from"), Modifier.padding(top = 12.dp)); Small(ui("greet_from_p"))
            SenderFields(sender, ::from, book, host, say) { portrait = it } }
        QuietButton(ui("copy_words"), { host.copy(Greetings.words(card.dear, title, under, text, dateLine, sender)); say(copied) })
        if (!Content.greetingsReviewed(cl)) Small(ui("greet_draft"))
    }
    BoxWithConstraints(modifier.fillMaxSize()) { val high = maxHeight; val half = minOf(maxWidth * .5f, 480.dp)
        if (maxWidth >= 720.dp) Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(half).fillMaxHeight().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { form() }
            Column(Modifier.weight(1f).fillMaxHeight().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { CardPreview(lay, Modifier.weight(1f).fillMaxWidth()); actions(true) } }
        else Column(Modifier.fillMaxSize()) {
            // the card stays in sight while its words are changed, unless the keyboard leaves no room for both
            if (high > 420.dp) CardPreview(lay, Modifier.fillMaxWidth().height(minOf(high * .46f, 420.dp)).padding(horizontal = 24.dp, vertical = 8.dp))
            Box(Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) { actions(false) }; Rule()
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { form() } }
    }
    if (choosing) OccasionDialog(days, { choosing = false }) { i, d -> id = i; date = d; choosing = false }
    if (naming) AlertDialog(onDismissRequest = { naming = false }, containerColor = Shashwata.colors.ground, shape = RoundedCornerShape(4.dp), title = { H2(ui("choose_from_clients")) }, confirmButton = { QuietButton(ui("cancel"), { naming = false }, pad = 12) }, text = { Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { clients.forEach { n -> OpenRow(n) { to = n; naming = false } } } })
}
