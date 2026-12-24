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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class WeekStripWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private val dayLabelsFull = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
        private val dayLabelsCompact = listOf("П", "В", "С", "Ч", "П", "С", "В")
        private val fullMonthFmt = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))
        private val shortMonthFmt = DateTimeFormatter.ofPattern("LLL", Locale("ru"))

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WeekStripWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.WEEK_STRIP)
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val today = LocalDate.now()
            val sundayFirst = store.isWeekStartsSunday()
            val labelsFull = if (sundayFirst) listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб") else dayLabelsFull
            val labelsCompact = if (sundayFirst) listOf("В", "П", "В", "С", "Ч", "П", "С") else dayLabelsCompact
            val dow = if (sundayFirst) (today.dayOfWeek.value % 7) + 1 else today.dayOfWeek.value

            val fullMonth = today.format(fullMonthFmt).replaceFirstChar { it.uppercase() }
            val shortMonth = today.format(shortMonthFmt).trimEnd('.').replaceFirstChar { it.uppercase() }

            val horizontalFull = labelsFull.mapIndexed { idx, label ->
                if (idx + 1 == dow) "[$label ${today.dayOfMonth}]" else label
            }.joinToString(" ")
            val horizontalCompact = labelsCompact.mapIndexed { idx, label ->
                if (idx + 1 == dow) "[$label·${today.dayOfMonth}]" else label
            }.joinToString(" ")
            val verticalColumn = labelsFull.mapIndexed { idx, label ->
                if (idx + 1 == dow) "[$label ${today.dayOfMonth}]" else label
            }.joinToString("\n")

            val views = RemoteViews(context.packageName, R.layout.widget_week_strip)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_week_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_week_title, shortMonth)
                    views.setTextViewText(R.id.tv_week_strip, "${labelsFull[dow - 1]} ${today.dayOfMonth}")
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_week_strip, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_title, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_strip, 15f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(
                        R.id.tv_week_title,
                        if (size.isWide && size.heightDp >= 60) View.VISIBLE else View.GONE
                    )
                    views.setTextViewText(R.id.tv_week_title, fullMonth)
                    views.setTextViewText(
                        R.id.tv_week_strip,
                        if (size.isWide) horizontalFull else horizontalCompact
                    )
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_week_strip, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_title, 10f)
                    val stripSp = when {
                        size.isExtraWide -> 12.5f
                        size.isWide -> 10.5f
                        else -> 9.5f
                    }
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_strip, stripSp)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_week_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_week_title, shortMonth)
                    views.setTextViewText(R.id.tv_week_strip, verticalColumn)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_week_strip, 7)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_title, 10f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_week_strip,
                        if (size.isExpandedHeight) 12f else 10f
                    )
                }

                WidgetLayoutTier.COMPACT_CARD -> {
                    views.setViewVisibility(R.id.tv_week_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_week_title, fullMonth)
                    views.setTextViewText(R.id.tv_week_strip, horizontalCompact)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_week_strip, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_title, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_strip, 11.5f)
                }

                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_week_title, View.VISIBLE)
                    views.setTextViewText(R.id.tv_week_title, fullMonth)
                    views.setTextViewText(R.id.tv_week_strip, horizontalFull)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_week_strip, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_week_title, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_week_strip,
                        if (size.isLargeCard) 14.5f else 13.5f
                    )
                }
            }

            views.setTextColor(R.id.tv_week_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_week_strip, palette.primaryTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 1501,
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
