package app.shashwata.panchang

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import app.shashwata.shared.*
import app.shashwata.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File

const val PRODUCT = "panchang"
const val APP_ID = "app.shashwata.panchang"

/** The app's own icon, for the window and the task bar. */
val appIcon: BitmapPainter by lazy { BitmapPainter(javax.imageio.ImageIO.read(DesktopHost::class.java.getResource("/icon.png")).toComposeImageBitmap()) }

/** A small round icon carrying the tithi number, drawn in code so no image file is needed. Dot below = Krishna paksha; no number until the day is worked out. */
fun trayIcon(tithi: Int, dark: Boolean): BitmapPainter {
    val img = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB); val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = if (dark) Color(0xF2A33A) else Color(0xB5420E); g.fillOval(2, 2, 60, 60)
    g.color = if (dark) Color(0x1A0F0C) else Color.WHITE; g.font = java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD, 34)
    val n = if (tithi > 15) tithi - 15 else tithi; val s = if (n == 0) "" else n.toString(); val w = g.fontMetrics.stringWidth(s)
    g.drawString(s, 32 - w / 2, 44); if (tithi > 15) g.fillOval(29, 50, 6, 6); g.dispose()
    return BitmapPainter(img.toComposeImageBitmap())
}

/** The computer's side of the shared screens. [planned] counts up when something about the reminders changes. */
class PanchangHost : DesktopHost() { var planned by mutableStateOf(0)
    override val canRemind get() = isTraySupported
    override fun replan() { planned++ }
    @Composable override fun ExtraSettings() { var login by remember { mutableStateOf(launchOn()) }; SwitchRow(ui("launch_login"), login, { setLaunch(it); login = launchOn() }) } }

fun main(args: Array<String>) {
    val dir = DesktopHost.home(".shashwata-panchang")
    if ("--self-test" in args) return selfTest()
    val one = OneCopy(dir); if (!one.first()) return            // another copy is running, hidden in the tray perhaps: it shows its window
    val state = MobileState(FileStore(File(dir, "settings.json")), DesktopHost.systemLang()); val host = PanchangHost()
    application { PanchangApp(state, host, one::wanted) { one.release(); exitApplication() } }
}
/** Used by the packaging check: works out a day and a year inside the packaged app itself, writes one line, and ends. */
private fun selfTest() { val s = MobileState(MemoryStore()); val alm = Almanac(s.city.place(), Lang.En); val v = DayView(alm, Triple(2026, 12, 24), null); println("SELF-TEST OK ${Content.tithi(v.day.tithi.num, Lang.En)} ${alm.entries(2027, 1, 1, 364).size} dates, version $VERSION") }

@Composable
fun ApplicationScope.PanchangApp(s: MobileState, host: PanchangHost, wanted: () -> Boolean, quit: () -> Unit) {
    var popover by remember { mutableStateOf(false) }; var main by remember { mutableStateOf(true) }; var front by remember { mutableStateOf(0) }
    val trayState = rememberTrayState(); val lang = s.lang; val dark = isDark(s.theme)
    LaunchedEffect(Unit) { while (true) { s.now = System.currentTimeMillis(); delay(30_000) } }
    LaunchedEffect(Unit) { while (true) { if (wanted()) { main = true; front++ }; delay(700) } }
    val today = s.today(); val tithi = computed(s.placeId, s.now / 300_000) { Almanac(s.city.place(lang), lang).tithiAt(app.shashwata.engine.AstroTime.fromEpochMillis(s.now)).num }
    // reminders: planned once a day and after a change, then each is shown once, at its time, through the system's own notification area
    val plan = computed(today, s.placeId, lang, s.choice, s.family, host.planned, s.setupDone) { if (!s.setupDone) emptyList() else Reminders.plan(Almanac(s.city.place(lang), lang), s.family, s.choice, today, 2, DesktopHost.clock24) }
    LaunchedEffect(plan) { val runner = ReminderRunner(s.store); while (plan != null) { withContext(Calc.lane) { runner.due(plan, System.currentTimeMillis()) }.forEach { trayState.sendNotification(Notification(it.title, it.body)) }; delay(30_000) } }
    val tip = tithi?.let { Content.tithi(it, lang) } ?: "Panchang"
    fun u(k: String) = Content.ui(k, lang)
    var licence by remember { mutableStateOf(Licensing.status(s.store, PRODUCT, Licensing.PUBLIC_KEY_BASE64, isoOf(today))) }; val enter: (String) -> LicenceStatus = { Licensing.enter(s.store, it, PRODUCT, Licensing.PUBLIC_KEY_BASE64, isoOf(s.today())).also { licence = it } }
    // Some Linux desktops have no system tray. Then the app is just a window and closing it quits.
    if (isTraySupported) Tray(icon = trayIcon(tithi ?: 0, dark), state = trayState, tooltip = tip, onAction = { popover = !popover },
        menu = { Item(tip, enabled = false) {}; Separator(); Item(u("open")) { main = true; front++ }; Item(u("today")) { popover = true }; Separator(); Item(u("quit"), onClick = quit) })
    if (popover) Window(onCloseRequest = { popover = false }, title = u("today"), icon = appIcon, undecorated = true, alwaysOnTop = true, resizable = false,
        state = rememberWindowState(size = DpSize(400.dp, 620.dp), position = WindowPosition.Aligned(Alignment.TopEnd))) {
        CompositionLocalProvider(LocalClock24 provides DesktopHost.clock24) { ShashwataTheme(dark, DesktopFaces.faces) { ExplainHost(lang) { Popover(s, { main = true; front++; popover = false }) { popover = false } } } } }
    if (main) Window(onCloseRequest = { if (isTraySupported) main = false else quit() }, title = "Panchang", icon = appIcon, state = rememberWindowState(size = DpSize(1080.dp, 780.dp)), onPreviewKeyEvent = { false }, onKeyEvent = { keys(s, it) }) {
        LaunchedEffect(front) { if (front > 0) { window.isVisible = true; window.extendedState = java.awt.Frame.NORMAL; window.toFront(); window.requestFocus() } }
        MenuBar { Menu(u("menu_view")) { listOf("today", "dates", "people", "guide", "more").forEachIndexed { i, t -> Item(u(if (t == "people") "people_tab" else t), shortcut = commandKey(Key(java.awt.event.KeyEvent.VK_1 + i)), enabled = s.setupDone) { if (s.tab != t || s.stack.isNotEmpty()) s.go(t) } }; Separator(); Item(u("settings"), shortcut = commandKey(Key.Comma), enabled = s.setupDone) { s.stack.clear(); s.open(Route.Settings) }; Item(u("quit"), shortcut = commandKey(Key.Q), onClick = quit) }
            Menu(u("menu_help")) { Item(u("guide"), enabled = s.setupDone) { s.stack.clear(); s.tab = "guide" }; Item(u("contact")) { if (!host.open(Whatsapp.url())) { s.stack.clear(); if (s.setupDone) s.open(Route.About) } }; Item(u("about"), enabled = s.setupDone) { s.stack.clear(); s.open(Route.About) } } }
        CompositionLocalProvider(LocalClock24 provides DesktopHost.clock24) { ShashwataTheme(dark, DesktopFaces.faces) { MobileApp(s, host, licence = licence, onLicence = enter) } } }
}
/** Ctrl on Windows and Linux, Cmd on a Mac. */
fun commandKey(k: Key) = if (System.getProperty("os.name").startsWith("Mac")) KeyShortcut(k, meta = true) else KeyShortcut(k, ctrl = true)
/** Left and right go a day back and on; Escape goes back. Only keys that no field on the page has used arrive here. */
private fun keys(s: MobileState, e: KeyEvent): Boolean { if (e.type != KeyEventType.KeyDown || !s.setupDone) return false
    return when (e.key) { Key.Escape -> if (s.canGoBack) { s.back(); true } else false
        Key.DirectionLeft, Key.DirectionRight -> if (s.tab == "today" && s.stack.isEmpty()) { s.date = plusDays(s.date ?: s.today(), if (e.key == Key.DirectionLeft) -1 else 1).takeIf { it != s.today() }; true } else false; else -> false } }

fun launchOn() = LaunchAtLogin.isOn(LaunchAtLogin.Os.current(), File(System.getProperty("user.home")), APP_ID)
fun setLaunch(on: Boolean) {
    val os = LaunchAtLogin.Os.current(); val exec = System.getProperty("jpackage.app-path") ?: ProcessHandle.current().info().command().orElse("panchang")
    LaunchAtLogin.set(os, File(System.getProperty("user.home")), APP_ID, "Panchang", exec, on)
}
