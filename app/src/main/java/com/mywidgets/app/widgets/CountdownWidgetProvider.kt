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
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.presentation.MainActivity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

class CountdownWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.COUNTDOWN)
            val event = store.getCountdown()
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val target = DateParser.parseFlexibleDate(event.targetDateIso) ?: LocalDate.now().plusDays(7)
            val days = ChronoUnit.DAYS.between(LocalDate.now(), target).coerceAtLeast(0)
            val formattedDate = target.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            views.setTextViewText(R.id.tv_countdown_title, event.title)
            views.setTextViewText(R.id.tv_countdown_days, if (days == 0L) "Сегодня!" else "$days дн.")
            views.setTextViewText(R.id.tv_countdown_date, formattedDate)

            views.setViewVisibility(R.id.tv_countdown_date, if (size.isCompactHeight) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_countdown_days, 24f, 18f, size.isCompactHeight || size.isCompactWidth)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextColor(R.id.tv_countdown_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_countdown_days, palette.primaryTextColor)
            views.setTextColor(R.id.tv_countdown_date, palette.accentTextColor)

            val openPi = PendingIntent.getActivity(
                context, 701,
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
