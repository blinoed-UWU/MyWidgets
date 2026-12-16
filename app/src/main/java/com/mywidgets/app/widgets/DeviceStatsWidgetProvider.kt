package com.mywidgets.app.widgets

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.presentation.MainActivity
import java.util.Locale

class DeviceStatsWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DeviceStatsWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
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
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_stats_battery, if (size.isTiny) "$pct%" else "Заряд: $pct%")
            views.setTextViewText(
                R.id.tv_stats_mem,
                if (size.isCompactWidth) {
                    String.format(Locale.US, "ОЗУ %.1fГ · %.0fГ", freeRamGb, freeDiskGb)
                } else {
                    String.format(Locale.US, "ОЗУ: %.1f ГБ · Диск: %.0f ГБ", freeRamGb, freeDiskGb)
                }
            )
            views.setViewVisibility(R.id.tv_stats_header, if (size.isTiny || size.isCompactHeight) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.tv_stats_mem, if (size.isTiny) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_stats_battery, 18f, 14f, size.isTiny || size.isCompactHeight || size.isCompactWidth)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_stats_mem, 11f, 9.5f, size.isCompactWidth)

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
