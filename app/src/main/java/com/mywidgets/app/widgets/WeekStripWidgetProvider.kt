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

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WeekStripWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.WEEK_STRIP)
            val size = WidgetThemeHelper.sizeModeFor(manager, id)
            val today = LocalDate.now()
            val dow = today.dayOfWeek.value

            val strip = when {
                size.isTiny -> "${dayLabelsFull[dow - 1]} ${today.dayOfMonth}"
                size.isCompactWidth -> dayLabelsCompact.mapIndexed { idx, label ->
                    if (idx + 1 == dow) "[$label·${today.dayOfMonth}]" else label
                }.joinToString(" ")
                else -> dayLabelsFull.mapIndexed { idx, label ->
                    if (idx + 1 == dow) "[$label ${today.dayOfMonth}]" else label
                }.joinToString(" ")
            }
            val title = today.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru")))
                .replaceFirstChar { it.uppercase() }

            val views = RemoteViews(context.packageName, R.layout.widget_week_strip)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_week_title, title)
            views.setTextViewText(R.id.tv_week_strip, strip)
            views.setViewVisibility(R.id.tv_week_title, if (size.isTiny || size.isCompactHeight) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_week_strip, 13f, 10.5f, size.isTiny || size.isCompactHeight || size.isCompactWidth)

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
