package app.shashwata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The two ornaments the apps share with the website, drawn in code. Both are decoration: they carry no meaning, so a screen reader does
 * not hear them and nothing depends on seeing them.
 */

/** The short gold line with its diamond that stands under a heading. */
@Composable fun Ornament(modifier: Modifier = Modifier) { val c = Shashwata.colors
    Canvas(modifier.size(width = 72.dp, height = 8.dp)) { val y = size.height / 2; val r = 3.5.dp.toPx()
        drawPath(Path().apply { moveTo(r, y - r); lineTo(2 * r, y); lineTo(r, y + r); lineTo(0f, y); close() }, c.kumkum)
        drawLine(c.gold, Offset(2 * r + 4.dp.toPx(), y), Offset(size.width, y), 1.2.dp.toPx()) } }

/** A toran: marigolds on a string with mango leaves where it is tied. Hung only where a person arrives: the first screen and Today. */
@Composable fun Toran(modifier: Modifier = Modifier) { val c = Shashwata.colors
    Canvas(modifier.fillMaxWidth().height(26.dp)) {
        val swags = (size.width / 84.dp.toPx()).roundToInt().coerceAtLeast(3); val w = size.width / swags; val top = 3.dp.toPx(); val sag = 14.dp.toPx(); val r = 3.6.dp.toPx()
        fun at(k: Int, t: Float) = Offset(w * (k + t), top + sag * 4 * t * (1 - t))
        for (k in 0 until swags) {
            drawPath(Path().apply { val a = at(k, 0f); val b = at(k, 1f); val mid = top + sag * 4 / 3; moveTo(a.x, a.y); cubicTo(a.x + w / 3, mid, b.x - w / 3, mid, b.x, b.y) }, c.gold, style = Stroke(1.dp.toPx()))
            val n = (w / 9.5.dp.toPx()).roundToInt()
            for (i in 1 until n) marigold(at(k, i / n.toFloat()), r, if (i % 2 == 0) c.marigold else c.accent.takeIf { it != c.marigold } ?: c.kumkum, c.kumkum)
        }
        for (k in 0..swags) for (turn in listOf(-28f, 28f, 0f)) leaf(Offset(w * k, top), 17.dp.toPx(), 5.dp.toPx(), turn, c.leaf, c.ground)
    }
}
private fun DrawScope.marigold(o: Offset, r: Float, petal: Color, heart: Color) {
    for (i in 0 until 8) { val a = i * PI / 4; drawCircle(petal, r * .48f, Offset(o.x + (r * .62f * cos(a)).toFloat(), o.y + (r * .62f * sin(a)).toFloat())) }
    drawCircle(petal, r * .7f, o); drawCircle(heart, r * .26f, o)
}
/** A mango leaf hanging from [o], turned by [deg]. */
private fun DrawScope.leaf(o: Offset, len: Float, wide: Float, deg: Float, fill: Color, vein: Color) {
    val a = deg * PI / 180; val s = sin(a).toFloat(); val c = cos(a).toFloat()
    fun p(x: Float, y: Float) = Offset(o.x + x * c + y * s, o.y - x * s + y * c)
    val tip = p(0f, len); val l1 = p(-wide, len * .3f); val l2 = p(-wide * .7f, len * .75f); val r1 = p(wide, len * .3f); val r2 = p(wide * .7f, len * .75f)
    drawPath(Path().apply { moveTo(o.x, o.y); cubicTo(l1.x, l1.y, l2.x, l2.y, tip.x, tip.y); cubicTo(r2.x, r2.y, r1.x, r1.y, o.x, o.y); close() }, fill)
    drawLine(vein.copy(alpha = .55f), p(0f, len * .12f), p(0f, len * .82f), .7.dp.toPx())
}
