package app.shashwata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import app.shashwata.engine.*
import app.shashwata.shared.*

/** One span on the day line: Rahu Kaal to avoid, Abhijit to use. Minutes since local midnight. */
data class DaySpan(val labelKey: String, val termId: String, val from: Int, val to: Int, val avoid: Boolean)
data class DayLineData(val sunrise: Int, val sunset: Int, val spans: List<DaySpan>, val now: Int?, val sunriseText: String, val sunsetText: String, val spanTexts: List<String>)

fun hhmm(min: Int) = "%02d:%02d".format((min / 60) % 24, min % 60)

fun dayLine(p: PanchangDay, place: Place, nowMillis: Long?): DayLineData {
    val mid = place.midnight(p.y, p.m, p.d).epochMillis
    fun mins(t: AstroTime) = Math.round((t.epochMillis - mid) / 60000.0).toInt()
    val spans = buildList {
        add(DaySpan("rahu", "rahu_kalam", mins(p.rahuKaal.start), mins(p.rahuKaal.end), true))
        p.abhijit?.let { add(DaySpan("abhijit", "abhijit", mins(it.start), mins(it.end), false)) }
    }
    val now = nowMillis?.let { Math.round((it - mid) / 60000.0).toInt() }?.takeIf { it in mins(p.sunrise)..mins(p.sunset) }
    return DayLineData(mins(p.sunrise), mins(p.sunset), spans, now, hhmm(mins(p.sunrise)), hhmm(mins(p.sunset)), spans.map { hhmm(it.from) + "–" + hhmm(it.to) })
}

/**
 * The signature element: sunrise to sunset as one hairline, the span to avoid (Rahu Kaal) in the accent, the span to use (Abhijit) in indigo,
 * a short tick for now. Labels sit below, each one a tappable term.
 */
@Composable fun DayLineView(d: DayLineData, modifier: Modifier = Modifier) {
    val c = Shashwata.colors
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
            val w = size.width; val total = (d.sunset - d.sunrise).toFloat().coerceAtLeast(1f); val y = size.height / 2
            fun x(m: Int) = ((m - d.sunrise) / total).coerceIn(0f, 1f) * w
            drawLine(c.rule, Offset(0f, y), Offset(w, y), 1.5f)
            drawLine(c.muted, Offset(0f, y - 6), Offset(0f, y + 6), 1.5f); drawLine(c.muted, Offset(w, y - 6), Offset(w, y + 6), 1.5f)
            for (s in d.spans) { val col = if (s.avoid) c.accent else c.indigo; drawRect(col, Offset(x(s.from), y - 4), Size((x(s.to) - x(s.from)).coerceAtLeast(2f), 8f)) }
            d.now?.let { drawLine(c.text, Offset(x(it), 2f), Offset(x(it), size.height - 2), 2f) }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) { Small(d.sunriseText); Small(d.sunsetText) }
        Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            d.spans.forEachIndexed { i, s -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Term(s.termId, ui(s.labelKey)); Small(d.spanTexts[i]); Small(if (s.avoid) ui("avoid") else ui("favourable")) } }
        }
    }
}
