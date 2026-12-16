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
import com.mywidgets.app.domain.usecase.MonthMatrixFormatter
import com.mywidgets.app.presentation.MainActivity

class MonthDotMatrixWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MonthDotMatrixWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.MONTH_DOT_MATRIX)
            val size = WidgetThemeHelper.sizeModeFor(manager, id)
            val matrix = MonthMatrixFormatter.build()

            val views = RemoteViews(context.packageName, R.layout.widget_month_dot_matrix)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_matrix_month, matrix.monthTitle)
            views.setTextViewText(R.id.tv_matrix_left, "ост. ${matrix.daysLeft} дн.")
            views.setTextViewText(
                R.id.tv_matrix_grid,
                if (size.isTiny || size.isCompactHeight) matrix.compactGrid else matrix.fullGrid
            )

            views.setViewVisibility(R.id.tv_matrix_month, if (size.isTiny) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.tv_matrix_left, if (size.isTiny || size.isCompactWidth) View.GONE else View.VISIBLE)

            WidgetThemeHelper.applyAdaptiveTextSize(
                views,
                R.id.tv_matrix_grid,
                if (size.isExpandedHeight) 14f else 11.5f,
                9.5f,
                size.isTiny || size.isCompactHeight || size.isCompactWidth
            )

            views.setTextColor(R.id.tv_matrix_month, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_matrix_left, palette.accentTextColor)
            views.setTextColor(R.id.tv_matrix_grid, palette.primaryTextColor)

            val openPi = PendingIntent.getActivity(
                context, 1901,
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
