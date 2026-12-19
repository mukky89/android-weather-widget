package sk.marek.den

import android.app.Notification
import android.app.NotificationManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import kotlinx.coroutines.runBlocking

class OverviewDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val now = System.currentTimeMillis()
    private val state = DayState(agenda = Agenda(events = listOf(
        DayEvent(1, "Google ukážka", now + 60000, now + 3600000, false, CalendarSource.GOOGLE),
        DayEvent(2, "Outlook ukážka", now + 120000, now + 3600000, false, CalendarSource.OUTLOOK),
        DayEvent(3, "Miestny skrytý", now + 30000, now + 3600000, false, CalendarSource.LOCAL))))

    @Test fun overviewIsQuietPublicAndHasNoButtons() {
        LockscreenOverview.channel(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(LockscreenOverview.CHANNEL)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertNull(channel.sound)
        assertFalse(channel.shouldVibrate())
        assertNull("The waking channel must be gone", manager.getNotificationChannel("day_overview"))
        val notification = LockscreenOverview.build(context, state)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertTrue(notification.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0)
        assertTrue(notification.actions.isNullOrEmpty())
        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT).toString()
        assertTrue(text, text.contains("Google ukážka"))
        assertFalse(text.contains("Miestny skrytý"))
        assertNotNull(notification.bigContentView)
    }

    @Test fun unchangedOverviewIsNotPostedAgain() {
        val manager = context.getSystemService(NotificationManager::class.java)
        assumeTrue(manager.areNotificationsEnabled())
        // The app process refreshes once after start; let it finish so it does not race with this test.
        val app = context.applicationContext as DayApp
        runBlocking { app.startupRefresh?.join() }
        LockscreenOverview.channel(context)
        val notification = LockscreenOverview.build(context, state)
        val key = notification.extras.getString(LockscreenOverview.KEY)
        fun shownKey() = manager.activeNotifications.firstOrNull { it.id == LockscreenOverview.ID }?.notification?.extras?.getString(LockscreenOverview.KEY)
        try {
            LockscreenOverview.post(context, notification)
            // notify() is asynchronous; wait until the system shows it.
            val deadline = System.currentTimeMillis() + 5000
            while (shownKey() != key && System.currentTimeMillis() < deadline) Thread.sleep(50)
            assertEquals(key, shownKey())
            assertFalse("Unchanged content must not be posted again", LockscreenOverview.post(context, LockscreenOverview.build(context, state)))
            val remaining = state.agenda.events.drop(1)
            val changed = state.copy(agenda = state.agenda.copy(events = remaining, dayEvents = remaining))
            assertTrue("Changed content must be posted", LockscreenOverview.post(context, LockscreenOverview.build(context, changed)))
        } finally {
            if (LockscreenOverview.enabled(context)) LockscreenOverview.update(context, app.state.value) else manager.cancel(LockscreenOverview.ID)
        }
    }
}
