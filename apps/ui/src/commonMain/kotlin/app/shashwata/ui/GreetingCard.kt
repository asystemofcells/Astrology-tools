package app.shashwata.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import app.shashwata.shared.Lang
import app.shashwata.shared.Sender

/** The size of a card in pixels: a post, a square for a chat, a tall one for a status or a story. */
enum class CardShape(val id: String, val w: Int, val h: Int) { Post("post", 1080, 1350), Square("square", 1080, 1080), Story("story", 1080, 1920);
    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: Post } }

/** Everything that is on one greeting card. Empty words take no room. */
data class GreetingCard(val art: String, val tone: GreetingTone, val shape: CardShape, val title: String, val under: String = "", val second: String = "", val dear: String = "", val text: String = "", val date: String = "", val from: Sender = Sender(), val portrait: ImageBitmap? = null, val photo: ImageBitmap? = null, /** a portrait is cut to a circle, a logo stays whole */ val round: Boolean = true)

/** Where the words stand and how much room they leave for the picture. Measured once; drawn small on the screen and full size into the file. */
class CardLayout(val card: GreetingCard, private val lines: List<Pair<TextLayoutResult, Offset>>, val art: Rect, private val rule: Float?, private val portraitAt: Rect?, /** the message came out too small to be read in a chat */ val small: Boolean = false) {
    /** The highest and the lowest line of the words. */
    val top get() = lines.minOfOrNull { it.second.y } ?: card.shape.h.toFloat(); val bottom get() = maxOf(lines.maxOfOrNull { it.second.y + it.first.size.height } ?: 0f, portraitAt?.bottom ?: 0f)
    fun DrawScope.ground() { drawRect(card.tone.ground, Offset.Zero, Size(card.shape.w.toFloat(), card.shape.h.toFloat())); greetingArt(card.art, card.tone, card.shape.w.toFloat(), art, card.photo) }
    fun DrawScope.words() { for ((l, o) in lines) drawText(l, topLeft = o); val t = card.tone; if (rule != null) drawLine(if (t.dark) t.soft else t.under.copy(alpha = .5f), Offset(card.shape.w / 2f - 60, rule), Offset(card.shape.w / 2f + 60, rule), 2.5f)
        if (portraitAt != null && card.portrait != null) if (!card.round) drawImage(card.portrait, dstOffset = IntOffset(portraitAt.left.toInt(), portraitAt.top.toInt()), dstSize = IntSize(portraitAt.width.toInt(), portraitAt.height.toInt()), filterQuality = FilterQuality.High) else { clipPath(Path().apply { addOval(portraitAt) }) { cover(card.portrait, portraitAt) }; drawCircle(if (t.dark) t.soft else t.under, portraitAt.width / 2, portraitAt.center, style = Stroke(4f)) } }
}

/** Letters of each script in the family that has them, whatever language the card is in: a name may be typed in any of the four. */
class CardFaces(val latin: FontFamily, val plain: FontFamily, val scripts: List<Pair<IntRange, FontFamily>>, val quiet: List<Pair<IntRange, FontFamily>>) {
    /** [sans]: the small lines. [body]: a sentence, in the serif for Latin letters and in the lighter sans for the Indian ones. */
    fun of(s: String, sans: Boolean = false, body: Boolean = false): AnnotatedString = buildAnnotatedString { var at = 0; var now: FontFamily? = null; val base = if (sans) plain else latin
        fun family(c: Char): FontFamily? = if (c.isWhitespace() || c in ".,:;!?-–()'\"।॥\u200c\u200d") null else (if (sans || body) quiet else scripts).firstOrNull { c.code in it.first }?.second ?: base
        for (i in s.indices) { val f = family(s[i]); if (f != null && f != now) { if (now != null) { withStyle(SpanStyle(fontFamily = now)) { append(s.substring(at, i)) }; at = i }; now = f } }
        withStyle(SpanStyle(fontFamily = now ?: base)) { append(s.substring(at)) } }
}
fun Faces.forCards(): CardFaces { val at = listOf(Lang.Hi to 0x900..0x97F, Lang.Bn to 0x980..0x9FF, Lang.Or to 0xB00..0xB7F); return CardFaces(head, body, at.mapNotNull { (l, r) -> (cards[l] ?: scripts[l])?.let { r to it } }, at.mapNotNull { (l, r) -> scripts[l]?.let { r to it } }) }

private val one = Density(1f, 1f)
/** Sets the words from the foot of the card upwards and gives the picture what is left. Long words make themselves smaller; nothing runs off the card. */
fun layoutCard(c: GreetingCard, m: TextMeasurer, f: CardFaces): CardLayout {
    val W = c.shape.w.toFloat(); val H = c.shape.h.toFloat(); val t = c.tone; val edge = when (c.shape) { CardShape.Story -> 150f; CardShape.Post -> 74f; CardShape.Square -> 56f }; val room = 920
    fun set(s: String, size: Float, col: Color, sans: Boolean = false, width: Int = room, rows: Int = 6, left: Boolean = false, body: Boolean = false): TextLayoutResult { val a = f.of(s.trim(), sans, body)
        fun at(z: Float) = m.measure(a, TextStyle(color = col, fontSize = z.sp, lineHeight = (z * 1.3f).sp, textAlign = if (left) TextAlign.Left else TextAlign.Center, fontWeight = FontWeight.Normal), constraints = Constraints(maxWidth = width), layoutDirection = LayoutDirection.Ltr, density = one)
        var z = size; var r = at(z); while ((r.lineCount > rows || r.didOverflowWidth) && z > size * .4f) { z *= .94f; r = at(z) }
        // no single word alone on the last line of a sentence
        if (body && r.lineCount > 1) { var w = width - 20; while (w > width * .6f) { val n = m.measure(a, r.layoutInput.style, constraints = Constraints(maxWidth = w), layoutDirection = LayoutDirection.Ltr, density = one); if (n.lineCount > r.lineCount || n.didOverflowWidth) break; r = n; w -= 20 } }
        return r }
    fun draft(k: Float): CardLayout { val out = ArrayList<Pair<TextLayoutResult, Offset>>(); var y = H - edge; var rule: Float? = null; var portrait: Rect? = null; var message = 99f
        fun put(r: TextLayoutResult, gap: Float) { y -= r.size.height; out.add(r to Offset((W - r.size.width) / 2, y)); y -= gap }
        // who it is from: with a portrait, the words stand beside it
        val s = c.from; val name = s.name.takeIf { it.isNotBlank() }?.let { n -> { w: Int, l: Boolean -> set(n, 56f * k, if (t.dark) t.under else t.under, width = w, rows = 2, left = l) } }
        fun small(w: Int, l: Boolean) = listOf(s.line to t.soft, s.contact to t.under, s.place to t.soft).filter { it.first.isNotBlank() }.map { (x, c) -> set(x, 40f * k, c, true, w, 2, l) }
        val lines = listOf(s.line, s.contact, s.place).any { it.isNotBlank() }
        if (name != null || lines || c.portrait != null) {
            if (c.portrait != null) { val p = c.portrait; val fit = minOf(300f / p.width, 170f / p.height); val d = if (c.round) 170f * k else p.height * fit * k; val dw = if (c.round) d else p.width * fit * k; val w = (room - dw - 36).toInt(); val rows = listOfNotNull(name?.invoke(w, true)) + small(w, true); val hh = rows.sumOf { it.size.height } + 6 * (rows.size - 1).coerceAtLeast(0); val block = maxOf(hh.toFloat(), d); val ww = dw + if (rows.isEmpty()) 0f else 32 + rows.maxOf { it.size.width }.toFloat(); val x = (W - ww) / 2
                y -= block; portrait = Rect(Offset(x, y + (block - d) / 2), Size(dw, d)); var yy = y + (block - hh) / 2; for (r in rows) { out.add(r to Offset(x + dw + 32, yy)); yy += r.size.height + 6 } }
            else { small(room, false).reversed().forEach { put(it, 4f) }; if (name != null) put(name(room, false), 0f) }
            y -= 30 * k; rule = y; y -= 34 * k }
        if (c.date.isNotBlank()) c.date.split('\n').reversed().forEach { put(set(it, 40f * k, t.soft, true, rows = 2), 4f) }.also { y -= 18 * k }
        if (c.second.isNotBlank()) put(set(c.second, 44f * k, t.soft, rows = 2), 14 * k)
        if (c.text.isNotBlank()) put(set(c.text, 46f * k, if (t.dark) t.under else Color(0xFF2A1A12), width = 900, rows = 7, body = true).also { message = it.layoutInput.style.fontSize.value }, 12 * k)
        if (c.dear.isNotBlank()) put(set(c.dear, 46f * k, if (t.dark) t.under else Color(0xFF2A1A12), rows = 2, body = true), 0f)
        if (c.text.isNotBlank() || c.dear.isNotBlank()) y -= 20 * k
        if (c.under.isNotBlank()) put(set(c.under, 58f * k, t.under, rows = 2), 0f)
        // the two lines are one sentence: the title comes down until the gap below its letters is that of ordinary lines
        if (c.title.isNotBlank()) { val r = set(c.title, 112f * k, t.title, rows = if (c.title.length > 22) 2 else 1); val z = r.layoutInput.style.fontSize.value; if (c.under.isNotBlank()) y += (r.size.height - r.lastBaseline - z * .3f).coerceAtLeast(0f); put(r, 0f) }
        val top = if (c.art == "picture") 0f else if (c.art == "toran" || c.art == "kalash") 40f else edge * .8f; return CardLayout(c, out, Rect(if (c.art == "picture") 0f else 60f, top, if (c.art == "picture") W else W - 60, (y - 26 * k).coerceAtLeast(top + 40)), rule, portrait, message < 36) }
    var k = 1f; var l = draft(k); val least = when (c.shape) { CardShape.Post -> .32f; CardShape.Square -> .28f; CardShape.Story -> .36f }
    // below three quarters nobody reads the words in a chat: only a card that would run over gets smaller still
    while ((l.art.height < H * least && k > .77f) || (l.art.height < H * .24f && k > .45f)) { k -= .04f; l = draft(k) }
    return l
}

/** The card as a picture, [width] pixels wide. */
fun CardLayout.render(width: Int = card.shape.w, words: Boolean = true): ImageBitmap { val k = width.toFloat() / card.shape.w; val h = (card.shape.h * k).toInt(); val b = ImageBitmap(width, h)
    CanvasDrawScope().draw(one, LayoutDirection.Ltr, Canvas(b), Size(width.toFloat(), h.toFloat())) { scale(k, k, Offset.Zero) { ground(); if (words) words() } }; return b }
