package sk.marek.den

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.Instant

class ForecastDataTest {
    @Test fun dailyTimestampUsesForecastLocationTimezone() {
        assertEquals(LocalDate.of(2026,9,14), forecastDate(1789336800,"Europe/Bratislava"))
        assertEquals(LocalDate.of(2026,9,13), forecastDate(1789336800,"Pacific/Honolulu"))
    }
    @Test fun stripStartsTomorrowAndNeverRelabelsYesterday() {
        val today=LocalDate.of(2026,9,15)
        val days=(0L..6L).map { ForecastDay(today.minusDays(1).plusDays(it),1,10.0,20.0) }
        val strip=forecastStrip(days,today,5)
        assertEquals((1L..5L).map { today.plusDays(it) }, strip.map { it.first })
        assertEquals(strip.map { it.first }, strip.map { it.second!!.date })
    }
    @Test fun missingForecastDatesStayMissingRatherThanShiftingTemperatures() {
        val today=LocalDate.of(2026,9,15)
        val strip=forecastStrip(listOf(ForecastDay(today.plusDays(2),61,11.0,14.0)),today,5)
        assertNull(strip[0].second); assertEquals(14.0,strip[1].second!!.high,0.0); assertNull(strip[2].second)
        assertTrue(forecastStrip(emptyList(),today,4).all { it.second == null })
    }
    @Test fun todayTracksWeatherCityEvenIfPhoneUsesAnotherTimezone() {
        val w=Weather(20.0,0,10.0,22.0,"Test",0,0,0.0,0.0,timezone="Pacific/Honolulu")
        assertEquals(LocalDate.of(2026,9,13),forecastToday(w,Instant.parse("2026-09-14T02:00:00Z")))
    }
}
