package sk.marek.den

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Quiet day overview in the shade and on the lock screen.
 * Low importance never makes a sound or heads-up, and it is re-posted only when its content changes,
 * so the Xiaomi "wake screen for notifications" option has nothing to react to.
 */
object LockscreenOverview {
    const val CHANNEL = "day_overview_quiet"
    private const val OLD_CHANNEL = "day_overview"
    const val ID = 830
    const val JOB = 814
    const val KEY = "sk.marek.den.overview_key"
    private val dayIds = listOf(R.id.overview_day_0, R.id.overview_day_1, R.id.overview_day_2, R.id.overview_day_3)
    private val dayTexts = listOf(R.id.overview_day_text_0, R.id.overview_day_text_1, R.id.overview_day_text_2, R.id.overview_day_text_3)
    private val dayTemps = listOf(R.id.overview_day_temp_0, R.id.overview_day_temp_1, R.id.overview_day_temp_2, R.id.overview_day_temp_3)
    private val eventRows = listOf(R.id.overview_event_0, R.id.overview_event_1, R.id.overview_event_2)
    private val eventTimes = listOf(R.id.overview_event_time_0, R.id.overview_event_time_1, R.id.overview_event_time_2)
    private val eventTitles = listOf(R.id.overview_event_title_0, R.id.overview_event_title_1, R.id.overview_event_title_2)
    private val eventDots = listOf(R.id.overview_event_dot_0, R.id.overview_event_dot_1, R.id.overview_event_dot_2)

    fun enabled(context: Context) = context.getSharedPreferences("day", 0).getBoolean("lockscreen_overview", false)
    fun channel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        // The old channel had default importance, which let Xiaomi wake the screen on every refresh.
        if (manager.getNotificationChannel(OLD_CHANNEL) != null) manager.deleteNotificationChannel(OLD_CHANNEL)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "Prehľad dňa", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Tichý prehľad počasia, budíka, menín a udalostí. Nezvoní, nevibruje a nebudí displej."
            setSound(null, null); enableVibration(false); enableLights(false); setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        })
    }
    fun allowed(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.areNotificationsEnabled() && manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun build(context: Context, state: DayState): Notification {
        val today = LocalDate.now()
        val weather = state.weather.takeIf { context.hasLocation() }
        val agenda = widgetAgenda(state.agenda, 3)
        val events = if (state.agenda.error == null) agenda.events else emptyList()
        val text = overviewText(weather, state.weatherError, events.firstOrNull(), nextAlarmLabel(context), today)
        val names = namedayOrNull(context)
        val days = forecastStrip(weather?.forecast.orEmpty(), forecastToday(weather), 4)
        val footer = listOfNotNull(names?.let { "Meniny má $it" }, "ťuknutím otvoríš Deň").joinToString(" · ")
        val key = listOf(text.title, text.text, footer, weather?.code, weather?.isDay, state.agenda.error,
            days.joinToString { (date, day) -> "$date ${day?.code} ${day?.high} ${day?.low}" },
            events.joinToString { "${it.id} ${it.begin} ${it.title} ${it.source}" }).joinToString("|")

        val big = RemoteViews(context.packageName, R.layout.notification_overview).apply {
            setImageViewResource(R.id.overview_icon, weather?.let { weatherIcon(it.code, it.isDay) } ?: R.drawable.weather_unknown)
            setTextViewText(R.id.overview_title, text.title)
            setTextViewText(R.id.overview_text, text.text)
            days.forEachIndexed { index, (date, day) ->
                setTextViewText(dayIds[index], forecastShortLabel(date))
                setTextViewText(dayTexts[index], day?.let { weatherText(it.code) } ?: "—")
                setTextViewText(dayTemps[index], day?.let { "${temperatureLabel(it.high)} ${temperatureLabel(it.low)}" } ?: "")
            }
            setViewVisibility(R.id.overview_forecast, if (weather == null) View.GONE else View.VISIBLE)
            eventRows.forEachIndexed { index, row ->
                val event = events.getOrNull(index)
                setViewVisibility(row, if (event == null) View.GONE else View.VISIBLE)
                if (event == null) return@forEachIndexed
                setTextViewText(eventTimes[index], eventWhen(event, today))
                setTextViewText(eventTitles[index], event.title)
                setImageViewResource(eventDots[index], if (event.source == CalendarSource.OUTLOOK) R.drawable.dot_outlook else R.drawable.dot_google)
            }
            setTextViewText(R.id.overview_footer, footer)
        }
        val open = PendingIntent.getActivity(context, ID, Intent(context, DayActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(context, CHANNEL)
            .setSmallIcon(temperatureIcon(context, weather?.temperature))
            .setContentTitle(text.title).setContentText(text.text)
            .setStyle(Notification.DecoratedCustomViewStyle()).setCustomBigContentView(big)
            .setContentIntent(open).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setCategory(Notification.CATEGORY_STATUS).setOngoing(true).setAutoCancel(false)
            .setOnlyAlertOnce(true).setShowWhen(false).setLocalOnly(true)
            .setColor(0xFF3D6FB8.toInt())
            .addExtras(Bundle().apply { putString(KEY, key) })
            .build()
    }

    /** Status bar icon that shows the current temperature, like "2°". Falls back to the calendar icon. */
    fun temperatureIcon(context: Context, temperature: Double?): Icon {
        if (temperature == null) return Icon.createWithResource(context, R.drawable.ic_event_notification)
        val size = (24 * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(24)
        val label = temperatureLabel(temperature)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textSize = size * 0.82f
        }
        while (paint.measureText(label) > size * 0.98f && paint.textSize > size * 0.3f) paint.textSize -= 1f
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(label, size / 2f, size / 2f - (paint.descent() + paint.ascent()) / 2f, paint)
        return Icon.createWithBitmap(bitmap)
    }

    fun update(context: Context, state: DayState) {
        val manager = context.getSystemService(NotificationManager::class.java)
        schedule(context)
        if (!enabled(context)) { manager.cancel(ID); return }
        channel(context)
        if (!allowed(context)) return
        post(context, build(context, state))
    }
    /** Shows [notification] unless the same content is already on screen. Returns whether it was posted. */
    fun post(context: Context, notification: Notification): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        val active = manager.activeNotifications.firstOrNull { it.id == ID }
        if (!overviewNeedsPost(active?.notification?.extras?.getString(KEY), notification.extras.getString(KEY).orEmpty(), active != null)) return false
        return try { manager.notify(ID, notification); true } catch (_: SecurityException) { false /* Permission can be revoked between checks. */ }
    }
    fun schedule(context: Context) {
        ensureDaySchedule(context)
    }
}
