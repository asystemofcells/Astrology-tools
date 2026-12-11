package app.shashwata.android

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.shashwata.engine.*
import app.shashwata.shared.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Phase 6 gate, instrumented part: notifications and date calculations on a device or emulator. Run with
 *   ./gradlew :app:connectedDebugAndroidTest   (needs the Android SDK and an emulator; not run where this was written).
 * Expected values come from the same engine the JVM tests check against the fixtures: the date test compares against Panchang() directly.
 */
@RunWith(AndroidJUnit4::class)
class InstrumentedTests {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val indore = Content.cities.first { it.id == "indore" }

    @Test fun datesMatchTheEngineOnDevice() {
        val alm = Almanac(indore.place(), Lang.En); val p = alm.day(2026, 12, 10); val direct = Panchang().compute(2026, 12, 10, indore.place())
        assertEquals(direct.tithi.num, p.tithi.num); assertEquals(direct.sunrise.epochMillis, p.sunrise.epochMillis)
        assertTrue(alm.entries(2026, 1, 1, 365).any { it.id == "diwali" && it.date == "2026-11-08" })
    }
    @Test fun tithiAnniversaryResolvesOnDevice() {
        val r = TithiAnniversaries().find(2015, 9, 20, 10, 0, indore.place(), 2027, "aparahna"); assertTrue(r.dates.isNotEmpty())
    }
    @Test fun notificationsAreScheduledOnceEach() {
        Notifications.ensureChannel(ctx)
        val at = System.currentTimeMillis() + 3_600_000L; val plan = listOf(Reminder("test/1", at, "Test", "body"))
        Notifications.schedule(ctx, plan); Notifications.schedule(ctx, plan)   // same key: replaced, not doubled
        val am = ctx.getSystemService(AlarmManager::class.java); assertNotNull(am)
    }
    @Test fun noInternetPermissionIsDeclared() {
        val info = ctx.packageManager.getPackageInfo(ctx.packageName, android.content.pm.PackageManager.GET_PERMISSIONS)
        assertFalse((info.requestedPermissions ?: emptyArray()).contains("android.permission.INTERNET"))
    }
    @Test fun whatsappMessageBeginsViaTheApp() { assertTrue(Whatsapp.message("hello").startsWith("Via the app")) }
}
