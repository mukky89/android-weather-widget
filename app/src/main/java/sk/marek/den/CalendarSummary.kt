package sk.marek.den

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

fun eventTouchesDay(event: DayEvent, date: LocalDate, zone: ZoneId): Boolean {
    val eventZone = if (event.allDay) ZoneOffset.UTC else zone
    val start = date.atStartOfDay(eventZone).toInstant().toEpochMilli()
    val end = date.plusDays(1).atStartOfDay(eventZone).toInstant().toEpochMilli()
    return event.begin < end && (event.end > start || event.begin == event.end && event.begin >= start)
}

fun eventCountLabel(count: Int): String = when (count) {
    1 -> "1 udalosť"
    in 2..4 -> "$count udalosti"
    else -> "$count udalostí"
}
