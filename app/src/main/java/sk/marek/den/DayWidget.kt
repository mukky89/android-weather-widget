package sk.marek.den

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class DayWidget : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action in setOf(AppWidgetManager.ACTION_APPWIDGET_UPDATE, AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED,
                Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_DATE_CHANGED, Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, REFRESH)) {
            val pending = goAsync()
            val app = context.applicationContext as DayApp
            app.scope.launch { try { app.refreshAgenda(); scheduleDay(context) } finally { pending.finish() } }
        }
    }
    override fun onDisabled(context: Context) {
        ensureDaySchedule(context)
    }
    companion object {
        const val REFRESH = "sk.marek.den.REFRESH"
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        private const val SECONDARY = 0xFFA9B4C2.toInt()
        private val forecastCells = listOf(R.id.forecast_0, R.id.forecast_1, R.id.forecast_2, R.id.forecast_3, R.id.forecast_4)
        private val forecastDays = listOf(R.id.forecast_day_0, R.id.forecast_day_1, R.id.forecast_day_2, R.id.forecast_day_3, R.id.forecast_day_4)
        private val forecastIcons = listOf(R.id.forecast_icon_0, R.id.forecast_icon_1, R.id.forecast_icon_2, R.id.forecast_icon_3, R.id.forecast_icon_4)
        private val forecastTemps = listOf(R.id.forecast_temp_0, R.id.forecast_temp_1, R.id.forecast_temp_2, R.id.forecast_temp_3, R.id.forecast_temp_4)
        private class Row(val row: Int, val time: Int, val title: Int, val dot: Int, val source: Int)
        private val rows = listOf(
            Row(R.id.event_row_0, R.id.event_time_0, R.id.event_title_0, R.id.event_dot_0, R.id.event_source_0),
            Row(R.id.event_row_1, R.id.event_time_1, R.id.event_title_1, R.id.event_dot_1, R.id.event_source_1))

        fun requestPin(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(ComponentName(context, DayWidget::class.java), null, null)
        }
        fun updateAll(context: Context, state: DayState) {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, DayWidget::class.java)).forEach { id -> manager.updateAppWidget(id, views(context, state, id)) }
            LockscreenOverview.update(context, state)
        }

        fun views(context: Context, state: DayState, widgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID,
            layoutId: Int = dayWidgetLayout(context, widgetId)): RemoteViews = RemoteViews(context.packageName, layoutId).apply {
            val open = PendingIntent.getActivity(context, 0, Intent(context, DayActivity::class.java), FLAGS)
            setOnClickPendingIntent(R.id.day_root, open)
            bindClockAndAlarm(context, open)
            bindWeather(context, state)
            bindAgenda(context, state, open, full = layoutId == R.layout.day_widget)
        }

        private fun RemoteViews.bindClockAndAlarm(context: Context, open: PendingIntent) {
            val alarms = alarmsIntent(context) ?: open
            setOnClickPendingIntent(R.id.day_clock_area, alarms)
            setOnClickPendingIntent(R.id.day_alarm_area, alarms)
            val alarm = nextAlarmLabel(context)
            setTextViewText(R.id.day_alarm, alarm ?: "bez budíka")
            setContentDescription(R.id.day_alarm_area, alarm?.let { "Najbližší budík $it. Otvoriť budíky." } ?: "Žiadny budík. Otvoriť budíky.")
            val names = namedayOrNull(context)
            setTextViewText(R.id.day_names, names?.let { " · $it" } ?: "")
            setContentDescription(R.id.day_clock_area, "Hodiny${names?.let { ", meniny má $it" } ?: ""}. Otvoriť budíky.")
        }

        private fun RemoteViews.bindWeather(context: Context, state: DayState) {
            val weather = state.weather.takeIf { context.hasLocation() }
            val forecastTarget = PendingIntent.getActivity(context, 201, Intent(context, ForecastActivity::class.java), FLAGS)
            setOnClickPendingIntent(R.id.day_weather_card, forecastTarget)
            setOnClickPendingIntent(R.id.day_forecast, forecastTarget)
            setImageViewResource(R.id.day_weather_icon, weather?.let { weatherIcon(it.code, it.isDay) } ?: R.drawable.weather_unknown)
            if (weather == null) {
                setTextViewText(R.id.day_temperature, "—°")
                setTextViewText(R.id.day_weather, state.weatherError ?: "Nastav počasie v appke")
                setContentDescription(R.id.day_weather_card, state.weatherError ?: "Počasie zatiaľ nie je dostupné")
            } else {
                setTextViewText(R.id.day_temperature, temperatureLabel(weather.temperature))
                setTextViewText(R.id.day_weather, "${temperatureLabel(weather.high)} / ${temperatureLabel(weather.low)} · ${weather.city}")
                setContentDescription(R.id.day_weather_card, "${weather.city}: ${temperatureLabel(weather.temperature)}, ${weatherText(weather.code)}, " +
                    "dnes ${temperatureLabel(weather.high)} až ${temperatureLabel(weather.low)}. Otvoriť predpoveď na Windy.com.")
            }
            // The hero already shows today, so the strip starts with tomorrow.
            forecastStrip(weather?.forecast.orEmpty(), forecastToday(weather), forecastCells.size).forEachIndexed { index, (date, day) ->
                setTextViewText(forecastDays[index], forecastShortLabel(date))
                setImageViewResource(forecastIcons[index], day?.let { weatherIcon(it.code, true) } ?: R.drawable.weather_unknown)
                setTextViewText(forecastTemps[index], day?.let { highLow(it.high, it.low) } ?: "—")
                setContentDescription(forecastCells[index], date.format(DateTimeFormatter.ofPattern("d. M.")) + ": " + (day?.let {
                    "${weatherText(it.code)}, ${temperatureLabel(it.high)} až ${temperatureLabel(it.low)}" } ?: "predpoveď nie je dostupná"))
            }
        }

        private fun highLow(high: Double, low: Double): CharSequence = SpannableStringBuilder(temperatureLabel(high)).apply {
            append(" ")
            append(temperatureLabel(low), ForegroundColorSpan(SECONDARY), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

        private fun RemoteViews.bindAgenda(context: Context, state: DayState, open: PendingIntent, full: Boolean) {
            val today = LocalDate.now()
            val agenda = widgetAgenda(state.agenda, Int.MAX_VALUE)
            val hidden = context.getSharedPreferences("day", Context.MODE_PRIVATE).getStringSet("hidden_calendars", emptySet()).orEmpty()
            val visible = state.agenda.calendars.filter { it.id.toString() !in hidden }
            val available = visible.any { it.source == CalendarSource.GOOGLE || it.source == CalendarSource.OUTLOOK }
            // Google Calendar shows every calendar synced into Android, Outlook ones included.
            val source = if (visible.none { it.source == CalendarSource.GOOGLE } && visible.any { it.source == CalendarSource.OUTLOOK })
                CalendarSource.OUTLOOK else CalendarSource.GOOGLE
            val dayTarget = PendingIntent.getActivity(context, 300, Intent(context, CalendarActionActivity::class.java)
                .putExtra("source", source.name).putExtra("date", agenda.date.toString()), FLAGS)
            val addTarget = PendingIntent.getActivity(context, 100, Intent(context, CalendarActionActivity::class.java)
                .putExtra("source", source.name).putExtra("insert", true), FLAGS)
            val error = state.agenda.error
            setTextViewText(R.id.day_agenda_header, if (error != null || !available) "Kalendár" else agendaHeader(agenda.date, today, agenda.count))
            setOnClickPendingIntent(R.id.day_agenda_header, if (available) dayTarget else open)
            setContentDescription(R.id.day_agenda_header, "Otvoriť deň ${agenda.date.format(DateTimeFormatter.ofPattern("d. M. yyyy"))} v kalendári")
            setOnClickPendingIntent(R.id.day_add, addTarget)

            val shown = agenda.events.take(if (full) 2 else 1)
            rows.forEachIndexed { index, ids ->
                val event = shown.getOrNull(index)
                if (event == null) {
                    if (index > 0) { setViewVisibility(ids.row, View.INVISIBLE); return@forEachIndexed }
                    val message = error ?: if (available) "Žiadne ďalšie udalosti" else "Pripojiť kalendár"
                    setViewVisibility(ids.row, View.VISIBLE)
                    for (id in listOf(ids.time, ids.dot, ids.source)) setViewVisibility(id, View.GONE)
                    setTextViewText(ids.title, message)
                    setOnClickPendingIntent(ids.row, if (available) dayTarget else open)
                    setContentDescription(ids.row, message)
                    return@forEachIndexed
                }
                val outlook = event.source == CalendarSource.OUTLOOK
                for (id in listOf(ids.row, ids.time, ids.dot, ids.source)) setViewVisibility(id, View.VISIBLE)
                // Full rows sit under a header naming the day; single chips must say it themselves.
                setTextViewText(ids.time, if (full) agendaRowTime(event) else eventWhen(event, today))
                setTextViewText(ids.title, event.title)
                setImageViewResource(ids.dot, if (outlook) R.drawable.dot_outlook else R.drawable.dot_google)
                setTextViewText(ids.source, if (outlook) "Outlook" else "Google")
                setOnClickPendingIntent(ids.row, eventTarget(context, event, index))
                setContentDescription(ids.row, "${eventWhen(event, today)} ${event.title}, ${if (outlook) "Outlook" else "Google"}. Otvoriť udalosť.")
            }
            val more = agenda.events.size - shown.size
            setTextViewText(R.id.event_more, "+$more")
            setViewVisibility(R.id.event_more, if (!full && more > 0) View.VISIBLE else View.GONE)
        }

        private fun eventTarget(context: Context, event: DayEvent, index: Int): PendingIntent = PendingIntent.getActivity(context, 10 + index,
            Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id))
                .setIdentifier("${event.id}:${event.begin}")
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end)
                .also { intent ->
                    // Google Calendar opens Android provider IDs, including exported Outlook events.
                    val google = Intent(intent).setPackage("com.google.android.calendar")
                    if (google.resolveActivity(context.packageManager) != null) intent.setPackage("com.google.android.calendar")
                }, FLAGS)
    }
}

fun weatherIcon(code: Int, isDay: Boolean): Int = when (code) {
    0 -> if (isDay) R.drawable.weather_sun else R.drawable.weather_night
    1, 2 -> if (isDay) R.drawable.weather_partly else R.drawable.weather_night_cloud
    3 -> R.drawable.weather_cloud
    45, 48 -> R.drawable.weather_fog
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> R.drawable.weather_rain
    71, 73, 75, 77, 85, 86 -> R.drawable.weather_snow
    95, 96, 99 -> R.drawable.weather_storm
    else -> R.drawable.weather_unknown
}
