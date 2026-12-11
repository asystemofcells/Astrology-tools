package app.shashwata.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import app.shashwata.engine.*
import app.shashwata.shared.*
import app.shashwata.shared.ChartLayout.Style
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.test.*

/** Renders each screen off-screen (no display needed) in every language and checks it draws something. PNGs go to build/screens for a person to look at. */
@OptIn(ExperimentalComposeUiApi::class)
class RenderTest {
    private val out = File("build/screens").apply { mkdirs() }
    private val indore = Content.cities.first { it.id == "indore" }
    private val now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 10, 30).instant.epochMillis

    private fun render(name: String, w: Int = 900, h: Int = 800, dark: Boolean = false, lang: Lang = Lang.En, content: @Composable () -> Unit): Int {
        val scene = ImageComposeScene(w, h, Density(1f)) { ShashwataTheme(dark) { ExplainHost(lang) { androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSizeBg()) { content() } } } }
        val img = scene.render(1_000_000_000L); scene.render(1_100_000_000L); val png = scene.render(1_200_000_000L).encodeToData(EncodedImageFormat.PNG)!!.bytes
        File(out, "$name.png").writeBytes(png); scene.close()
        // count pixels that differ from the ground colour: a blank screen means nothing drew
        val bm = org.jetbrains.skia.Bitmap.makeFromImage(scene.let { img }); val ground = (if (dark) DarkTones else LightTones).ground
        var ink = 0; val gr = ground.value
        for (y in 0 until bm.height step 3) for (x in 0 until bm.width step 3) { val c = bm.getColor(x, y); if (c != (0xFF shl 24 or (ground.red * 255).toInt().shl(16) or (ground.green * 255).toInt().shl(8) or (ground.blue * 255).toInt())) ink++ }
        return ink
    }

    @Test fun todayScreenInEveryLanguage() {
        for (l in Lang.entries) for (dark in listOf(false, true)) { val ink = render("today-${l.code}${if (dark) "-dark" else ""}", dark = dark, lang = l) { TodayScreen(Almanac(indore.place(), l), now) }; assertTrue(ink > 500, "today ${l.code} drew $ink") }
    }
    @Test fun monthDatesPeopleGuideAskLicenceChecklist() {
        render("month", h = 1000) { MonthScreen(Almanac(indore.place(), Lang.En), 2026, 11, { _, _ -> }) }.also { assertTrue(it > 500) }
        render("dates", h = 900) { DatesScreen(Almanac(indore.place(), Lang.En), 2026) }.also { assertTrue(it > 500) }
        render("people") { PeopleScreen(People(MemoryStore().also { s -> People(s).add(Person("1", "Asha", "death", 2015, 9, 20, 10, 0, "indore")) }), Settings(MemoryStore()), now, {}) }.also { assertTrue(it > 500) }
        render("guide") { GuideScreen() }.also { assertTrue(it > 500) }
        render("ask") { AskScreen({}) }.also { assertTrue(it > 100) }
        render("licence") { LicenceScreen(LicenceStatus.Trial(9), { LicenceStatus.Invalid("x") }) }.also { assertTrue(it > 100) }
        render("checklist") { ChecklistScreen(DateEntry("2026-11-08", "diwali", "festival", "Diwali"), Checklists(MemoryStore())) }.also { assertTrue(it > 300) }
        render("birthstar") { BirthStarScreen(Settings(MemoryStore())) }.also { assertTrue(it > 100) }
    }
    @Test fun chartsInThreeStyles() {
        val chart = Chart(LocalTime.resolve("Asia/Kolkata", 1990, 5, 17, 6, 30).instant, indore.place()); val (lag, occ) = ChartPanels(chart, Lang.En).occupants()
        for (s in Style.entries) assertTrue(render("chart-${s.id}", 500, 500) { ChartCanvas(s, lag, occ) } > 300, s.name)
    }
}
private fun androidx.compose.ui.Modifier.fillMaxSizeBg(): androidx.compose.ui.Modifier = this.then(androidx.compose.ui.Modifier.fillMaxSize())
