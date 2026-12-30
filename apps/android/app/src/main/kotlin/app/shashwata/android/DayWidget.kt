package app.shashwata.android

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.format.DateFormat
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import app.shashwata.device.AndroidStore
import app.shashwata.shared.*
import app.shashwata.ui.Calc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

/** The small widget: the tithi now, and when Rahu Kaal is. Stretched wide it becomes the other one. */
open class TodayWidget : AppWidgetProvider() {
    override fun onReceive(c: Context, i: Intent) { if (i.action == Widgets.REDRAW) later(c) else super.onReceive(c, i) }
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = later(c)
    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, o: Bundle) = later(c)
    private fun later(c: Context) { val wait = goAsync(); val app = c.applicationContext; Widgets.scope.launch { try { Widgets.redraw(app) } finally { wait?.finish() } } }
}
/** The wide widget: also the nakshatra, sunrise and sunset, and the next observance. */
class TodayWideWidget : TodayWidget()

/**
 * Draws the widgets from the same calculation as the app ([Glances]), on the phone, and asks to be woken gently when the words change: at midnight,
 * at sunrise, when a tithi or nakshatra ends, and when Rahu Kaal begins and ends. The names of the family never appear here.
 */
object Widgets {
    const val REDRAW = "app.shashwata.android.REDRAW"
    internal val scope = CoroutineScope(SupervisorJob() + Calc.lane)
    private val providers = listOf(TodayWidget::class.java, TodayWideWidget::class.java)

    fun redraw(c: Context, nowMillis: Long = System.currentTimeMillis()) { val m = AppWidgetManager.getInstance(c) ?: return
        val ids = providers.flatMap { p -> m.getAppWidgetIds(ComponentName(c, p)).toList() }; if (ids.isEmpty()) return
        val g = now(c, nowMillis); for (id in ids) m.updateAppWidget(id, sized(c, g, m.getAppWidgetOptions(id)))
        if (g != null) { val again = PendingIntent.getBroadcast(c, 0, Intent(c, TodayWidget::class.java).setAction(REDRAW), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            c.getSystemService(AlarmManager::class.java).setWindow(AlarmManager.RTC, maxOf(g.until, nowMillis + 60_000) + 2_000, 600_000, again) } }      // RTC: a sleeping phone is not woken, nobody is looking
    /** The words of this moment, or null before a city has been chosen. */
    fun now(c: Context, nowMillis: Long): Glance? { val s = Settings(AndroidStore(c)); if (!s.setupDone) return null; val place = Content.city(s.placeId).place(s.lang)
        val day = Glances.day(Almanac(place, s.lang), todayIn(place, nowMillis), DateFormat.is24HourFormat(c), s.months); return day.firstOrNull { nowMillis < it.until } ?: day.last() }

    /** The full layouts need this much height, more when the phone's text is large; below it the short ones say less instead of being cut. */
    private fun tall(c: Context) = 176f + 100f * (c.resources.configuration.fontScale - 1f).coerceIn(0f, .5f)
    /** From this height the full layouts let their longer lines wrap instead of ending them in dots. */
    private fun roomy(c: Context) = 210f + 230f * (c.resources.configuration.fontScale - 1f).coerceIn(0f, .5f)
    private fun sized(c: Context, g: Glance?, o: Bundle): RemoteViews { val t = tall(c); val r = roomy(c)
        if (Build.VERSION.SDK_INT >= 31) return RemoteViews(mapOf(SizeF(90f, 49f) to views(c, g, R.layout.widget_tiny, strip = true), SizeF(90f, 90f) to views(c, g, R.layout.widget_tiny), SizeF(140f, t) to views(c, g, R.layout.widget_small), SizeF(245f, 100f) to views(c, g, R.layout.widget_wide_low), SizeF(245f, t) to views(c, g, R.layout.widget_wide),
            SizeF(140f, r) to views(c, g, R.layout.widget_small, true), SizeF(245f, r) to views(c, g, R.layout.widget_wide, true)))
        val w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110); val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 110)
        return views(c, g, if (w >= 245 && h >= 100) (if (h >= t) R.layout.widget_wide else R.layout.widget_wide_low) else if (w >= 140 && h >= t) R.layout.widget_small else R.layout.widget_tiny, h >= r, h < 90) }
    /** The layouts start hidden and hold no words: only a [Glance] shows them, so before a city is chosen there is one line and nothing else. */
    fun views(c: Context, g: Glance?, layout: Int, roomy: Boolean = false, strip: Boolean = false): RemoteViews = RemoteViews(c.packageName, layout).apply {
        setOnClickPendingIntent(android.R.id.background, open(c, "today"))
        val wide = layout == R.layout.widget_wide || layout == R.layout.widget_wide_low; val all = if (wide) R.id.w_all else R.id.w_left
        setViewVisibility(all, if (g == null) View.INVISIBLE else View.VISIBLE); setViewVisibility(R.id.w_note, if (g == null) View.VISIBLE else View.GONE)
        if (g == null) { setTextViewText(R.id.w_note, Content.ui("widget_setup", Settings(AndroidStore(c)).lang)); return@apply }
        val feast = g.observance.substringBefore(" · ").substringBefore(","); val short = layout == R.layout.widget_tiny || layout == R.layout.widget_wide_low; val name = listOf(g.paksha, g.tithi).filter { it.isNotEmpty() }.joinToString(" ")
        val large = c.resources.configuration.fontScale > 1.3f; if (short) setViewVisibility(R.id.w_date, if (large || strip) View.GONE else View.VISIBLE)      // large text in a low widget: the tithi and Rahu Kaal need the room
        setTextViewText(R.id.w_date, g.date); setTextViewText(R.id.w_tithi, if (feast.isEmpty() || short) g.tithi else feast)
        if (!short) { setTextViewText(R.id.w_paksha, if (feast.isEmpty()) g.paksha else name); setViewVisibility(R.id.w_paksha, if (feast.isEmpty() && g.paksha.isEmpty()) View.GONE else View.VISIBLE); setTextViewText(R.id.w_ends, whole(g.ends)); setInt(R.id.w_ends, "setMaxLines", if (roomy) 2 else 1) }
        val label = if (g.rahuNow) R.id.w_rahu_now else R.id.w_rahu; setTextViewText(label, g.rahuLabel); setViewVisibility(R.id.w_rahu_now, if (g.rahuNow) View.VISIBLE else View.GONE); setViewVisibility(R.id.w_rahu, if (g.rahuNow) View.GONE else View.VISIBLE); setTextViewText(R.id.w_time, g.rahu)
        // "Rahu Kaal over" must never read "Rahu Kaal…", nor "until 4:13 PM, 31 Dec" lose its date, so at large text these lines grow a little less than the rest
        fun size(id: Int, sp: Float, dp: Float) = setTextViewTextSize(id, if (large) TypedValue.COMPLEX_UNIT_DIP else TypedValue.COMPLEX_UNIT_SP, if (large) dp else sp)
        size(R.id.w_rahu, 12f, 15f); size(R.id.w_rahu_now, 12f, 15f); if (!short) size(R.id.w_ends, 12f, 15f)
        if (layout == R.layout.widget_tiny) { setViewVisibility(R.id.w_line, if (strip) View.GONE else View.VISIBLE)
            if (strip) { setViewVisibility(R.id.w_rahu, View.GONE); setViewVisibility(R.id.w_rahu_now, View.GONE); setTextViewText(R.id.w_time, g.rahuLabel + " " + whole(g.rahu)) }
            val dp = c.resources.displayMetrics.density; val side = ((if (strip) 16 else 10) * dp).toInt(); val edge = ((if (strip) 2 else 6) * dp).toInt(); setViewPadding(R.id.w_left, side, edge, side, edge) }
        setContentDescription(R.id.w_left, g.spoken)
        if (layout == R.layout.widget_wide) { size(R.id.w_nak, 14f, 18f); size(R.id.w_sun, 12f, 15f); size(R.id.w_next, 14f, 18f); setInt(R.id.w_nak, "setMaxLines", if (!roomy) 1 else if (large) 3 else 2); setInt(R.id.w_sun, "setMaxLines", if (roomy) 2 else 1); setInt(R.id.w_next, "setMaxLines", if (roomy) 3 else 2); setTextViewText(R.id.w_nak_label, Content.ui("nakshatra", Settings(AndroidStore(c)).lang)); setTextViewText(R.id.w_sun, whole(g.sun)); setTextViewText(R.id.w_place, g.place); setImageViewBitmap(R.id.w_moon, moon(g.tithiNumber, (34 * c.resources.displayMetrics.density).toInt())) }
        if (wide) { if (short) { setViewVisibility(R.id.w_next_label, if (large) View.GONE else View.VISIBLE); size(R.id.w_next, 12f, 14f) }; setTextViewText(R.id.w_nak, if (short) g.nakshatra.substringBefore(",") else whole(g.nakshatra)); setTextViewText(R.id.w_next_label, g.nextLabel); setTextViewText(R.id.w_next, whole(g.next))
            if (g.nextId.isNotEmpty()) setOnClickPendingIntent(R.id.w_next_part, open(c, "obs/${g.nextId}/${g.nextDate}/widget")) } }
    /** Keeps "5:42 PM" and "31 Dec" on one line when the words around them wrap. */
    private fun whole(words: String) = words.replace(Regex("(?<=\\d) "), "\u00A0")
    private fun open(c: Context, key: String) = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java).setData(Uri.fromParts("widget", key, null)).putExtra(Notifications.KEY, key).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** The Moon of this tithi, the same drawing as MoonPhase in apps/ui. */
    fun moon(tithi: Int, px: Int): Bitmap { val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888); val cv = Canvas(b); val line = px / 34f; val r = px / 2f - line; val m = px / 2f; val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val phase = (tithi - 0.5) * 12.0; val waxing = phase <= 180; val k = cos(phase * PI / 180).toFloat(); val e = r * abs(k); val towardsLit = k > 0
        val lit = Path().apply { moveTo(m, m - r); arcTo(RectF(m - r, m - r, m + r, m + r), -90f, if (waxing) 180f else -180f, false); arcTo(RectF(m - e, m - r, m + e, m + r), 90f, if (waxing == towardsLit) -180f else 180f, false); close() }
        p.color = 0xFF4A2320.toInt(); cv.drawCircle(m, m, r, p); p.color = 0xFFF1E3B8.toInt(); cv.drawPath(lit, p); p.color = 0xFFC8901E.toInt(); p.style = Paint.Style.STROKE; p.strokeWidth = line; cv.drawCircle(m, m, r, p); return b }
}
