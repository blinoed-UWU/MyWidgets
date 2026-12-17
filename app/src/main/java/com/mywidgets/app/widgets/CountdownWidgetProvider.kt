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
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.presentation.MainActivity
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class CountdownWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CountdownWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        fun formatDaysLabel(deltaDays: Long): String = when {
            deltaDays == 0L -> "Сегодня!"
            deltaDays == 1L -> "Завтра!"
            deltaDays > 1L -> "$deltaDays дн."
            else -> "Прошло ${-deltaDays} дн."
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.COUNTDOWN)
            val event = store.getCountdown()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val today = LocalDate.now()
            val target = DateParser.parseFlexibleDate(event.targetDateIso) ?: today.plusDays(7)
            val deltaDays = DateParser.computeDaysFrom(today, target)
            val formattedDate = target.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))

            val views = RemoteViews(context.packageName, R.layout.widget_countdown)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_countdown_title, event.title)
            views.setTextViewText(R.id.tv_countdown_days, formatDaysLabel(deltaDays))
            views.setTextViewText(R.id.tv_countdown_date, formattedDate)
            views.setTextViewText(R.id.tv_countdown_date_inline, formattedDate)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_countdown_date_inline, View.GONE)
                    views.setViewVisibility(R.id.tv_countdown_date, View.GONE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_title, 1)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_days, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_title, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_days, if (deltaDays < 0L) 12.5f else 15f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(
                        R.id.tv_countdown_date_inline,
                        if (size.isWide) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(R.id.tv_countdown_date, View.GONE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_title, 1)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_days, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_title, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_countdown_days,
                        if (size.isWide) (if (deltaDays < 0L) 16f else 20f) else (if (deltaDays < 0L) 14f else 17f)
                    )
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_countdown_date_inline, View.GONE)
                    views.setViewVisibility(R.id.tv_countdown_date, View.VISIBLE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_title, 2)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_days, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_title, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_days, if (deltaDays < 0L) 14f else 18f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_date, 10f)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_countdown_date_inline, View.GONE)
                    views.setViewVisibility(R.id.tv_countdown_date, View.VISIBLE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_title, if (size.isLargeCard) 2 else 1)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_countdown_days, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_title, 12f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_countdown_days,
                        when (size.tier) {
                            WidgetLayoutTier.LARGE_CARD -> if (deltaDays < 0L) 21f else 28f
                            WidgetLayoutTier.STANDARD_CARD -> if (deltaDays < 0L) 19f else 25f
                            else -> if (deltaDays < 0L) 16f else 21f
                        }
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_countdown_date, 11.5f)
                }
            }

            views.setTextColor(R.id.tv_countdown_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_countdown_days, palette.primaryTextColor)
            views.setTextColor(R.id.tv_countdown_date, palette.accentTextColor)
            views.setTextColor(R.id.tv_countdown_date_inline, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_countdown_date_inline, palette.accentTextColor)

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
