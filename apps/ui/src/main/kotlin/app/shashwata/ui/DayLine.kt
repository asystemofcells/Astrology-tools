package app.shashwata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** One span on the day line: Rahu Kaal to avoid, Abhijit to use. Minutes since local midnight. */
data class DaySpan(val labelKey: String, val termId: String, val from: Int, val to: Int, val avoid: Boolean)
data class DayLineData(val sunrise: Int, val sunset: Int, val spans: List<DaySpan>, val now: Int?)

/** Clock text for minutes since midnight: "14:05", or "2:05 PM" on a 12-hour clock. */
fun hhmm(min: Int, h24: Boolean = true): String { val m = Math.floorMod(min, 1440); val h = m / 60
    return if (h24) "%02d:%02d".fmt(h, m % 60) else "%d:%02d %s".fmt(if (h % 12 == 0) 12 else h % 12, m % 60, if (h < 12) "AM" else "PM") }

fun dayLine(p: PanchangDay, place: Place, nowMillis: Long?): DayLineData {
    val mid = place.midnight(p.y, p.m, p.d).epochMillis
    fun mins(t: AstroTime) = Math.round((t.epochMillis - mid) / 60000.0).toInt()
    val spans = buildList {
        add(DaySpan("rahu", "rahu_kalam", mins(p.rahuKaal.start), mins(p.rahuKaal.end), true))
        p.abhijit?.let { add(DaySpan("abhijit", "abhijit", mins(it.start), mins(it.end), false)) }
    }
    val now = nowMillis?.let { Math.round((it - mid) / 60000.0).toInt() }?.takeIf { it in mins(p.sunrise)..mins(p.sunset) }
    return DayLineData(mins(p.sunrise), mins(p.sunset), spans, now)
}

/**
 * The signature element: sunrise to sunset as one line. The span to avoid (Rahu Kaal) hangs below the line, the span to use (Abhijit)
 * stands above it, so position says which is which and not colour alone. A tall tick marks now. Each label below is a tappable term.
 */
@Composable fun DayLineView(d: DayLineData, modifier: Modifier = Modifier) {
    val c = Shashwata.colors; val h24 = LocalClock24.current
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(44.dp)) {
            val w = size.width; val total = (d.sunset - d.sunrise).toFloat().coerceAtLeast(1f); val y = size.height / 2; val line = 1.dp.toPx(); val bar = 9.dp.toPx(); val gap = 3.dp.toPx()
            fun x(m: Int) = ((m - d.sunrise) / total).coerceIn(0f, 1f) * w
            drawLine(c.muted, Offset(0f, y), Offset(w, y), line)
            for (e in listOf(line / 2, w - line / 2)) drawLine(c.muted, Offset(e, y - bar / 2), Offset(e, y + bar / 2), line)
            for (s in d.spans) drawRect(if (s.avoid) c.accent else c.indigo, Offset(x(s.from), if (s.avoid) y + gap else y - gap - bar), Size((x(s.to) - x(s.from)).coerceAtLeast(2f), bar))
            d.now?.let { drawLine(c.text, Offset(x(it), 0f), Offset(x(it), size.height), 2.dp.toPx()) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Small(ui("sunrise") + " " + hhmm(d.sunrise, h24)); Small(ui("sunset") + " " + hhmm(d.sunset, h24)) }
        Column(Modifier.padding(top = 4.dp)) {
            d.spans.forEach { s -> Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Term(s.termId, ui(s.labelKey), Modifier.weight(0.38f)); Column(Modifier.weight(0.62f)) { Body(hhmm(s.from, h24) + " – " + hhmm(s.to, h24)); Small(ui(if (s.avoid) "avoid" else "favourable")) } } }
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
        drawCircle(Palette.Indigo, r, Offset(cx, cy)); drawPath(lit, Palette.MoonLit); drawCircle(c.muted, r, Offset(cx, cy), style = Stroke(w))
    }
}
