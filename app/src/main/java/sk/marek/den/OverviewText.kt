package sk.marek.den

import java.time.LocalDate
import java.time.ZoneId

data class OverviewText(val title: String, val text: String)

fun overviewText(weather: Weather?, weatherError: String?, next: DayEvent?, alarm: String?, today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()): OverviewText {
    val title = weather?.let { "${temperatureLabel(it.temperature)} · ${weatherText(it.code)} · ${it.city}" }
        ?: weatherError ?: "Počasie nie je dostupné"
    val text = listOfNotNull(next?.let { "${eventWhen(it, today, zone)} ${it.title}" }, alarm?.let { "budík $it" })
        .joinToString(" · ").ifEmpty { "Žiadne ďalšie udalosti" }
    return OverviewText(title, text)
}

/** Re-posting an unchanged notification is what used to wake the screen; post only real changes. */
fun overviewNeedsPost(previousKey: String?, key: String, active: Boolean): Boolean = !active || previousKey != key
