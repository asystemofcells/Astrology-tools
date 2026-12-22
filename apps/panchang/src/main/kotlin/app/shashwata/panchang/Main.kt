package app.shashwata.panchang

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import app.shashwata.engine.AstroTime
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

/** All state of the app. Stored in one small JSON file in the person's own home folder; nothing is sent anywhere. */
class AppState(val store: KeyValueStore) {
    val settings = Settings(store); val people = People(store); val ticks = Checklists(store)
    var lang by mutableStateOf(settings.lang); var placeId by mutableStateOf(settings.placeId); var theme by mutableStateOf(settings.theme)
    var setupDone by mutableStateOf(settings.setupDone); var remind by mutableStateOf(settings.remindObservances); var hour by mutableStateOf(settings.reminderHour)
    var now by mutableStateOf(System.currentTimeMillis()); var peopleVersion by mutableStateOf(0)
    val city get() = Content.city(placeId)
    val almanac by derivedStateOf { Almanac(city.place(lang), lang) }
    fun today() = todayIn(city.place(), now)
    fun todayIso() = today().let { Civil2.iso(it) }
    fun licence(): LicenceStatus = Licensing.status(store, PRODUCT, Licensing.PUBLIC_KEY_BASE64, todayIso())
}
/** The app's own icon, for the window and the task bar. */
val appIcon: BitmapPainter by lazy { BitmapPainter(javax.imageio.ImageIO.read(AppState::class.java.getResource("/icon.png")).toComposeImageBitmap()) }
object Civil2 { fun iso(t: Triple<Int, Int, Int>) = app.shashwata.engine.Civil.isoDate(t.first, t.second, t.third) }

/** A small round icon carrying the tithi number, drawn in code so no image file is needed. Dot below = Krishna paksha; no number until the day is worked out. */
fun trayIcon(tithi: Int, dark: Boolean): BitmapPainter {
    val img = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB); val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = if (dark) Color(0xE3AE45) else Color(0x9A5B00); g.fillOval(2, 2, 60, 60)
    g.color = if (dark) Color(0x12151D) else Color(0xF2F3EF); g.font = java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD, 34)
    val n = if (tithi > 15) tithi - 15 else tithi; val s = if (n == 0) "" else n.toString(); val w = g.fontMetrics.stringWidth(s)
    g.drawString(s, 32 - w / 2, 44); if (tithi > 15) g.fillOval(29, 50, 6, 6); g.dispose()
    return BitmapPainter(img.toComposeImageBitmap())
}

fun main() {
    val dir = File(System.getProperty("user.home"), ".shashwata-panchang")
    val state = AppState(FileStore(File(dir, "settings.json")))
    application { PanchangApp(state, ::exitApplication) }
}

@Composable
fun ApplicationScope.PanchangApp(state: AppState, quit: () -> Unit) {
    var popover by remember { mutableStateOf(false) }; var main by remember { mutableStateOf(true) }
    val trayState = rememberTrayState(); val lang = state.lang; val dark = isDark(state.theme)
    // clock: once a minute
    LaunchedEffect(Unit) { while (true) { state.now = System.currentTimeMillis(); delay(30_000) } }
    val today = state.today(); val alm = state.almanac; val p = computed(today, state.placeId) { alm.day(today.first, today.second, today.third) }
    // reminders: each planned notification is shown once, at its time, through the system's own notification area
    LaunchedEffect(state.placeId, state.lang, state.peopleVersion, state.hour, state.remind) {
        val runner = ReminderRunner(state.store)
        while (true) {
            val now = System.currentTimeMillis()
            val plan = withContext(Calc.lane) { runner.plan(state.almanac, state.people.all(), state.lang, state.hour, state.today(), now, observances = state.remind) }
            runner.due(plan, now).forEach { trayState.sendNotification(Notification(it.title, it.body)) }
            delay(60_000)
        }
    }
    val tip = p?.let { Content.tithi(it.tithi.num, lang) + " · " + Content.nakshatra(it.nakshatra.idx, lang) } ?: "Panchang"
    var login by remember { mutableStateOf(launchOn()) }
    // Some Linux desktops have no system tray. Then the app is just a window and closing it quits.
    if (isTraySupported) Tray(icon = trayIcon(p?.tithi?.num ?: 0, dark), state = trayState, tooltip = tip, onAction = { popover = !popover },
        menu = { Item(tip, enabled = false) {}; Separator(); Item(ui2(lang, "open")) { main = true }; Item(ui2(lang, "today")) { popover = true }
            CheckboxItem(ui2(lang, "launch_login"), checked = login) { on -> setLaunch(on); login = launchOn() }
            Separator(); Item(ui2(lang, "quit"), onClick = quit) })
    if (popover) Window(onCloseRequest = { popover = false }, title = Content.ui("today", lang), icon = appIcon, undecorated = true, alwaysOnTop = true, resizable = false,
        state = rememberWindowState(size = DpSize(400.dp, 600.dp), position = WindowPosition.Aligned(Alignment.TopEnd))) {
        ShashwataTheme(dark, DesktopFaces.faces) { ExplainHost(lang) { Popover(state, { main = true; popover = false }) { popover = false } } } }
    if (main) Window(onCloseRequest = { if (isTraySupported) main = false else quit() }, title = "Panchang", icon = appIcon, state = rememberWindowState(size = DpSize(1000.dp, 760.dp))) {
        ShashwataTheme(dark, DesktopFaces.faces) { ExplainHost(lang) { MainWindow(state) } } }
}

fun launchOn() = LaunchAtLogin.isOn(LaunchAtLogin.Os.current(), File(System.getProperty("user.home")), APP_ID)
fun ui2(lang: Lang, key: String) = Content.ui(key, lang)
fun setLaunch(on: Boolean) {
    val os = LaunchAtLogin.Os.current(); val exec = System.getProperty("jpackage.app-path") ?: ProcessHandle.current().info().command().orElse("panchang")
    LaunchAtLogin.set(os, File(System.getProperty("user.home")), APP_ID, "Panchang", exec, on)
}
