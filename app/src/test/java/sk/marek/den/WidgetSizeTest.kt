package sk.marek.den

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizeTest {
    @Test fun layoutFollowsAvailableHeight() {
        assertEquals(R.layout.day_widget_small, dayWidgetLayoutForHeight(160))
        assertEquals(R.layout.day_widget_small, dayWidgetLayoutForHeight(235))
        assertEquals(R.layout.day_widget_compact, dayWidgetLayoutForHeight(236))
        assertEquals(R.layout.day_widget_compact, dayWidgetLayoutForHeight(319))
        assertEquals(R.layout.day_widget, dayWidgetLayoutForHeight(320))
        // Xiaomi 13 Lite reports about 353 dp for the existing 4 × 4 widget.
        assertEquals(R.layout.day_widget, dayWidgetLayoutForHeight(353))
        assertEquals(R.layout.day_widget, dayWidgetLayoutForHeight(0))
    }
}
