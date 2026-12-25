package app.shashwata.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.remember
import app.shashwata.shared.ChartPanels
import app.shashwata.shared.ChartLayout
import app.shashwata.shared.ChartLayout.Style

/**
 * A chart in North, South or East style, drawn from [ChartLayout]. [lagnaSign] 0..11; [occupants] sign index to short planet labels; [over] a second set
 * (the planets of a transit) in the accent colour and underlined. [spoken] is what a screen reader says, house by house.
 */
@Composable fun ChartCanvas(style: Style, lagnaSign: Int, occupants: Map<Int, List<String>>, modifier: Modifier = Modifier, over: Map<Int, List<String>> = emptyMap(), lagnaMark: String = ChartPanels.lagnaMark(LocalLang.current)) {
    val c = Shashwata.colors; val measurer = rememberTextMeasurer(); val lang = LocalLang.current; val OVER = '\u2060'
    val both = remember(occupants, over) { (occupants.keys + over.keys).associateWith { occupants[it].orEmpty() + over[it].orEmpty().map { t -> OVER + t } } }
    val base = Type.bodyText; val cells = remember(style, lagnaSign, both) { ChartLayout.fill(style, lagnaSign, both) }; val spoken = remember(lagnaSign, both, lang) { ChartPanels.spoken(lagnaSign, both, lang) }
    Canvas(modifier.fillMaxWidth().aspectRatio(1f).semantics { contentDescription = spoken }) {
        val s = size.width; val lw = 1.2.dp.toPx(); val line = c.line
        drawRect(line, style = Stroke(lw))
        for (l in ChartLayout.lines(style)) drawLine(line, Offset(l[0] * s, l[1] * s), Offset(l[2] * s, l[3] * s), lw)
        fun lay(t: String, px: Float, w: FontWeight) = measurer.measure(AnnotatedString(t.trimStart(OVER)), base.copy(fontSize = px.toSp(), lineHeight = TextUnit.Unspecified, fontWeight = w, textDecoration = if (t.startsWith(OVER)) androidx.compose.ui.text.style.TextDecoration.Underline else null), softWrap = false)
        for (f in cells) for (w in ChartLayout.words(style, f, lagnaMark, maxOf(.042f, 14.sp.toPx() / s), 12.sp.toPx() / s) { t, z -> lay(t, z * s, FontWeight.Bold).size.width / s }) {
            val m = lay(w.text, w.size * s, if (w.kind == ChartLayout.Kind.Lagna) FontWeight.Bold else FontWeight.Medium)
            drawText(m, if (w.text.startsWith(OVER)) c.accent else if (w.kind == ChartLayout.Kind.Lagna) c.head else if (w.kind == ChartLayout.Kind.Sign) c.muted else c.text, Offset(w.x * s - m.size.width / 2f, w.y * s + (w.size * s * 1.3f - m.size.height) / 2))
        }
    }
}
