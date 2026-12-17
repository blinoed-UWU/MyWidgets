package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetLayoutTier
import com.mywidgets.app.presentation.MainActivity
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class DayProgressWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private val fullDateFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale("ru"))
        private val shortDateFmt = DateTimeFormatter.ofPattern("d MMM", Locale("ru"))

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DayProgressWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.DAY_PROGRESS)
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val now = LocalDateTime.now()
            val minutes = now.hour * 60 + now.minute
            val percent = ((minutes / 1440.0) * 100).toInt().coerceIn(0, 100)
            val dateFull = now.format(fullDateFmt).replaceFirstChar { it.uppercase() }
            val dateShort = now.format(shortDateFmt).trimEnd('.')

            val batteryStatus = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryStatus?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = batteryStatus?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            val batteryLabel = if (isCharging) "⚡ $batteryPct%" else "$batteryPct%"

            val views = RemoteViews(context.packageName, R.layout.widget_day_progress)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setProgressBar(R.id.pb_day_progress, 100, percent, false)
            WidgetThemeHelper.applyProgressBarTint(views, R.id.pb_day_progress, palette.accentTextColor)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_day_date, View.GONE)
                    views.setViewVisibility(R.id.tv_day_battery, View.GONE)
                    views.setViewVisibility(R.id.tv_day_footer, View.VISIBLE)
                    views.setTextViewText(R.id.tv_day_percent, "$percent%")
                    views.setTextViewText(R.id.tv_day_footer, batteryLabel)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_percent, 16f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_footer, 9.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_day_date, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_day_battery, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_day_footer, View.GONE)
                    views.setTextViewText(R.id.tv_day_date, if (size.isWide) dateFull else dateShort)
                    views.setTextViewText(R.id.tv_day_battery, batteryLabel)
                    views.setTextViewText(R.id.tv_day_percent, if (size.isWide) "День: $percent%" else "День $percent%")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_date, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_percent, if (size.isWide) 15.5f else 14f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_day_date, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_day_battery, View.GONE)
                    views.setViewVisibility(R.id.tv_day_footer, View.VISIBLE)
                    views.setTextViewText(R.id.tv_day_date, dateShort)
                    views.setTextViewText(R.id.tv_day_percent, "$percent%")
                    views.setTextViewText(R.id.tv_day_footer, batteryLabel)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_date, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_percent, 19f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_footer, 10.5f)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_day_date, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_day_battery, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_day_footer, View.GONE)
                    views.setTextViewText(R.id.tv_day_date, if (size.isCompactCard) dateShort else dateFull)
                    views.setTextViewText(R.id.tv_day_battery, batteryLabel)
                    views.setTextViewText(R.id.tv_day_percent, "День: $percent%")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_day_date, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_day_percent,
                        when (size.tier) {
                            WidgetLayoutTier.LARGE_CARD -> 24f
                            WidgetLayoutTier.STANDARD_CARD -> 21f
                            else -> 17.5f
                        }
                    )
                }
            }

            views.setTextColor(R.id.tv_day_date, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_day_battery, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_day_battery, palette.accentTextColor)
            views.setTextColor(R.id.tv_day_percent, palette.primaryTextColor)
            views.setTextColor(R.id.tv_day_footer, palette.accentTextColor)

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
