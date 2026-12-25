package app.shashwata.android

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import app.shashwata.engine.AstroTime
import app.shashwata.shared.*
import app.shashwata.ui.Calc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Delivers what [Reminders] / [ReminderRunner] plan. The planning (which reminder, at what instant) is pure Kotlin and is tested on the JVM in
 * apps/shared; this file hands each planned reminder of the next two weeks to AlarmManager, takes back those that no longer apply, and
 * plans again every night, on restart, on an update and when the clock or the zone changes. So reminders go on even if the app is never opened.
 */
object Notifications {
    const val CHANNEL = "observances"; const val KEY = "key"
    private const val AHEAD_DAYS = 15; private const val DAY = 86_400_000L
    private val scope = CoroutineScope(SupervisorJob() + Calc.lane)

    fun manager(c: Context): NotificationManager = c.getSystemService(NotificationManager::class.java)
    fun allowed(c: Context) = manager(c).areNotificationsEnabled()
    fun ensureChannel(c: Context, lang: Lang) = manager(c).createNotificationChannel(NotificationChannel(CHANNEL, Content.ui("channel", lang), NotificationManager.IMPORTANCE_DEFAULT))

    private fun alarm(c: Context, key: String, r: Reminder?, flags: Int): PendingIntent? {
        // the key is part of the intent's address, so the same reminder is replaced and two different ones never collide
        val i = Intent(c, AlarmReceiver::class.java).setData(Uri.fromParts("reminder", key, null)); if (r != null) i.putExtra("title", r.title).putExtra("body", r.body).putExtra(KEY, key)
        return PendingIntent.getBroadcast(c, 0, i, flags or PendingIntent.FLAG_IMMUTABLE)
    }
    fun isScheduled(c: Context, key: String) = alarm(c, key, null, PendingIntent.FLAG_NO_CREATE) != null

    /** Makes the phone's alarms equal to [plan]: adds, replaces, and cancels what an earlier plan had and this one has not. */
    fun schedule(c: Context, plan: List<Reminder>, nowMillis: Long = System.currentTimeMillis()) {
        val am = c.getSystemService(AlarmManager::class.java); val store = AndroidStore(c); val due = plan.filter { it.atMillis > nowMillis }
        val before = store.get("scheduled")?.split('\n')?.filter { it.isNotEmpty() }.orEmpty().toSet(); val keys = due.map { it.key }.toSet()
        (before - keys).forEach { k -> alarm(c, k, null, PendingIntent.FLAG_NO_CREATE)?.let { am.cancel(it); it.cancel() } }
        due.forEach { r -> am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.atMillis, alarm(c, r.key, r, PendingIntent.FLAG_UPDATE_CURRENT)!!) }
        store.put("scheduled", keys.joinToString("\n"))
    }
    fun replan(c: Context, nowMillis: Long = System.currentTimeMillis()) {
        val store = AndroidStore(c); val s = Settings(store); if (!s.setupDone) return
        val place = Content.city(s.placeId).place(s.lang); ensureChannel(c, s.lang)
        val plan = ReminderRunner(store).plan(Almanac(place, s.lang), People(store).all(), s.lang, s.reminderHour, place.civilDate(AstroTime.fromEpochMillis(nowMillis)), nowMillis, AHEAD_DAYS, s.remindObservances)
        schedule(c, plan.filter { it.atMillis < nowMillis + AHEAD_DAYS * DAY }, nowMillis)
        val nightly = PendingIntent.getBroadcast(c, 0, Intent(c, ReplanReceiver::class.java).setAction(ReplanReceiver.NIGHTLY), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        c.getSystemService(AlarmManager::class.java).set(AlarmManager.RTC, nowMillis + DAY, nightly)      // does not wake the phone
    }
    /** [replan] away from the screen's thread; [done] always runs. */
    fun replanSoon(c: Context, done: () -> Unit = {}) { val app = c.applicationContext; scope.launch { try { replan(app) } finally { done() } } }

    fun show(c: Context, key: String, title: String, body: String) {
        ensureChannel(c, Settings(AndroidStore(c)).lang)
        val open = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).setData(Uri.fromParts("reminder", key, null)).putExtra(KEY, key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager(c).notify(key, 1, NotificationCompat.Builder(c, CHANNEL).setSmallIcon(R.drawable.ic_stat_moon).setColor(0xFFB5420E.toInt()).setContentTitle(title).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body)).setContentIntent(open).setCategory(NotificationCompat.CATEGORY_REMINDER).setAutoCancel(true).build())
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { val key = i.getStringExtra(Notifications.KEY) ?: return; Notifications.show(c, key, i.getStringExtra("title").orEmpty(), i.getStringExtra("body").orEmpty()) }
}
class ReplanReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) { if (i.action !in ACTIONS) return; val wait = goAsync(); Notifications.replanSoon(c) { wait.finish() } }
    companion object { const val NIGHTLY = "app.shashwata.android.REPLAN"
        private val ACTIONS = setOf(NIGHTLY, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED) }
}

/** SharedPreferences-backed store, private to the app. Never backed up, never sent anywhere (see data_extraction_rules.xml). */
class AndroidStore(c: Context) : KeyValueStore {
    private val p = c.getSharedPreferences("shashwata", Context.MODE_PRIVATE)
    override fun get(key: String): String? = p.getString(key, null)
    override fun put(key: String, value: String) { p.edit().putString(key, value).apply() }
    override fun remove(key: String) { p.edit().remove(key).apply() }
}
