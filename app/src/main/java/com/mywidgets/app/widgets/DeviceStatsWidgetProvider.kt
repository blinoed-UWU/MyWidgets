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
import com.mywidgets.app.domain.model.WidgetLayoutTier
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
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else 100
            val status = bs?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val bolt = if (isCharging) "⚡ " else ""

            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val freeRamGb = mi.availMem / (1024.0 * 1024.0 * 1024.0)

            val stat = StatFs(Environment.getDataDirectory().path)
            val freeDiskGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)

            val views = RemoteViews(context.packageName, R.layout.widget_device_stats)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setProgressBar(R.id.pb_stats_battery, 100, pct, false)
            WidgetThemeHelper.applyProgressBarTint(views, R.id.pb_stats_battery, palette.accentTextColor)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_stats_header, View.GONE)
                    views.setViewVisibility(R.id.pb_stats_battery, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_stats_mem, View.VISIBLE)
                    views.setTextViewText(R.id.tv_stats_battery, "$bolt$pct%")
                    views.setTextViewText(
                        R.id.tv_stats_mem,
                        String.format(Locale.US, "%.1fГ ОЗУ", freeRamGb)
                    )
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_stats_mem, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_battery, 16f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_mem, 9.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_stats_header, View.GONE)
                    views.setViewVisibility(R.id.pb_stats_battery, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_stats_mem, View.VISIBLE)
                    views.setTextViewText(R.id.tv_stats_battery, "${bolt}Заряд: $pct%")
                    views.setTextViewText(
                        R.id.tv_stats_mem,
                        if (size.isWide) {
                            String.format(Locale.US, "ОЗУ: %.1f ГБ · Диск: %.0f ГБ", freeRamGb, freeDiskGb)
                        } else {
                            String.format(Locale.US, "ОЗУ %.1fГ · %.0fГ", freeRamGb, freeDiskGb)
                        }
                    )
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_stats_mem, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_battery, if (size.isWide) 15.5f else 14f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_mem, if (size.isWide) 11f else 10f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_stats_header, View.VISIBLE)
                    views.setViewVisibility(R.id.pb_stats_battery, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_stats_mem, View.VISIBLE)
                    views.setTextViewText(R.id.tv_stats_battery, "$bolt$pct%")
                    views.setTextViewText(
                        R.id.tv_stats_mem,
                        String.format(Locale.US, "ОЗУ %.1fГ\nДиск %.0fГ", freeRamGb, freeDiskGb)
                    )
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_stats_mem, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_header, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_battery, 19f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_mem, 10f)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_stats_header, View.VISIBLE)
                    views.setViewVisibility(R.id.pb_stats_battery, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_stats_mem, View.VISIBLE)
                    views.setTextViewText(R.id.tv_stats_battery, "${bolt}Заряд: $pct%")
                    views.setTextViewText(
                        R.id.tv_stats_mem,
                        if (size.isCompactCard) {
                            String.format(Locale.US, "ОЗУ %.1fГ · Диск %.0fГ", freeRamGb, freeDiskGb)
                        } else {
                            String.format(Locale.US, "ОЗУ: %.1f ГБ · Диск: %.0f ГБ", freeRamGb, freeDiskGb)
                        }
                    )
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_stats_mem, if (size.isCompactCard) 2 else 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_header, 11f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_stats_battery,
                        when (size.tier) {
                            WidgetLayoutTier.LARGE_CARD -> 22f
                            WidgetLayoutTier.STANDARD_CARD -> 19f
                            else -> 16.5f
                        }
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_stats_mem, 11.5f)
                }
            }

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
