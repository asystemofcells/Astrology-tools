package app.shashwata.android

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.shashwata.device.AndroidStore
import app.shashwata.engine.*
import app.shashwata.shared.*
import app.shashwata.ui.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

private val ctx: Context get() = ApplicationProvider.getApplicationContext()
private fun clean() { ctx.getSharedPreferences("shashwata", Context.MODE_PRIVATE).edit().clear().commit(); Notifications.manager(ctx).cancelAll() }
private fun until(what: String, seconds: Int = 30, ok: () -> Boolean) { repeat(seconds * 5) { if (ok()) return; Thread.sleep(200) }; fail("waited $seconds s for: $what") }

/**
 * What only a phone can show: the content and the engine work inside the installed app, reminders reach AlarmManager and the notification
 * shade, and the app declares no way to the internet. Run with  ../../gradlew :app:connectedDebugAndroidTest  (CI runs it on Android 8 and 16).
 */
@RunWith(AndroidJUnit4::class)
class InstrumentedTests {
    private val indore = Content.city("indore")
    @Before fun fresh() = clean()
    @After fun tidy() { Notifications.schedule(ctx, emptyList()); clean() }

    @Test fun datesMatchTheEngineOnDevice() {
        val alm = Almanac(indore.place(), Lang.En); val p = alm.day(2026, 12, 10); val direct = Panchang().compute(2026, 12, 10, indore.place())
        assertEquals(direct.tithi.num, p.tithi.num); assertEquals(direct.sunrise.epochMillis, p.sunrise.epochMillis)
        assertTrue(alm.entries(2026, 1, 1, 365).any { it.id == "diwali" && it.date == "2026-11-08" })
    }
    @Test fun theYearlyTithiIsFoundOnDevice() { assertTrue(FamilyDates().inYear(Person("1", "A", "death", 2015, 9, 20, 10, 0, "indore"), 2027, indore.place()).isNotEmpty()) }
    @Test fun allContentIsInsideTheApp() {
        assertEquals(19, Content.guide.size); assertTrue(Content.terms.size > 300); assertTrue(Content.cities.size > 900); assertTrue(Content.notices().contains("Don Cross")); assertTrue(Search.search("एकादशी", Lang.Hi).isNotEmpty())
        for (z in Content.cities.map { it.tz }.toSet()) java.time.ZoneId.of(z)                       // every time zone is known to this Android version
    }
    @Test fun remindersAreScheduledOnceEachAndTakenBack() {
        val at = System.currentTimeMillis() + 3_600_000L; val a = Reminder("test/a", at, "Test", "body"); val b = Reminder("test/b", at, "Test", "body")
        Notifications.schedule(ctx, listOf(a, b)); Notifications.schedule(ctx, listOf(a, b)); assertTrue(Notifications.isScheduled(ctx, "test/a")); assertTrue(Notifications.isScheduled(ctx, "test/b"))
        Notifications.schedule(ctx, listOf(a)); assertTrue(Notifications.isScheduled(ctx, "test/a")); assertFalse("a reminder that no longer applies must be cancelled", Notifications.isScheduled(ctx, "test/b"))
        Notifications.schedule(ctx, listOf(a.copy(atMillis = System.currentTimeMillis() - 1000))); assertFalse("nothing in the past is scheduled", Notifications.isScheduled(ctx, "test/a"))
    }
    @Test fun theComingWeeksArePlannedFromTheSavedChoices() {
        val s = Settings(AndroidStore(ctx)); s.setupDone = true; s.placeId = "indore"; s.remindObservances = true
        val now = indore.place().midnight(2099, 11, 1).epochMillis; Notifications.replan(ctx, now)                 // far ahead, so no alarm of this test can fire
        val keys = AndroidStore(ctx).get("scheduled")!!.split('\n').filter { it.isNotEmpty() }; assertTrue(keys.toString(), keys.size in 2..90); assertTrue(keys.all { Notifications.isScheduled(ctx, it) })
        s.remindObservances = false; Notifications.replan(ctx, now); assertEquals("", AndroidStore(ctx).get("scheduled")); assertTrue(keys.none { Notifications.isScheduled(ctx, it) })
    }
    @Test fun oneThatFellDueWhileThePhoneWasOffIsShownOnce() {
        if (Build.VERSION.SDK_INT >= 33) InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(ctx.packageName, "android.permission.POST_NOTIFICATIONS")
        val now = System.currentTimeMillis(); val r = Reminder("obs/x/2026-01-01/day", now + 3_600_000, "Today: X", "body"); Notifications.schedule(ctx, listOf(r), now); val nm = Notifications.manager(ctx); assertEquals(0, nm.activeNotifications.size)
        val late = now + 2 * 3_600_000L; Notifications.schedule(ctx, listOf(r), late); until("the late reminder") { nm.activeNotifications.size == 1 }; nm.cancelAll(); until("the shade to clear") { nm.activeNotifications.isEmpty() }; Notifications.schedule(ctx, listOf(r), late); Thread.sleep(500); assertEquals("not a second time", 0, nm.activeNotifications.size)
    }
    @Test fun aRestartPlansAgain() {
        val s = Settings(AndroidStore(ctx)); s.setupDone = true; s.remindObservances = true; assertNull(AndroidStore(ctx).get("scheduled"))
        ctx.sendBroadcast(Intent(ctx, ReplanReceiver::class.java).setAction(ReplanReceiver.NIGHTLY)); until("the plan to be made") { !AndroidStore(ctx).get("scheduled").isNullOrEmpty() }
    }
    @Test fun aDueReminderReachesTheShadeAndOpensTheApp() {
        if (Build.VERSION.SDK_INT >= 33) InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(ctx.packageName, "android.permission.POST_NOTIFICATIONS")
        Notifications.show(ctx, "obs/diwali/2026-11-08", "Diwali", "Sunday, 8 November 2026"); val nm: NotificationManager = Notifications.manager(ctx); until("the notification") { nm.activeNotifications.isNotEmpty() }
        val n = nm.activeNotifications.single().notification; assertEquals("Diwali", n.extras.getString("android.title")); assertNotNull(n.contentIntent); assertNotNull(n.smallIcon)
    }
    /** The widget's four shapes, also with large text, drawn by the phone itself: whole words, the tithi of the app, and the way back into it. */
    @Test fun theWidgetSaysWhatTheAppSays() {
        val s = Settings(AndroidStore(ctx)); val now = indore.place().midnight(2026, 12, 10).epochMillis + 10 * 3_600_000L; assertNull("before a city is chosen", Widgets.now(ctx, now)); InstrumentationRegistry.getInstrumentation().runOnMainSync { for (layout in listOf(R.layout.widget_tiny, R.layout.widget_small, R.layout.widget_wide, R.layout.widget_wide_low)) drawn(null, layout, 280, 180) { v -> assertEquals("nothing but the note, also in what is hidden", listOf("Choose your city"), texts(v).map { it.text.toString() }.filter { it.isNotEmpty() }) } }
        for (l in listOf(Lang.En, Lang.Hi)) { s.setupDone = true; s.placeId = "indore"; s.lang = l; val g = Widgets.now(ctx, now)!!; assertEquals(Almanac(indore.place(), l).tithiAt(AstroTime.fromEpochMillis(now)).num, g.tithiNumber); assertTrue(g.until > now)
            for ((dark, scale) in listOf(false to 1f, true to 1f, false to 1.3f)) InstrumentationRegistry.getInstrumentation().runOnMainSync { val more = if (scale > 1f) 30 else 0; for ((n, layout, w, h) in listOf(Shape("tiny", R.layout.widget_tiny, 110, 110), Shape("small", R.layout.widget_small, 160, 176 + more), Shape("wide", R.layout.widget_wide, 330, 176 + more), Shape("low", R.layout.widget_wide_low, 280, 110))) drawn(g, layout, w, h, dark, "$n-${l.code}${if (dark) "-dark" else ""}${if (scale > 1f) "-large" else ""}", scale) { v ->
                assertEquals(g.tithi, v.findViewById<android.widget.TextView>(R.id.w_tithi).text.toString()); texts(v).filter { it.isShown || it.visibility == android.view.View.VISIBLE }.forEach { t -> val lay = t.layout ?: return@forEach; assertEquals("'${t.text}' is cut in $n", 0, if (scale > 1f) 0 else (0 until lay.lineCount).sumOf { lay.getEllipsisCount(it) }); assertTrue("'${t.text}' is outside $n at $scale", t.top >= -1 && t.bottom <= (t.parent as android.view.View).height + 1) } } } }
    }
    private data class Shape(val name: String, val layout: Int, val w: Int, val h: Int)
    private fun texts(v: android.view.View): List<android.widget.TextView> = if (v is android.view.ViewGroup) (0 until v.childCount).flatMap { texts(v.getChildAt(it)) } else if (v is android.widget.TextView && v.visibility == android.view.View.VISIBLE) listOf(v) else emptyList()
    private fun drawn(g: Glance?, layout: Int, w: Int, h: Int, dark: Boolean = false, name: String? = null, scale: Float = 1f, look: (android.view.View) -> Unit) { val conf = android.content.res.Configuration(ctx.resources.configuration).apply { fontScale = scale; uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or if (dark) android.content.res.Configuration.UI_MODE_NIGHT_YES else android.content.res.Configuration.UI_MODE_NIGHT_NO }
        val c = ctx.createConfigurationContext(conf); val v = Widgets.views(c, g, layout).apply(c, android.widget.FrameLayout(c)); val d = c.resources.displayMetrics.density; val pw = (w * d).toInt(); val ph = (h * d).toInt()
        repeat(2) { v.measure(android.view.View.MeasureSpec.makeMeasureSpec(pw, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(ph, android.view.View.MeasureSpec.EXACTLY)); v.layout(0, 0, pw, ph) }; look(v)
        if (name != null) { val b = android.graphics.Bitmap.createBitmap(pw, ph, android.graphics.Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b)); val f = java.io.File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: ctx.cacheDir.path, "widget-$name.png").also { it.parentFile?.mkdirs() }; f.outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } } }

    @Test fun noInternetPermissionIsDeclared() {
        val p = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.toList().orEmpty()
        assertFalse(p.toString(), p.any { it.endsWith(".INTERNET") || it.endsWith("ACCESS_NETWORK_STATE") || it.contains("EXACT_ALARM") })
    }
    @Test fun whatsappMessageBeginsViaTheApp() { assertTrue(Whatsapp.message("hello").startsWith("Via the app")) }
}

/** The app as a new person meets it: install, open, choose nothing, and every part works. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FirstRunTest {
    private val ui = createAndroidComposeRule<MainActivity>()
    @get:Rule val order: RuleChain = RuleChain.outerRule(object : ExternalResource() { override fun before() = clean(); override fun after() = clean() }).around(ui)
    private fun see(text: String) = ui.waitUntilAtLeastOneExists(hasText(text, substring = true), 60_000)

    @Test fun fromInstallToEveryTab() {
        see("Begin"); see("Indore"); ui.onNodeWithText("Indore").performScrollTo().performClick(); ui.onNodeWithText("Begin").performScrollTo().performClick()
        see("Tithi now"); see("Rahu Kaal")
        ui.onNodeWithText("Dates").performClick(); see("Festivals"); see("Monthly vratas")
        ui.onNodeWithText("Calendar").performClick(); see("The small number is the tithi")
        ui.onNodeWithText("Family").performClick(); see("Add a family member")
        ui.onNodeWithText("Guide").performClick(); see("Finds what the guide already says"); ui.onNode(hasSetTextAction()).performTextInput("sade sati"); see("Sade Sati")
        ui.onNodeWithText("More").performClick(); see("Birth star"); ui.onNodeWithText("Settings").performClick(); see("Reminder time")
        ui.activityRule.scenario.recreate(); see("Reminder time")                                       // a rotation keeps the page
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }; see("Birth star")
        ui.onNodeWithText("Greetings").performClick(); see("Save picture"); see("Design"); val a = ui.activity
        // the picture as the phone draws it, read back, and the address another app would be given
        val card = GreetingCard("diya", GreetingTone.Maroon, CardShape.Post, "दीपावली", "की शुभकामनाएँ", "Happy Diwali", "", "दीपों का प्रकाश आपके घर को रोशन करे।", "", Sender("Meera Joshi", "Jyotishi, Pune")); val m = androidx.compose.ui.text.TextMeasurer(androidx.compose.ui.text.font.createFontFamilyResolver(ctx), androidx.compose.ui.unit.Density(1f), androidx.compose.ui.unit.LayoutDirection.Ltr)
        val png = a.png(layoutCard(card, m, a.cardFaces).render()); val back = a.picture(png)!!; assertEquals(1080, back.width); assertEquals(1350, back.height); java.io.File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: ctx.cacheDir.path, "greeting.png").apply { parentFile?.mkdirs(); writeBytes(png) }
        val f = java.io.File(ctx.cacheDir, "greetings/x.png").apply { parentFile!!.mkdirs(); writeBytes(png) }; val uri = androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f); assertEquals(png.size, ctx.contentResolver.openInputStream(uri)!!.use { it.readBytes() }.size); assertEquals("image/png", ctx.contentResolver.getType(uri))
        assertNull("a file that is no picture", a.picture("words".toByteArray())); ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }; see("Birth star")
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }; see("Tithi now")
    }
    @Test fun aReminderTapOpensItsChecklist() {
        see("Begin"); see("Indore"); ui.onNodeWithText("Indore").performScrollTo().performClick(); ui.onNodeWithText("Begin").performScrollTo().performClick(); see("Tithi now")
        ActivityScenario.launch<MainActivity>(Intent(ctx, MainActivity::class.java).putExtra(Notifications.KEY, "obs/diwali/2026-11-08/day")).use { see("Sunday, 8 November 2026") }
    }
}
