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
    private val ink = 0xFF2A1A12.toInt(); private val mute = 0xFF6E5544.toInt(); private val rule = 0xFFE0CBA6.toInt(); private val gold = 0xFFC8901E.toInt(); private val head = 0xFF7A1F1F.toInt()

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

    /** Lays the document out on A4 pages. Returned as bitmaps so a test (or a preview) can look at them. */
    fun pages(doc: Report.Doc, style: Style = Style.North): List<Bitmap> {
        val pages = ArrayList<Bitmap>(); var bmp: Bitmap? = null; var canvas: Canvas? = null; var y = 0f
        fun newPage() { bmp = Bitmap().apply { allocN32Pixels(W, H) }; canvas = Canvas(bmp!!).also { it.clear(0xFFFFFFFF.toInt()) }; pages += bmp!!; y = MARGIN.toFloat() }
        fun ensure(h: Float) { if (bmp == null || y + h > H - MARGIN) newPage() }
        val width = (W - 2 * MARGIN).toFloat(); newPage()
        fun draw(p: Paragraph, x: Float = MARGIN.toFloat()) { ensure(p.height); p.paint(canvas!!, x, y); y += p.height }
        draw(para(doc.title, 56f, head, width, serif = true)); y += 6; draw(para(doc.subtitle, 26f, mute, width)); y += 30
        for (s in doc.sections) {
            ensure(120f); canvas!!.drawLine(MARGIN.toFloat(), y, (W - MARGIN).toFloat(), y, Paint().apply { color = rule; strokeWidth = 2f }); y += 18
            draw(para(s.title, 36f, head, width, serif = true)); y += 10
            s.text?.let { draw(para(it, 26f, ink, width)); y += 12 }
            if (s.figures.isNotEmpty()) { val gap = 60f; val side = (width - gap) / 2; ensure(side + 60); val top = y
                s.figures.take(2).forEachIndexed { i, f -> val x = MARGIN + i * (side + gap); para(f.title, 24f, mute, side).paint(canvas!!, x, top); chart(canvas!!, f, style, x, top + 44, side) }; y = top + 44 + side + 34 }
            s.panel?.let { p ->
                val cols = p.header.size; val cw = width / cols
                fun row(cells: List<String>, bold: Boolean) { val ps = cells.map { para(it, 22f, if (bold) mute else ink, cw - 12, bold = bold) }; val h = ps.maxOf { it.height }; ensure(h + 12)
                    ps.forEachIndexed { i, q -> q.paint(canvas!!, MARGIN + i * cw, y) }; y += h + 8
                    canvas!!.drawLine(MARGIN.toFloat(), y, (W - MARGIN).toFloat(), y, Paint().apply { color = rule; strokeWidth = 1f }); y += 6 }
                row(p.header.map { h -> Content.ui("h_$h", doc.lang).let { if (it.startsWith("h_")) h else it } }, true); p.rows.forEach { row(it, false) }; y += 20
            }
        }
        // footer sits in the bottom margin of the last page; it must not start a page of its own
        para(doc.footer, 20f, mute, width).paint(canvas!!, MARGIN.toFloat(), (H - MARGIN + 30).toFloat())
        return pages
    }

    /** One chart in the chosen style, from the same layout the screen uses. */
    private fun chart(c: Canvas, f: Report.Figure, style: Style, x: Float, y: Float, s: Float) {
        val pen = Paint().apply { color = gold; strokeWidth = 2.5f; mode = PaintMode.STROKE; isAntiAlias = true }; fun l(a: Float, b: Float, d: Float, e: Float) = c.drawLine(x + a * s, y + b * s, x + d * s, y + e * s, pen)
        c.drawRect(Rect.makeXYWH(x, y, s, s), pen)
        if (style == Style.North) { l(0f, 0f, 1f, 1f); l(1f, 0f, 0f, 1f); l(.5f, 0f, 0f, .5f); l(0f, .5f, .5f, 1f); l(.5f, 1f, 1f, .5f); l(1f, .5f, .5f, 0f) }
        else { for (i in 1..3) { val q = i / 4f; if (i == 2) { l(q, 0f, q, .25f); l(q, .75f, q, 1f); l(0f, q, .25f, q); l(.75f, q, 1f, q) } else { l(q, 0f, q, 1f); l(0f, q, 1f, q) } } }
        for (cell in ChartLayout.fill(style, f.lagnaSign, f.occupants)) { val w = (cell.cell.w * s).toFloat(); val cx = x + (cell.cell.cx * s).toFloat(); val cy = y + (cell.cell.cy * s).toFloat()
            val names = para(cell.items.joinToString(" "), 26f, ink, w - 8, bold = cell.isLagna); val sign = para((cell.sign + 1).toString(), 19f, if (cell.isLagna) head else mute, w - 8)
            val tall = names.height + sign.height; sign.paint(c, cx - sign.maxIntrinsicWidth / 2, cy - tall / 2); names.paint(c, cx - minOf(names.longestLine, w - 8) / 2, cy - tall / 2 + sign.height) }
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
