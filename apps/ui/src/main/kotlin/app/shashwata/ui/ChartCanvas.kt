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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Constraints
import app.shashwata.shared.ChartLayout
import app.shashwata.shared.ChartLayout.Style

/** A chart in North, South or East style, drawn from [ChartLayout]. [lagnaSign] 0..11; [occupants] sign index to short planet labels. */
@Composable fun ChartCanvas(style: Style, lagnaSign: Int, occupants: Map<Int, List<String>>, modifier: Modifier = Modifier) {
    val c = Shashwata.colors; val measurer = rememberTextMeasurer()
    val cells = ChartLayout.fill(style, lagnaSign, occupants)
    Canvas(modifier.fillMaxWidth().aspectRatio(1f)) {
        val s = size.width
        val rule = Stroke(1.2f)
        drawRect(c.rule, style = rule)
        when (style) {
            Style.North -> { drawLine(c.rule, Offset(0f, 0f), Offset(s, s), 1.2f); drawLine(c.rule, Offset(s, 0f), Offset(0f, s), 1.2f)
                drawLine(c.rule, Offset(s / 2, 0f), Offset(0f, s / 2), 1.2f); drawLine(c.rule, Offset(0f, s / 2), Offset(s / 2, s), 1.2f); drawLine(c.rule, Offset(s / 2, s), Offset(s, s / 2), 1.2f); drawLine(c.rule, Offset(s, s / 2), Offset(s / 2, 0f), 1.2f) }
            else -> { for (i in 1..3) { drawLine(c.rule, Offset(s * i / 4, 0f), Offset(s * i / 4, s), 1.2f); drawLine(c.rule, Offset(0f, s * i / 4), Offset(s, s * i / 4), 1.2f) }
                drawRect(c.ground, Offset(s / 4 + 1.2f, s / 4 + 1.2f), androidx.compose.ui.geometry.Size(s / 2 - 2.4f, s / 2 - 2.4f)) }
        }
        for (f in cells) {
            val label = (f.sign + 1).toString()
            val items = f.items.joinToString(" ")
            val main = measurer.measure(AnnotatedString(items), TextStyle(fontSize = 13.sp, color = c.text, fontWeight = if (f.isLagna) FontWeight.Bold else FontWeight.Normal), constraints = Constraints(maxWidth = (f.cell.w * s).toInt().coerceAtLeast(10)))
            val small = measurer.measure(AnnotatedString(label), TextStyle(fontSize = 10.sp, color = if (f.isLagna) c.accent else c.muted))
            val cx = (f.cell.cx * s).toFloat(); val cy = (f.cell.cy * s).toFloat()
            drawText(small, topLeft = Offset(cx - small.size.width / 2f, cy - main.size.height / 2f - small.size.height))
            drawText(main, topLeft = Offset(cx - main.size.width / 2f, cy - main.size.height / 2f + 2f))
        }
    }
}
