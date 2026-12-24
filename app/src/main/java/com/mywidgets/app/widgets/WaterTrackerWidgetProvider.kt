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

class WaterTrackerWidgetProvider : BaseWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == ACTION_ADD_STEP || action == ACTION_ADD_BIG || action == ACTION_MINUS) {
            val store = WidgetStore(context)
            val state = store.getWaterState()
            val delta = when (action) {
                ACTION_ADD_STEP -> state.stepMl
                ACTION_ADD_BIG -> 500
                else -> -state.stepMl
            }
            store.addWaterMl(delta)
            updateAll(context)
            CustomScriptWidgetProvider.updateAll(context)
            return
        }
        super.onReceive(context, intent)
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_ADD_STEP = "com.mywidgets.app.WATER_ADD_STEP"
        private const val ACTION_ADD_BIG = "com.mywidgets.app.WATER_ADD_BIG"
        private const val ACTION_MINUS = "com.mywidgets.app.WATER_MINUS"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WaterTrackerWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.WATER_TRACKER)
            val state = store.getWaterState()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val pct = ((state.currentMl * 100.0) / state.goalMl.coerceAtLeast(1)).toInt().coerceIn(0, 100)

            val views = RemoteViews(context.packageName, R.layout.widget_water_tracker)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_water_pct, "$pct%")
            views.setProgressBar(R.id.pb_water_progress, 100, pct, false)
            views.setTextViewText(R.id.btn_water_add_step, "+${state.stepMl}")

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_water_label, View.GONE)
                    views.setViewVisibility(R.id.btn_water_minus, View.GONE)
                    views.setViewVisibility(R.id.btn_water_add_big, View.GONE)
                    views.setTextViewText(R.id.tv_water_value, "${state.currentMl}")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_value, 17f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_pct, 9f)
                }
                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_water_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_water_minus, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_water_add_big, if (size.isWide) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_water_label, "Вода")
                    views.setTextViewText(R.id.tv_water_value, "${state.currentMl} / ${state.goalMl} мл")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_value, if (size.isWide) 15.5f else 13f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_pct, 9.5f)
                }
                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_water_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_water_minus, View.GONE)
                    views.setViewVisibility(R.id.btn_water_add_big, View.GONE)
                    views.setTextViewText(R.id.tv_water_label, "Вода")
                    views.setTextViewText(R.id.tv_water_value, "${state.currentMl} мл")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_value, 15f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_pct, 9.5f)
                }
                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_water_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_water_minus, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_water_add_big, if (size.isCompactCard) View.GONE else View.VISIBLE)
                    views.setTextViewText(R.id.tv_water_label, "Вода сегодня")
                    views.setTextViewText(
                        R.id.tv_water_value,
                        if (size.isCompactCard) "${state.currentMl} мл" else "${state.currentMl} / ${state.goalMl} мл"
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_value, if (size.isLargeCard) 22f else 18f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_water_pct, 10f)
                }
            }

            views.setTextColor(R.id.tv_water_label, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_water_value, palette.primaryTextColor)
            views.setTextColor(R.id.tv_water_pct, palette.accentTextColor)
            views.setTextColor(R.id.btn_water_minus, palette.accentTextColor)
            views.setTextColor(R.id.btn_water_add_step, palette.accentTextColor)
            views.setTextColor(R.id.btn_water_add_big, palette.secondaryTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_water_pct, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_water_minus, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_water_add_step, palette.accentTextColor)
            WidgetThemeHelper.applyProgressBarTint(views, R.id.pb_water_progress, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_water_add_step,
                PendingIntent.getBroadcast(
                    context, 2201,
                    Intent(context, WaterTrackerWidgetProvider::class.java).apply { action = ACTION_ADD_STEP },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_water_add_big,
                PendingIntent.getBroadcast(
                    context, 2202,
                    Intent(context, WaterTrackerWidgetProvider::class.java).apply { action = ACTION_ADD_BIG },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_water_minus,
                PendingIntent.getBroadcast(
                    context, 2203,
                    Intent(context, WaterTrackerWidgetProvider::class.java).apply { action = ACTION_MINUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 2204,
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
