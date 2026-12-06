package com.mywidgets.app.widgets

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.presentation.MainActivity

class DeviceStatsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DeviceStatsWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.DEVICE_STATS)
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else 100

            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val freeRamGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)

            val stat = StatFs(Environment.getDataDirectory().path)
            val freeDiskGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)

            val views = RemoteViews(context.packageName, R.layout.widget_device_stats)
            val palette = WidgetThemeHelper.applyPreset(views, preset, context)

            views.setTextViewText(R.id.tv_stats_battery, "Заряд: $pct%")
            views.setTextViewText(
                R.id.tv_stats_mem,
                String.format("ОЗУ: %.1f ГБ · Диск: %.0f ГБ", freeRamGb, freeDiskGb)
            )
            views.setViewVisibility(R.id.tv_stats_header, if (size.isCompactHeight) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_stats_battery, 18f, 14f, size.isCompactHeight || size.isCompactWidth)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_stats_mem, 11f, 9f, size.isCompactWidth)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextColor(R.id.tv_stats_header, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_stats_battery, palette.primaryTextColor)
            views.setTextColor(R.id.tv_stats_mem, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 1601,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            manager.updateAppWidget(id, views)
        }
    }
}
