package app.shashwata.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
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
    private val TAB_KEYS = listOf("today", "dates", "people_tab", "guide", "more")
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
    private class Shown(val text: String, val box: Rect, val layout: TextLayoutResult, val field: Boolean)
    private fun ComposeUiTest.texts(): List<Shown> = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().mapNotNull { n ->
        val r = ArrayList<TextLayoutResult>(); n.config[SemanticsActions.GetTextLayoutResult].action?.invoke(r); val p = n.positionInRoot
        r.firstOrNull()?.let { Shown(it.layoutInput.text.text, Rect(p.x, p.y, p.x + n.size.width, p.y + n.size.height), it, SemanticsActions.SetText in n.config) } }

    /** Every piece of text on the page, seen or below the fold: inside the screen's width, not cut off, not on top of another. */
    private fun DesktopComposeUiTest.audit(name: String, w: Int, foot: Int = 0) {
        val bad = ArrayList<String>(); val seen = texts(); assertTrue(seen.size > 3, "$name shows only ${seen.size} texts")
        println("--- $name"); seen.forEach { println("  %4d,%5d %4dx%-3d %s".format(it.box.left.toInt(), it.box.top.toInt(), it.box.width.toInt(), it.box.height.toInt(), it.text.take(70).replace("\n", " / "))) }
        val tabs = TAB_KEYS.flatMap { k -> Lang.entries.map { Content.ui(k, it) } }.toSet(); fun isTab(s: Shown) = foot > 0 && s.box.top >= foot && s.text in tabs
        for (s in seen.filter { !it.field }) { val m = s.layout.multiParagraph
            if (s.box.left < -0.5f || s.box.right > w + 0.5f) bad += "outside the screen: '${s.text}' ${s.box}"
            val widest = (0 until s.layout.lineCount).maxOf { s.layout.getLineRight(it) - s.layout.getLineLeft(it) }
            if (m.didExceedMaxLines || widest > s.box.width + 1.5f || m.height > s.box.height + 1.5f) bad += "cut off: '${s.text}' ${s.box}, the text is $widest x ${m.height}"
            for (i in 0 until s.layout.lineCount - 1) { val e = s.layout.getLineEnd(i); if (e in 1 until s.text.length && Character.isLetter(s.text[e - 1]) && Character.isLetterOrDigit(s.text[e])) bad += "a word is broken: '${s.text}' at $e, ${s.box}" }
        }
        val body = seen.filter { !it.field && it.box.width > 0 && !isTab(it) }
        for (i in body.indices) for (j in i + 1 until body.size) { val a = body[i].box; val b = body[j].box
            if (minOf(a.right, b.right) - maxOf(a.left, b.left) > 2 && minOf(a.bottom, b.bottom) - maxOf(a.top, b.top) > 3) bad += "'${body[i].text}' $a lies over '${body[j].text}' $b" }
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
        val bad = ArrayList<String>(); fun note(f: () -> Unit) { try { f() } catch (e: AssertionError) { bad += e.message ?: "" } }      // look at every page before failing
        for (l in Lang.entries) for ((font, dark) in listOf(1f to false, 1.5f to true)) app(l, font = font, dark = dark) { s, _ ->
            for (t in listOf("today", "dates", "people", "guide", "more")) { s.go(t); waitForIdle(); note { audit("$t-${l.code}-$font", 360, 690) } }
            s.go("dates"); s.asMonth = true; waitForIdle(); note { audit("month-${l.code}-$font", 360, 690) }
        }
        assertTrue(bad.isEmpty(), bad.joinToString("\n\n"))
    }
    @Test fun pagesInsideTheTabs() {
        for (l in listOf(Lang.En, Lang.Hi)) app(l) { s, _ ->
            for ((n, r) in listOf("birthstar" to Route.BirthStar, "settings" to Route.Settings, "about" to Route.About, "checklist" to Route.Checklist(DateEntry("2026-11-08", "diwali", "festival", Content.observance("diwali", l))), "entry" to Route.Entry("guide", "sadesati"), "term" to Route.Entry("term", "tithi"))) {
                s.go("more"); s.open(r); waitForIdle(); audit("$n-${l.code}", 360, 690) }
        }
    }
    @Test fun aTabletGetsTheTabsAtTheSide() = app(w = 1000, h = 700) { s, _ ->
        audit("tablet-today", 1000); val first = onNodeWithText("Dates").fetchSemanticsNode().positionInRoot; assertTrue(first.x < 100 && first.y < 300, "$first"); s.go("guide"); waitForIdle(); audit("tablet-guide", 1000)
    }
    @Test fun aPersonIsAddedCheckedAndRemoved() = app { s, host ->
        s.go("people"); waitForIdle(); onNodeWithText("Add a person").performScrollTo().performClick(); waitForIdle(); audit("addperson", 360, 690)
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
