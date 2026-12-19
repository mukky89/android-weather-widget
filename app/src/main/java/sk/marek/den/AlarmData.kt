package sk.marek.den

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val XIAOMI_ALARM_SETTING = "next_alarm_clock_formatted"

// Verified against Xiaomi 13 Lite's Clock app. Null means unsupported; empty means no active wake-up alarm.
fun xiaomiAlarmText(context: Context): String? {
    if (Build.MANUFACTURER.lowercase() !in setOf("xiaomi", "redmi", "poco")) return null
    return try { Settings.System.getString(context.contentResolver, XIAOMI_ALARM_SETTING)?.trim() }
    catch (_: SecurityException) { null }
}

/** Next wake-up alarm as "po 05:30", or null when none is set. */
fun nextAlarmLabel(context: Context): String? {
    val xiaomi = xiaomiAlarmText(context)
    if (xiaomi != null) return xiaomi.ifBlank { null }
    // Some Xiaomi calendar maintenance alarms also use setAlarmClock; these are not wake-up alarms.
    val alarm = context.getSystemService(AlarmManager::class.java).nextAlarmClock
        ?.takeIf { Build.VERSION.SDK_INT < 31 || it.showIntent?.isActivity == true } ?: return null
    return Instant.ofEpochMilli(alarm.triggerTime).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("EEE HH:mm", Locale.forLanguageTag("sk-SK")))
}

fun alarmsIntent(context: Context): PendingIntent? {
    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
    return if (intent.resolveActivity(context.packageManager) != null)
        PendingIntent.getActivity(context, 200, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    else context.getSystemService(AlarmManager::class.java).nextAlarmClock?.showIntent
}
