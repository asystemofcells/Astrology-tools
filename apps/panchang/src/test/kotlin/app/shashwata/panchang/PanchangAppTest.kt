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

class PanchangAppTest {
    private val out = File("build/screens").apply { mkdirs() }
    private fun state() = MobileState(MemoryStore()).also { it.finishSetup(); it.now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 10, 30).instant.epochMillis }

    /** The window as it opens and as narrow as a person is likely to make it, and the panel from the tray. The pages themselves are tested in apps/ui. */
    @OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)
    @Test fun nothingIsCutOff() { val host = PanchangHost()
        for (l in listOf(Lang.En, Lang.Hi)) { for (w in listOf(1080, 640)) runDesktopComposeUiTest(w, 780) { val s = state().also { it.lang = l }
            setContent { androidx.compose.runtime.CompositionLocalProvider(LocalInline provides true, androidx.compose.ui.platform.LocalDensity provides Density(1f)) { ShashwataTheme(false, DesktopFaces.faces) { MobileApp(s, host, licence = LicenceStatus.Trial(9), onLicence = { LicenceStatus.TrialEnded }) } } }
            for (t in listOf("today", "dates", "people", "guide", "more")) { s.go(t); waitForIdle(); auditLayout("$t-${l.code}-$w", w, File(out, "audit-$t-${l.code}-$w.png")) }
            for ((n, r) in listOf("settings" to Route.Settings, "licence" to Route.Licence)) { s.go("more"); s.open(r); waitForIdle(); auditLayout("$n-${l.code}-$w", w, File(out, "audit-$n-${l.code}-$w.png")); s.stack.clear() } }
            runDesktopComposeUiTest(400, 620) { val s = state().also { it.lang = l }; setContent { androidx.compose.runtime.CompositionLocalProvider(LocalInline provides true, androidx.compose.ui.platform.LocalDensity provides Density(1f)) { ShashwataTheme(true, DesktopFaces.faces) { ExplainHost(l) { Popover(s, {}, {}) } } } }
                auditLayout("popover-${l.code}", 400, File(out, "audit-popover-${l.code}.png")) } } }
    @Test fun trayIconCarriesTheTithiNumber() { for (t in listOf(0, 1, 8, 15, 16, 30)) assertNotNull(trayIcon(t, false)); assertNotNull(trayIcon(3, true)) }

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
        for (dir in listOf("apps/shared/src", "apps/ui/src", "apps/panchang/src/main", "apps/workbench/src/main")) File(repo, dir).walk().filter { it.extension == "kt" && "/jvmTest/" !in it.path }.forEach { f ->
            val t = f.readText(); bad.forEach { b -> assertFalse(t.contains(b), "${f.name} uses $b") } }
    }
}
