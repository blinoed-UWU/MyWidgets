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
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val matrix = MonthMatrixFormatter.build(weekStartsSunday = store.isWeekStartsSunday())

            val views = RemoteViews(context.packageName, R.layout.widget_month_dot_matrix)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_matrix_month, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_matrix_left, View.GONE)
                    views.setTextViewText(R.id.tv_matrix_month, "${matrix.shortMonthTitle} ${matrix.daysPassed}")
                    views.setTextViewText(R.id.tv_matrix_grid, matrix.microGrid)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_month, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_grid, 9.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_matrix_month, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_matrix_left, View.VISIBLE)
                    views.setTextViewText(
                        R.id.tv_matrix_month,
                        if (size.isWide) matrix.monthTitle else matrix.shortMonthTitle
                    )
                    views.setTextViewText(
                        R.id.tv_matrix_left,
                        if (size.isWide) "ост. ${matrix.daysLeft} дн." else "${matrix.daysLeft}д"
                    )
                    views.setTextViewText(R.id.tv_matrix_grid, matrix.compactGrid)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_month, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_grid, if (size.isWide) 12f else 9.5f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_matrix_month, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_matrix_left, View.GONE)
                    views.setTextViewText(R.id.tv_matrix_month, "${matrix.shortMonthTitle} · ${matrix.daysLeft}д")
                    views.setTextViewText(R.id.tv_matrix_grid, matrix.narrowGrid)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_month, 10f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_matrix_grid,
                        if (size.isExpandedHeight) 11.5f else 9.5f
                    )
                }

                WidgetLayoutTier.COMPACT_CARD -> {
                    views.setViewVisibility(R.id.tv_matrix_month, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_matrix_left, View.VISIBLE)
                    views.setTextViewText(R.id.tv_matrix_month, matrix.shortMonthTitle)
                    views.setTextViewText(R.id.tv_matrix_left, "${matrix.daysLeft}д")
                    views.setTextViewText(R.id.tv_matrix_grid, matrix.fullGrid)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_month, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_grid, 10.5f)
                }

                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_matrix_month, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_matrix_left, View.VISIBLE)
                    views.setTextViewText(R.id.tv_matrix_month, matrix.monthTitle)
                    views.setTextViewText(R.id.tv_matrix_left, "ост. ${matrix.daysLeft} дн.")
                    views.setTextViewText(R.id.tv_matrix_grid, matrix.fullGrid)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_matrix_month, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_matrix_grid,
                        if (size.isLargeCard) 14f else 12f
                    )
                }
            }

            views.setTextColor(R.id.tv_matrix_month, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_matrix_left, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_matrix_left, palette.accentTextColor)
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
