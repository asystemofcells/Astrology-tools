package app.shashwata.workbench

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*
import app.shashwata.shared.*
import app.shashwata.ui.*
import java.io.File

const val PRODUCT = "workbench"
const val VERSION = "1.0.0"
val appIcon: BitmapPainter by lazy { BitmapPainter(javax.imageio.ImageIO.read(WbState::class.java.getResource("/icon.png")).toComposeImageBitmap()) }

/** All state of the Workbench. Charts are in an encrypted file; settings and licence in a small JSON file. Nothing is sent anywhere. */
class WbState(val dir: File) {
    val store = FileStore(File(dir, "settings.json")); val settings = Settings(store)
    val vaultFile = File(dir, "charts.shv")
    var vault by mutableStateOf<EncryptedVault?>(null)
    var charts by mutableStateOf<List<ChartRecord>>(emptyList())
    var lang by mutableStateOf(settings.lang); var theme by mutableStateOf(settings.theme)
    var wb by mutableStateOf(WorkbenchSettings.from(settings)); var style by mutableStateOf(settings.chartStyle)
    var selected by mutableStateOf<ChartRecord?>(null)
    val vaultExists get() = vaultFile.exists()
    fun unlock(pass: CharArray): String? = try { val v = EncryptedVault(vaultFile, pass); v.unlock(); vault = v; charts = v.list(); null } catch (e: EncryptedVault.WrongPassphrase) { e.message }
    fun save(c: ChartRecord) { vault?.put(c); charts = vault!!.list() }
    fun delete(id: String) { vault?.delete(id); charts = vault!!.list(); if (selected?.id == id) selected = null }
    fun apply(w: WorkbenchSettings) { wb = w; settings.ayanamsa = w.ayanamsa; settings.trueNode = w.trueNode; settings.houseSystem = w.houseSystem }
    fun todayIso(): String { val t = java.time.LocalDate.now(); return "%04d-%02d-%02d".fmt(t.year, t.monthValue, t.dayOfMonth) }
    fun licence() = Licensing.status(store, PRODUCT, Licensing.PUBLIC_KEY_BASE64, todayIso())
}

fun main() {
    val state = WbState(File(System.getProperty("user.home"), ".shashwata-workbench"))
    application { Window(onCloseRequest = ::exitApplication, title = "Jyotish Workbench", icon = appIcon, state = rememberWindowState(size = DpSize(1280.dp, 860.dp))) {
        ShashwataTheme(isDark(state.theme), DesktopFaces.faces) { ExplainHost(state.lang, onMethod = { id -> MethodRequest.open(id) }) { WorkbenchRoot(state) } } } }
}

/** "Method" in an explanation dialog jumps to the matching method page. */
object MethodRequest { var current by mutableStateOf<String?>(null); fun open(termOrSlug: String) { current = termOrSlug } }
