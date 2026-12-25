package app.shashwata.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import app.shashwata.audit.auditLayout
import app.shashwata.engine.LocalTime
import app.shashwata.shared.*
import java.io.File
import kotlin.test.*

/** The whole Workbench on a phone, a tablet and a computer window, from the first password to a printed report. */
@OptIn(ExperimentalTestApi::class, kotlin.io.encoding.ExperimentalEncodingApi::class)
class WorkbenchAppTest {
    private val out = File("build/screens").apply { mkdirs() }; private val now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 10, 30).instant.epochMillis
    private val a = ChartRecord("1", "Example A", 1990, 5, 17, 6, 30, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata"); private val b = ChartRecord("2", "Example B", 1992, 8, 3, 14, 0, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata", time = "about", give = 15); private val c = ChartRecord("3", "Example C", 1975, 1, 9, 12, 0, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata", time = "unknown")
    private fun app(w: Int, h: Int, lang: Lang = Lang.En, dark: Boolean = false, open: Boolean = true, disk: Disk = MemoryDisk(), test: DesktopComposeUiTest.(WbState, TestHost) -> Unit) = runDesktopComposeUiTest(w, h) {
        val s = WbState(disk, MemoryStore(), lang).also { it.now = now; if (open) { it.unlock("long enough"); it.save(listOf(a, b, c)) } }; val host = TestHost()
        setContent { CompositionLocalProvider(LocalDensity provides Density(1f), LocalInline provides true, LocalClock24 provides true) { ShashwataTheme(dark, DesktopFaces.faces) { WorkbenchApp(s, host) } } }; test(s, host) }
    private fun DesktopComposeUiTest.press(t: String) { onAllNodes(hasText(t) and hasClickAction()).onFirst().let { runCatching { it.performScrollTo() }; it.performClick() }; waitForIdle() }
    private fun DesktopComposeUiTest.type(label: String, v: String) { onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(v); waitForIdle() }

    @Test fun everyPageOnEverySizeOfScreen() { val bad = ArrayList<String>(); val tabs = listOf("clients", "reading", "dasha", "matching", "more")
        for (l in listOf(Lang.En, Lang.Hi)) for ((w, h) in listOf(360 to 760, 820 to 1100, 1320 to 860)) app(w, h, l) { s, _ -> val words = tabs.map { Content.ui(it, l) }
            fun look(n: String) { waitForIdle(); try { auditLayout("$n-${l.code}-$w", w, File(out, "wb-$n-${l.code}-$w.png")) { w < 760 && it.box.top >= h - 70 && it.text in words } } catch (e: AssertionError) { bad += e.message ?: "" } }
            look("clients"); s.go("charts"); s.page = "new"; look("new"); s.open(a); look("reading"); s.second = "transit"; look("transit"); s.go("dasha"); look("dasha"); s.groom = "1"; s.bride = "2"; s.go("matching"); look("matching"); s.go("more"); look("more")
            for (p in listOf("strength", "kp", "lal", "settings", "about", "report", "muhurta", "greetings")) { s.go("more"); s.page = p; look(p) }
            s.open(b); look("about-time"); s.open(c); look("no-time"); s.go("dasha"); look("no-time-dasha") }
        assertTrue(bad.isEmpty(), "${bad.size}\n" + bad.joinToString("\n\n")) }
    @Test fun fromTheFirstPasswordToAReport() { val disk = MemoryDisk(); app(360, 760, open = false, disk = disk) { s, host ->
        auditLayout("wb-first", 360, File(out, "wb-first.png")); type("Password", "short"); type("Password again", "short"); press("Create"); onNodeWithText("Use at least 8 characters.").assertExists()
        type("Password", "long enough"); type("Password again", "long enoguh"); press("Create"); onNodeWithText("The two passwords are not the same.").assertExists(); assertNull(s.vault); type("Password again", "long enough"); press("Create"); assertNotNull(s.vault)
        press("New client"); type("Name", "Ananya"); type("Day", "17"); type("Month", "5"); type("Year", "1990"); press("Save and open"); onNodeWithText("Please say how sure the time is.").assertExists(); press("Exact"); type("Hour (0 to 23)", "6"); type("Minute", "30"); press("Save and open")
        assertEquals("Ananya", s.selected?.name); assertEquals("reading", s.tab); s.go("more"); waitForIdle(); press("Report"); press("Print or save as PDF"); val h = host.printed.single(); assertTrue(h.contains("Ananya") && h.contains("<svg")); File(out, "report.html").writeText(h) }
        val again = WbState(disk, MemoryStore()); assertFalse(again.unlock("wrong one")); assertTrue(again.unlock("long enough")); assertEquals(1, again.charts.size) }
    @Test fun aBackupOpensOnANewDevice() { var file = ByteArray(0); app(1000, 800) { s, host -> press("Back up now"); file = host.saved.values.single(); assertTrue(EncryptedVault.isBackup(file)); assertTrue(s.backupAt > 0) }
        app(360, 760, open = false) { s, host -> host.toPick = "b" to file; press("Restore a backup"); type("Password", "wrong one"); press("Unlock"); onNodeWithText("Wrong password, or the file is damaged.").assertExists(); type("Password", "long enough"); press("Unlock"); assertEquals(3, s.charts.size) } }
    @Test fun theAstrologerIsOneTapAwayUnderAbout() = app(360, 760) { s, host -> s.go("more"); s.page = "about"; waitForIdle(); press("Contact an astrologer"); assertTrue(host.opened.single().startsWith("https://wa.me/919301034842?text=Via%20the%20app")); onNodeWithText("+91 93010 34842").assertExists() }
    @Test fun goodDaysAreFoundWithTheirReasons() = app(1000, 900) { s, _ -> s.open(a); s.go("muhurta"); waitForIdle(); press("Find days"); waitForIdle(); auditLayout("wb-find", 1000, File(out, "wb-find.png")) }
    /** A file that will not open: the copy beside it, a backup or a new beginning, and never a lost file. */
    @Test fun aDamagedFileIsNotTheEnd() { val disk = MemoryDisk(); EncryptedVault(disk, "charts.shv", "long enough").also { it.put(a); it.put(b) }; val whole = disk.read("charts.shv")!!; val broken = whole.copyOf().also { it[60] = (it[60] + 1).toByte() }; disk.write("charts.shv", broken); assertEquals(1, EncryptedVault(disk, "charts.shv.bak", "long enough").list().size)
        app(360, 760, open = false, disk = disk) { s, _ -> type("Password", "long enough"); press("Unlock"); onNodeWithText("Wrong password, or the file is damaged.").assertExists(); press("I can't open my charts"); press("Save a copy of the old file elsewhere"); onNodeWithText("Saved: workbench-old-file.shv").assertExists(); auditLayout("wb-stuck", 360, File(out, "wb-stuck.png")); press("Open the copy from before the last change"); onNodeWithText("Start with an empty library").assertDoesNotExist(); type("Password", "no such one"); press("Open the earlier copy"); assertNull(s.vault); assertContentEquals(broken, disk.read("charts.shv"))
            type("Password", "long enough"); press("Open the earlier copy"); assertEquals(listOf("Example A"), s.charts.map { it.name }); assertTrue(disk.files.keys.any { it.startsWith("charts.shv.kept-") && disk.read(it)!!.contentEquals(broken) }) }
        val again = MemoryDisk().also { it.write("charts.shv", broken) }; app(360, 760, open = false, disk = again) { s, host -> press("I can't open my charts"); onNodeWithText("Open the copy from before the last change").assertDoesNotExist(); host.toPick = "b" to whole; press("Restore a backup"); type("Password", "long enough"); press("Unlock"); assertEquals(2, s.charts.size); assertTrue(again.files.keys.any { it.startsWith("charts.shv.kept-") }) }
        val last = MemoryDisk().also { it.write("charts.shv", broken) }; app(360, 760, open = false, disk = last) { s, _ -> press("I can't open my charts"); press("Start with an empty library"); onAllNodes(hasText("Start with an empty library") and hasClickAction()).onLast().performClick(); waitForIdle(); type("Password", "a new password"); type("Password again", "a new password"); press("Create"); assertNotNull(s.vault); assertTrue(last.files.keys.any { it.startsWith("charts.shv.kept-") }) } }
    /** Cards by name for many clients: questions are not clients, a name stands once, and the page knows whose turn is next. */
    @Test fun aCardForEachClient() = app(360, 760) { s, host -> s.save(a.copy(id = "q", name = "Prashna 25 Dec 14:05", group = "Prashna")); s.save(a.copy(id = "twin")); assertEquals(listOf("Example A", "Example B", "Example C"), s.people().map { it.name }); s.go("more"); s.page = "greetings"; waitForIdle()
        press("Choose a client"); onNodeWithText("Prashna 25 Dec 14:05").assertDoesNotExist(); press("Example A"); press("Share"); assertTrue("Dear Example A," in host.withPictures.last(), host.withPictures.last()); press("Next: Example B"); press("Share"); assertTrue("Dear Example B," in host.withPictures.last()); assertEquals(2, host.pictures.size)
        assertTrue(s.store.get("greet.done")!!.let { "Example" !in it }, "names stay in the locked file") }
    @Test fun theLetterheadIsOnTheReport() = app(1000, 900) { s, host -> s.me = Sender("Meera Joshi", "Jyotishi, Pune", "+91 90000 00000", "14 Temple Street"); GreetingBook(s.store).photo = kotlin.io.encoding.Base64.encode(host.png(androidx.compose.ui.graphics.ImageBitmap(320, 320))); s.open(a); s.go("report"); waitForIdle(); press("Print or save as PDF"); val h = host.printed.single(); for (w in listOf("class=\"from\"", "Meera Joshi", "Jyotishi, Pune", "14 Temple Street", "data:image/png;base64,")) assertTrue(w in h, w); File(out, "letterhead.html").writeText(h) }
}
