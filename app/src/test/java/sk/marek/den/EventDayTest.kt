package sk.marek.den

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class EventDayTest {
    private val zone = ZoneId.of("Europe/Bratislava")
    private fun event(id: Long, start: String, end: String, allDay: Boolean = false,
        source: CalendarSource = CalendarSource.GOOGLE) = DayEvent(id, "Example", Instant.parse(start).toEpochMilli(), Instant.parse(end).toEpochMilli(), allDay, source)
    @Test fun countHandlesMultiDayAndExclusiveMidnightEnd() {
        val overnight = event(1, "2026-09-14T20:00:00Z", "2026-09-15T01:00:00Z")
        val midnightEnd = overnight.copy(end = Instant.parse("2026-09-14T22:00:00Z").toEpochMilli())
        assertTrue(eventTouchesDay(overnight, LocalDate.of(2026, 9, 15), zone))
        assertFalse(eventTouchesDay(midnightEnd, LocalDate.of(2026, 9, 15), zone))
        val allDay = event(2, "2026-09-14T00:00:00Z", "2026-09-17T00:00:00Z", true)
        assertTrue(eventTouchesDay(allDay, LocalDate.of(2026, 9, 15), ZoneId.of("America/Los_Angeles")))
        assertFalse(eventTouchesDay(allDay, LocalDate.of(2026, 9, 17), ZoneId.of("America/Los_Angeles")))
    }
    @Test fun dstDayUsesLocalBoundaries() {
        val late = event(1, "2026-10-25T22:30:00Z", "2026-10-25T23:00:00Z")
        assertTrue(eventTouchesDay(late, LocalDate.of(2026, 10, 25), zone))
        assertFalse(eventTouchesDay(late, LocalDate.of(2026, 10, 26), zone))
    }
}
