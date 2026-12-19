package sk.marek.den

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class WidgetAgendaTest {
    private val zone = ZoneId.of("Europe/Bratislava")
    private val morning = Instant.parse("2026-09-15T07:00:00Z").toEpochMilli() // utorok 9:00
    private fun event(id: Long, start: String, end: String, allDay: Boolean = false,
        source: CalendarSource = CalendarSource.GOOGLE) = DayEvent(id, "Udalosť $id", Instant.parse(start).toEpochMilli(), Instant.parse(end).toEpochMilli(), allDay, source)

    @Test fun mergesGoogleAndOutlookInTimeOrder() {
        val lunch = event(1, "2026-09-15T11:30:00Z", "2026-09-15T12:30:00Z")
        val meeting = event(2, "2026-09-15T08:00:00Z", "2026-09-15T09:00:00Z", source = CalendarSource.OUTLOOK)
        val result = widgetAgenda(Agenda(events = listOf(lunch, meeting)), 2, morning, zone)
        assertEquals(listOf(meeting, lunch), result.events)
        assertEquals(2, result.count)
        assertEquals(LocalDate.of(2026, 9, 15), result.date)
    }

    @Test fun finishedMeetingIsCountedButNotShown() {
        val finished = event(1, "2026-09-15T05:00:00Z", "2026-09-15T06:00:00Z")
        val next = event(2, "2026-09-15T08:00:00Z", "2026-09-15T09:00:00Z")
        val result = widgetAgenda(Agenda(events = listOf(next), dayEvents = listOf(finished, next)), 2, morning, zone)
        assertEquals(listOf(next), result.events)
        assertEquals(2, result.count)
    }

    @Test fun allDayEventsComeAfterTimedMeetings() {
        val birthday = event(1, "2026-09-15T00:00:00Z", "2026-09-16T00:00:00Z", allDay = true)
        val meeting = event(2, "2026-09-15T14:00:00Z", "2026-09-15T15:00:00Z")
        val result = widgetAgenda(Agenda(events = listOf(birthday, meeting)), 2, morning, zone)
        assertEquals(listOf(meeting, birthday), result.events)
    }

    @Test fun emptyTodayShowsNextDayWithEvents() {
        val evening = Instant.parse("2026-09-15T18:00:00Z").toEpochMilli()
        val tomorrow = event(1, "2026-09-16T07:00:00Z", "2026-09-16T08:00:00Z", source = CalendarSource.OUTLOOK)
        val result = widgetAgenda(Agenda(events = listOf(tomorrow)), 2, evening, zone)
        assertEquals(LocalDate.of(2026, 9, 16), result.date)
        assertEquals(listOf(tomorrow), result.events)
        assertEquals(1, result.count)
    }

    @Test fun limitCapsShownEventsButNotCount() {
        val events = (1L..3L).map { event(it, "2026-09-15T1${it}:00:00Z", "2026-09-15T1${it}:30:00Z") }
        val result = widgetAgenda(Agenda(events = events), 2, morning, zone)
        assertEquals(events.take(2), result.events)
        assertEquals(3, result.count)
    }

    @Test fun otherCalendarsDuplicatesAndErrorsAreIgnored() {
        val local = event(1, "2026-09-15T08:00:00Z", "2026-09-15T09:00:00Z", source = CalendarSource.LOCAL)
        val meeting = event(2, "2026-09-15T10:00:00Z", "2026-09-15T11:00:00Z")
        val result = widgetAgenda(Agenda(events = listOf(local, meeting, meeting)), 2, morning, zone)
        assertEquals(listOf(meeting), result.events)
        assertEquals(1, result.count)
        val failed = widgetAgenda(Agenda(events = listOf(meeting), error = "Nedostupné"), 2, morning, zone)
        assertEquals(WidgetAgenda(LocalDate.of(2026, 9, 15), 0, emptyList()), failed)
    }

    @Test fun headerNamesTheShownDayAndCount() {
        val today = LocalDate.of(2026, 9, 15)
        assertEquals("Dnes · 3 udalosti", agendaHeader(today, today, 3))
        assertEquals("Zajtra · 1 udalosť", agendaHeader(today.plusDays(1), today, 1))
        assertEquals("Po 21. 9. · 5 udalostí", agendaHeader(LocalDate.of(2026, 9, 21), today, 5))
        assertEquals("Dnes · bez udalostí", agendaHeader(today, today, 0))
    }

    @Test fun rowTimeShowsClockOrWholeDay() {
        assertEquals("10:00", agendaRowTime(event(1, "2026-09-15T08:00:00Z", "2026-09-15T09:00:00Z"), zone))
        assertEquals("celý deň", agendaRowTime(event(2, "2026-09-15T00:00:00Z", "2026-09-16T00:00:00Z", allDay = true), zone))
    }

    @Test fun forecastUsesShortCapitalizedDayNames() {
        assertEquals("Po", forecastShortLabel(LocalDate.of(2026, 9, 21)))
        assertEquals("Št", forecastShortLabel(LocalDate.of(2026, 9, 24)))
        assertEquals("Ne", forecastShortLabel(LocalDate.of(2026, 9, 20)))
    }

    @Test fun eventWhenNamesTheDayOutsideToday() {
        val today = LocalDate.of(2026, 9, 15)
        assertEquals("10:00", eventWhen(event(1, "2026-09-15T08:00:00Z", "2026-09-15T09:00:00Z"), today, zone))
        assertEquals("Zajtra 10:00", eventWhen(event(2, "2026-09-16T08:00:00Z", "2026-09-16T09:00:00Z"), today, zone))
        assertEquals("Ne 10:00", eventWhen(event(3, "2026-09-20T08:00:00Z", "2026-09-20T09:00:00Z"), today, zone))
        assertEquals("Zajtra celý deň", eventWhen(event(4, "2026-09-16T00:00:00Z", "2026-09-17T00:00:00Z", allDay = true), today, zone))
        // A meeting that started yesterday evening and still runs belongs to today.
        assertEquals("23:00", eventWhen(event(5, "2026-09-14T21:00:00Z", "2026-09-15T09:00:00Z"), today, zone))
    }

    @Test fun temperatureUsesRoundedWholeDegreesAndTypographicMinus() {
        assertEquals("4°", temperatureLabel(4.4))
        assertEquals("13°", temperatureLabel(12.5))
        assertEquals("0°", temperatureLabel(-0.4))
        assertEquals("−3°", temperatureLabel(-2.6))
    }
}
