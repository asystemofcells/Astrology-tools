package app.shashwata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.shashwata.engine.*
import app.shashwata.shared.*
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.delay

/** [img] no wider or higher than [most]: a photograph from a phone is far larger than a card needs. */
private fun smaller(img: ImageBitmap, most: Int): ImageBitmap { val k = minOf(1f, most.toFloat() / maxOf(img.width, img.height)); val w = (img.width * k).toInt().coerceAtLeast(1); val h = (img.height * k).toInt().coerceAtLeast(1)
    val b = ImageBitmap(w, h); CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(b), Size(w.toFloat(), h.toFloat())) { cover(img, Rect(0f, 0f, w.toFloat(), h.toFloat())) }; return b }
/** A picture that is much wider than high, or clear at a corner, is a logo and not a face. */
private fun isLogo(img: ImageBitmap): Boolean { if (img.width > img.height * 1.25f) return true; val c = IntArray(1); return listOf(0 to 0, img.width - 1 to 0, 0 to img.height - 1, img.width - 1 to img.height - 1).any { (x, y) -> img.readPixels(c, x, y, 1, 1); (c[0] ushr 24) < 250 } }
/** A client to address a card to. [id] is what the page remembers; the name stays in the locked chart file. */
class Client(val id: String, val name: String)
/** The photograph chosen for a card. It is kept while the app runs, so that turning the phone does not lose it, and never written down. */
private var lastPhoto: ImageBitmap? = null

/** Only the picture of a design, for choosing: the upper part of a card. */
@Composable private fun DesignThumb(art: String, tone: GreetingTone, on: Boolean, onPick: () -> Unit) { val c = Shashwata.colors; val d = LocalDensity.current.density; val name = ui("art_$art")
    val img = remember(art, tone, d) { val w = (80 * d).toInt(); val h = (64 * d).toInt(); val b = ImageBitmap(w, h); val k = w / 1080f; CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(b), Size(w.toFloat(), h.toFloat())) { drawRect(tone.ground); scale(k, k, Offset.Zero) { greetingArt(art, tone, 1080f, if (art == "picture") Rect(0f, 0f, 1080f, 780f) else Rect(60f, 40f, 1020f, 810f), lastPhoto) } }; b }
    Column(Modifier.width(90.dp).selectable(on, role = Role.RadioButton, onClick = onPick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.border(if (on) 3.dp else 1.dp, if (on) c.accent else c.rule, RoundedCornerShape(6.dp)).padding(4.dp)) { Canvas(Modifier.size(80.dp, 64.dp).clip(RoundedCornerShape(3.dp))) { drawImage(img, dstSize = IntSize(size.width.toInt(), size.height.toInt())) } }
        CappedText { Text(name, Modifier.padding(top = 4.dp), style = Type.label, color = if (on) c.text else c.muted, maxLines = 2, textAlign = TextAlign.Center) } } }

/** The card as it will be sent. The picture is drawn once and kept; only the words are set again while someone types. */
@Composable fun CardPreview(lay: CardLayout, modifier: Modifier = Modifier, onOpen: (() -> Unit)? = null) { val large = ui("see_large"); val c = lay.card; val say = ui("greet_card_is") + ": " + listOf(c.title, c.under, c.dear, c.text, c.second, c.date, c.from.name, c.from.line).filter { it.isNotBlank() }.joinToString(", ")
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) { val r = c.shape.w.toFloat() / c.shape.h; val w = minOf(maxWidth, maxHeight * r); val px = with(LocalDensity.current) { w.roundToPx() }.coerceAtLeast(1)
        val ground = remember(c.art, c.tone, c.shape, c.photo, lay.art, px) { lay.render(px, words = false) }
        Canvas(Modifier.size(w, w / r).border(1.dp, Shashwata.colors.rule).then(if (onOpen == null) Modifier else Modifier.clickable(onClickLabel = large, onClick = onOpen)).semantics { contentDescription = say }) { drawImage(ground, dstOffset = IntOffset.Zero, dstSize = IntSize(size.width.toInt(), size.height.toInt())); val k = size.width / c.shape.w; scale(k, k, Offset.Zero) { with(lay) { words() } } } } }

/** The name, work, phone and address that stand on a greeting card and at the head of a report, with a photo or logo. [onPicture]: the picture or its shape was changed in [book]. */
@OptIn(ExperimentalEncodingApi::class)
@Composable fun SenderFields(sender: Sender, onChange: (Sender) -> Unit, book: GreetingBook, host: Host, say: (String) -> Unit, first: Modifier = Modifier, onPicture: () -> Unit = {}) { var has by remember { mutableStateOf(book.photo != null) }; var round by remember { mutableStateOf(book.round) }; val bad = ui("not_a_picture"); val failed = ui("save_failed")
    fun keep(i: ImageBitmap) { val s = smaller(i, 480); val r = !isLogo(s); try { book.photo = Base64.encode(host.png(s)); book.round = r; round = r; has = true } catch (e: Exception) { say(failed) }; onPicture() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Field(ui("greet_name"), sender.name, { onChange(sender.copy(name = it.take(60))) }, Modifier.fillMaxWidth().then(first), kind = "name"); Field(ui("greet_line"), sender.line, { onChange(sender.copy(line = it.take(80))) }, Modifier.fillMaxWidth(), kind = "name")
        Field(ui("greet_contact"), sender.contact, { onChange(sender.copy(contact = it.take(80))) }, Modifier.fillMaxWidth(), kind = "phone"); Field(ui("greet_place"), sender.place, { onChange(sender.copy(place = it.take(80))) }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { QuietButton(ui(if (!has) "greet_portrait" else "greet_portrait_change"), { host.pickPicture { _, b -> val i = runCatching { host.picture(b) }.getOrNull(); if (i == null) say(bad) else keep(i) } }); if (has) QuietButton(ui("greet_remove"), { has = false; runCatching { book.photo = null }; onPicture() }) }
        if (has) Choice(listOf(true to ui("as_photo"), false to ui("as_logo")), round, { round = it; runCatching { book.round = it }; onPicture() }) } }

/** Which day the card is for: the coming days first, a family's own days after them, and the festivals of a whole year for those who prepare early. */
@Composable private fun OccasionDialog(alm: Almanac, today: Day, langs: Set<Lang>, days: List<DateEntry>?, onClose: () -> Unit, onPick: (DateEntry) -> Unit) { val c = Shashwata.colors; val lang = LocalLang.current; var year by remember { mutableStateOf(false) }
    val all = if (year) computed(alm.place, lang, today, langs) { Greetings.upcoming(alm, today, 370, langs).filter { it.kind == "festival" && !Greetings.within(it, today, 45) }.groupBy { it.date.take(7) }.toList() } else null
    AlertDialog(onDismissRequest = onClose, containerColor = c.ground, shape = RoundedCornerShape(4.dp), title = { H2(ui("greet_for")) }, confirmButton = { QuietButton(ui("cancel"), onClose, pad = 12) }, text = { Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
        Label(ui("greet_coming"), Modifier.padding(top = 4.dp)); if (days == null) Small(ui("calculating")) else days.forEach { e -> OpenRow(e.label, Content.fullDate(e.date, lang)) { onPick(e) } }
        if (!year) QuietButton(ui("more_days"), { year = true }) else if (all == null) Small(ui("calculating")) else all.forEach { (m, l) -> Label(Content.civilMonth(m.drop(5).toInt(), lang) + " " + m.take(4), Modifier.padding(top = 16.dp)); l.forEach { e -> OpenRow(e.label, Content.fullDate(e.date, lang)) { onPick(e) } } }
        Label(ui("greet_own"), Modifier.padding(top = 16.dp)); Greetings.own.forEach { g -> OpenRow(g.title(lang)) { onPick(DateEntry("", g.id, "own", g.title(lang))) } } } }) }

/** A client by name, with a tick for those a card of this day was already shared for. */
@Composable private fun ClientDialog(clients: List<Client>, done: Set<String>, onClose: () -> Unit, onPick: (Client) -> Unit) { var q by remember { mutableStateOf("") }; val n = Search.normalise(q); val hits = clients.filter { n.isEmpty() || Search.normalise(it.name).contains(n) }
    AlertDialog(onDismissRequest = onClose, containerColor = Shashwata.colors.ground, shape = RoundedCornerShape(4.dp), title = { H2(ui("choose_from_clients")) }, confirmButton = { QuietButton(ui("cancel"), onClose, pad = 12) }, text = { Column {
        if (clients.size >= 12) Field(ui("find_client"), q, { q = it }, Modifier.fillMaxWidth()); val shared = ui("greet_shared")
        Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { hits.forEach { c -> OpenRow(c.name, if (c.id in done) "\u2713 $shared" else null) { onPick(c) } }; if (hits.isEmpty()) Body(ui("no_results")) } } }) }

/**
 * Greeting cards for auspicious days: a design, words that can be changed, and the sender's own name and picture. [start] is the day the page was
 * opened from. [clients] are people to address a card to; their names go nowhere but on to the card. [headed]: the page's name already stands above it.
 */
@OptIn(ExperimentalEncodingApi::class, ExperimentalLayoutApi::class)
@Composable fun GreetingsScreen(alm: Almanac, today: Day, book: GreetingBook, host: Host, say: (String) -> Unit, modifier: Modifier = Modifier, start: DateEntry? = null, clients: List<Client> = emptyList(), who: Sender = Sender(), headed: Boolean = false, sendWords: Boolean = false) {
    val lang = LocalLang.current; val h24 = LocalClock24.current
    var cl by rememberSaveable { mutableStateOf(book.lang ?: lang) }; val langs = setOf(lang, cl)
    val days = computed(alm.place, lang, today, langs) { listOf(Greetings.upcoming(alm, today, langs = langs)) }?.first()
    var id by rememberSaveable { mutableStateOf(start?.let { Greetings.idOf(it) } ?: "") }; var date by rememberSaveable { mutableStateOf(start?.date ?: "") }; var own by rememberSaveable { mutableStateOf(start?.name) }; var label by rememberSaveable { mutableStateOf(start?.label ?: "") }
    fun pick(e: DateEntry) { id = Greetings.idOf(e); date = e.date; own = e.name; label = e.label }
    // opened by itself, the page begins with the next festival, or the next vrata when no festival is near
    LaunchedEffect(days) { if (id.isEmpty() && days != null) pick(days.firstOrNull { it.kind == "festival" && !it.minor && Greetings.within(it, today, 30) } ?: days.firstOrNull { it.kind == "festival" } ?: days.firstOrNull() ?: DateEntry("", "any", "own", Greetings.card("any")!!.title(lang))) }
    if (id.isEmpty()) { Page(modifier) { H1(ui("greetings")); Small(ui("calculating")) }; return }
    val g = Greetings.card(id) ?: Greetings.card("any")!!; val key = id + (own?.let { ":$it" } ?: "")
    var second by rememberSaveable { mutableStateOf(book.second) }; var shape by rememberSaveable { mutableStateOf(book.shape) }; var way by rememberSaveable { mutableStateOf(book.dear) }; var withWords by rememberSaveable { mutableStateOf(book.withWords ?: sendWords) }
    // what was changed on this day's card is there again after leaving the page, for each language by itself
    var draft by remember(key) { mutableStateOf(book.draft(key)) }; LaunchedEffect(key, draft) { delay(500); runCatching { book.keep(key, draft) } }; DisposableEffect(key) { onDispose { runCatching { book.keep(key, draft) } } }
    val base = CardWords(Greetings.title(g, own, cl), g.under(cl), g.texts(cl).first()); val words = draft.words[cl.code] ?: base; fun write(w: CardWords) { draft = draft.copy(words = if (w == base) draft.words - cl.code else draft.words + (cl.code to w)) }
    var typed by remember(key, cl) { mutableStateOf<String?>(null) }; var photo by remember { mutableStateOf(lastPhoto) }
    val art = draft.art.ifEmpty { g.art }.let { if (it == "picture" && photo == null) g.art else it }; val tone = draft.tone.ifEmpty { g.tone }
    var to by rememberSaveable { mutableStateOf("") }; var toId by rememberSaveable { mutableStateOf<String?>(null) }; var time by rememberSaveable(id, date) { mutableStateOf(-1) }; val day = "$id $date"; var done by remember(day) { mutableStateOf(book.done(day)) }
    var sender by remember { mutableStateOf(book.sender.let { if (it == Sender()) who else it }) }; fun from(s: Sender) { sender = s; runCatching { book.sender = s } }
    fun portrait() = book.photo?.let { p -> runCatching { host.picture(Base64.decode(p)) }.getOrNull() } to book.round
    var portrait by remember { mutableStateOf(portrait()) }
    var choosing by remember { mutableStateOf(false) }; var naming by remember { mutableStateOf(false) }; var large by remember { mutableStateOf(false) }; val nameField = remember { FocusRequester() }
    // the date and the times in the language of the card, not of the app; what is unusual about this year's day in the language of the app
    val about: Pair<List<TimeLine>, List<String>>? = if (date.isEmpty()) null else computed(id, date, cl, lang, alm.place) { val a = Almanac(alm.place, cl); val e = Greetings.source(id, date, a); (if (e == null) emptyList() else runCatching { a.times(e, h24) }.getOrDefault(emptyList())) to (if (e == null || e.rule == "ekadashi") emptyList() else runCatching { alm.notes(e, h24) }.getOrDefault(emptyList())) }
    val times: List<TimeLine> = about?.first ?: emptyList()
    val dateLine = listOfNotNull(if (draft.withDate && date.isNotEmpty()) Content.fullDate(date, cl) else null, times.getOrNull(time)?.let { Content.ui(it.key, cl) + ": " + it.text + ", " + alm.place.name }).joinToString("\n")
    val m = LocalFontFamilyResolver.current.let { f -> remember(f) { TextMeasurer(f, Density(1f), LayoutDirection.Ltr, 16) } }; val faces = LocalFaces.current; val letters = remember(faces) { faces.forCards() }
    val card = GreetingCard(art, GreetingTone.of(tone), CardShape.of(shape), words.title, words.under, if (second && cl != Lang.En) Greetings.title(g, own, Lang.En) else "", if (to.isBlank()) "" else Greetings.dear(to, cl, way), words.text, dateLine, sender, portrait.first, photo, portrait.second)
    val lay = remember(card, letters) { layoutCard(card, m, letters) }
    val bad = ui("not_a_picture"); val failed = ui("save_failed"); val copied = ui("copied"); val saved = ui("saved_as"); val inPictures = ui("saved_pictures")
    fun file() = "greeting-$id" + (if (date.isEmpty()) "" else "-$date") + ".png"
    fun plain() = Greetings.words(card.dear, words.title, words.under, words.text, dateLine, sender)
    // drawing the full picture takes a moment on an old phone: the button says so, and a second press does nothing
    var work by remember { mutableStateOf<(() -> Unit)?>(null) }; work?.let { w -> LaunchedEffect(w) { withFrameNanos { }; withFrameNanos { }; try { w() } catch (e: Exception) { say(failed) }; work = null } }
    fun make(then: (ByteArray) -> Unit) { if (work == null) work = { then(host.png(lay.render())) } }
    fun gone() { toId?.let { runCatching { book.done(day, it) }; done = done + it } }
    fun store(b: ByteArray) = host.savePicture(file(), b) { n -> if (n != null) { gone(); say(if (n.isEmpty()) inPictures else saved.replace("{n}", n)) } }
    fun photograph() = host.pickPicture { _, b -> val i = runCatching { host.picture(b) }.getOrNull(); if (i == null) say(bad) else { lastPhoto = smaller(i, 1600); photo = lastPhoto; draft = draft.copy(art = "picture") } }
    val next = clients.indexOfFirst { it.id == toId }.let { at -> if (at < 0 || toId !in done) null else (clients.drop(at + 1) + clients.take(at)).firstOrNull { it.id !in done } }

    @Composable fun actions(center: Boolean) = FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(20.dp, if (center) Alignment.CenterHorizontally else Alignment.Start)) {
        if (host.canSharePicture) { AccentButton(ui(if (work != null) "calculating" else "share"), { make { b -> if (host.sharePicture(file(), b, if (withWords && host.sharesWords) plain() else "")) gone() else store(b) } }, enabled = work == null); QuietButton(ui("save_picture"), { make(::store) }) }
        else { AccentButton(ui(if (work != null) "calculating" else "save_picture"), { make(::store) }, enabled = work == null); host.copyPicture?.let { f -> QuietButton(ui("copy_picture"), { make { b -> f(b); gone(); say(copied) } }) } }
        if (next != null) QuietButton(ui("greet_next").replace("{n}", next.name), { to = next.name.take(60); toId = next.id }) }
    @Composable fun designs(wide: Boolean) { val order = listOf(g.art, "picture") + GREETING_ART.filter { it != g.art && it != "picture" }
        @Composable fun one(a: String) = DesignThumb(a, GreetingTone.of(tone), art == a) { if (a == "picture" && photo == null) photograph() else draft = draft.copy(art = if (a == g.art) "" else a) }
        Label(ui("greet_design")); if (wide) FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { order.forEach { one(it) } }
        else LazyRow(Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(order) { one(it) } }
        if (art == "picture") QuietButton(ui("greet_photo"), { photograph() }) }
    @Composable fun tones() { Label(ui("greet_tone") + ": " + ui("tone_$tone")); Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { GreetingTone.entries.forEach { t -> val on = t.id == tone; val name = ui("tone_" + t.id)
        Box(Modifier.size(48.dp).selectable(on, role = Role.RadioButton) { draft = draft.copy(tone = if (t.id == g.tone) "" else t.id) }.semantics { contentDescription = name }, contentAlignment = Alignment.Center) { Box(Modifier.size(38.dp).border(if (on) 3.dp else 1.dp, if (on) Shashwata.colors.accent else Shashwata.colors.muted, CircleShape).padding(5.dp).background(t.ground, CircleShape), contentAlignment = Alignment.Center) {
            if (on) Canvas(Modifier.size(14.dp)) { val w = 2.2.dp.toPx(); drawLine(t.title, Offset(size.width * .1f, size.height * .55f), Offset(size.width * .4f, size.height * .85f), w, StrokeCap.Round); drawLine(t.title, Offset(size.width * .4f, size.height * .85f), Offset(size.width * .95f, size.height * .15f), w, StrokeCap.Round) } } } } } }
    @Composable fun form(wide: Boolean) {
        if (!headed) H1(ui("greetings"))
        Column { OpenRow(if (g.own) g.title(lang) else label.ifEmpty { g.title(lang) }, if (date.isEmpty()) ui("greet_own") else Content.fullDate(date, lang)) { choosing = true }; about?.second?.forEach { Small(it, Modifier.padding(top = 8.dp)) }
            OpenRow(sender.name.ifBlank { ui("greet_add_name") }, ui("greet_from")) { nameField.requestFocus() } }
        Column { Label(ui("greet_lang")); LanguageChoice(cl) { cl = it; runCatching { book.lang = it } }; if (cl != Lang.En) SwitchRow(ui("greet_second"), second, { second = it; runCatching { book.second = it } }) }
        Field(ui("greet_title"), words.title, { write(words.copy(title = it.take(60))) }, Modifier.fillMaxWidth()); Field(ui("greet_under"), words.under, { write(words.copy(under = it.take(60))) }, Modifier.fillMaxWidth())
        Column { Field(ui("greet_text"), words.text, { write(words.copy(text = it.take(280))) }, Modifier.fillMaxWidth(), singleLine = false); if (words.text.length >= 200) Small(ui("greet_count").replace("{n}", words.text.length.toString()).replace("{m}", "280")); if (lay.small) Fault(ui("greet_small"))
            if (!Content.greetingsReviewed(cl)) Small(ui("greet_draft"), Modifier.padding(top = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { val texts = g.texts(cl); val mine = typed ?: words.text.takeIf { it.isNotBlank() && it !in texts }; val all = texts + listOfNotNull(mine)
                if (all.size > 1) QuietButton(ui("greet_other"), { if (mine != null) typed = if (words.text in texts || words.text.isBlank()) mine else words.text; val l = texts + listOfNotNull(typed); write(words.copy(text = l[(l.indexOf(words.text) + 1) % l.size])) })
                if (draft != CardDraft()) QuietButton(ui("greet_afresh"), { typed = null; draft = CardDraft() }) } }
        Column { Field(ui("greet_to"), to, { to = it.take(60); toId = null }, Modifier.fillMaxWidth(), kind = "name"); if (clients.isNotEmpty()) QuietButton(ui("choose_from_clients"), { naming = true })
            val ways = Greetings.dear(cl); if (to.isNotBlank() && ways.size > 1) LabelledChoice(ui("greet_dear"), ways.mapIndexed { i, w -> i to w.replace("{n}", "\u2026") }, way.coerceIn(ways.indices), { way = it; runCatching { book.dear = it } }) }
        Column { designs(wide) }; Column { tones() }
        if (date.isNotEmpty()) Column { SwitchRow(ui("greet_date"), draft.withDate, { draft = draft.copy(withDate = it) }); if (times.isNotEmpty()) LabelledChoice(ui("greet_time"), listOf(-1 to ui("greet_no_time")) + times.mapIndexed { i, t -> i to Content.ui(t.key, lang) }, time, { time = it }) }
        LabelledChoice(ui("greet_shape"), CardShape.entries.map { it.id to ui("shape_" + it.id) }, shape, { shape = it; runCatching { book.shape = it } })
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { H2(ui("greet_from"), Modifier.padding(top = 12.dp)); Small(ui("greet_from_p"))
            SenderFields(sender, ::from, book, host, say, Modifier.focusRequester(nameField)) { portrait = portrait() } }
        Column { if (host.sharesWords) { SwitchRow(ui("greet_send_words"), withWords, { withWords = it; runCatching { book.withWords = it } }); Small(ui("greet_send_words_p")) }; QuietButton(ui("copy_words"), { host.copy(plain()); say(copied) }) }
    }
    BoxWithConstraints(modifier.fillMaxSize()) { val high = maxHeight; val half = minOf(maxWidth * .5f, 480.dp)
        if (maxWidth >= 720.dp) Row(Modifier.fillMaxSize()) {
            Column(Modifier.width(half).fillMaxHeight().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { form(true) }
            Column(Modifier.weight(1f).fillMaxHeight().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)) { CardPreview(lay, Modifier.weight(1f, fill = false).fillMaxWidth()) { large = true }; actions(true) } }
        else Column(Modifier.fillMaxSize()) {
            // the card stays in sight while its words are changed, unless the keyboard leaves no room for both
            if (high > 420.dp) CardPreview(lay, Modifier.fillMaxWidth().height(minOf(high * .4f, 420.dp)).padding(horizontal = 24.dp, vertical = 8.dp)) { large = true }
            Box(Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) { actions(false) }; Rule()
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) { form(false) } }
    }
    if (choosing) OccasionDialog(alm, today, langs, days, { choosing = false }) { e -> pick(e); choosing = false }
    if (naming) ClientDialog(clients, done, { naming = false }) { c -> to = c.name.take(60); toId = c.id; naming = false }
    if (large) Dialog({ large = false }, DialogProperties(usePlatformDefaultWidth = false)) { Column(Modifier.fillMaxSize().background(Shashwata.colors.ground).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
        CardPreview(lay, Modifier.weight(1f, fill = false).fillMaxWidth()); Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) { QuietButton(ui("close"), { large = false }); actions(false) } } }
}
