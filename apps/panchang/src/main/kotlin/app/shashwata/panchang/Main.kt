package app.shashwata.panchang

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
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
import java.awt.Color
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File

const val PRODUCT = "panchang"
const val APP_ID = "app.shashwata.panchang"

/** All state of the app. Stored in one small JSON file in the person's own home folder; nothing is sent anywhere. */
class AppState(val store: KeyValueStore) {
    val settings = Settings(store); val people = People(store); val ticks = Checklists(store)
    var lang by mutableStateOf(settings.lang); var placeId by mutableStateOf(settings.placeId); var dark by mutableStateOf(settings.dark)
    var now by mutableStateOf(System.currentTimeMillis()); var peopleVersion by mutableStateOf(0)
    val city get() = Content.cities.firstOrNull { it.id == placeId } ?: Content.cities.first()
    val almanac get() = Almanac(city.place(), lang)
    fun today() = todayIn(city.place(), now)
    fun todayIso() = today().let { Civil2.iso(it) }
    fun licence(): LicenceStatus = Licensing.status(store, PRODUCT, Licensing.PUBLIC_KEY_BASE64, todayIso())
}
object Civil2 { fun iso(t: Triple<Int, Int, Int>) = app.shashwata.engine.Civil.isoDate(t.first, t.second, t.third) }

/** A small round icon carrying the tithi number, drawn in code so no image file is needed. Dot below = Krishna paksha. */
fun trayIcon(tithi: Int, dark: Boolean): BitmapPainter {
    val img = BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB); val g = img.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
    g.color = if (dark) Color(0xE3AE45) else Color(0x9A5B00); g.fillOval(2, 2, 60, 60)
    g.color = if (dark) Color(0x12151D) else Color(0xF2F3EF); g.font = java.awt.Font(java.awt.Font.SERIF, java.awt.Font.BOLD, 34)
    val n = if (tithi > 15) tithi - 15 else tithi; val s = n.toString(); val w = g.fontMetrics.stringWidth(s)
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
    val trayState = rememberTrayState(); val lang = state.lang
    // clock: once a minute
    LaunchedEffect(Unit) { while (true) { state.now = System.currentTimeMillis(); delay(30_000) } }
    val (y, m, d) = state.today(); val p = remember(y, m, d, state.placeId) { state.almanac.day(y, m, d) }
    // reminders: each planned notification is shown once, at its time, through the system's own notification area
    LaunchedEffect(state.placeId, state.lang, state.peopleVersion, state.settings.reminderHour) {
        val runner = ReminderRunner(state.store)
        while (true) {
            val now = System.currentTimeMillis()
            val plan = runner.plan(state.almanac, state.people.all(), state.lang, state.settings.reminderHour, state.today(), now)
            runner.due(plan, now).forEach { trayState.sendNotification(Notification(it.title, it.body)) }
            delay(60_000)
        }
    }
    val tip = Content.tithi(p.tithi.num, lang) + " · " + Content.nakshatra(p.nakshatra.idx, lang)
    // Some Linux desktops have no system tray. Then the app is just a window and closing it quits.
    if (isTraySupported) Tray(icon = trayIcon(p.tithi.num, state.dark), state = trayState, tooltip = tip, onAction = { popover = !popover },
        menu = { Item(tip, enabled = false) {}; Separator(); Item(ui2(lang, "open")) { main = true }; Item(ui2(lang, "today")) { popover = true }
            CheckboxItem(ui2(lang, "launch_login"), checked = LaunchAtLogin.isOn(LaunchAtLogin.Os.current(), File(System.getProperty("user.home")), APP_ID)) { on -> setLaunch(on) }
            Separator(); Item(ui2(lang, "quit"), onClick = quit) })
    if (popover) Window(onCloseRequest = { popover = false }, title = Content.ui("today", lang), undecorated = true, alwaysOnTop = true, resizable = false,
        state = rememberWindowState(size = DpSize(400.dp, 600.dp), position = WindowPosition.Aligned(Alignment.TopEnd))) {
        ShashwataTheme(state.dark) { ExplainHost(lang) { Popover(state, { main = true; popover = false }) { popover = false } } } }
    if (main) Window(onCloseRequest = { if (isTraySupported) main = false else quit() }, title = "Panchang", state = rememberWindowState(size = DpSize(1000.dp, 760.dp))) {
        ShashwataTheme(state.dark) { ExplainHost(lang) { MainWindow(state) } } }
}

fun ui2(lang: Lang, key: String) = Content.ui(key, lang)
fun setLaunch(on: Boolean) {
    val os = LaunchAtLogin.Os.current(); val exec = System.getProperty("jpackage.app-path") ?: ProcessHandle.current().info().command().orElse("panchang")
    LaunchAtLogin.set(os, File(System.getProperty("user.home")), APP_ID, "Panchang", exec, on)
}
