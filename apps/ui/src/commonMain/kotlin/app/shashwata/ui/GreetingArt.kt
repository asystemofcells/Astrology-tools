package app.shashwata.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * The pictures of the greeting cards, drawn in code in the family of the website: marigolds, mango leaves, a clay lamp, the wheel of the nakshatras.
 * There is no picture of a deity among them. Everything is measured on a card 1080 wide.
 */
enum class GreetingTone(val id: String, val ground: Color, val title: Color, val under: Color, val soft: Color, val line: Color) {
    Cream("cream", Color(0xFFFBF3E4), Color(0xFFC0262D), Color(0xFF7A1F1F), Color(0xFF6E5544), Color(0xFFE2C48F)),
    Maroon("maroon", Color(0xFF6A1A1B), Color(0xFFFBF3E4), Color(0xFFFBF3E4), Color(0xFFE9C06A), Color(0xFF8E3030)),
    Saffron("saffron", Color(0xFFF7B23F), Color(0xFF7A1F1F), Color(0xFF7A1F1F), Color(0xFF5F2412), Color(0xFFDE8A1B)),
    Night("night", Color(0xFF1F2140), Color(0xFFFBF3E4), Color(0xFFFBF3E4), Color(0xFFE9C06A), Color(0xFF3D4070)),
    Leaf("leaf", Color(0xFF2E4B1F), Color(0xFFFBF3E4), Color(0xFFFBF3E4), Color(0xFFF7CB6B), Color(0xFF4E7038));
    val dark get() = this == Maroon || this == Night || this == Leaf
    companion object { fun of(id: String) = entries.firstOrNull { it.id == id } ?: Cream }
}
/** The designs in the order they are offered. "picture" is the person's own photograph. */
val GREETING_ART = listOf("garland", "toran", "kalash", "diya", "lotus", "moon", "crescent", "sun", "wheel", "rakhi", "feather", "kite", "colours", "fire", "stars", "picture")

private val cream = Color(0xFFFBF3E4); private val kumkum = Color(0xFFC0262D); private val saffron = Color(0xFFB5420E); private val gold = Color(0xFFC8901E); private val goldLight = Color(0xFFE3B75A); private val maroon = Color(0xFF6A1A1B); private val ink = Color(0xFF2A1A12)
private val orange = listOf(0xFFD9690F, 0xFFE67F14, 0xFFF29A1F, 0xFFF7B23F, 0xFFFBCB6B).map { Color(it) }; private val yellow = listOf(0xFFDE8F0E, 0xFFEBA416, 0xFFF5B92A, 0xFFFACB4E, 0xFFFDDD85).map { Color(it) }
private val white = listOf(0xFFE3CFA6, 0xFFF0E0C2, 0xFFF8ECD6, 0xFFFDF6E8, 0xFFFFFFFF).map { Color(it) }; private val red = listOf(0xFF8F1B22, 0xFFA82029, 0xFFC0262D, 0xFFD6484A, 0xFFE97B72).map { Color(it) }
private val leafA = Color(0xFF4F7A2A); private val leafB = Color(0xFF3E6521); private val leafC = Color(0xFF7E9E4C); private val leafLightA = Color(0xFF86AC52); private val leafLightB = Color(0xFF6D9440); private val leafLightC = Color(0xFFB5CF86)

/** Two kinds of flower that can be told from the ground they lie on. */
private fun flowers(t: GreetingTone) = if (t == GreetingTone.Saffron) red to white else orange to yellow

private fun pol(r: Float, deg: Float): Offset { val t = (deg - 90) * PI / 180; return Offset((r * cos(t)).toFloat(), (r * sin(t)).toFloat()) }
private fun path(f: Path.() -> Unit) = Path().apply(f)
/** The older name of this call is in every Compose version the apps are built with. */
@Suppress("DEPRECATION") private fun Path.bend(x1: Float, y1: Float, x2: Float, y2: Float) = quadraticBezierTo(x1, y1, x2, y2)
private fun Path.m(o: Offset) = moveTo(o.x, o.y); private fun Path.l(o: Offset) = lineTo(o.x, o.y); private fun Path.c(a: Offset, b: Offset, o: Offset) = cubicTo(a.x, a.y, b.x, b.y, o.x, o.y)
private fun DrawScope.at(x: Float, y: Float, turn: Float = 0f, scale: Float = 1f, f: DrawScope.() -> Unit) = withTransform({ translate(x, y); rotate(turn, Offset.Zero); scale(scale, scale, Offset.Zero) }) { f() }
private fun DrawScope.line(p: Path, c: Color, w: Float) = drawPath(p, c, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))

/** A pointed petal from radius [ri] to [ro], upwards, half as wide as twice [w]. */
private fun petal(ri: Float, ro: Float, w: Float) = path { val h = ro - ri; moveTo(0f, -ro); cubicTo(w * .35f, -ro + h * .16f, w, -ri - h * .62f, w, -ri - h * .4f); cubicTo(w, -ri - h * .16f, w * .45f, -ri - h * .03f, 0f, -ri); cubicTo(-w * .45f, -ri - h * .03f, -w, -ri - h * .16f, -w, -ri - h * .4f); cubicTo(-w, -ri - h * .62f, -w * .35f, -ro + h * .16f, 0f, -ro); close() }

/** A marigold: rings of ruffled petals, darker at the rim. */
private fun DrawScope.bloom(x: Float, y: Float, r: Float, seed: Int, cols: List<Color>) = at(x, y) { val rnd = Random(seed); drawCircle(cols[0], r * .82f, Offset.Zero)
    val rings = if (r > 14) listOf(1f to 14, .8f to 12, .6f to 10, .4f to 7) else listOf(1f to 11, .62f to 7)
    rings.forEachIndexed { k, (s, n) -> val col = cols[if (rings.size > 2) k + 1 - (if (k == 0) 1 else 0) else k * 2 + 1]; val edge = cols[(cols.indexOf(col) - 1).coerceAtLeast(0)].let { if (it == col) lerp(col, Color.Black, .12f) else it }; val turn = rnd.nextFloat() * 360; val ro = r * s; val ri = ro * .3f; val w = 360f / n * .74f
        for (i in 0 until n) { val a = turn + 360f * i / n; val p = path { m(pol(ri, a - w * .35f)); c(pol(ro * .62f, a - w * 1.05f), pol(ro * .92f, a - w), pol(ro * .97f, a - w * .6f)); c(pol(ro * 1.01f, a - w * .4f), pol(ro * .93f, a - w * .3f), pol(ro * .96f, a - w * .2f)); c(pol(ro * 1.05f, a - w * .1f), pol(ro * 1.05f, a + w * .1f), pol(ro * .96f, a + w * .2f)); c(pol(ro * .93f, a + w * .3f), pol(ro * 1.01f, a + w * .4f), pol(ro * .97f, a + w * .6f)); c(pol(ro * .92f, a + w), pol(ro * .62f, a + w * 1.05f), pol(ri, a + w * .35f)); close() }
            drawPath(p, col); line(p, edge, r * .025f) } }
    drawCircle(cols[4], r * .1f, Offset.Zero) }
/** A mango leaf hanging from the point, [turn] degrees round. */
private fun DrawScope.leaf(x: Float, y: Float, len: Float, turn: Float = 0f, wide: Float = .16f, light: Boolean = false) = at(x, y, turn) { val w = len * wide; val a = if (light) leafLightA else leafA; val b = if (light) leafLightB else leafB; val v = if (light) leafLightC else leafC
    for (s in listOf(-1f, 1f)) drawPath(path { moveTo(0f, 0f); cubicTo(s * w * .5f, len * .06f, s * w * 1.25f, len * .32f, s * w * .86f, len * .58f); cubicTo(s * w * .6f, len * .8f, s * w * .12f, len * .9f, 0f, len); close() }, if (s < 0) a else b)
    drawLine(v, Offset(0f, len * .02f), Offset(0f, len * .96f), len * .012f)
    if (len > 60) for (i in 0 until 6) { val yy = len * (.14f + .124f * i); val ww = w * .8f * sin(PI * (yy / len * 1.02).coerceAtMost(.94)).toFloat(); for (s in listOf(-1f, 1f)) line(path { moveTo(0f, yy); bend(s * ww * .5f, yy + len * .02f, s * ww * .95f, yy + len * .08f) }, v, len * .007f) } }
private fun DrawScope.bell(x: Float, y: Float, h: Float) = at(x, y) { val w = h * .42f; drawPath(path { moveTo(-w, h * .82f); cubicTo(-w * .75f, h * .7f, -w * .8f, h * .15f, 0f, h * .12f); cubicTo(w * .8f, h * .15f, w * .75f, h * .7f, w, h * .82f); close() }, gold)
    drawRoundRect(gold, Offset(-w * 1.08f, h * .79f), Size(w * 2.16f, h * .1f), CornerRadiusOf(h * .05f)); drawCircle(gold, h * .09f, Offset(0f, h * .98f)); line(path { moveTo(-w * .45f, h * .62f); cubicTo(-w * .4f, h * .5f, -w * .38f, h * .34f, -w * .2f, h * .28f) }, goldLight, h * .045f) }
private fun CornerRadiusOf(r: Float) = androidx.compose.ui.geometry.CornerRadius(r, r)

/** The eight-petalled mark. */
private fun DrawScope.mark(x: Float, y: Float, r: Float, t: GreetingTone) = at(x, y) { val a = if (t == GreetingTone.Saffron) maroon else Color(0xFFF29A1F); val b = if (t == GreetingTone.Saffron) cream else if (t.dark) Color(0xFFE67F14) else saffron
    for (i in 0 until 8) at(0f, 0f, 45f * i + 22.5f) { drawPath(petal(r * .4f, r * .9f, r * .105f), b) }
    for (i in 0 until 8) at(0f, 0f, 45f * i) { drawPath(petal(r * .27f, r, r * .185f), a); line(petal(r * .4f, r * .82f, r * .088f), b, r * .018f); drawLine(b, Offset(0f, -r * .42f), Offset(0f, -r * .62f), r * .018f) }
    drawCircle(if (t == GreetingTone.Saffron) cream else kumkum, r * .2f, Offset.Zero) }

/** The wheel: 27 nakshatras over 12 signs, the 108 padas between them, lotus petals inside. Lines only. */
private fun DrawScope.wheel(x: Float, y: Float, R: Float, c: Color, w: Float, core: Boolean = true) = at(x, y) {
    fun ring(r: Float, k: Float = 1f) = drawCircle(c, R * r, Offset.Zero, style = Stroke(w * k))
    fun ray(a: Float, r1: Float, r2: Float, k: Float = 1f) = drawLine(c, pol(R * r1, a), pol(R * r2, a), w * k)
    ring(1f, 2f); ring(.985f); for (d in 0 until 360 step 3) ray(d.toFloat(), .985f, if (d % 30 == 0) .952f else .97f); ring(.948f); for (i in 0 until 27) ray(i * 360f / 27, .948f, .835f); ring(.835f)
    for (i in 0 until 108 step 2) { val a = i * 10f / 3; drawPath(path { m(pol(R * .835f, a)); l(pol(R * .835f, a + 5f / 3)); l(pol(R * .835f, a + 10f / 3)); l(pol(R * .808f, a + 10f / 3)); l(pol(R * .808f, a + 5f / 3)); l(pol(R * .808f, a)); close() }, c) }
    ring(.808f); for (i in 0 until 12) ray(i * 30f, .808f, .665f, 1.4f); ring(.665f, 1.6f); ring(.65f); for (i in 0 until 72) drawCircle(c, R * .0055f, pol(R * .632f, i * 5f)); ring(.614f)
    for (i in 0 until 12) at(0f, 0f, i * 30f + 15) { line(petal(R * .362f, R * .606f, R * .104f), c, w * 1.1f); line(petal(R * .385f, R * .565f, R * .07f), c, w * .8f); line(petal(R * .405f, R * .5f, R * .03f), c, w * .8f) }
    for (i in 0 until 12) at(0f, 0f, i * 30f) { drawPath(petal(R * .52f, R * .585f, R * .011f), c) }; ring(.36f, 1.4f); ring(.348f)
    if (core) { for (i in 0 until 36) { val d = i * 10f; line(path { m(pol(R * .348f, d)); val q = pol(R * .292f, d + 10); val e = pol(R * .348f, d + 20); bend(q.x, q.y, e.x, e.y) }, c, w * .8f) }; ring(.305f)
        for (i in 0 until 8) at(0f, 0f, i * 45f) { line(petal(R * .1f, R * .29f, R * .058f), c, w * 1.2f); drawPath(petal(R * .135f, R * .21f, R * .012f), c) }; drawCircle(c, R * .05f, Offset.Zero); ring(.066f) } }

/** A garland across the top of the card, tied at four points, with bells. */
private fun DrawScope.toran(W: Float, t: GreetingTone) { val (a, b) = flowers(t); val light = t == GreetingTone.Leaf; val x0 = -.12f * W; val span = 1.24f * W / 3; val y = -12f; val sag = 66f; val r = 34f; val string = if (t == GreetingTone.Saffron) maroon else gold
    fun hang(x: Float): Float { val f = ((x - x0) % span) / span; return y + sag * (1 - (f * 2 - 1) * (f * 2 - 1)) }
    line(path { moveTo(x0, y); for (i in 1..96) { val x = x0 + 3 * span * i / 96; lineTo(x, if (i % 32 == 0) y else hang(x)) } }, string, 4f)
    for (s in 0 until 3) for (j in listOf(1, 5, 2, 4, 3)) { val x = x0 + span * (s + j / 6f); leaf(x, hang(x) - 3, 148f * (1 - .06f * abs(j - 3)), (j - 3) * 1.5f + (if ((s + j) % 2 == 0) 3f else -3f), light = light) }
    for (s in 0 until 3) for (j in 1..5) { val x = x0 + span * (s + j / 6f); bloom(x, hang(x), r * .56f, s * 17 + j, if ((s + j) % 2 == 0) a else b) }
    for (i in 1..2) { val x = x0 + span * i; bell(x, y + 92, 56f); bloom(x, y + 18, r, i, b); bloom(x, y + 66, r * .92f, i + 9, a) } }

private fun DrawScope.kalash(x: Float, y: Float, r: Float, t: GreetingTone) = at(x, y) { val light = t == GreetingTone.Leaf; for ((a, l) in listOf(-64f to 1.35f, 64f to 1.35f, -34f to 1.6f, 34f to 1.6f, 0f to 1.7f)) leaf(0f, -r * .62f, r * l, 180f + a, .2f, light)
    drawPath(path { moveTo(0f, -r * 2.02f); cubicTo(r * .2f, -r * 1.86f, r * .52f, -r * 1.55f, r * .5f, -r * 1.12f); cubicTo(r * .48f, -r * .78f, r * .25f, -r * .62f, 0f, -r * .62f); cubicTo(-r * .25f, -r * .62f, -r * .48f, -r * .78f, -r * .5f, -r * 1.12f); cubicTo(-r * .52f, -r * 1.55f, -r * .2f, -r * 1.86f, 0f, -r * 2.02f); close() }, saffron)
    for (d in listOf(-.26f, 0f, .26f)) line(path { moveTo(0f, -r * 2.02f); cubicTo(r * d * 2, -r * 1.6f, r * d * 2, -r, r * d * .8f, -r * .64f) }, Color(0xFFE67F14), r * .022f)
    val pot = if (t == GreetingTone.Saffron) maroon else gold; val rim = if (t == GreetingTone.Saffron) Color(0xFF8E3030) else goldLight; val band = if (t == GreetingTone.Saffron) goldLight else kumkum
    drawPath(path { moveTo(-r * .5f, -r * .5f); cubicTo(-r * 1.25f, -r * .2f, -r * 1.2f, r * .86f, -r * .42f, r); lineTo(r * .42f, r); cubicTo(r * 1.2f, r * .86f, r * 1.25f, -r * .2f, r * .5f, -r * .5f); close() }, pot)
    drawRoundRect(rim, Offset(-r * .68f, -r * .68f), Size(r * 1.36f, r * .2f), CornerRadiusOf(r * .09f)); drawRoundRect(rim, Offset(-r * .5f, r * .97f), Size(r, r * .13f), CornerRadiusOf(r * .05f))
    line(path { moveTo(-r * .98f, r * .02f); cubicTo(-r * .5f, r * .2f, r * .5f, r * .2f, r * .98f, r * .02f) }, band, r * .05f); line(path { moveTo(-r, r * .36f); cubicTo(-r * .5f, r * .56f, r * .5f, r * .56f, r, r * .36f) }, band, r * .05f)
    for (i in 0 until 7) { val k = -.78f + i * .26f; bloom(r * k, r * (.33f - .2f * k * k), r * .13f, i, if (i % 2 == 0) orange else yellow) }
    line(path { moveTo(-r * .68f, -r * .16f); cubicTo(-r * .88f, r * .02f, -r * .94f, r * .3f, -r * .84f, r * .5f) }, cream, r * .04f) }

private fun DrawScope.diya(x: Float, y: Float, r: Float, t: GreetingTone) = at(x, y) { val body = if (t == GreetingTone.Saffron) maroon else saffron; val rim = if (t == GreetingTone.Saffron) Color(0xFF8E3030) else Color(0xFFD9690F)
    drawPath(path { moveTo(-r, -r * .06f); cubicTo(-r * .86f, r * .5f, -r * .42f, r * .72f, 0f, r * .72f); cubicTo(r * .42f, r * .72f, r * .92f, r * .46f, r * 1.16f, -r * .2f); cubicTo(r * .9f, -r * .02f, r * .4f, r * .04f, 0f, r * .04f); cubicTo(-r * .5f, r * .04f, -r * .8f, r * .02f, -r, -r * .06f); close() }, body)
    drawPath(path { moveTo(-r, -r * .06f); cubicTo(-r * .7f, -r * .24f, r * .6f, -r * .3f, r * 1.16f, -r * .2f); cubicTo(r * .9f, r * .02f, r * .4f, r * .1f, 0f, r * .1f); cubicTo(-r * .5f, r * .1f, -r * .8f, r * .06f, -r, -r * .06f); close() }, rim)
    drawPath(path { moveTo(-r * .8f, -r * .06f); cubicTo(-r * .5f, -r * .17f, r * .5f, -r * .2f, r * .92f, -r * .15f); cubicTo(r * .7f, -r * .02f, r * .3f, r * .03f, 0f, r * .03f); cubicTo(-r * .4f, r * .03f, -r * .6f, r * .01f, -r * .8f, -r * .06f); close() }, Color(0xFF4A1213))
    for (i in 0 until 9) { val k = -.62f + i * .155f; at(r * k, r * (.36f - .32f * k * k)) { for (p in 0 until 8) drawCircle(Color(0xFFF7B23F), r * .016f, pol(r * .034f, p * 45f)); drawCircle(cream, r * .016f, Offset.Zero) } }
    line(path { moveTo(-r * .55f, r * .55f); cubicTo(-r * .2f, r * .68f, r * .25f, r * .66f, r * .62f, r * .42f) }, Color(0xFFF7B23F), r * .018f); drawRoundRect(body, Offset(-r * .3f, r * .7f), Size(r * .6f, r * .09f), CornerRadiusOf(r * .04f))
    val fx = r * .9f; val fy = -r * .17f; drawCircle(Brush.radialGradient(listOf(Color(0x55F7B23F), Color(0x00F7B23F)), Offset(fx, fy - r * .4f), r * .95f), r * .95f, Offset(fx, fy - r * .4f))
    fun flame(h: Float, w: Float) = path { moveTo(fx, fy); cubicTo(fx - w * 1.2f, fy - h * .12f, fx - w, fy - h * .5f, fx - w * .05f, fy - h); cubicTo(fx + w * .25f, fy - h * .66f, fx + w * 1.25f, fy - h * .3f, fx, fy); close() }
    drawPath(flame(r * .95f, r * .24f), if (t == GreetingTone.Saffron) kumkum else Color(0xFFF29A1F)); drawPath(flame(r * .66f, r * .16f), Color(0xFFFBCB6B)); drawPath(flame(r * .34f, r * .085f), cream); drawLine(ink, Offset(fx - r * .16f, fy + r * .05f), Offset(fx, fy - r * .1f), r * .03f, StrokeCap.Round) }

/** Red, or pink on dark red; white on yellow, as the lotus of Saraswati is. */
private fun DrawScope.lotus(x: Float, y: Float, r: Float, t: GreetingTone) = at(x, y) { val white = t == GreetingTone.Saffron; val deep = if (white) Color(0xFFF0DDBB) else if (t == GreetingTone.Maroon) Color(0xFFD6484A) else Color(0xFFA82029); val mid = if (white) Color(0xFFFBF3E4) else if (t == GreetingTone.Maroon) Color(0xFFEFA199) else Color(0xFFD6484A); val pale = if (white) Color.White else if (t == GreetingTone.Maroon) cream else Color(0xFFF1A79C); val vein = if (t == GreetingTone.Maroon) kumkum else maroon
    fun p(turn: Float, len: Float, w: Float, col: Color) = at(0f, 0f, turn) { val s = path { moveTo(0f, 0f); cubicTo(-w * .7f, -len * .18f, -w * 1.15f, -len * .55f, 0f, -len); cubicTo(w * 1.15f, -len * .55f, w * .7f, -len * .18f, 0f, 0f); close() }; drawPath(s, col); line(s, vein.copy(alpha = .55f), r * .008f); for (k in listOf(-.35f, 0f, .35f)) line(path { moveTo(w * k * .3f, -len * .2f); bend(w * k, -len * .5f, w * k * .25f, -len * .8f) }, vein.copy(alpha = .35f), r * .007f) }
    for (s in listOf(-1f, 1f)) { p(s * 78, r * .98f, r * .2f, deep); p(s * 62, r * 1.02f, r * .23f, deep) }
    for (a in listOf(-46f, 46f, -24f, 24f, 0f)) p(a, r * 1.06f, r * .26f, mid); for (a in listOf(-36f, 36f, -13f, 13f)) p(a, r * .86f, r * .23f, pale); p(0f, r * .72f, r * .22f, lerp(pale, Color.White, .35f)); for (s in listOf(-1f, 1f)) p(s * 56, r * .7f, r * .17f, mid)
    val w = if (t.dark) t.soft else t.under; for (k in 0 until 3) line(path { val l = r * (1.2f - k * .3f); val yy = r * (.1f + k * .11f); moveTo(-l, yy); cubicTo(-l * .5f, yy + r * .08f, l * .5f, yy + r * .08f, l, yy) }, w.copy(alpha = .8f - k * .2f), r * .012f) }

private fun DrawScope.stars(c: Color, area: Rect, seed: Int, n: Int, clear: Offset, away: Float) { val rnd = Random(seed); val put = ArrayList<Offset>(); var tries = 0
    while (put.size < n && tries++ < 400) { val o = Offset(area.left + rnd.nextFloat() * area.width, area.top + rnd.nextFloat() * area.height); if ((o - clear).getDistance() < away || put.any { (it - o).getDistance() < 44 }) continue; put += o; val r = 3f + rnd.nextFloat() * 9
        if (r < 7) drawCircle(c, r * .5f, o) else drawPath(path { for (i in 0 until 8) { val p = o + pol(if (i % 2 == 0) r * 1.5f else r * .4f, i * 45f); if (i == 0) m(p) else l(p) }; close() }, c) } }
private val moonLight = Color(0xFFF6E9C4); private val moonShade = Color(0xFFE6D29C)
private fun DrawScope.moon(area: Rect, r: Float, t: GreetingTone) { val o = area.center; val c = if (t.dark) t.soft else saffron
    stars(c, area, 5, 34, o, r * 1.25f); if (t.dark) drawCircle(Brush.radialGradient(listOf(Color(0x40F6E9C4), Color(0x00F6E9C4)), o, r * 1.5f), r * 1.5f, o)
    drawCircle(if (t == GreetingTone.Cream) Color(0xFFF4DE9F) else moonLight, r, o); if (!t.dark) drawCircle(saffron, r, o, style = Stroke(4f)); for ((a, d, s) in listOf(Triple(30f, .5f, .2f), Triple(140f, .35f, .28f), Triple(230f, .62f, .16f), Triple(300f, .3f, .13f), Triple(90f, .72f, .1f), Triple(185f, .74f, .08f))) drawCircle(moonShade, r * s, o + pol(r * d, a))
    // three bands of cloud, drawn as lines in the manner of a miniature
    for ((dx, dy, s) in listOf(Triple(-.75f, .62f, 1f), Triple(.8f, .35f, .8f), Triple(.2f, .95f, .9f))) at(o.x + r * dx, o.y + r * dy, 0f, s) { val w = r * .62f; val cloud = path { moveTo(-w, 0f); cubicTo(-w * 1.15f, -r * .16f, -w * .75f, -r * .24f, -w * .6f, -r * .12f); cubicTo(-w * .55f, -r * .36f, -w * .05f, -r * .4f, 0f, -r * .18f); cubicTo(w * .1f, -r * .34f, w * .55f, -r * .3f, w * .55f, -r * .1f); cubicTo(w * .8f, -r * .2f, w * 1.1f, -r * .1f, w, 0f); close() }; drawPath(cloud, t.ground); line(cloud, c, 4f) } }
private fun DrawScope.crescent(area: Rect, r: Float, t: GreetingTone) { val o = area.center - Offset(0f, r * .12f); val c = if (t.dark) t.soft else saffron; stars(c, area, 11, 40, o, r * 1.2f); val light = if (t.dark) moonLight else maroon
    drawPath(Path().apply { op(path { addOval(Rect(o, r)) }, path { addOval(Rect(o + Offset(r * .3f, -r * .28f), r * .86f)) }, PathOperation.Difference) }, light)
    // bilva: three leaves on one stem, inside the curve
    val b = o + Offset(r * .2f, r * .05f); val bright = t.dark; for ((a, l) in listOf(118f to .52f, -118f to .52f, 180f to .62f)) leaf(b.x, b.y, r * l, a, .3f, bright); line(path { m(b); bend(b.x + r * .02f, b.y + r * .16f, b.x - r * .05f, b.y + r * .3f) }, if (bright) leafLightB else leafB, r * .025f) }
private fun DrawScope.sun(x: Float, y: Float, r: Float, t: GreetingTone) = at(x, y) { val a = if (t == GreetingTone.Saffron) maroon else Color(0xFFE67F14); val b = if (t == GreetingTone.Saffron) kumkum else Color(0xFFF29A1F); val disc = if (t == GreetingTone.Saffron) cream else Color(0xFFF7B23F)
    for (i in 0 until 16) at(0f, 0f, i * 22.5f) { if (i % 2 == 0) drawPath(path { moveTo(-r * .1f, -r * .56f); lineTo(0f, -r); lineTo(r * .1f, -r * .56f); close() }, a) else drawPath(path { moveTo(-r * .075f, -r * .56f); cubicTo(-r * .17f, -r * .68f, r * .05f, -r * .74f, -r * .02f, -r * .92f); cubicTo(r * .17f, -r * .78f, -r * .01f, -r * .68f, r * .075f, -r * .56f); close() }, b) }
    drawCircle(t.ground, r * .55f, Offset.Zero); drawCircle(a, r * .52f, Offset.Zero, style = Stroke(r * .016f)); for (i in 0 until 32) drawCircle(b, r * .013f, pol(r * .49f, i * 11.25f)); drawCircle(disc, r * .45f, Offset.Zero)
    val c = if (t == GreetingTone.Saffron) maroon else saffron; for (i in 0 until 12) at(0f, 0f, i * 30f) { line(petal(r * .13f, r * .4f, r * .075f), c, r * .012f); drawPath(petal(r * .2f, r * .32f, r * .02f), c) }; drawCircle(kumkum, r * .1f, Offset.Zero) }
private fun DrawScope.kite(x: Float, y: Float, r: Float, turn: Float, c1: Color, c2: Color, c3: Color) = at(x, y, turn) { val t = Offset(0f, -r); val a = Offset(r * .92f, -r * .12f); val b = Offset(0f, r); val l = Offset(-r * .92f, -r * .12f); val o = Offset(0f, -r * .12f)
    drawPath(path { m(t); l(a); l(b); l(l); close() }, c1); drawPath(path { m(t); l(a); l(o); close() }, c2); drawPath(path { m(o); l(l); l(b); close() }, c2); drawCircle(c3, r * .2f, o); line(path { m(l); cubicTo(-r * .5f, -r * .62f, r * .5f, -r * .62f, a.x, a.y) }, ink, r * .018f); drawLine(ink, t, b, r * .018f); drawPath(path { moveTo(0f, r * .86f); lineTo(r * .24f, r * 1.24f); lineTo(0f, r * 1.14f); lineTo(-r * .24f, r * 1.24f); close() }, c3) }
private fun DrawScope.kites(W: Float, a: Rect, t: GreetingTone) { val s = min(1f, a.height / 640f); val red = if (t == GreetingTone.Maroon) cream else kumkum; val string = if (t == GreetingTone.Saffron) maroon else gold
    for ((x, y, k) in listOf(Triple(.28f, .42f, 0), Triple(.72f, .28f, 1), Triple(.78f, .76f, 2))) { val p = Offset(W * x, a.top + a.height * y); val end = Offset(-40f, a.bottom + 40 - k * 40f); line(path { m(p); cubicTo(p.x - 20, p.y + (end.y - p.y) * .75f, p.x * .5f, end.y + 30, end.x, end.y) }, string, 3f)
        when (k) { 0 -> kite(p.x, p.y, 175f * s, -18f, red, orange[2], leafA); 1 -> kite(p.x, p.y, 130f * s, 14f, if (t == GreetingTone.Saffron) maroon else orange[2], yellow[3], kumkum); else -> kite(p.x, p.y, 95f * s, -8f, leafA, if (t == GreetingTone.Saffron) cream else orange[3], maroon) } } }
private fun DrawScope.colours(W: Float, a: Rect, t: GreetingTone) { val rnd = Random(21); val R = min(a.height * .27f, W * .2f)
    val cs = listOf(kumkum, Color(0xFFF29A1F), leafA, Color(0xFF2B7C9E), Color(0xFF8A3A7E), Color(0xFFF5C93A)).let { if (t == GreetingTone.Saffron) it.map { c -> if (c == Color(0xFFF29A1F) || c == Color(0xFFF5C93A)) cream else c } else it }
    listOf(.24f to .34f, .5f to .24f, .76f to .38f, .36f to .64f, .66f to .66f, .5f to .46f).forEachIndexed { i, (x, y) -> val o = Offset(W * x, a.top + a.height * y); val r = R * (.86f + rnd.nextFloat() * .3f)
        // a handful of powder: a cloud with a torn edge and grains thrown off it
        val n = 26; val rr = List(n) { r * (.72f + rnd.nextFloat() * .42f) }; fun p(k: Int) = o + pol(rr[(k + n) % n], (k + n) % n * 360f / n)
        drawPath(path { val s = (p(0) + p(n - 1)) / 2f; m(s); for (k in 0 until n) { val e = (p(k) + p(k + 1)) / 2f; bend(p(k).x, p(k).y, e.x, e.y) }; close() }, cs[i].copy(alpha = .82f)); repeat(34) { val size = 2f + rnd.nextFloat() * rnd.nextFloat() * 15; val g = o + pol(r * (1f + rnd.nextFloat() * .75f), rnd.nextFloat() * 360); if (g.y + size < a.bottom - 20) drawCircle(cs[i], size, g) } } }
private fun DrawScope.feather(a: Rect, t: GreetingTone) { val h = a.height * 1.12f; val o = Offset(a.center.x + h * .12f, a.top + h * .24f); val green = if (t.dark) Color(0xFF5E9B57) else Color(0xFF3F7A3A); val green2 = if (t.dark) Color(0xFF8DB85A) else Color(0xFF5E8C2F); val teal = Color(0xFF1F7A86); val stem = if (t == GreetingTone.Saffron) maroon else gold
    fun spine(k: Float): Offset { val u = 1 - k; val p0 = o; val p1 = Offset(o.x - h * .05f, o.y + h * .3f); val p2 = Offset(o.x - h * .3f, o.y + h * .67f); return Offset(u * u * p0.x + 2 * u * k * p1.x + k * k * p2.x, u * u * p0.y + 2 * u * k * p1.y + k * k * p2.y) }
    for (i in 0 until 46) { val k = .1f + i * .0185f; val p = spine(k); val len = h * (.2f * (1 - k) + .05f); for (s in listOf(-1f, 1f)) { val e = p + pol(len, s * (52f - 14 * k) + 20 * k + 8); line(path { m(p); val q = p + pol(len * .6f, s * (74f - 14 * k) + 20 * k + 8); bend(q.x, q.y, e.x, e.y) }, if (i % 2 == 0) green else green2, h * .0065f) } }
    for (i in 0 until 60) { val d = i * 6f; val r1 = h * .15f; val r2 = h * (.255f + .02f * cos(d * PI / 90).toFloat() + if (i % 2 == 0) .012f else 0f); if (d in 160f..200f) continue; line(path { m(o + pol(r1, d)); val q = o + pol((r1 + r2) / 2, d + 5); val e = o + pol(r2, d + 3); bend(q.x, q.y, e.x, e.y) }, if (i % 2 == 0) green else green2, h * .0065f) }
    line(path { m(o); for (i in 1..24) l(spine(i / 24f)) }, stem, h * .009f)
    fun drop(s: Float, c: Color, dy: Float = 0f) = at(o.x, o.y + dy, 6f) { drawPath(path { moveTo(0f, -s * 1.12f); cubicTo(s * .95f, -s * 1.05f, s * 1.15f, s * .35f, 0f, s * 1.12f); cubicTo(-s * 1.15f, s * .35f, -s * .95f, -s * 1.05f, 0f, -s * 1.12f); close() }, c) }
    drop(h * .185f, green); drop(h * .165f, green2); drop(h * .14f, goldLight); drop(h * .118f, Color(0xFFB5722A)); drop(h * .095f, teal); drop(h * .064f, Color(0xFF1B2A6B), h * .012f); at(o.x, o.y - h * .045f, 6f) { drawPath(path { moveTo(0f, 0f); lineTo(-h * .025f, -h * .05f); lineTo(h * .025f, -h * .05f); close() }, teal) } }
private fun DrawScope.rakhi(W: Float, a: Rect, r: Float, t: GreetingTone) { val o = a.center; val thread = if (t == GreetingTone.Saffron) maroon else if (t.dark) goldLight else kumkum; val (f1, f2) = flowers(t)
    for (k in 0 until 3) for (s in listOf(-1f, 1f)) line(path { moveTo(o.x + s * r * .6f, o.y + (k - 1) * 9f); cubicTo(o.x + s * W * .3f, o.y - 90 + k * 24, o.x + s * W * .38f, o.y + 110 - k * 20, o.x + s * W * .56f, o.y - 10 + (k - 1) * 12f) }, if (k == 1) gold else thread, 5f)
    for (s in listOf(-1f, 1f)) { bloom(o.x + s * r * 1.28f, o.y - 12, r * .2f, 3, f2); drawCircle(gold, r * .06f, Offset(o.x + s * r * 1.56f, o.y - 20)); drawCircle(thread, r * .05f, Offset(o.x + s * r * 1.7f, o.y - 20)) }
    at(o.x, o.y) { for (i in 0 until 24) at(0f, 0f, i * 15f) { drawPath(petal(r * .7f, r * 1.05f, r * .1f), if (i % 2 == 0) kumkum.let { if (t == GreetingTone.Maroon) goldLight else it } else gold) }; drawCircle(if (t == GreetingTone.Saffron) maroon else saffron, r * .84f, Offset.Zero); drawCircle(goldLight, r * .84f, Offset.Zero, style = Stroke(r * .03f)); for (i in 0 until 40) drawCircle(cream, r * .024f, pol(r * .77f, i * 9f)); drawCircle(cream, r * .7f, Offset.Zero) }
    for (i in 0 until 12) { val p = o + pol(r * .57f, i * 30f); bloom(p.x, p.y, r * .14f, i, if (i % 2 == 0) f1 else f2) }; mark(o.x, o.y, r * .38f, GreetingTone.Cream) }

/** The fire of Holika Dahan and Lohri: crossed logs, three layers of flame and sparks. */
private fun DrawScope.fire(a: Rect, t: GreetingTone) { val h = a.height; val o = Offset(a.center.x, a.bottom - h * .13f); val rnd = Random(9); val light = t == GreetingTone.Saffron || t == GreetingTone.Cream
    drawCircle(Brush.radialGradient(listOf(if (light) Color(0x66FBF3E4) else Color(0x55F29A1F), Color(0x00F29A1F)), o - Offset(0f, h * .36f), h * .62f), h * .62f, o - Offset(0f, h * .36f))
    fun flame(x: Float, high: Float, w: Float, lean: Float, c: Color) = drawPath(path { moveTo(o.x + x, o.y); cubicTo(o.x + x - w * 1.5f, o.y - high * .1f, o.x + x - w * .9f, o.y - high * .5f, o.x + x + lean, o.y - high); cubicTo(o.x + x + w * .1f + lean * .4f, o.y - high * .7f, o.x + x + w * .55f, o.y - high * .66f, o.x + x + w * .5f, o.y - high * .52f); cubicTo(o.x + x + w * 1.25f, o.y - high * .34f, o.x + x + w * 1.1f, o.y - high * .06f, o.x + x, o.y); close() }, c)
    val outer = if (t == GreetingTone.Saffron) kumkum else Color(0xFFD9690F); val middle = if (t == GreetingTone.Saffron) Color(0xFFE67F14) else Color(0xFFF29A1F); val inner = if (t == GreetingTone.Saffron) cream else Color(0xFFFBCB6B)
    for ((x, k, l) in listOf(Triple(-.25f, .5f, -.05f), Triple(.25f, .54f, .05f), Triple(-.12f, .7f, -.03f), Triple(.13f, .66f, .04f), Triple(0f, .84f, .02f))) flame(h * x, h * k, h * .15f, h * l, outer)
    for ((x, k, l) in listOf(Triple(-.17f, .38f, -.02f), Triple(.17f, .4f, .03f), Triple(0f, .6f, .01f))) flame(h * x, h * k, h * .11f, h * l, middle)
    for ((x, k) in listOf(-.08f to .26f, .09f to .24f, 0f to .38f)) flame(h * x, h * k, h * .065f, 0f, inner)
    // logs in front of the flames, their cut ends to the viewer
    for ((x, turn, l) in listOf(Triple(-.02f, -17f, .74f), Triple(.02f, 17f, .74f), Triple(0f, 0f, .8f))) at(o.x + h * x, o.y + h * .03f, turn) { val w = h * l; val b = h * .075f; val wood = if (light) Color(0xFF6A3A1A) else Color(0xFF8A5228); drawRoundRect(wood, Offset(-w / 2, -b / 2), Size(w, b), CornerRadiusOf(b / 2)); for (k in listOf(-.18f, .16f)) drawLine(Color(0xFF4A2410), Offset(-w * .36f, b * k), Offset(w * .3f, b * k), b * .07f, StrokeCap.Round)
        for (s in listOf(-1f, 1f)) { drawCircle(goldLight, b * .46f, Offset(s * (w / 2 - b * .46f), 0f)); drawCircle(wood, b * .22f, Offset(s * (w / 2 - b * .46f), 0f), style = Stroke(b * .06f)) } }
    repeat(26) { val p = o + Offset((rnd.nextFloat() - .5f) * h * 1.1f, -h * (.5f + rnd.nextFloat() * .46f)); drawCircle(if (it % 3 == 0) inner else middle, 2.5f + rnd.nextFloat() * 5, p) } }
/** A night of stars over one small lamp: Ahoi Ashtami ends with the stars, Christmas has one of its own. */
private fun DrawScope.night(W: Float, a: Rect, R: Float, t: GreetingTone) { val c = if (t.dark) t.soft else saffron; val big = Offset(a.center.x, a.top + a.height * .34f); val r = R * .52f; stars(c, Rect(30f, 24f, W - 30, a.bottom - R * .2f), 17, 46, big, r * 1.15f)
    drawCircle(Brush.radialGradient(listOf(c.copy(alpha = .35f), c.copy(alpha = 0f)), big, r * 1.5f), r * 1.5f, big)
    fun star(k: Float, turn: Float, col: Color, thin: Float) = drawPath(path { for (i in 0 until 8) { val p = big + pol(if (i % 2 == 0) r * k else r * k * thin, i * 45f + turn); if (i == 0) m(p) else l(p) }; close() }, col)
    star(.66f, 45f, lerp(c, t.ground, .35f), .3f); star(1f, 0f, c, .22f); star(.5f, 0f, if (t.dark) cream else kumkum, .3f); diya(a.center.x - R * .02f, a.bottom - R * .3f, R * .28f, t) }

/** Draws the ground and the picture of a card. [area] is the room above the words. [photo] fills it when the person's own picture was chosen. */
fun DrawScope.greetingArt(art: String, t: GreetingTone, W: Float, area: Rect, photo: ImageBitmap?) {
    val o = area.center; val R = min(area.height / 2, W * .42f)
    when (art) {
        "garland" -> { val (a, b) = flowers(t); val r = R * .8f; for (i in 0 until 20) { val d = i * 18f; val p = o + pol(r, d); for (k in listOf(-26f, 26f, 0f)) leaf(p.x, p.y, R * .24f, d + 180 + k, .2f, t == GreetingTone.Leaf) }; for (i in 0 until 20) { val p = o + pol(r, i * 18f); bloom(p.x, p.y, R * if (i % 2 == 0) .15f else .135f, i, if (i % 4 < 2) a else b) }; mark(o.x, o.y, R * .4f, t) }
        "toran" -> { toran(W, t); val y = area.top + 150 + (area.height - 150) / 2; mark(o.x, y, min(R * .7f, (area.height - 150) / 2), t) }
        "kalash" -> { toran(W, t); val r = min(W * .13f, (area.height - 240) / 3.2f); kalash(o.x, area.bottom - r * 1.1f, r, t) }
        "diya" -> { wheel(o.x, o.y, R * 1.0f, t.line, 2.4f); val r = R * .42f; diya(o.x - r * .06f, o.y + R * .14f, r, t); for (s in listOf(-1f, 1f)) diya(o.x + s * W * .36f, area.bottom - R * .22f, R * .16f, t) }
        "lotus" -> { wheel(o.x, o.y, R, t.line, 2.4f, core = false); lotus(o.x, o.y + R * .42f, R * .86f, t) }
        "moon" -> moon(Rect(30f, 24f, W - 30, 2 * o.y - 24f), R * .66f, t)
        "crescent" -> crescent(Rect(30f, 24f, W - 30, 2 * o.y - 24f), R * .84f, t)
        "sun" -> sun(o.x, o.y, R, t)
        "wheel" -> { val r = min(area.height * .98f, W * .6f); wheel(o.x, area.bottom - r * 1.0f, r, if (t.dark) t.soft.copy(alpha = .85f) else t.under.copy(alpha = .75f), 2.6f, core = false); mark(o.x, area.bottom - r, r * .27f, t) }
        "rakhi" -> rakhi(W, area, R * .62f, t)
        "feather" -> feather(area, t)
        "kite" -> kites(W, area, t)
        "colours" -> clipRect(0f, 0f, W, area.bottom + 6) { colours(W, area, t) }
        "fire" -> fire(area, t)
        "stars" -> night(W, area, R, t)
        "picture" -> { val b = area.bottom; if (photo != null) cover(photo, Rect(0f, 0f, W, b)) else { drawRect(t.line, Offset.Zero, Size(W, b)); mark(o.x, b / 2, R * .3f, t) }; drawRect(gold, Offset(0f, b - 5), Size(W, 5f)); drawCircle(t.ground, 46f, Offset(o.x, b - 2)); mark(o.x, b - 2, 36f, t) }
    }
}
/** [img] filling [to], its middle kept. */
fun DrawScope.cover(img: ImageBitmap, to: Rect) { val k = maxOf(to.width / img.width, to.height / img.height); val sw = (to.width / k).toInt().coerceIn(1, img.width); val sh = (to.height / k).toInt().coerceIn(1, img.height)
    drawImage(img, IntOffset((img.width - sw) / 2, (img.height - sh) / 2), IntSize(sw, sh), IntOffset(to.left.toInt(), to.top.toInt()), IntSize(to.width.toInt(), to.height.toInt()), filterQuality = FilterQuality.High) }
