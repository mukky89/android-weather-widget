package sk.marek.den

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** One merged list for the widget: Google and Outlook side by side, nearest first. */
data class WidgetAgenda(val date: LocalDate, val count: Int, val events: List<DayEvent>)

private val widgetSources = setOf(CalendarSource.GOOGLE, CalendarSource.OUTLOOK)
private val shortDays = listOf("Po", "Ut", "St", "Št", "Pi", "So", "Ne")

fun widgetAgenda(agenda: Agenda, limit: Int, now: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault()): WidgetAgenda {
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    if (agenda.error != null) return WidgetAgenda(today, 0, emptyList())
    val date = agenda.events.filter { it.source in widgetSources && eventIsUpcoming(it, now, zone) }
        .minOfOrNull { calendarDate(it, today, zone).coerceAtLeast(today) } ?: today
    val day = agenda.dayEvents.filter { it.source in widgetSources && eventTouchesDay(it, date, zone) }
        .distinctBy { Triple(it.id, it.begin, it.source) }
    // Finished meetings still count for the day, but the two rows show what is still ahead.
    val shown = day.filter { eventIsUpcoming(it, now, zone) }
        .sortedWith(compareBy<DayEvent> { it.allDay }.thenBy { it.begin }).take(limit)
    return WidgetAgenda(date, day.size, shown)
}

fun forecastShortLabel(date: LocalDate): String = shortDays[date.dayOfWeek.value - 1]

fun agendaHeader(date: LocalDate, today: LocalDate, count: Int): String {
    val day = when (date) {
        today -> "Dnes"
        today.plusDays(1) -> "Zajtra"
        else -> "${forecastShortLabel(date)} ${date.format(DateTimeFormatter.ofPattern("d. M."))}"
    }
    return "$day · ${if (count == 0) "bez udalostí" else eventCountLabel(count)}"
}

fun agendaRowTime(event: DayEvent, zone: ZoneId = ZoneId.systemDefault()): String = if (event.allDay) "celý deň"
    else Instant.ofEpochMilli(event.begin).atZone(zone).format(DateTimeFormatter.ofPattern("H:mm"))

/** Time of an event with its day when it is not today: "10:00", "Zajtra 10:00", "Ne 10:00". */
fun eventWhen(event: DayEvent, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): String {
    val time = agendaRowTime(event, zone)
    return when (val date = calendarDate(event, today, zone).coerceAtLeast(today)) {
        today -> time
        today.plusDays(1) -> "Zajtra $time"
        else -> "${forecastShortLabel(date)} $time"
    }
}

fun temperatureLabel(value: Double): String {
    val rounded = Math.round(value).toInt()
    return "${if (rounded < 0) "−" else ""}${kotlin.math.abs(rounded)}°"
}
