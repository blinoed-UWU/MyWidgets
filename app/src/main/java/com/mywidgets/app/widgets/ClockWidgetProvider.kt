package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.presentation.MainActivity

class ClockWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.CLOCK)
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_clock)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val timeSp = when {
                size.isTiny -> 18f
                size.isCompactHeight || size.isCompactWidth -> 24f
                size.isExpandedHeight -> 42f
                else -> 34f
            }
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tc_clock_time, timeSp, timeSp, false)
            views.setViewVisibility(R.id.tc_clock_date, if (size.isTiny || (size.isCompactHeight && size.isCompactWidth)) View.GONE else View.VISIBLE)

            views.setTextColor(R.id.tc_clock_time, palette.primaryTextColor)
            views.setTextColor(R.id.tc_clock_date, palette.secondaryTextColor)

            val openPi = PendingIntent.getActivity(
                context, 801,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            manager.updateAppWidget(id, views)
        }
    }
}
