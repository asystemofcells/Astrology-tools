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
import app.shashwata.engine.*
import app.shashwata.shared.*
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
    @Test fun tithiAnniversaryResolvesOnDevice() {
        val r = TithiAnniversaries().find(2015, 9, 20, 10, 0, indore.place(), 2027, "aparahna"); assertTrue(r.dates.isNotEmpty())
    }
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
    @Test fun theNextTwoWeeksArePlannedFromTheSavedChoices() {
        val s = Settings(AndroidStore(ctx)); s.setupDone = true; s.placeId = "indore"; s.remindObservances = true
        val now = indore.place().midnight(2099, 11, 1).epochMillis; Notifications.replan(ctx, now)                 // far ahead, so no alarm of this test can fire
        val keys = AndroidStore(ctx).get("scheduled")!!.split('\n').filter { it.isNotEmpty() }; assertTrue(keys.toString(), keys.size in 2..40); assertTrue(keys.all { Notifications.isScheduled(ctx, it) })
        s.remindObservances = false; Notifications.replan(ctx, now); assertEquals("", AndroidStore(ctx).get("scheduled")); assertTrue(keys.none { Notifications.isScheduled(ctx, it) })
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
        see("Begin"); see("Indore"); ui.onNodeWithText("Begin").performScrollTo().performClick()
        see("Next three observances"); see("Rahu Kaal")
        ui.onNodeWithText("Dates").performClick(); see("Festivals"); see("Show earlier dates")
        ui.onNodeWithText("Calendar").performClick(); see("The small number is the tithi")
        ui.onNodeWithText("People").performClick(); see("Add a person")
        ui.onNodeWithText("Guide").performClick(); see("Finds what the guide already says"); ui.onNode(hasSetTextAction()).performTextInput("sade sati"); see("Sade Sati")
        ui.onNodeWithText("More").performClick(); see("Birth star"); ui.onNodeWithText("Settings").performClick(); see("Reminder time")
        ui.activityRule.scenario.recreate(); see("Reminder time")                                       // a rotation keeps the page
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }; see("Birth star")
        ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }; see("Next three observances")
    }
    @Test fun aReminderTapOpensItsChecklist() {
        see("Begin"); ui.onNodeWithText("Begin").performScrollTo().performClick(); see("Next three observances")
        ActivityScenario.launch<MainActivity>(Intent(ctx, MainActivity::class.java).putExtra(Notifications.KEY, "obs/diwali/2026-11-08")).use { see("Sunday, 8 November 2026") }
    }
}
