package sk.marek.den

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration

// Content heights of the three layouts at 100 % font: full 319 dp, compact 235 dp, small 156 dp.
// The panel stretches to the launcher cell, so a 4 × 4 widget keeps exactly its old footprint.
fun dayWidgetLayout(context: Context, widgetId: Int): Int {
    if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return R.layout.day_widget
    val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId)
    val key = if (context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
        AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
    return dayWidgetLayoutForHeight(options.getInt(key))
}

fun dayWidgetLayoutForHeight(height: Int): Int = when (height) {
    in 1 until 236 -> R.layout.day_widget_small
    in 236 until 320 -> R.layout.day_widget_compact
    else -> R.layout.day_widget
}
