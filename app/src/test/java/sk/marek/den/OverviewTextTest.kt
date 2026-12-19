package sk.marek.den

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class OverviewTextTest {
    private val zone = ZoneId.of("Europe/Bratislava")
    private val today = LocalDate.of(2026, 12, 19)
    private val weather = Weather(2.3, 2, -2.0, 4.0, "Bratislava", 0, 0, 48.15, 17.11)
    private val meeting = DayEvent(1, "Stretnutie tímu", Instant.parse("2026-12-19T09:00:00Z").toEpochMilli(),
        Instant.parse("2026-12-19T10:00:00Z").toEpochMilli(), false, CalendarSource.OUTLOOK)

    @Test fun titleShowsTemperatureConditionAndCity() {
        assertEquals("2° · Polooblačno · Bratislava", overviewText(weather, null, meeting, "po 05:30", today, zone).title)
    }

    @Test fun textJoinsNextEventAndAlarm() {
        assertEquals("10:00 Stretnutie tímu · budík po 05:30", overviewText(weather, null, meeting, "po 05:30", today, zone).text)
        assertEquals("budík po 05:30", overviewText(weather, null, null, "po 05:30", today, zone).text)
        assertEquals("10:00 Stretnutie tímu", overviewText(weather, null, meeting, null, today, zone).text)
    }

    @Test fun emptyDayAndMissingWeatherHaveReadableFallbacks() {
        val empty = overviewText(null, "Poloha nie je dostupná", null, null, today, zone)
        assertEquals("Poloha nie je dostupná", empty.title)
        assertEquals("Žiadne ďalšie udalosti", empty.text)
        assertEquals("Počasie nie je dostupné", overviewText(null, null, null, null, today, zone).title)
    }

    @Test fun repostOnlyWhenContentChangedOrNotificationIsGone() {
        assertFalse(overviewNeedsPost(previousKey = "a", key = "a", active = true))
        assertTrue(overviewNeedsPost(previousKey = "a", key = "b", active = true))
        assertTrue(overviewNeedsPost(previousKey = "a", key = "a", active = false))
        assertTrue(overviewNeedsPost(previousKey = null, key = "a", active = true))
    }
}
