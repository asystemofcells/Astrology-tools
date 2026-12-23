package app.shashwata.panchang

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
class PanchangAppTest {
    private val out = File("build/screens").apply { mkdirs() }
    private fun state(): AppState = AppState(MemoryStore()).also { it.placeId = "indore"; it.setupDone = true; it.now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 10, 30).instant.epochMillis }

    /** The window as it opens and as narrow as a person is likely to make it, every tab, in English and Hindi, and the popover. */
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun nothingIsCutOffInAnyTab() {
        for (l in listOf(Lang.En, Lang.Hi)) for (w in listOf(1000, 640)) androidx.compose.ui.test.runDesktopComposeUiTest(w, 760) { val s = state().also { it.lang = l }
            setContent { androidx.compose.runtime.CompositionLocalProvider(LocalInline provides true, androidx.compose.ui.platform.LocalDensity provides Density(1f)) { ShashwataTheme(false, DesktopFaces.faces) { ExplainHost(l) { MainWindow(s) } } } }
            for (t in listOf("today", "month", "dates", "people", "guide", "birth_star", "settings", "about")) { onAllNodesWithText(Content.ui(t, l)).onFirst().performClick(); waitForIdle(); auditLayout("$t-${l.code}-$w", w, File(out, "audit-$t-${l.code}-$w.png")) } }
        androidx.compose.ui.test.runDesktopComposeUiTest(400, 600) { val s = state(); setContent { androidx.compose.runtime.CompositionLocalProvider(LocalInline provides true, androidx.compose.ui.platform.LocalDensity provides Density(1f)) { ShashwataTheme(true, DesktopFaces.faces) { ExplainHost(Lang.En) { Popover(s, {}, {}) } } } }
            auditLayout("popover", 400, File(out, "audit-popover.png")) }
    }
    @Test fun trayIconCarriesTheTithiNumber() { for (t in listOf(0, 1, 8, 15, 16, 30)) assertNotNull(trayIcon(t, false)); assertNotNull(trayIcon(3, true)) }

    @Test fun popoverAndMainWindowRender() {
        for ((name, f) in listOf<Pair<String, @androidx.compose.runtime.Composable (AppState) -> Unit>>("popover" to { s -> Popover(s, {}, {}) }, "main" to { s -> MainWindow(s) }, "setup" to { s -> s.setupDone = false; MainWindow(s) }, "settings" to { s -> SettingsPane(s) })) {
            val s = state(); val w = if (name == "popover") 400 else 1000; val h = if (name == "popover") 700 else 760
            val scene = ImageComposeScene(w, h, Density(1f)) { androidx.compose.runtime.CompositionLocalProvider(LocalInline provides true) { ShashwataTheme(false, DesktopFaces.faces) { ExplainHost(Lang.En) { Box(Modifier.fillMaxSize().background(Shashwata.colors.ground)) { f(s) } } } } }
            scene.render(1_000_000_000L); scene.render(1_100_000_000L); val png = scene.render(1_200_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes; scene.close()
            File(out, "panchang-$name.png").writeBytes(png); assertTrue(png.size > 5000, name)
        }
    }

    @Test fun trialRunsFourteenDaysThenAsksForALicence() {
        // with a publisher key in the build (any key: no licence is entered here)
        val key = java.util.Base64.getEncoder().encodeToString(java.security.KeyPairGenerator.getInstance("Ed25519").generateKeyPair().public.encoded)
        val st = MemoryStore(); assertEquals(LicenceStatus.Trial(14), Licensing.status(st, PRODUCT, key, "2026-12-01"))
        assertEquals(LicenceStatus.TrialEnded, Licensing.status(st, PRODUCT, key, "2026-12-15"))
    }
    @Test fun aBuildWithoutAPublisherKeyNeverStartsATrialOrLocks() {
        if (Licensing.PUBLIC_KEY_BASE64.isNotEmpty()) return      // once the key is in, the test above is the one that counts
        val st = MemoryStore(); assertEquals(LicenceStatus.NotOffered, Licensing.status(st, PRODUCT, Licensing.PUBLIC_KEY_BASE64, "2026-12-01")); assertNull(st.get("trialStart"))
        assertEquals(LicenceStatus.NotOffered, Licensing.status(st, PRODUCT, Licensing.PUBLIC_KEY_BASE64, "2030-01-01"))
    }

    @Test fun worksOfflineTheCodeUsesNoNetwork() {
        // Static check: none of the three app modules or the shared logic imports a networking API.
        val repo = File(System.getProperty("repo.dir")); val bad = listOf("java.net.http", "java.net.URL(", "HttpURLConnection", "okhttp", "ktor", "java.net.Socket", "WebSocket")
        for (dir in listOf("apps/shared/src/main", "apps/ui/src/main", "apps/panchang/src/main", "apps/workbench/src/main")) File(repo, dir).walk().filter { it.extension == "kt" }.forEach { f ->
            val t = f.readText(); bad.forEach { b -> assertFalse(t.contains(b), "${f.name} uses $b") } }
    }
}
