package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.presentation.MainActivity

class QuickCounterWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val store = WidgetStore(context)
        when (intent.action) {
            ACTION_PLUS -> { store.adjustQuickCounter(1); updateAll(context) }
            ACTION_MINUS -> { store.adjustQuickCounter(-1); updateAll(context) }
            ACTION_RESET -> { store.resetQuickCounter(); updateAll(context) }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_PLUS = "com.mywidgets.app.QC_PLUS"
        private const val ACTION_MINUS = "com.mywidgets.app.QC_MINUS"
        private const val ACTION_RESET = "com.mywidgets.app.QC_RESET"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickCounterWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.QUICK_COUNTER)
            val size = WidgetThemeHelper.sizeModeFor(manager, id)
            val views = RemoteViews(context.packageName, R.layout.widget_quick_counter)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            views.setTextViewText(R.id.tv_counter_label, store.getQuickCounterLabel())
            views.setTextViewText(R.id.tv_counter_value, store.getQuickCounterValue().toString())
            views.setViewVisibility(R.id.btn_counter_reset, if (size.isCompactWidth) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_counter_value, 26f, 18f, size.isCompactHeight || size.isCompactWidth)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextColor(R.id.tv_counter_label, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_counter_value, palette.primaryTextColor)
            views.setTextColor(R.id.btn_counter_minus, palette.accentTextColor)
            views.setTextColor(R.id.btn_counter_plus, palette.accentTextColor)
            views.setTextColor(R.id.btn_counter_reset, palette.secondaryTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_counter_plus,
                PendingIntent.getBroadcast(
                    context, 1101,
                    Intent(context, QuickCounterWidgetProvider::class.java).apply { action = ACTION_PLUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_counter_minus,
                PendingIntent.getBroadcast(
                    context, 1102,
                    Intent(context, QuickCounterWidgetProvider::class.java).apply { action = ACTION_MINUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_counter_reset,
                PendingIntent.getBroadcast(
                    context, 1103,
                    Intent(context, QuickCounterWidgetProvider::class.java).apply { action = ACTION_RESET },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.tv_counter_label,
                PendingIntent.getActivity(
                    context, 1104,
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
