package sk.marek.den

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.TextClock
import android.widget.TextView
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

class DayDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<DayActivity>()
    @Test fun agendaMergesGoogleAndOutlookByTime() {
        val context = compose.activity
        val now = System.currentTimeMillis()
        val calendars = listOf(DayCalendar(1, "Google", "example.test", CalendarSource.GOOGLE), DayCalendar(2, "Outlook", "example.test", CalendarSource.OUTLOOK))
        val outlook = DayEvent(902, "Outlook prvý", now + 60000, now + 120000, false, CalendarSource.OUTLOOK)
        val google = DayEvent(901, "Google druhý", now + 180000, now + 240000, false, CalendarSource.GOOGLE)
        val later = google.copy(id = 903, title = "Google tretí", begin = now + 300000, end = now + 360000)
        assumeTrue("Udalosti musia byť v ten istý deň", LocalDate.now() == java.time.Instant.ofEpochMilli(later.end).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
        compose.runOnUiThread {
            val state = DayState(agenda = Agenda(calendars = calendars, events = listOf(later, google, outlook)))
            val full = DayWidget.views(context, state, layoutId = R.layout.day_widget).apply(context, FrameLayout(context))
            fun text(view: View, id: Int) = view.findViewById<TextView>(id).text.toString()
            assertEquals("Outlook prvý", text(full, R.id.event_title_0))
            assertEquals("Outlook", text(full, R.id.event_source_0))
            assertEquals("Google druhý", text(full, R.id.event_title_1))
            assertEquals(View.VISIBLE, full.findViewById<View>(R.id.event_row_1).visibility)
            assertTrue(text(full, R.id.day_agenda_header).startsWith("Dnes · 3 udalosti"))
            val small = DayWidget.views(context, state, layoutId = R.layout.day_widget_small).apply(context, FrameLayout(context))
            assertEquals("Outlook prvý", text(small, R.id.event_title_0))
            assertEquals("+2", text(small, R.id.event_more))
            val single = DayWidget.views(context, DayState(agenda = Agenda(calendars = calendars, events = listOf(google))), layoutId = R.layout.day_widget)
                .apply(context, FrameLayout(context))
            assertEquals(View.INVISIBLE, single.findViewById<View>(R.id.event_row_1).visibility)
            val empty = DayWidget.views(context, DayState(agenda = Agenda(calendars = calendars)), layoutId = R.layout.day_widget).apply(context, FrameLayout(context))
            assertEquals("Žiadne ďalšie udalosti", text(empty, R.id.event_title_0))
            assertEquals(View.GONE, empty.findViewById<View>(R.id.event_dot_0).visibility)
        }
    }
    @Test fun nativeCalendarRoutesKeepTheirSourceAndDate() {
        val date = LocalDate.of(2026, 9, 16)
        for (source in listOf(CalendarSource.GOOGLE, CalendarSource.OUTLOOK)) {
            val day = calendarDayIntent(source, date)
            assertEquals(calendarPackage(source), day.`package`)
            assertEquals("time/epoch", day.type)
            val at = android.content.ContentUris.parseId(day.data!!)
            assertEquals(date, java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate())
            assertEquals("DAY", day.getStringExtra("VIEW"))
            val insert = calendarInsertIntent(source)
            assertEquals(calendarPackage(source), insert.`package`)
            assertEquals(android.content.Intent.ACTION_INSERT, insert.action)
            assertEquals("vnd.android.cursor.dir/event", insert.type)
        }
    }
    @Test fun localNamedaysAndWidgetRenderWithoutAccountAccess() {
        val context = compose.activity
        assertTrue(nameday(context, LocalDate.of(2026, 9, 14)).contains("Ľudomil"))
        assertTrue(nameday(context, LocalDate.of(2026, 4, 25)).contains("Marek"))
        val common = listOf(R.id.day_panel, R.id.day_clock, R.id.day_date, R.id.day_temperature, R.id.day_weather, R.id.day_alarm, R.id.event_title_0)
        val expected = mapOf(
            R.layout.day_widget_small to common,
            R.layout.day_widget_compact to common + listOf(R.id.forecast_day_0, R.id.forecast_temp_0, R.id.forecast_temp_4),
            R.layout.day_widget to common + listOf(R.id.forecast_day_0, R.id.forecast_temp_0, R.id.forecast_temp_4, R.id.day_add, R.id.event_title_1, R.id.event_source_1))
        compose.runOnUiThread {
            // The 353 dp case is the real 4 × 4 cell on Xiaomi 13 Lite.
            for ((width, height) in listOf(250 to 160, 350 to 160, 250 to 236, 350 to 260, 250 to 320, 350 to 320, 350 to 353, 392 to 353)) {
                val layout = dayWidgetLayoutForHeight(height)
                val parent = FrameLayout(context)
                context.addContentView(parent, android.view.ViewGroup.LayoutParams(-1, -1))
                val fixture = Weather(-12.4, 2, -14.0, -9.0, "Banská Štiavnica", System.currentTimeMillis(), System.currentTimeMillis(), 0.0, 0.0,
                    forecast = (0L..6L).map { ForecastDay(LocalDate.now().plusDays(it), listOf(2,0,3,61,95,71,1)[it.toInt()], -18.0-it, -10.0-it) })
                val now = System.currentTimeMillis()
                val events = (0..2).map { DayEvent(700L + it, "Veľmi dlhý názov stretnutia číslo $it s externým partnerom", now, now + 60000, false,
                    if (it == 0) CalendarSource.OUTLOOK else CalendarSource.GOOGLE) }
                val view = DayWidget.views(context, DayState(agenda = Agenda(events = events), weather = fixture), layoutId = layout).apply(context, parent)
                parent.addView(view)
                val d = context.resources.displayMetrics.density
                val w = (width*d).toInt(); val h = (height*d).toInt()
                view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                view.layout(0, 0, w, h)
                for (id in expected.getValue(layout)) {
                    val child = view.findViewById<View>(id)
                    val rect = android.graphics.Rect(); child.getDrawingRect(rect)
                    (view as android.view.ViewGroup).offsetDescendantRectToMyCoords(child, rect)
                    assertTrue("Clipped view ${context.resources.getResourceEntryName(id)} at $width × $height: $rect", rect.bottom <= h && rect.right <= w && rect.top >= 0 && rect.left >= 0)
                    // Fixed-height containers clip too: every checked view must fit inside its own parent.
                    val parentView = child.parent as View
                    assertTrue("View ${context.resources.getResourceEntryName(id)} overflows its parent at $width × $height (font ${context.resources.configuration.fontScale}): " +
                        "${child.top}..${child.bottom} in ${parentView.height}", child.top >= 0 && child.bottom <= parentView.height - parentView.paddingBottom)
                    // A squeezed TextView cuts its own glyphs even when it stays inside the parent.
                    if (child is TextView && child.layout != null) assertTrue("Text ${context.resources.getResourceEntryName(id)} is cut at $width × $height " +
                        "(font ${context.resources.configuration.fontScale}): needs ${child.layout.height + child.totalPaddingTop + child.totalPaddingBottom}, has ${child.height}",
                        child.layout.height + child.totalPaddingTop + child.totalPaddingBottom <= child.height)
                }
                val clock = view.findViewById<View>(R.id.day_clock_area)
                val weather = view.findViewById<View>(R.id.day_weather_card)
                assertTrue("Clock and weather must not overlap", clock.right <= weather.left)
                for (id in listOf(R.id.day_clock_area, R.id.day_weather_card, R.id.day_alarm_area, R.id.event_row_0)) assertTrue(view.findViewById<View>(id).hasOnClickListeners())
                if (layout == R.layout.day_widget) {
                    val header = view.findViewById<View>(R.id.day_agenda_header); val alarm = view.findViewById<View>(R.id.day_alarm_area); val add = view.findViewById<View>(R.id.day_add)
                    assertTrue("Header, alarm and + targets must remain separate", header.right <= alarm.left && alarm.right <= add.left)
                    assertTrue(header.hasOnClickListeners() && add.hasOnClickListeners() && add.height >= (44 * d).toInt() - 1)
                }
                assertEquals("H:mm", view.findViewById<TextClock>(R.id.day_clock).format24Hour.toString())
                val b = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); view.draw(Canvas(b))
                File(context.filesDir,"day-widget-$width-$height.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG,100,it) }
                (parent.parent as android.view.ViewGroup).removeView(parent)
            }
        }
    }
    @Test fun pinOnlyWhenExplicitlyRequested() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("pinDayWidget") == "yes")
        compose.onNodeWithText("Pridať widget na plochu").performClick()
    }
    @Test fun enableWeatherOnlyWhenExplicitlyAuthorized() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("enableAuthorizedWeather") == "yes")
        compose.onNodeWithText("Poloha povolená · obnoviť").performScrollTo().performClick()
        val app = compose.activity.application as DayApp
        runBlocking { app.refresh(true) }
        val state = app.state.value
        val report = JSONObject().put("weatherEnabled", app.getSharedPreferences("day", 0).getBoolean("weather_enabled", false))
            .put("hasWeather", state.weather != null).put("weatherError", state.weatherError ?: JSONObject.NULL)
            .put("calendarError", state.agenda.error ?: JSONObject.NULL)
        for (source in CalendarSource.entries) report.put(source.name, JSONObject()
            .put("calendars", state.agenda.calendars.count { it.source == source })
            .put("events", state.agenda.events.count { it.source == source }))
        File(app.filesDir, "device-status.json").writeText(report.toString())
        assertTrue(report.getBoolean("weatherEnabled"))
        assertNull(state.agenda.error)
    }
}
