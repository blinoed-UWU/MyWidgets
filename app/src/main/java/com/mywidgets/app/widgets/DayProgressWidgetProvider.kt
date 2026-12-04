package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.presentation.MainActivity
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class DayProgressWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DayProgressWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.DAY_PROGRESS)
            val size = WidgetThemeHelper.sizeModeFor(manager, id)
            val now = LocalDateTime.now()
            val minutes = now.hour * 60 + now.minute
            val percent = ((minutes / 1440.0) * 100).toInt().coerceIn(0, 100)
            val dateStr = now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale("ru")))

            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

            val views = RemoteViews(context.packageName, R.layout.widget_day_progress)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            views.setTextViewText(R.id.tv_day_date, dateStr.replaceFirstChar { it.uppercase() })
            views.setTextViewText(R.id.tv_day_battery, if (isCharging) "⚡ $batteryPct%" else "$batteryPct%")
            views.setTextViewText(R.id.tv_day_percent, "День: $percent%")
            views.setProgressBar(R.id.pb_day_progress, 100, percent, false)

            views.setViewVisibility(R.id.tv_day_date, if (size.isCompactWidth) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_day_percent, 20f, 15f, size.isCompactHeight || size.isCompactWidth)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextColor(R.id.tv_day_date, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_day_battery, palette.accentTextColor)
            views.setTextColor(R.id.tv_day_percent, palette.primaryTextColor)

            val openPi = PendingIntent.getActivity(
                context, 501,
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
