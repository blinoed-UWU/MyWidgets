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
import java.time.LocalDate

class YearProgressWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, YearProgressWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.YEAR_PROGRESS)
            val size = WidgetThemeHelper.sizeModeFor(manager, id)
            val today = LocalDate.now()
            val yearPct = ((today.dayOfYear * 100.0) / today.lengthOfYear()).toInt().coerceIn(0, 100)
            val monthPct = ((today.dayOfMonth * 100.0) / today.lengthOfMonth()).toInt().coerceIn(0, 100)

            val views = RemoteViews(context.packageName, R.layout.widget_year_progress)
            val palette = WidgetThemeHelper.applyPreset(views, preset, context)

            views.setTextViewText(R.id.tv_year_label, today.year.toString())
            views.setTextViewText(R.id.tv_month_pct, "Мес: $monthPct%")
            views.setTextViewText(R.id.tv_year_pct, "Год: $yearPct%")
            views.setProgressBar(R.id.pb_year_progress, 100, yearPct, false)

            views.setViewVisibility(R.id.tv_month_pct, if (size.isCompactWidth) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_year_pct, 20f, 15f, size.isCompactHeight || size.isCompactWidth)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextColor(R.id.tv_year_label, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_month_pct, palette.accentTextColor)
            views.setTextColor(R.id.tv_year_pct, palette.primaryTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 1401,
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
