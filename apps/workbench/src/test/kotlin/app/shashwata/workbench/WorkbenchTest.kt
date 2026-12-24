package app.shashwata.workbench

import app.shashwata.engine.*
import app.shashwata.shared.*
import app.shashwata.ui.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

class WorkbenchTest {
    private val out = File("build/screens").apply { mkdirs() }
    private fun tmp() = kotlin.io.path.createTempDirectory("wb").toFile()

    private val rec = ChartRecord("1", "Example", 1990, 5, 17, 6, 30, 0, "Indore", 22.72, 75.86, "Asia/Kolkata")
    /** A password, a chart, a PDF in every language, through the same state object and the same folder on the disk that the app uses. */
    @Test fun newUserCanCreateAChartAndExportAPdf() {
        val dir = tmp(); val s = state(dir); assertTrue(s.fresh); assertTrue(s.unlock("my passphrase")); assertTrue(s.save(rec)); assertFalse(s.fresh)
        val again = state(dir); assertTrue(again.unlock("my passphrase")); assertEquals(1, again.charts.size); assertFalse(state(dir).unlock("wrong"), "wrong passphrase must be refused")
        for (l in Lang.entries) { val doc = Report.build(rec, rec.panels(s.wb, l), l, Report.SECTIONS, AstroTime.fromEpochMillis(0), "Shashwata Baliga, Indore", s.wb.line(l)); val f = File(dir, "report-${l.code}.pdf"); PdfReport.write(doc, f)
            val b = f.readBytes(); assertEquals("%PDF-1.4", String(b, 0, 8)); assertTrue(String(b, Charsets.ISO_8859_1).trimEnd().endsWith("%%EOF")); assertTrue(b.size > 20_000, "${l.code} pdf is ${b.size} bytes"); f.copyTo(File(out, "report-${l.code}.pdf"), overwrite = true)
            if (l == Lang.En || l == Lang.Hi) PdfReport.pages(doc, if (l == Lang.Hi) ChartLayout.Style.East else ChartLayout.Style.North).forEachIndexed { i, bm -> File(out, "report-${l.code}-$i.png").writeBytes(org.jetbrains.skia.Image.makeFromBitmap(bm).encodeToData(EncodedImageFormat.PNG)!!.bytes) } }
        dir.deleteRecursively()
    }

    @Test fun pdfPagesAreNotBlankAndPaginate() {
        val doc = Report.build(rec, ChartPanels(rec.chart(), Lang.En), Lang.En, Report.SECTIONS, AstroTime.fromEpochMillis(0))
        val pages = PdfReport.pages(doc); assertTrue(pages.size >= 2, "that many tables need more than one page, got ${pages.size}")
        // Every page needs real content in the body area (above the bottom margin, where only the footer sits). A last page may be short, but not empty.
        pages.forEach { bm -> var body = 0; for (y in 120 until bm.height - 120 step 4) for (x in 0 until bm.width step 4) if (bm.getColor(x, y) != 0xFFFFFFFF.toInt()) body++
            assertTrue(body > 40, "a page has only $body inked samples in its body: a page with no content") }
    }

    @Test fun defaultReportContainsNoDeathIllnessOrDisasterWording() {
        for (l in Lang.entries) {
            val doc = Report.build(rec, ChartPanels(rec.chart(), l), l, listOf("planets", "dasha"), AstroTime.fromEpochMillis(0))
            val text = doc.sections.joinToString(" ") { (it.text ?: "") + " " + it.title }
            assertTrue(Report.FORBIDDEN.none { Report.mentions(text, it) }, l.code)
        }
    }

    @Test fun coordinatesAreCheckedBeforeAChartIsSaved() {
        assertEquals(ExactPlace("Dewas", 22.96, 76.05, "Asia/Kolkata"), placeFrom(" Dewas ", "22.96", "76.05", "Asia/Kolkata")); assertEquals("22.9600, 76.0500", placeFrom("", "22.96", "76.05", "Asia/Kolkata")!!.name)
        for (bad in listOf(listOf("x", "76"), listOf("91", "76"), listOf("70", "76"), listOf("22", "190"))) assertNull(placeFrom("a", bad[0], bad[1], "Asia/Kolkata"), bad.toString()); assertNull(placeFrom("a", "22", "76", "India"+"/Indore"))
    }
    /** Degrees the way people write them: 22.96, 22°57'36"N, 22 57 36. */
    @Test fun degreesAreReadAsPeopleWriteThem() { for (x in listOf("22.5", "22,5", "22°30'N", "22 30", "22:30:00")) assertEquals(22.5, degreesFrom(x)!!, 1e-9, x); assertEquals(-10.25, degreesFrom("10°15'S")!!, 1e-9); assertNull(degreesFrom("north")) }
}
