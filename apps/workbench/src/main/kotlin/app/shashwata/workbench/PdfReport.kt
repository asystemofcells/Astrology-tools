package app.shashwata.workbench

import app.shashwata.shared.*
import app.shashwata.shared.ChartLayout.Style
import org.jetbrains.skia.*
import org.jetbrains.skia.paragraph.*
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Writes the report as a PDF. Each page is drawn with Skia's own text shaping (HarfBuzz), which is what sets Devanagari, Bengali and Odia
 * conjuncts correctly, then stored in the PDF as a picture. The cost: text in the PDF cannot be selected or searched. A PDF library that
 * shapes Indic text was not available; see docs/release.md. Page: A4, 150 dpi, black text on white for printing.
 */
object PdfReport {
    private const val W = 1240; private const val H = 1754; private const val MARGIN = 120
    private val ink = 0xFF2A1A12.toInt(); private val mute = 0xFF6E5544.toInt(); private val rule = 0xFFE0CBA6.toInt(); private val line = 0xFF9A6A10.toInt(); private val head = 0xFF7A1F1F.toInt()

    /** The bundled fonts first, so a report looks the same on every computer; the system's fonts only for a character none of them has. */
    private val fonts = FontCollection().apply { setDefaultFontManager(FontMgr.default)
        setAssetFontManager(TypefaceFontProvider().apply { app.shashwata.ui.DesktopFaces.files.forEach { (file, name) -> FontMgr.default.makeFromData(Data.makeFromBytes(app.shashwata.ui.DesktopFaces.bytes(file)))?.let { registerTypeface(it, name) } } }) }
    private fun para(text: String, size: Float, color: Int, width: Float, serif: Boolean = false, bold: Boolean = false): Paragraph {
        val ps = ParagraphStyle(); val ts = TextStyle().setFontSize(size).setColor(color)
            .setFontFamilies(if (serif) arrayOf("Newsreader", "Noto Sans Devanagari", "Noto Sans Bengali", "Noto Sans Oriya", "serif")
                else arrayOf("Hanken Grotesk", "Noto Sans Devanagari", "Noto Sans Bengali", "Noto Sans Oriya", "sans-serif"))
        if (bold) ts.setFontStyle(FontStyle.BOLD)
        return ParagraphBuilder(ps, fonts).pushStyle(ts).addText(text).popStyle().build().also { it.layout(width) }
    }

    /** Lays the document out on A4 pages. Returned as bitmaps so a test (or a preview) can look at them. Every page carries the name, the settings and its number. */
    fun pages(doc: Report.Doc, style: Style = Style.North): List<Bitmap> {
        val pages = ArrayList<Bitmap>(); val canvases = ArrayList<Canvas>(); var canvas: Canvas? = null; var y = 0f; val width = (W - 2 * MARGIN).toFloat()
        fun newPage() { val b = Bitmap().apply { allocN32Pixels(W, H) }; canvas = Canvas(b).also { it.clear(0xFFFFFFFF.toInt()); canvases += it }; pages += b; y = MARGIN.toFloat() }
        fun ensure(h: Float): Boolean { if (canvas == null || y + h > H - MARGIN) { newPage(); return true }; return false }
        fun draw(p: Paragraph, x: Float = MARGIN.toFloat()) { ensure(p.height); p.paint(canvas!!, x, y); y += p.height }
        newPage()
        // the letterhead: the picture in a circle, the name and the small lines beside it, a gold line under them
        val logo = doc.logo?.let { runCatching { Image.makeFromEncoded(java.util.Base64.getDecoder().decode(it)) }.getOrNull() }; val small = Report.letter(doc.from)
        if (logo != null || doc.from.name.isNotBlank() || small.isNotEmpty()) { val round = doc.round; val fit = if (logo == null || round) 1f else minOf(260f / logo.width, 116f / logo.height); val d = if (logo == null || round) 116f else logo.height * fit; val dw = if (logo == null || round) 116f else logo.width * fit; val x = MARGIN + if (logo != null) dw + 28 else 0f; val rows = listOfNotNull(doc.from.name.takeIf { it.isNotBlank() }?.let { para(it, 38f, head, W - MARGIN - x, serif = true) }) + small.map { para(it, 24f, mute, W - MARGIN - x) }; val hh = rows.sumOf { it.height.toDouble() }.toFloat(); val block = maxOf(hh, if (logo != null) d else 0f)
            if (logo != null) { val r = Rect.makeXYWH(MARGIN.toFloat(), y + (block - d) / 2, dw, d); val cut = minOf(logo.width, logo.height).toFloat(); canvas!!.save(); if (round) canvas!!.clipPath(PathBuilderCircle(r), true); canvas!!.drawImageRect(logo, if (round) Rect.makeXYWH((logo.width - cut) / 2, (logo.height - cut) / 2, cut, cut) else Rect.makeWH(logo.width.toFloat(), logo.height.toFloat()), r, SamplingMode.MITCHELL, null, true); canvas!!.restore() }
            var yy = y + (block - hh) / 2; rows.forEach { it.paint(canvas!!, x, yy); yy += it.height }; y += block + 22; canvas!!.drawLine(MARGIN.toFloat(), y, (W - MARGIN).toFloat(), y, Paint().apply { color = 0xFFC8901E.toInt(); strokeWidth = 3f }); y += 40 }
        draw(para(doc.title, 56f, head, width, serif = true)); y += 6; draw(para(doc.subtitle, 26f, mute, width)); y += 30
        for (s in doc.sections) {
            ensure(170f); canvas!!.drawLine(MARGIN.toFloat(), y, (W - MARGIN).toFloat(), y, Paint().apply { color = rule; strokeWidth = 2f }); y += 18
            draw(para(s.title, 36f, head, width, serif = true)); y += 10
            s.text?.let { draw(para(it, 26f, ink, width)); y += 12 }
            if (s.figures.isNotEmpty()) { val gap = 60f; val side = (width - gap) / 2; ensure(side + 60); val top = y
                s.figures.take(2).forEachIndexed { i, f -> val x = MARGIN + i * (side + gap); para(f.title, 24f, mute, side).paint(canvas!!, x, top); chart(canvas!!, f, style, x, top + 44, side, doc.lang) }; y = top + 44 + side + 34 }
            s.panel?.let { p -> val heads = Report.heads(p, doc.lang); val all = listOf(heads) + p.rows; val size = listOf(22f, 20f, 18f, 16f).firstOrNull { least(all, it).sum() <= width } ?: 14f; val cols = widths(all, width, size)
                fun row(cells: List<String>, bold: Boolean) { val ps = cells.mapIndexed { i, t -> para(t, size, if (bold) mute else ink, cols[i] - 14, bold = bold) }; val h = ps.maxOf { it.height }; if (ensure(h + 14) && !bold) row(heads, true)
                    var x = MARGIN.toFloat(); ps.forEachIndexed { i, q -> q.paint(canvas!!, x, y); x += cols[i] }; y += h + 8
                    canvas!!.drawLine(MARGIN.toFloat(), y, (W - MARGIN).toFloat(), y, Paint().apply { color = rule; strokeWidth = 1f }); y += 6 }
                row(heads, true); p.rows.forEach { row(it, false) }; y += 20
            }
        }
        canvases.forEachIndexed { i, c -> if (i > 0) para(doc.title, 20f, mute, width).paint(c, MARGIN.toFloat(), 60f)
            val n = para("${i + 1} / ${canvases.size}", 20f, mute, 200f); n.paint(c, W - MARGIN - n.maxIntrinsicWidth, (H - MARGIN + 34).toFloat()); para(listOf(doc.basis, doc.footer).filter { it.isNotEmpty() }.joinToString(" · "), 20f, mute, width - 160).paint(c, MARGIN.toFloat(), (H - MARGIN + 34).toFloat()) }
        return pages
    }
    private fun PathBuilderCircle(r: Rect) = Path().apply { addOval(r) }
    private fun least(rows: List<List<String>>, size: Float) = rows[0].indices.map { i -> rows.maxOf { r -> r.getOrElse(i) { "" }.split(' ').maxOf { para(it, size, ink, 2000f, bold = true).maxIntrinsicWidth } } + 16 }
    /** Column widths from what is in them: every column at least as wide as its longest word, the rest shared by need, so no word is broken. */
    private fun widths(rows: List<List<String>>, total: Float, size: Float): List<Float> { val n = rows[0].size
        val least = least(rows, size); val want = (0 until n).map { i -> rows.maxOf { r -> para(r.getOrElse(i) { "" }, size, ink, 4000f, bold = true).maxIntrinsicWidth } + 18 }
        val sumLeast = least.sum(); if (sumLeast >= total) return least.map { it * total / sumLeast }; val extra = (0 until n).map { (want[it] - least[it]).coerceAtLeast(0f) }; val need = extra.sum(); val spare = total - sumLeast
        return if (need <= spare) (0 until n).map { least[it] + extra[it] + (spare - need) / n } else (0 until n).map { least[it] + spare * extra[it] / need } }

    /** One chart in the chosen style, from the same layout the screen uses. */
    private fun chart(c: Canvas, f: Report.Figure, style: Style, x: Float, y: Float, s: Float, lang: Lang) {
        val pen = Paint().apply { color = line; strokeWidth = 2.5f; mode = PaintMode.STROKE; isAntiAlias = true }
        c.drawRect(Rect.makeXYWH(x, y, s, s), pen)
        for (l in ChartLayout.lines(style)) c.drawLine(x + l[0] * s, y + l[1] * s, x + l[2] * s, y + l[3] * s, pen)
        for (cell in ChartLayout.fill(style, f.lagnaSign, f.occupants)) for (w in ChartLayout.words(style, cell, ChartPanels.lagnaMark(lang), .044f) { t, z -> para(t, z * s, ink, 600f, bold = true).maxIntrinsicWidth / s }) {
            val p = para(w.text, w.size * s, when (w.kind) { ChartLayout.Kind.Sign -> mute; ChartLayout.Kind.Lagna -> head; else -> ink }, 600f, bold = w.kind == ChartLayout.Kind.Lagna); p.paint(c, x + w.x * s - p.maxIntrinsicWidth / 2, y + w.y * s) }
    }

    /** Minimal PDF 1.4: one JPEG picture per page, A4 (595 x 842 points). */
    fun write(doc: Report.Doc, out: File, style: Style = Style.North) { out.parentFile?.mkdirs(); out.writeBytes(pdfBytes(pages(doc, style).map { jpeg(it) })) }
    private fun jpeg(b: Bitmap): ByteArray = Image.makeFromBitmap(b).encodeToData(EncodedImageFormat.JPEG, 88)!!.bytes

    fun pdfBytes(jpegs: List<ByteArray>): ByteArray {
        val o = ByteArrayOutputStream(); val offsets = ArrayList<Int>()
        fun w(s: String) = o.write(s.toByteArray(Charsets.ISO_8859_1))
        fun obj(n: Int, body: () -> Unit) { offsets += o.size(); w("$n 0 obj\n"); body(); w("\nendobj\n") }
        w("%PDF-1.4\n%âãÏÓ\n")
        val n = jpegs.size; val pagesObj = 2
        obj(1) { w("<< /Type /Catalog /Pages 2 0 R >>") }
        obj(2) { w("<< /Type /Pages /Count $n /Kids [" + (0 until n).joinToString(" ") { "${3 + it * 3} 0 R" } + "] >>") }
        for (i in 0 until n) {
            val page = 3 + i * 3; val img = page + 1; val content = page + 2
            obj(page) { w("<< /Type /Page /Parent $pagesObj 0 R /MediaBox [0 0 595 842] /Resources << /XObject << /Im0 $img 0 R >> >> /Contents $content 0 R >>") }
            obj(img) { w("<< /Type /XObject /Subtype /Image /Width $W /Height $H /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpegs[i].size} >>\nstream\n"); o.write(jpegs[i]); w("\nendstream") }
            val cs = "q 595 0 0 842 0 0 cm /Im0 Do Q"
            obj(content) { w("<< /Length ${cs.length} >>\nstream\n$cs\nendstream") }
        }
        val xref = o.size(); val total = offsets.size + 1
        w("xref\n0 $total\n0000000000 65535 f \n"); offsets.forEach { w("%010d 00000 n \n".fmt(it)) }
        w("trailer\n<< /Size $total /Root 1 0 R >>\nstartxref\n$xref\n%%EOF\n")
        return o.toByteArray()
    }
}
