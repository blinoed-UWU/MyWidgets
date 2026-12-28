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
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class WorldClockWidgetProvider : BaseWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CYCLE_CITY) {
            WidgetStore(context).cycleWorldClockPrimary()
            updateAll(context)
            return
        }
        super.onReceive(context, intent)
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_CYCLE_CITY = "com.mywidgets.app.WORLD_CLOCK_CYCLE"
        private val fmt24 = DateTimeFormatter.ofPattern("HH:mm")
        private val fmt12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WorldClockWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun formatCity(label: String, zoneId: String, use12h: Boolean): String {
            val zt = runCatching { ZonedDateTime.now(ZoneId.of(zoneId)) }
                .getOrElse { ZonedDateTime.now() }
            val timeStr = zt.format(if (use12h) fmt12 else fmt24)
            return "$label · $timeStr"
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.WORLD_CLOCK)
            val cities = store.getWorldClockCities()
            val use12h = store.isUse12HourClock()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_world_clock)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val r1 = cities.getOrNull(0)?.let { formatCity(it.label, it.zoneId, use12h) } ?: "Москва"
            val r2 = cities.getOrNull(1)?.let { formatCity(it.label, it.zoneId, use12h) } ?: ""
            val r3 = cities.getOrNull(2)?.let { formatCity(it.label, it.zoneId, use12h) } ?: ""

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    val primary = cities.getOrNull(0)
                    val zt = runCatching { ZonedDateTime.now(ZoneId.of(primary?.zoneId ?: "Europe/Moscow")) }
                        .getOrElse { ZonedDateTime.now() }
                    views.setViewVisibility(R.id.tv_wc_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_wc_title, primary?.label ?: "Мир")
                    views.setViewVisibility(R.id.btn_wc_cycle, View.GONE)
                    views.setTextViewText(R.id.tv_wc_row1, zt.format(if (use12h) fmt12 else fmt24))
                    views.setViewVisibility(R.id.tv_wc_row2, View.GONE)
                    views.setViewVisibility(R.id.tv_wc_row3, View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_title, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row1, 17f)
                }
                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_wc_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_wc_title, "Мировое время")
                    views.setViewVisibility(R.id.btn_wc_cycle, View.VISIBLE)
                    val line = listOf(r1, r2, if (size.isWide) r3 else "").filter { it.isNotBlank() }.joinToString("  |  ")
                    views.setTextViewText(R.id.tv_wc_row1, line)
                    views.setViewVisibility(R.id.tv_wc_row2, View.GONE)
                    views.setViewVisibility(R.id.tv_wc_row3, View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row1, if (size.isWide) 12.5f else 11f)
                }
                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_wc_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_wc_title, "Мир")
                    views.setViewVisibility(R.id.btn_wc_cycle, View.VISIBLE)
                    views.setTextViewText(R.id.tv_wc_row1, r1)
                    views.setTextViewText(R.id.tv_wc_row2, r2)
                    views.setTextViewText(R.id.tv_wc_row3, r3)
                    views.setViewVisibility(R.id.tv_wc_row2, if (r2.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_wc_row3, if (r3.isNotBlank()) View.VISIBLE else View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row1, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row2, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row3, 10.5f)
                }
                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_wc_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_wc_title, "Мировое время")
                    views.setViewVisibility(R.id.btn_wc_cycle, View.VISIBLE)
                    views.setTextViewText(R.id.tv_wc_row1, r1)
                    views.setTextViewText(R.id.tv_wc_row2, r2)
                    views.setTextViewText(R.id.tv_wc_row3, r3)
                    views.setViewVisibility(R.id.tv_wc_row2, if (r2.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_wc_row3, if (r3.isNotBlank()) View.VISIBLE else View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row1, if (size.isLargeCard) 17f else 14.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row2, if (size.isLargeCard) 14f else 12.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_wc_row3, if (size.isLargeCard) 14f else 12.5f)
                }
            }

            views.setTextColor(R.id.tv_wc_title, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_wc_cycle, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_wc_cycle, palette.accentTextColor)
            views.setTextColor(R.id.tv_wc_row1, palette.primaryTextColor)
            views.setTextColor(R.id.tv_wc_row2, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_wc_row3, palette.secondaryTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_wc_cycle,
                PendingIntent.getBroadcast(
                    context, 2301,
                    Intent(context, WorldClockWidgetProvider::class.java).apply { action = ACTION_CYCLE_CITY },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 2302,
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
