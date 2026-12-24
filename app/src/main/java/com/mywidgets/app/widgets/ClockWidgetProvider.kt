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
import com.mywidgets.app.domain.model.WidgetLayoutTier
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
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_clock)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val (timeSp, dateSp, dateFormat, dateMaxLines) = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> ClockSpec(19f, 9.5f, "d MMM", 1)
                WidgetLayoutTier.WIDE_STRIP -> if (size.isWide) {
                    ClockSpec(27f, 11.5f, "EEEE, d MMM", 1)
                } else {
                    ClockSpec(22f, 10.5f, "EEE, d MMM", 1)
                }
                WidgetLayoutTier.TALL_COLUMN -> ClockSpec(21f, 10.5f, "EEE, d MMM", 2)
                WidgetLayoutTier.COMPACT_CARD -> ClockSpec(30f, 11.5f, "EEE, d MMM", 1)
                WidgetLayoutTier.STANDARD_CARD -> ClockSpec(36f, 12.5f, "EEEE, d MMM", 1)
                WidgetLayoutTier.LARGE_CARD -> ClockSpec(44f, 13.5f, "EEEE, d MMMM", 2)
            }

            WidgetThemeHelper.setTextSizeSp(views, R.id.tc_clock_time, timeSp)
            WidgetThemeHelper.setTextSizeSp(views, R.id.tc_clock_date, dateSp)
            WidgetThemeHelper.setMaxLines(views, R.id.tc_clock_date, dateMaxLines)
            views.setViewVisibility(R.id.tc_clock_date, View.VISIBLE)
            val timeFmtStr = if (store.isUse12HourClock()) "hh:mm a" else "HH:mm"
            runCatching {
                views.setCharSequence(R.id.tc_clock_time, "setFormat24Hour", timeFmtStr)
                views.setCharSequence(R.id.tc_clock_time, "setFormat12Hour", timeFmtStr)
                views.setCharSequence(R.id.tc_clock_date, "setFormat24Hour", dateFormat)
                views.setCharSequence(R.id.tc_clock_date, "setFormat12Hour", dateFormat)
            }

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

        private data class ClockSpec(
            val timeSp: Float,
            val dateSp: Float,
            val dateFormat: String,
            val dateMaxLines: Int
        )
    }
}
