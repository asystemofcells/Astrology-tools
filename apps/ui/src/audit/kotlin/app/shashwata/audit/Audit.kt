package app.shashwata.audit

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import java.io.File
import kotlin.test.assertTrue

/** One piece of text as it is laid out on the page. */
class Shown(val text: String, val box: Rect, val layout: TextLayoutResult, val field: Boolean, /** which window: the page or a dialog over it */ val root: Int = 0, /** inside something that is pushed sideways */ val sideways: Boolean = false, /** partly or wholly scrolled out of sight */ val hidden: Boolean = false)

@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.shownTexts(): List<Shown> = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { n ->
    val r = ArrayList<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(r); val p = n.positionInRoot; val up = generateSequence(n) { it.parent }.toList()
    r.firstOrNull()?.let { Shown(it.layoutInput.text.text, Rect(p.x, p.y, p.x + n.size.width, p.y + n.size.height), it, SemanticsActions.SetText in n.config, up.last().id, up.any { a -> SemanticsProperties.HorizontalScrollAxisRange in a.config }, n.boundsInRoot.height < n.size.height - 1 || n.boundsInRoot.width < n.size.width - 1) } }

/**
 * Used by the tests of all three apps. Every piece of text on the page, seen or below the fold, must be inside the window's width, whole,
 * not broken inside a word and not on top of another. The list of texts with their places goes to the log, and a picture to [png].
 * [floating] names texts that lie over the scrolling page on purpose (the phone's tabs).
 */
@OptIn(ExperimentalTestApi::class)
fun DesktopComposeUiTest.auditLayout(name: String, width: Int, png: File, floating: (Shown) -> Boolean = { false }) {
    val bad = ArrayList<String>(); val seen = shownTexts(); assertTrue(seen.size > 3, "$name shows only ${seen.size} texts")
    println("--- $name"); seen.forEach { println("  %4d,%5d %4dx%-3d %s".format(it.box.left.toInt(), it.box.top.toInt(), it.box.width.toInt(), it.box.height.toInt(), it.text.take(70).replace("\n", " / "))) }
    for (s in seen.filter { !it.field }) { val m = s.layout.multiParagraph
        if (!s.sideways && s.box.left < -0.5f || !s.sideways && s.box.right > width + 0.5f) bad += "outside the screen: '${s.text}' ${s.box}"
        val widest = (0 until s.layout.lineCount).maxOf { s.layout.getLineRight(it) - s.layout.getLineLeft(it) }
        if (m.didExceedMaxLines || widest > s.box.width + 1.5f || m.height > s.box.height + 1.5f) bad += "cut off: '${s.text}' ${s.box}, the text is $widest x ${m.height}"
        for (i in 0 until s.layout.lineCount - 1) { val e = s.layout.getLineEnd(i); if (e in 1 until s.text.length && Character.isLetter(s.text[e - 1]) && Character.isLetterOrDigit(s.text[e])) bad += "a word is broken: '${s.text}' at $e, ${s.box}" }
    }
    val body = seen.filter { !it.field && it.box.width > 0 && !floating(it) }
    for (i in body.indices) for (j in i + 1 until body.size) { val a = body[i].box; val b = body[j].box; if (body[i].root != body[j].root || body[i].hidden != body[j].hidden || body[i].sideways != body[j].sideways) continue
        if (minOf(a.right, b.right) - maxOf(a.left, b.left) > 2 && minOf(a.bottom, b.bottom) - maxOf(a.top, b.top) > 3) bad += "'${body[i].text}' $a lies over '${body[j].text}' $b" }
    png.absoluteFile.parentFile.mkdirs(); javax.imageio.ImageIO.write(captureToImage().toAwtImage(), "png", png)
    assertTrue(bad.isEmpty(), "$name:\n" + bad.joinToString("\n"))
}
