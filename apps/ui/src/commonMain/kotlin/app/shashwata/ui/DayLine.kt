package app.shashwata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt

/** One span on the day line: Rahu Kaal to avoid, Abhijit to use. [from] and [to] are parts of the day (0 sunrise, 1 sunset); [state] says how far off it is. */
data class DaySpan(val labelKey: String, val termId: String, val from: Float, val to: Float, val text: String, val avoid: Boolean, val state: String, val now: Boolean)
data class DayLineData(val sunrise: String, val sunset: String, val spans: List<DaySpan>, val now: Float?)

/** Every clock text comes from the instant itself, so a day on which the clocks change reads right. */
fun dayLine(v: DayView, lang: Lang, h24: Boolean): DayLineData {
    val p = v.day; val a = p.sunrise.ut; val len = p.sunset.ut - a
    fun part(t: AstroTime) = ((t.ut - a) / len).toFloat()
    fun hm(t: AstroTime) = localHm(v.place, t, v.date, lang, h24)
    fun state(w: Window): String { val t = v.now ?: return ""
    fun left(d: Double): String { val m = (d * 1440).roundToInt().coerceAtLeast(1); return if (m >= 60) Content.ui("n_h", lang).replace("{n}", (m / 60).toString()) + (if (m % 60 >= 5 && m < 240) " " + Content.ui("n_min", lang).replace("{n}", (m % 60).toString()) else "") else Content.ui("n_min", lang).replace("{n}", m.toString()) }
        return if (t.ut < w.start.ut) Content.ui("in_time", lang).replace("{n}", left(w.start.ut - t.ut)) else if (t.ut < w.end.ut) Content.ui("now_left", lang).replace("{n}", left(w.end.ut - t.ut)) else Content.ui("over", lang) }
    fun span(key: String, term: String, w: Window, avoid: Boolean) = DaySpan(key, term, part(w.start), part(w.end), localSpan(v.place, w, v.date, lang, h24), avoid, state(w), v.now?.let { it.ut >= w.start.ut && it.ut < w.end.ut } ?: false)
    return DayLineData(hm(p.sunrise), hm(p.sunset), listOfNotNull(span("rahu", "rahu_kalam", p.rahuKaal, true), p.abhijit?.let { span("abhijit", "abhijit", it, false) }), v.now?.let(::part)?.takeIf { it in 0f..1f })
}

/**
 * The signature element: sunrise to sunset as one line. The span to avoid (Rahu Kaal) hangs below the line, the span to use (Abhijit)
 * stands above it, so position says which is which and not colour alone. A tall tick marks now. Each label below is a tappable term.
 */
@Composable fun DayLineView(d: DayLineData, modifier: Modifier = Modifier) {
    val c = Shashwata.colors
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(44.dp)) {
            val w = size.width; val y = size.height / 2; val line = 1.dp.toPx(); val bar = 9.dp.toPx(); val gap = 3.dp.toPx()
            fun x(m: Float) = m.coerceIn(0f, 1f) * w
            drawLine(c.muted, Offset(0f, y), Offset(w, y), line)
            for (e in listOf(line / 2, w - line / 2)) drawLine(c.muted, Offset(e, y - bar / 2), Offset(e, y + bar / 2), line)
            for (s in d.spans) drawRect(if (s.avoid) c.accent else c.leaf, Offset(x(s.from), if (s.avoid) y + gap else y - gap - bar), Size((x(s.to) - x(s.from)).coerceAtLeast(2f), bar))
            d.now?.let { drawLine(c.text, Offset(x(it), 0f), Offset(x(it), size.height), 2.dp.toPx()) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) { Small(ui("sunrise") + " " + d.sunrise, Modifier.weight(1f)); androidx.compose.material3.Text(ui("sunset") + " " + d.sunset, Modifier.weight(1f), style = Type.small, color = c.muted, textAlign = androidx.compose.ui.text.style.TextAlign.End) }
        Column(Modifier.padding(top = 4.dp)) {
            d.spans.forEach { s -> Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val bar = if (s.avoid) c.accent else c.leaf
                Column(Modifier.labels().let { if (s.now) it.drawBehind { drawRect(bar, Offset(-12.dp.toPx(), size.height / 2 - 20.dp.toPx()), Size(3.dp.toPx(), 40.dp.toPx())) } else it }) { Term(s.termId, ui(s.labelKey)) }
                Column(Modifier.weight(1f)) { androidx.compose.material3.Text(s.text, style = Type.strong, color = c.text); Small(listOf(ui(if (s.avoid) "avoid" else "favourable"), s.state).filter { it.isNotEmpty() }.joinToString(" · ")) } } }
        }
    }
}

/** The Moon as it looks on this tithi (1 new, 15 full), seen from the northern hemisphere: lit from the right while waxing. */
@Composable fun MoonPhase(tithi: Int, name: String, modifier: Modifier = Modifier) {
    val c = Shashwata.colors
    Canvas(modifier.clearAndSetSemantics { contentDescription = name }) {
        val w = 1.dp.toPx(); val r = size.minDimension / 2 - w; val cx = size.width / 2; val cy = size.height / 2
        val phase = (tithi - 0.5) * 12.0; val waxing = phase <= 180; val k = cos(phase * PI / 180).toFloat()        // k: 1 new, 0 half, -1 full
        val disc = Rect(cx - r, cy - r, cx + r, cy + r); val e = r * abs(k); val inner = Rect(cx - e, cy - r, cx + e, cy + r)
        // the lit side: half the rim, then back along the terminator, which bulges towards the lit side before half moon and away from it after
        val lit = Path().apply { moveTo(cx, cy - r); arcTo(disc, -90f, if (waxing) 180f else -180f, false)
            val towardsLit = k > 0; arcTo(inner, 90f, if (waxing == towardsLit) -180f else 180f, false); close() }
        drawCircle(Palette.Night, r, Offset(cx, cy)); drawPath(lit, Palette.MoonLit); drawCircle(c.gold, r, Offset(cx, cy), style = Stroke(w))
    }
}
