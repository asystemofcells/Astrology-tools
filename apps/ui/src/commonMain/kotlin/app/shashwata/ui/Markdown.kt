package app.shashwata.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.shashwata.shared.*

/** The method pages are written in Markdown. This shows the few parts they use: headings, lists, tables, code and paragraphs. */
@Composable fun Markdown(text: String) { val c = Shashwata.colors; val mono = Type.small.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
    fun plain(s: String) = s.replace("**", "").replace("`", "").replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
    fun cells(l: String) = l.trim().trim('|').split('|').map { plain(it.trim()) }
    val lines = text.lines(); var i = 0
    while (i < lines.size) { val l = lines[i]
        when {
            l.isBlank() -> i++
            l.startsWith("```") -> { val end = (i + 1 until lines.size).firstOrNull { lines[it].startsWith("```") } ?: lines.size; Text(lines.subList(i + 1, end).joinToString("\n"), style = mono, color = c.muted); i = end + 1 }
            l.startsWith("#") -> { val t = plain(l.trimStart('#').trim()); if (l.startsWith("# ")) H1(t) else H2(t, Modifier.padding(top = 8.dp)); i++ }
            l.trimStart().startsWith("|") -> { val end = (i until lines.size).firstOrNull { !lines[it].trimStart().startsWith("|") } ?: lines.size; val rows = lines.subList(i, end).filterNot { r -> r.all { it in "|-: " } }.map(::cells); val n = rows.maxOf { it.size }
                Column { rows.forEachIndexed { k, r -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { for (j in 0 until n) Text(r.getOrElse(j) { "" }, Modifier.weight(1f), style = if (k == 0) Type.label else Type.small, color = if (k == 0) c.muted else c.text) }; Rule() } }; i = end }
            Regex("^\\s*([-*]|\\d+\\.) .*").matches(l) -> { val mark = Regex("^\\s*([-*]|\\d+\\.) ").find(l)!!; val m = mark.groupValues[1].let { if (it[0].isDigit()) it else "–" }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { Text(m, style = Type.small, color = c.muted); Text(plain(l.substring(mark.value.length)), Modifier.weight(1f), style = Type.small, color = c.text) }; i++ }
            else -> { var end = i + 1; while (end < lines.size && lines[end].isNotBlank() && lines[end][0] !in "#|`-*") end++; Text(plain(lines.subList(i, end).joinToString(" ")), style = Type.small, color = c.text); i = end }
        } }
}
