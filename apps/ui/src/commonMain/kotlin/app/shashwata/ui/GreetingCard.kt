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
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import app.shashwata.shared.Lang
import app.shashwata.shared.Sender

/** The size of a card in pixels: a post, a square for a chat, a tall one for a status or a story. */
enum class CardShape(val id: String, val w: Int, val h: Int) { Post("post", 1080, 1350), Square("square", 1080, 1080), Story("story", 1080, 1920);
    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: Post } }

/** Everything that is on one greeting card. Empty words take no room. */
data class GreetingCard(val art: String, val tone: GreetingTone, val shape: CardShape, val title: String, val under: String = "", val second: String = "", val dear: String = "", val text: String = "", val date: String = "", val from: Sender = Sender(), val portrait: ImageBitmap? = null, val photo: ImageBitmap? = null)

/** Where the words stand and how much room they leave for the picture. Measured once; drawn small on the screen and full size into the file. */
class CardLayout(val card: GreetingCard, private val lines: List<Pair<TextLayoutResult, Offset>>, val art: Rect, private val rule: Float?, private val portraitAt: Rect?) {
    /** The highest and the lowest line of the words. */
    val top get() = lines.minOfOrNull { it.second.y } ?: card.shape.h.toFloat(); val bottom get() = maxOf(lines.maxOfOrNull { it.second.y + it.first.size.height } ?: 0f, portraitAt?.bottom ?: 0f)
    fun DrawScope.ground() { drawRect(card.tone.ground, Offset.Zero, Size(card.shape.w.toFloat(), card.shape.h.toFloat())); greetingArt(card.art, card.tone, card.shape.w.toFloat(), art, card.photo) }
    fun DrawScope.words() { for ((l, o) in lines) drawText(l, topLeft = o); val t = card.tone; if (rule != null) drawLine(if (t.dark) t.soft else t.under.copy(alpha = .5f), Offset(card.shape.w / 2f - 60, rule), Offset(card.shape.w / 2f + 60, rule), 2.5f)
        if (portraitAt != null && card.portrait != null) { clipPath(Path().apply { addOval(portraitAt) }) { cover(card.portrait, portraitAt) }; drawCircle(if (t.dark) t.soft else t.under, portraitAt.width / 2, portraitAt.center, style = Stroke(4f)) } }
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
        var z = size; var r = at(z); while ((r.lineCount > rows || r.didOverflowWidth) && z > size * .4f) { z *= .94f; r = at(z) }; return r }
    fun draft(k: Float): CardLayout { val out = ArrayList<Pair<TextLayoutResult, Offset>>(); var y = H - edge; var rule: Float? = null; var portrait: Rect? = null
        fun put(r: TextLayoutResult, gap: Float) { y -= r.size.height; out.add(r to Offset((W - r.size.width) / 2, y)); y -= gap }
        // who it is from: with a portrait, the words stand beside it
        val s = c.from; val name = s.name.takeIf { it.isNotBlank() }?.let { n -> { w: Int, l: Boolean -> set(n, 50f * k, if (t.dark) t.under else t.under, width = w, rows = 2, left = l) } }
        val small = listOf(s.line, listOf(s.contact, s.place).filter { it.isNotBlank() }.joinToString("  ·  ")).filter { it.isNotBlank() }
        if (name != null || small.isNotEmpty() || c.portrait != null) {
            if (c.portrait != null) { val d = 150f * k; val w = (room - d - 36).toInt(); val rows = listOfNotNull(name?.invoke(w, true)) + small.map { set(it, 31f * k, t.soft, true, w, 2, true) }; val hh = rows.sumOf { it.size.height } + 6 * (rows.size - 1).coerceAtLeast(0); val block = maxOf(hh.toFloat(), d); val ww = d + if (rows.isEmpty()) 0f else 32 + rows.maxOf { it.size.width }.toFloat(); val x = (W - ww) / 2
                y -= block; portrait = Rect(Offset(x, y + (block - d) / 2), Size(d, d)); var yy = y + (block - hh) / 2; for (r in rows) { out.add(r to Offset(x + d + 32, yy)); yy += r.size.height + 6 } }
            else { small.reversed().forEach { put(set(it, 31f * k, t.soft, true, rows = 2), 4f) }; if (name != null) put(name(room, false), 0f) }
            y -= 30 * k; rule = y; y -= 34 * k }
        if (c.date.isNotBlank()) c.date.split('\n').reversed().forEach { put(set(it, 31f * k, t.soft, true, rows = 2), 4f) }.also { y -= 18 * k }
        if (c.text.isNotBlank()) put(set(c.text, 38f * k, if (t.dark) t.under else Color(0xFF2A1A12), width = 860, body = true), 12 * k)
        if (c.dear.isNotBlank()) put(set(c.dear, 38f * k, if (t.dark) t.under else Color(0xFF2A1A12), rows = 2, body = true), 0f)
        if (c.text.isNotBlank() || c.dear.isNotBlank()) y -= 16 * k
        if (c.second.isNotBlank()) put(set(c.second, 44f * k, t.soft, rows = 2), 10 * k)
        if (c.under.isNotBlank()) put(set(c.under, 58f * k, t.under, rows = 2), 0f)
        if (c.title.isNotBlank()) put(set(c.title, 112f * k, t.title, rows = if (c.title.length > 22) 2 else 1), 0f)
        val top = if (c.art == "picture") 0f else if (c.art == "toran" || c.art == "kalash") 40f else edge * .8f; return CardLayout(c, out, Rect(if (c.art == "picture") 0f else 60f, top, if (c.art == "picture") W else W - 60, (y - 26 * k).coerceAtLeast(top + 40)), rule, portrait) }
    var k = 1f; var l = draft(k); while (l.art.height < H * (if (c.shape == CardShape.Square) .3f else .36f) && k > .55f) { k -= .06f; l = draft(k) }
    return l
}

/** The card as a picture, [width] pixels wide. */
fun CardLayout.render(width: Int = card.shape.w, words: Boolean = true): ImageBitmap { val k = width.toFloat() / card.shape.w; val h = (card.shape.h * k).toInt(); val b = ImageBitmap(width, h)
    CanvasDrawScope().draw(one, LayoutDirection.Ltr, Canvas(b), Size(width.toFloat(), h.toFloat())) { scale(k, k, Offset.Zero) { ground(); if (words) words() } }; return b }
