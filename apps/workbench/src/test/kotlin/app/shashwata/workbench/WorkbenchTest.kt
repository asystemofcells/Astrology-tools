package app.shashwata.workbench

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.*
import app.shashwata.audit.auditLayout
import app.shashwata.engine.*
import app.shashwata.shared.*
import app.shashwata.ui.*
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

@OptIn(ExperimentalComposeUiApi::class)
class WorkbenchTest {
    private val out = File("build/screens").apply { mkdirs() }
    private fun tmp() = kotlin.io.path.createTempDirectory("wb").toFile()

    /** The path a new person takes: choose a passphrase, add a chart, make a PDF. No documentation read. Done through the same state object the screens use. */
    @Test fun newUserCanCreateAChartAndExportAPdf() {
        val dir = tmp(); val s = WbState(dir)
        assertFalse(s.vaultExists); assertNull(s.unlock("my passphrase".toCharArray()))
        val c = Content.cities.first { it.id == "indore" }
        val rec = ChartRecord("1", "Example", 1990, 5, 17, 6, 30, 0, c.name, c.lat, c.lon, c.tz); s.save(rec); s.selected = rec; assertTrue(s.vaultExists)
        val reopened = WbState(dir); assertNotNull(reopened.unlock("my passphrase".toCharArray()).let { null as String? }.let { reopened.vault }); assertEquals(1, reopened.charts.size)
        assertNotNull(WbState(dir).unlock("wrong".toCharArray()), "wrong passphrase must be refused")
        for (l in Lang.entries) {
            val doc = Report.build(rec, ChartPanels(rec.chart(s.wb), l), l, listOf("planets", "varga9", "dasha", "ashtakavarga", "shadbala", "yogas"), AstroTime.fromEpochMillis(0))
            val f = File(dir, "report-${l.code}.pdf"); PdfReport.write(doc, f)
            val b = f.readBytes(); assertEquals("%PDF-1.4", String(b, 0, 8)); assertTrue(String(b, Charsets.ISO_8859_1).trimEnd().endsWith("%%EOF")); assertTrue(b.size > 20_000, "${l.code} pdf is ${b.size} bytes")
            f.copyTo(File(out, "report-${l.code}.pdf"), overwrite = true)
        }
        dir.deleteRecursively()
    }

    @Test fun pdfPagesAreNotBlankAndPaginate() {
        val rec = ChartRecord("1", "Example", 1990, 5, 17, 6, 30, 0, "Indore", 22.72, 75.86, "Asia/Kolkata")
        val doc = Report.build(rec, ChartPanels(rec.chart(), Lang.En), Lang.En, listOf("planets", "varga9", "dasha", "ashtakavarga", "shadbala", "bhavabala", "yogas", "kp", "lalkitab", "mangal"), AstroTime.fromEpochMillis(0))
        val pages = PdfReport.pages(doc); assertTrue(pages.size >= 2, "ten panels need more than one page, got ${pages.size}")
        // Every page needs real content in the body area (above the bottom margin, where only the footer sits). A last page may be short, but not empty.
        pages.forEach { bm -> var body = 0; for (y in 120 until bm.height - 120 step 4) for (x in 0 until bm.width step 4) if (bm.getColor(x, y) != 0xFFFFFFFF.toInt()) body++
            assertTrue(body > 40, "a page has only $body inked samples in its body: a page with no content") }
    }

    @Test fun defaultReportContainsNoDeathIllnessOrDisasterWording() {
        val rec = ChartRecord("1", "Example", 1990, 5, 17, 6, 30, 0, "Indore", 22.72, 75.86, "Asia/Kolkata")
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
    private fun render(name: String, content: @Composable () -> Unit): Int {
        val scene = ImageComposeScene(1200, 900, Density(1f)) { androidx.compose.runtime.CompositionLocalProvider(LocalInline provides true) { ShashwataTheme(false, DesktopFaces.faces) { ExplainHost(Lang.En) { Box(Modifier.fillMaxSize().background(Shashwata.colors.ground)) { content() } } } } }
        scene.render(1_000_000_000L); scene.render(1_100_000_000L); val png = scene.render(1_200_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes; scene.close()
        File(out, "wb-$name.png").writeBytes(png); return png.size
    }
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun nothingIsCutOffInAnyTab() {
        val dir = tmp(); val c = Content.city("indore"); val bad = ArrayList<String>()
        for (l in listOf(Lang.En, Lang.Hi)) runDesktopComposeUiTest(1280, 860) { val s = WbState(File(dir, l.code)); s.lang = l
            setContent { androidx.compose.runtime.CompositionLocalProvider(LocalInline provides true, androidx.compose.ui.platform.LocalDensity provides Density(1f)) { ShashwataTheme(false, DesktopFaces.faces) { ExplainHost(l) { WorkbenchRoot(s) } } } }
            auditLayout("unlock-${l.code}", 1280, File(out, "audit-unlock-${l.code}.png"))
            // a new person: a passphrase typed twice, and a slip in the second one is caught
            fun type(label: String, v: String) { onNode(hasSetTextAction() and hasText(Content.ui(label, l))).performScrollTo().performTextReplacement(v) }
            type("passphrase", "long enough"); type("pass_again", "long enoguh"); onNodeWithText(Content.ui("save", l)).performClick(); waitForIdle(); assertNull(s.vault); onNodeWithText(Content.ui("pass_differ", l)).assertExists()
            type("pass_again", "long enough"); onNodeWithText(Content.ui("save", l)).performClick(); waitForIdle(); assertNotNull(s.vault)
            type("name", "Example"); type("day", "17"); type("month_n", "5"); type("year", "1990"); onNodeWithText(Content.ui("save", l)).performScrollTo().performClick(); waitForIdle(); assertEquals(1, s.charts.size)
            s.save(s.charts[0].copy(id = "2", name = "Example B", y = 1992)); waitForIdle()
            for (t in listOf("charts", "planets_tab", "panels", "dasha_tree", "transit", "matching", "muhurta", "lal_kitab", "report", "settings", "about")) { onAllNodesWithText(Content.ui(t, l)).onFirst().performClick(); waitForIdle()
                // of the nine periods and the nine inside the running one, exactly two contain today
                if (t == "dasha_tree") onAllNodesWithText(Content.ui("dasha_now", l)).assertCountEquals(2)
                try { auditLayout("$t-${l.code}", 1280, File(out, "audit-$t-${l.code}.png")) } catch (e: AssertionError) { bad += e.message ?: "" } } }
        dir.deleteRecursively(); assertTrue(bad.isEmpty(), bad.joinToString("\n\n"))
    }
    @Test fun screensRender() {
        val dir = tmp(); val s = WbState(dir); s.unlock("abcd".toCharArray())
        val c = Content.cities.first { it.id == "indore" }
        val a = ChartRecord("1", "Example A", 1990, 5, 17, 6, 30, 0, c.name, c.lat, c.lon, c.tz); val b = ChartRecord("2", "Example B", 1992, 8, 3, 14, 0, 0, c.name, c.lat, c.lon, c.tz)
        s.save(a); s.save(b); s.selected = a
        for ((n, f) in listOf<Pair<String, @Composable () -> Unit>>("library" to { Library(s) {} }, "chart" to { ChartScreen(s, a) }, "panels" to { PanelsScreen(s, a) }, "dasha" to { DashaScreen(s, a) }, "transit" to { TransitScreen(s, a) },
            "matching" to { MatchingScreen(s) }, "muhurta" to { MuhurtaScreen(s) }, "lal" to { LalKitabScreen(s, a) }, "report" to { ReportScreen(s, a) }, "method" to { Page { Markdown(MethodDocs.load("panchang")!!) } }, "settings" to { SettingsView(s) }, "root" to { WorkbenchRoot(s) }, "unlock" to { Unlock(WbState(tmp())) }))
            assertTrue(render(n, f) > 3000, n)
        dir.deleteRecursively()
    }
}
