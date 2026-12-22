package app.shashwata.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import app.shashwata.engine.LocalTime
import app.shashwata.shared.*
import java.io.File
import kotlin.test.*

/** The whole phone app, driven like a person would, on a 360 x 760 dp screen and on a tablet, without a phone. */
@OptIn(ExperimentalTestApi::class)
class MobileAppTest {
    private val out = File("build/screens").apply { mkdirs() }
    private val now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 10, 30).instant.epochMillis
    private class Host : MobileHost { override val version = "1.0.0"; override var notificationsOn = false; var asked = 0; var plans = 0; val opened = ArrayList<String>()
        override fun askForNotifications() { asked++; notificationsOn = true }
        override fun openNotificationSettings() {}
        override fun open(url: String): Boolean { opened += url; return opened.size > 1 }      // the first time, nothing on the phone can open it
        override fun replan() { plans++ } }

    private fun app(lang: Lang = Lang.En, w: Int = 360, h: Int = 760, font: Float = 1f, dark: Boolean = false, setUp: Boolean = true, store: KeyValueStore = MemoryStore(), test: DesktopComposeUiTest.(MobileState, Host) -> Unit) = runDesktopComposeUiTest(w, h) {
        val s = MobileState(store, lang).also { it.now = now; if (setUp) it.finishSetup() }; val host = Host()
        setContent { CompositionLocalProvider(LocalDensity provides Density(1f, font), LocalInline provides true, LocalClock24 provides false) { ShashwataTheme(dark, DesktopFaces.faces) { MobileApp(s, host) } } }
        test(s, host)
    }
    private fun ComposeUiTest.texts(): List<Pair<SemanticsNode, TextLayoutResult>> = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { n ->
        val r = ArrayList<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(r); r.firstOrNull()?.let { n to it } }

    /** Every piece of text on the page, seen or below the fold: inside the screen's width, not cut off, not on top of another. */
    private fun DesktopComposeUiTest.audit(name: String, w: Int, mayShorten: Set<String> = emptySet()) {
        val bad = ArrayList<String>(); val t = texts(); assertTrue(t.size > 3, "$name shows only ${t.size} texts")
        val seen = t.map { (n, r) -> val p = n.positionInRoot; Triple(r.layoutInput.text.text, androidx.compose.ui.geometry.Rect(p.x, p.y, p.x + n.size.width, p.y + n.size.height), r) }
        println("--- $name"); seen.forEach { (s, b, _) -> println("  %4d,%5d %4dx%-3d %s".format(b.left.toInt(), b.top.toInt(), b.width.toInt(), b.height.toInt(), s.take(70).replace("\n", " / "))) }
        for ((s, b, r) in seen) {
            if (b.left < -0.5f || b.right > w + 0.5f) bad += "outside the screen: '$s' $b"
            if (r.hasVisualOverflow && s !in mayShorten) bad += "cut off: '$s' $b"
            if (r.lineCount > 1 && s.isNotBlank()) for (i in 0 until r.lineCount - 1) { val e = r.getLineEnd(i); if (e in 1 until s.length && s[e - 1].isLetter() && s[e].isLetter() && ' ' in s.substring(0, e).takeLast(3)) bad += "broken inside a word: '$s'" }
        }
        for (i in seen.indices) for (j in i + 1 until seen.size) { val a = seen[i].second; val b = seen[j].second
            if (a.width > 0 && b.width > 0 && minOf(a.right, b.right) - maxOf(a.left, b.left) > 2 && minOf(a.bottom, b.bottom) - maxOf(a.top, b.top) > 3) bad += "'${seen[i].first}' $a lies over '${seen[j].first}' $b" }
        javax.imageio.ImageIO.write(captureToImage().toAwtImage(), "png", File(out, "phone-$name.png"))
        assertTrue(bad.isEmpty(), "$name:\n" + bad.joinToString("\n"))
    }

    @Test fun firstRunNeedsNothingFromThePerson() = app(setUp = false) { s, host ->
        audit("setup", 360); onNodeWithText("Indore").assertExists(); onNodeWithText("Begin").performScrollTo().performClick(); waitForIdle()
        assertTrue(s.settings.setupDone); assertEquals("indore", s.settings.placeId); assertFalse(s.settings.remindObservances); assertEquals(0, host.asked, "no permission is asked for unless reminders are wanted"); assertEquals(1, host.plans)
        onNodeWithText("Thursday, 10 December 2026").assertExists()
    }
    @Test fun turningRemindersOnAsksForThePermissionOnce() = app(setUp = false) { s, host ->
        onNodeWithText("Remind me on the morning of festivals and vratas").performScrollTo().performClick(); waitForIdle(); assertEquals(1, host.asked); assertTrue(s.remind); assertTrue(s.settings.remindObservances)
    }
    @Test fun everyTabInEveryLanguageAndTextSize() {
        for (l in Lang.entries) for ((font, dark) in listOf(1f to false, 1.5f to true)) app(l, font = font, dark = dark) { s, _ ->
            for (t in listOf("today", "dates", "people", "guide", "more")) { s.go(t); waitForIdle(); audit("$t-${l.code}-$font", 360, setOf(Content.ui(if (t == "people") "people_tab" else t, l)) + listOf("today", "dates", "people_tab", "guide", "more").map { Content.ui(it, l) }) }
            s.go("dates"); s.asMonth = true; waitForIdle(); audit("month-${l.code}-$font", 360, (0..6).map { Content.weekdayShort(it, l) }.toSet() + listOf("today", "dates", "people_tab", "guide", "more").map { Content.ui(it, l) })
        }
    }
    @Test fun pagesInsideTheTabs() {
        for (l in listOf(Lang.En, Lang.Hi)) app(l) { s, _ ->
            val tabs = listOf("today", "dates", "people_tab", "guide", "more").map { Content.ui(it, l) }.toSet()
            for ((n, r) in listOf("birthstar" to Route.BirthStar, "settings" to Route.Settings, "about" to Route.About, "checklist" to Route.Checklist(DateEntry("2026-11-08", "diwali", "festival", Content.observance("diwali", l))), "entry" to Route.Entry("guide", "sadesati"), "term" to Route.Entry("term", "tithi"))) {
                s.go("more"); s.open(r); waitForIdle(); audit("$n-${l.code}", 360, tabs) }
        }
    }
    @Test fun aTabletGetsTheTabsAtTheSide() = app(w = 1000, h = 700) { s, _ ->
        audit("tablet-today", 1000); val first = onNodeWithText("Dates").fetchSemanticsNode().positionInRoot; assertTrue(first.x < 100 && first.y < 300, "$first"); s.go("guide"); waitForIdle(); audit("tablet-guide", 1000)
    }
    @Test fun aPersonIsAddedCheckedAndRemoved() = app { s, host ->
        s.go("people"); waitForIdle(); onNodeWithText("Add a person").performScrollTo().performClick(); waitForIdle(); audit("addperson", 360, setOf("Today", "Dates", "People", "Guide", "More"))
        fun type(label: String, v: String) { onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(v) }
        type("Name", "Asha"); type("Day", "31"); type("Month", "2"); type("Year", "1990"); onNodeWithText("Save").performScrollTo().performClick(); waitForIdle()
        onNodeWithText("Please check the date, time and name.").assertExists("31 February must be refused"); assertTrue(s.people.all().isEmpty())
        type("Day", "20"); type("Month", "9"); type("Year", "2015"); onNodeWithText("Save").performScrollTo().performClick(); waitForIdle()
        assertEquals(listOf("Asha"), s.people.all().map { it.name }); onNodeWithText("Asha").assertExists(); assertTrue(host.plans > 0); assertEquals(1, host.asked)
        onNodeWithText("Delete").performClick(); waitForIdle(); onNodeWithText("Delete Asha?").assertExists(); onAllNodesWithText("Delete").onLast().performClick(); waitForIdle(); assertTrue(s.people.all().isEmpty())
    }
    @Test fun aTermExplainsItselfAndSaysItIsADraft() = app { _, _ ->
        onNodeWithText("Rahu Kaal").performScrollTo().performClick(); waitForIdle(); onNodeWithText("Draft text: Shashwata R. Baliga has not reviewed it yet.").assertExists(); onNodeWithText("Close").performClick()
    }
    @Test fun backLeavesInSteps() = app { s, _ ->
        assertFalse(s.canGoBack); s.go("guide"); s.open(Route.Entry("guide", "fooled")); s.back(); assertEquals("guide", s.tab); s.back(); assertEquals("today", s.tab); s.date = Triple(2026, 1, 1); assertTrue(s.canGoBack); s.back(); assertFalse(s.canGoBack)
    }
    @Test fun otherDaysAndOtherMonths() = app { s, _ ->
        onNodeWithContentDescription("Next day").performClick(); waitForIdle(); onNodeWithText("Friday, 11 December 2026").assertExists(); onNodeWithText("Back to today").performClick(); waitForIdle(); onNodeWithText("Thursday, 10 December 2026").assertExists()
        s.go("dates"); s.asMonth = true; waitForIdle(); repeat(1) { onNodeWithContentDescription("Next month").performClick(); waitForIdle() }; onNodeWithText("January 2027").assertExists()
        onNode(hasContentDescription("14 January 2027", substring = true)).performScrollTo().performClick(); waitForIdle(); assertEquals("today", s.tab); assertEquals(Triple(2027, 1, 14), s.date)
    }
    @Test fun whatsAppIsOpenedOnlyWhenAskedAndAFailureIsSaid() = app { s, host ->
        s.go("more"); waitForIdle(); assertTrue(host.opened.isEmpty()); onNodeWithText("Talk to Shashwata").performClick(); waitForIdle()
        assertTrue(host.opened.single().startsWith("https://wa.me/$WHATSAPP_NUMBER?text=Via%20the%20app")); onNodeWithText("Nothing on this device could open WhatsApp.", substring = true).assertExists()
    }
    @Test fun aTappedReminderOpensItsChecklist() = app { s, _ -> s.openReminder("obs/diwali/2026-11-08"); waitForIdle(); onNodeWithText("Sunday, 8 November 2026").assertExists(); s.openReminder("person/x/2026-11-08/day"); assertEquals("people", s.tab); assertTrue(s.stack.isEmpty()) }
}
