package app.shashwata.workbench

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import app.shashwata.engine.AstroTime
import app.shashwata.shared.*
import app.shashwata.ui.*
import kotlinx.coroutines.delay
import java.io.File

const val PRODUCT = "workbench"
val appIcon: BitmapPainter by lazy { BitmapPainter(javax.imageio.ImageIO.read(DesktopHost::class.java.getResource("/icon.png")).toComposeImageBitmap()) }

/** A computer writes the PDF itself, with its own text shaping, so it needs no printer. */
class WorkbenchHost : DesktopHost() { override val savePdf: (Report.Doc, ChartLayout.Style, (String?) -> Unit) -> Unit = { doc, style, done -> val f = ask(doc.title.replace(Regex("[^\\p{L}\\p{N}]+"), "-") + ".pdf"); if (f == null) done(null) else { PdfReport.write(doc, f, style); done(f.path) } } }

fun state(dir: File) = WbState(FolderDisk(dir), FileStore(File(dir, "settings.json")), DesktopHost.systemLang())

fun main(args: Array<String>) {
    val dir = DesktopHost.home(".shashwata-workbench"); if ("--self-test" in args) return selfTest(args.lastOrNull { it.endsWith(".pdf") })
    val one = OneCopy(dir); if (!one.first()) return
    val s = state(dir); val host = WorkbenchHost()
    application { WorkbenchWindow(s, host, one::wanted) { one.release(); exitApplication() } }
}
/** Used by the packaging check: makes a chart, its tables and a report inside the packaged app itself, and ends. */
private fun selfTest(pdf: String?) { val c = ChartRecord("1", "Example", 1990, 5, 17, 6, 30, 0, "Indore", 22.7196, 75.8577, "Asia/Kolkata"); val w = WorkbenchSettings(); val now = AstroTime.fromEpochMillis(System.currentTimeMillis())
    val doc = Report.build(c, c.panels(w, Lang.Hi), Lang.Hi, Report.SECTIONS, now, "", w.line(Lang.Hi)); val f = pdf?.let { File(it) } ?: File.createTempFile("self", ".pdf"); PdfReport.write(doc, f); val d = MemoryDisk(); EncryptedVault(d, "v", "self test 1").put(c)
    check(EncryptedVault(d, "v", "self test 1").list().size == 1); println("SELF-TEST OK ${doc.sections.size} sections, PDF ${f.length()} bytes, version $VERSION") }

@Composable fun ApplicationScope.WorkbenchWindow(s: WbState, host: Host, wanted: () -> Boolean, quit: () -> Unit) { val lang = s.lang; var front by remember { mutableStateOf(0) }; val on = s.vault != null
    fun u(k: String) = Content.ui(k, lang)
    var licence by remember { mutableStateOf(Licensing.status(s.store, PRODUCT, Licensing.PUBLIC_KEY_BASE64, isoNow(java.util.TimeZone.getDefault().id))) }; val enter: (String) -> LicenceStatus = { Licensing.enter(s.store, it, PRODUCT, Licensing.PUBLIC_KEY_BASE64, isoNow(java.util.TimeZone.getDefault().id)).also { r -> licence = r } }
    LaunchedEffect(Unit) { while (true) { s.now = System.currentTimeMillis(); if (on && s.now - s.used > 15 * 60_000) s.lock(); delay(20_000) } }
    LaunchedEffect(Unit) { while (true) { if (wanted()) front++; delay(700) } }
    Window(onCloseRequest = quit, title = "Jyotish Workbench", icon = appIcon, state = rememberWindowState(size = DpSize(1320.dp, 880.dp)), onPreviewKeyEvent = { s.used = System.currentTimeMillis(); false }, onKeyEvent = { e -> if (e.type == KeyEventType.KeyDown && e.key == Key.Escape && on && s.canGoBack) { s.back(); true } else false }) {
        LaunchedEffect(front) { if (front > 0) { window.extendedState = java.awt.Frame.NORMAL; window.toFront(); window.requestFocus() } }
        DisposableEffect(Unit) { val l = java.awt.event.AWTEventListener { s.used = System.currentTimeMillis() }; java.awt.Toolkit.getDefaultToolkit().addAWTEventListener(l, java.awt.AWTEvent.MOUSE_EVENT_MASK or java.awt.AWTEvent.MOUSE_WHEEL_EVENT_MASK); onDispose { java.awt.Toolkit.getDefaultToolkit().removeAWTEventListener(l) } }
        MenuBar { Menu(u("menu_file")) { Item(u("new_client"), shortcut = cmd(Key.N), enabled = on) { s.go("charts"); s.page = "new" }; Item(u("find_client"), shortcut = cmd(Key.K), enabled = on) { s.go("charts") }; Item(u("report"), shortcut = cmd(Key.P), enabled = on && s.selected != null) { s.go("report") }; Item(u("lock"), shortcut = cmd(Key.L), enabled = on) { s.lock() }; Separator(); Item(u("quit"), shortcut = cmd(Key.Q), onClick = quit) }
            Menu(u("menu_view")) { listOf("charts" to "clients", "reading" to "reading", "dasha" to "dasha", "matching" to "matching", "muhurta" to "muhurta", "report" to "report", "more" to "more").forEachIndexed { i, (t, w) -> Item(u(w), shortcut = cmd(Key(java.awt.event.KeyEvent.VK_1 + i)), enabled = on) { s.go(t) } }; Separator(); Item(u("settings"), shortcut = cmd(Key.Comma), enabled = on) { s.go("more"); s.page = "settings" } }
            Menu(u("menu_help")) { Item(u("contact")) { if (!host.open(Whatsapp.url("Jyotish Workbench")) && on) { s.go("more"); s.page = "about" } }; Item(u("about"), enabled = on) { s.go("more"); s.page = "about" } } }
        CompositionLocalProvider(LocalClock24 provides DesktopHost.clock24) { ShashwataTheme(isDark(s.theme), DesktopFaces.faces) { WorkbenchApp(s, host, licence = licence, onLicence = enter) } } }
}
private fun cmd(k: Key) = if (System.getProperty("os.name").startsWith("Mac")) KeyShortcut(k, meta = true) else KeyShortcut(k, ctrl = true)
