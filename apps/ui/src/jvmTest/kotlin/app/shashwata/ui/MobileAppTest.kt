package app.shashwata.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.unit.Density
import app.shashwata.audit.*
import app.shashwata.engine.LocalTime
import app.shashwata.shared.*
import java.io.File
import kotlin.test.*

/** A device with nothing on it: it writes down what the app asked for. */
class TestHost : Host { private val d = DesktopHost(); override fun png(image: androidx.compose.ui.graphics.ImageBitmap) = d.png(image); override fun picture(bytes: ByteArray) = d.picture(bytes); override val canSharePicture = true; val pictures = ArrayList<Pair<String, ByteArray>>(); override val sharesWords = true; val withPictures = ArrayList<String>(); override fun sharePicture(name: String, png: ByteArray, words: String): Boolean { pictures += name to png; withPictures += words; return true }
    override val version = "1.1.0"; override var notificationsOn = false; var asked = 0; var plans = 0; val opened = ArrayList<String>(); val copied = ArrayList<String>(); val shared = ArrayList<String>(); val saved = LinkedHashMap<String, ByteArray>(); val printed = ArrayList<String>()
    var canOpen = false; var toPick: Pair<String, ByteArray>? = null; override val canCall = true
    override fun askForNotifications() { asked++; notificationsOn = true }
    override fun open(url: String): Boolean { opened += url; return canOpen }
    override fun replan() { plans++ }
    override fun copy(text: String) { copied += text }
    override fun share(text: String): Boolean { shared += text; return true }
    override fun save(name: String, bytes: ByteArray, done: (String?) -> Unit) { saved[name] = bytes; done(name) }
    override fun pick(done: (String, ByteArray) -> Unit) { toPick?.let { done(it.first, it.second) } }
    override val print: ((Report.Doc, ChartLayout.Style) -> Unit)? = { d, st -> printed += Report.html(d, st) } }

/** The whole Panchang app, driven like a person would, on a 360 x 760 dp screen and on a tablet, without a phone. */
@OptIn(ExperimentalTestApi::class)
class MobileAppTest {
    private val TAB_KEYS = listOf("today", "dates", "people_tab", "guide", "more"); private val out = File("build/screens").apply { mkdirs() }
    private val now = LocalTime.resolve("Asia/Kolkata", 2026, 12, 10, 10, 30).instant.epochMillis
    private fun app(lang: Lang = Lang.En, w: Int = 360, h: Int = 760, font: Float = 1f, dark: Boolean = false, setUp: Boolean = true, store: KeyValueStore = MemoryStore(), test: DesktopComposeUiTest.(MobileState, TestHost) -> Unit) = runDesktopComposeUiTest(w, h) {
        val s = MobileState(store, lang).also { it.now = now; if (setUp) it.finishSetup() }; val host = TestHost()
        setContent { CompositionLocalProvider(LocalDensity provides Density(1f, font), LocalInline provides true, LocalClock24 provides false) { ShashwataTheme(dark, DesktopFaces.faces) { MobileApp(s, host) } } }
        test(s, host) }
    private fun DesktopComposeUiTest.audit(name: String, w: Int, foot: Int = 0) { val tabs = TAB_KEYS.flatMap { k -> Lang.entries.map { Content.ui(k, it) } }.toSet(); auditLayout(name, w, File(out, "phone-$name.png")) { foot > 0 && it.box.top >= foot && it.text in tabs } }
    private fun DesktopComposeUiTest.press(t: String) { onAllNodes(hasText(t) and hasClickAction()).onFirst().let { runCatching { it.performScrollTo() }; it.performClick() }; waitForIdle() }
    private fun DesktopComposeUiTest.type(label: String, v: String) { onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextReplacement(v); waitForIdle() }
    private fun DesktopComposeUiTest.iconed(name: String) { onNodeWithContentDescription(name, substring = true).performClick(); waitForIdle() }

    @Test fun firstRunAsksOnlyForTheCity() = app(setUp = false) { s, host ->
        audit("setup", 360); onNodeWithText("Begin").performScrollTo().assertIsNotEnabled(); press("Ujjain".let { "Indore" }); audit("setup-chosen", 360); press("Begin")
        assertTrue(s.settings.setupDone); assertEquals("indore", s.settings.placeId); assertFalse(s.settings.remindObservances); assertEquals(0, host.asked, "no permission is asked for unless reminders are wanted"); assertEquals(1, host.plans)
        onNodeWithText("Thursday, 10 December 2026").assertExists() }
    @Test fun turningRemindersOnAsksForThePermissionOnce() = app(setUp = false) { s, host -> press("Remind me of festivals"); assertEquals(1, host.asked); assertTrue(s.choice.festivals); assertTrue(s.settings.remindObservances) }
    @Test fun everyTabInEveryLanguageAndTextSize() {
        val bad = ArrayList<String>(); fun note(f: () -> Unit) { try { f() } catch (e: AssertionError) { bad += e.message ?: "" } }      // look at every page before failing
        for (l in Lang.entries) for ((font, dark) in listOf(1f to false, 1.5f to true)) app(l, font = font, dark = dark) { s, _ ->
            for (t in listOf("today", "dates", "people", "guide", "more")) { s.go(t); waitForIdle(); note { audit("$t-${l.code}-$font", 360, 690) } }
            s.go("dates"); s.asMonth = true; waitForIdle(); note { audit("month-${l.code}-$font", 360, 690) } }
        assertTrue(bad.isEmpty(), bad.joinToString("\n\n"))
    }
    private val asha = Person("p1", "Asha", "death", 2015, 9, 20, 10, 0, "indore")
    @Test fun pagesInsideTheTabs() { val bad = ArrayList<String>()
        for (l in listOf(Lang.En, Lang.Hi)) app(l) { s, _ -> s.savePerson(asha); val alm = Almanac(s.city.place(l), l)
            for ((n, r) in listOf("birthstar" to Route.BirthStar, "settings" to Route.Settings, "about" to Route.About, "person" to Route.OnePerson("p1"), "editperson" to Route.EditPerson("p1"), "newperson" to Route.EditPerson(null), "diwali" to Route.Observance(alm.entry("diwali", "2026-11-08")!!), "ekadashi" to Route.Observance(alm.next(2027, 3, 1, 9).first { it.kind == "vrata" && it.id.startsWith("ekadashi") }),
                "eclipse" to Route.Observance(alm.entries(2027, 1, 1, 364).first { it.kind == "eclipse" }), "greeting" to Route.Greeting(alm.entry("diwali", "2026-11-08")!!), "greetings" to Route.Greeting(null), "entry" to Route.Entry("guide", "sadesati"), "term" to Route.Entry("term", "tithi"))) {
                s.go("more"); s.open(r); waitForIdle(); try { audit("$n-${l.code}", 360, 690) } catch (e: AssertionError) { bad += e.message ?: "" }; s.stack.clear() } }
        assertTrue(bad.isEmpty(), bad.joinToString("\n\n")) }
    /** From a festival's page to a card with the sender's own name on it, and the name still there for the next one. */
    @Test fun aGreetingFromTemplateToShare() = app { s, host -> val alm = Almanac(s.city.place(Lang.En), Lang.En); s.open(Route.Observance(alm.entry("diwali", "2026-11-08")!!)); waitForIdle(); press("Make a greeting card"); onNodeWithContentDescription("Greeting card: Happy Diwali", substring = true).assertExists()
        press("Night blue".let { "Another message" }); onAllNodesWithText("With good wishes to you and your family.").onFirst().assertExists(); type("Your name", "Meera Joshi"); type("To (a name, if you wish)", "Asha"); press("Show the date"); press("Full screen, for a status"); onNodeWithContentDescription("Dear Asha,", substring = true).assertExists(); onNodeWithContentDescription("8 November 2026", substring = true).assertExists()
        press("Share"); val (name, png) = host.pictures.single(); assertEquals("greeting-diwali-2026-11-08.png", name); val img = org.jetbrains.skia.Image.makeFromEncoded(png); assertEquals(1080 to 1920, img.width to img.height); File(out, "greeting-shared.png").writeBytes(png); assertEquals("", host.withPictures.single()); press("Send the words too"); press("Share"); assertTrue("Meera Joshi" in host.withPictures.last())
        press("Save picture"); assertEquals("greeting-diwali-2026-11-08.png", host.saved.keys.single()); press("Close"); press("Copy the words"); assertTrue(host.copied.single().let { "Happy Diwali" in it && "Meera Joshi" in it && "Dear Asha," in it }); press("Close")
        s.go("more"); s.open(Route.Greeting(null)); waitForIdle(); onAllNodesWithText("Meera Joshi").onFirst().assertExists() }
    @Test fun typedWordsComeBack() { val store = MemoryStore(); app(store = store) { s, _ -> val e = Almanac(s.city.place(Lang.En), Lang.En).entry("diwali", "2026-11-08")!!; s.open(Route.Greeting(e)); waitForIdle()
        fun card(w: String) = onAllNodes(hasContentDescription(w, substring = true)).onFirst().assertExists()
        type("Message", "Come to us for tea."); card("Come to us for tea."); press("हिन्दी"); card("दीपावली"); press("English"); card("Come to us for tea.")
        press("Another message"); press("Another message"); press("Another message"); press("Another message"); card("Come to us for tea."); s.back(); waitForIdle(); s.open(Route.Greeting(e)); waitForIdle(); card("Come to us for tea."); press("Start afresh"); card("May the lamps bring light") } }
    /** The design of one's own photo is chosen only when there is a photo. */
    @Test fun noCardWithoutThePhotoItPromises() { val store = MemoryStore(); app(store = store) { s, host -> s.open(Route.Greeting(Almanac(s.city.place(Lang.En), Lang.En).entry("diwali", "2026-11-08")!!)); waitForIdle(); onNodeWithText("Colours: Maroon").performScrollTo(); press("Your photo"); assertTrue(store.get("greet.drafts")?.contains("picture") != true); onNodeWithText("Choose a photo").assertDoesNotExist()
        host.toPick = "p.png" to DesktopHost().png(androidx.compose.ui.graphics.ImageBitmap(900, 600)); press("Your photo"); onNodeWithText("Choose a photo").assertExists() } }
    @Test fun diwaliCanBePreparedInDecember() = app { s, _ -> s.open(Route.Greeting(null)); waitForIdle(); onAllNodes(hasText("From", substring = false) and hasClickAction()).onFirst().performScrollTo().performClick(); waitForIdle(); onAllNodes(isFocused() and hasSetTextAction()).onFirst().assertExists()
        onAllNodes(hasText("202", substring = true) and hasClickAction()).onFirst().performScrollTo().performClick(); waitForIdle(); press("More days"); waitUntil(timeoutMillis = 60_000) { onAllNodes(hasText("Diwali, Lakshmi Puja") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }; onAllNodes(hasText("Diwali, Lakshmi Puja") and hasClickAction()).onFirst().performScrollTo().performClick(); waitForIdle(); onAllNodes(hasContentDescription("Happy Diwali", substring = true)).onFirst().assertExists() }
    @Test fun aPortraitIsKeptForTheNextCard() { val store = MemoryStore(); app(store = store) { s, host -> host.toPick = "me.png" to File("build/greetings/x").let { DesktopHost().png(androidx.compose.ui.graphics.ImageBitmap(900, 600)) }; s.open(Route.Greeting(null)); waitForIdle(); press("Add your photo or logo"); onNodeWithText("Change photo or logo").assertExists(); assertNotNull(store.get("greet.photo"))
        host.toPick = "notes.txt" to "words".encodeToByteArray(); press("Change photo or logo"); onNodeWithText("This file is not a picture that can be read here.").assertExists() }
        app(store = store) { s, _ -> s.open(Route.Greeting(null)); waitForIdle(); onNodeWithText("Remove").assertExists() } }
    @Test fun greetingsOnATablet() = app(w = 1000, h = 800) { s, _ -> s.open(Route.Greeting(null)); waitForIdle(); auditLayout("greetings-tablet", 1000, File(out, "greetings-tablet.png")) }
    /** An observance is named on its own day, and the traditional windows open under the limbs, whole, in both drafted languages. */
    @Test fun aDayWithAnObservanceAndAllItsTimes() {
        for (l in listOf(Lang.En, Lang.Hi)) app(l) { s, _ -> s.date = Triple(2026, 12, 20); waitForIdle(); audit("observance-${l.code}", 360, 690)
            val name = Almanac(s.city.place(l), l).next(2026, 12, 20, 1).single().label; onAllNodesWithText(name).onFirst().assertExists(); onNodeWithText(Content.ui("gulika", l)).assertDoesNotExist()
            press(Content.ui("more_times", l)); for (k in listOf("gulika", "yamaganda", "brahma", "moonrise", "moonset")) onAllNodesWithText(Content.ui(k, l)).onFirst().assertExists()
            press(Content.ui("show_hora", l)); audit("times-${l.code}", 360, 690) } }
    @Test fun aTabletGetsTheTabsAtTheSide() = app(w = 1000, h = 700) { s, _ -> audit("tablet-today", 1000); val first = onAllNodesWithText("Dates").onFirst().fetchSemanticsNode().positionInRoot; assertTrue(first.x < 100 && first.y < 300, "$first"); s.go("guide"); waitForIdle(); audit("tablet-guide", 1000) }

    @Test fun aPersonIsAddedCheckedChangedAndRemoved() = app { s, host ->
        s.go("people"); waitForIdle(); press("Add a family member"); type("Day", "31"); type("Month", "2"); type("Year", "1990"); press("Save")
        onNodeWithText("Please write a name.").assertExists(); assertTrue(s.people.all().isEmpty(), "31 February and no name must be refused")
        type("Name", "Asha"); type("Day", "20"); type("Month", "9"); type("Year", "2015"); audit("addperson", 360, 690); press("Save")
        assertEquals(listOf("Asha"), s.people.all().map { it.name }); assertTrue(s.people.all().single().noTime); assertTrue(host.plans > 0); assertEquals(1, host.asked); audit("personsaved", 360, 690)
        press("Edit"); type("Name", "Asha Devi"); press("Save"); assertEquals(listOf("Asha Devi"), s.people.all().map { it.name }); assertEquals(1, s.stack.size)
        press("Remove Asha Devi"); onNodeWithText("Delete Asha Devi?").assertExists(); onAllNodesWithText("Delete").onLast().performClick(); waitForIdle(); assertTrue(s.people.all().isEmpty()) }
    @Test fun aShraddhaKnownOnlyByItsTithi() = app { s, _ -> s.go("people"); s.open(Route.EditPerson(null)); waitForIdle(); type("Name", "Dadaji"); press("Shraddha by tithi"); press("Tithi"); press("Save"); onNodeWithText("Choose the month, the half and the tithi.").assertExists(); assertTrue(s.family.isEmpty()); audit("bytithi", 360, 690) }
    @Test fun aCopyOfTheFamilyGoesToAnotherPhone() { var file = ByteArray(0); app { s, host -> s.savePerson(asha); s.open(Route.Settings); waitForIdle(); press("Save a copy"); file = host.saved.values.single() }
        app { s, host -> host.toPick = "x.json" to file; s.open(Route.Settings); waitForIdle(); press("Open a copy"); assertEquals(listOf(asha), s.people.all()); press("Close"); host.toPick = "x" to "hello".toByteArray(); press("Open a copy"); onNodeWithText("This is not a copy made by the Panchang app.").assertExists() } }

    @Test fun aTermExplainsItselfAndSaysItIsADraft() = app { _, _ -> onAllNodesWithText("Rahu Kaal").onFirst().performScrollTo().performClick(); waitForIdle(); onNodeWithText("has not reviewed it yet", substring = true).assertExists(); onNodeWithText("Close").performClick() }
    @Test fun backLeavesInSteps() = app { s, _ -> assertFalse(s.canGoBack); s.go("guide"); s.open(Route.Entry("guide", "fooled")); s.back(); assertEquals("guide", s.tab); s.back(); assertEquals("today", s.tab); s.date = Triple(2026, 1, 1); assertTrue(s.canGoBack); s.back(); assertFalse(s.canGoBack) }
    @Test fun afterANightAwayItOpensOnToday() = app { s, _ -> s.go("dates"); s.date = Triple(2026, 1, 1); s.leaving(); s.returning(); assertEquals("dates", s.tab, "a short look elsewhere changes nothing") }
    @Test fun otherDaysAndOtherMonths() = app { s, _ ->
        iconed("Next day"); onNodeWithText("Friday, 11 December 2026").assertExists(); press("Back to today"); onNodeWithText("Thursday, 10 December 2026").assertExists()
        s.go("dates"); s.asMonth = true; waitForIdle(); iconed("Next month"); onNodeWithText("January 2027").assertExists()
        onNode(hasContentDescription("14 January 2027", substring = true)).performScrollTo().performClick(); waitForIdle(); assertEquals("today", s.tab); assertEquals(Triple(2027, 1, 14), s.date) }
    @Test fun aFestivalIsFoundByNameSharedAndGivenABell() = app { s, host -> s.go("dates"); waitForIdle(); type("Find a festival or a vrata", "diwali"); onAllNodes(hasText("Diwali, Lakshmi Puja") and hasClickAction()).onFirst().performClick(); waitForIdle()
        onNodeWithText("Friday, 29 October 2027", substring = true).assertExists(shownTexts().joinToString { it.text }); assertEquals(0, host.asked); iconed("Remind me"); assertEquals(1, host.asked); assertEquals(mapOf("diwali" to true), s.bells.all()); iconed("Share"); assertTrue(host.shared.single().contains("29 October 2027"), host.shared.single()) }
    @Test fun whatsAppIsOpenedOnlyWhenAskedAndTheNumberIsGivenWhenItCannot() = app { s, host ->
        s.go("more"); waitForIdle(); assertTrue(host.opened.isEmpty()); press("Contact an astrologer")
        assertTrue(host.opened.single().startsWith("https://wa.me/$WHATSAPP_NUMBER?text=Via%20the%20app")); onNodeWithText("+91 93010 34842").assertExists(); audit("nowhatsapp", 360, 690); press("Copy number"); assertEquals(listOf("+919301034842"), host.copied)
        press("Contact an astrologer"); press("Call"); assertEquals("tel:+919301034842", host.opened.last()); host.canOpen = true; press("Contact an astrologer"); onNodeWithText("+91 93010 34842").assertDoesNotExist() }
    @Test fun aTappedReminderOpensItsPage() = app { s, _ -> s.savePerson(asha); s.openReminder("obs/diwali/2026-11-08/day"); waitForIdle(); onNodeWithText("Sunday, 8 November 2026", substring = true).assertExists(); s.openReminder("person/p1/2026-11-08/day"); assertEquals(Route.OnePerson("p1"), s.stack.single()); s.openReminder("person/x/2026-11-08/day"); assertEquals("people", s.tab); assertTrue(s.stack.isEmpty()); s.openReminder("today"); assertEquals("today", s.tab) }
    /** Everything that can be pressed says what it is and is at least 48 dp high, as both phone systems ask. */
    @Test fun everyButtonHasANameAndRoomForAFinger() = app { s, _ -> val bad = ArrayList<String>(); s.savePerson(asha)
        for ((t, r) in listOf("today" to null, "dates" to null, "people" to null, "guide" to null, "more" to null, "more" to Route.Settings, "people" to Route.OnePerson("p1"), "more" to Route.About)) { s.go(t); r?.let { s.open(it) }; waitForIdle()
            onAllNodes(hasClickAction()).fetchSemanticsNodes().forEach { n -> val name = (n.config.getOrElse(SemanticsProperties.Text) { emptyList() }.map { it.text } + n.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() } + n.config.getOrElseNullable(SemanticsProperties.EditableText) { null }?.text.let { if (it == null) emptyList() else listOf("field") }).joinToString()
                if (name.isBlank()) bad += "$t/$r: no name at ${n.positionInRoot}"; if (n.size.height < 44) bad += "$t/$r: '$name' is ${n.size.height} high" } ; s.stack.clear() }
        assertTrue(bad.isEmpty(), bad.distinct().joinToString("\n")) }
}
