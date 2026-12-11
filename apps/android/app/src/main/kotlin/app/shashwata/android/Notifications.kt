package app.shashwata.android

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import app.shashwata.shared.*

/**
 * Delivers what [Reminders] / [ReminderRunner] plan. The planning (which reminder, at what instant) is pure Kotlin and is tested on the JVM in
 * apps/shared; this file only hands each planned reminder to AlarmManager and posts it as a notification when it fires.
 */
object Notifications {
    const val CHANNEL = "observances"
    fun ensureChannel(c: Context) { c.getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL, "Observances", NotificationManager.IMPORTANCE_DEFAULT)) }

    fun schedule(c: Context, plan: List<Reminder>, nowMillis: Long = System.currentTimeMillis()) {
        val am = c.getSystemService(AlarmManager::class.java)
        plan.filter { it.atMillis > nowMillis }.forEach { r ->
            val i = Intent(c, AlarmReceiver::class.java).putExtra("title", r.title).putExtra("body", r.body).putExtra("key", r.key)
            val pi = PendingIntent.getBroadcast(c, r.key.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)   // same key: replaced, never doubled
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.atMillis, pi)
        }
    }
    /** Re-plans the next days and the next year's anniversaries. Called on start, on boot and after any change to people or place. */
    fun replan(c: Context) {
        val store = AndroidStore(c); val s = Settings(store); val city = Content.cities.first { it.id == s.placeId }
        val alm = Almanac(city.place(), s.lang); val today = todayOf(city)
        schedule(c, ReminderRunner(store).plan(alm, People(store).all(), s.lang, s.reminderHour, today, System.currentTimeMillis(), days = 14))
    }
    private fun todayOf(city: City): Triple<Int, Int, Int> = city.place().civilDate(app.shashwata.engine.AstroTime.fromEpochMillis(System.currentTimeMillis()))
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Notifications.ensureChannel(c)
        val n = NotificationCompat.Builder(c, Notifications.CHANNEL).setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(i.getStringExtra("title")).setContentText(i.getStringExtra("body")).setAutoCancel(true).build()
        c.getSystemService(NotificationManager::class.java).notify(i.getStringExtra("key").hashCode(), n)
    }
}
class BootReceiver : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { if (i.action == Intent.ACTION_BOOT_COMPLETED) Notifications.replan(c) } }

/** SharedPreferences-backed store, private to the app. Never backed up, never sent anywhere (allowBackup is false). */
class AndroidStore(c: Context) : KeyValueStore {
    private val p = c.getSharedPreferences("shashwata", Context.MODE_PRIVATE)
    override fun get(key: String) = p.getString(key, null)
    override fun put(key: String, value: String) { p.edit().putString(key, value).apply() }
    override fun remove(key: String) { p.edit().remove(key).apply() }
}
