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
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.presentation.MainActivity

class DailyScheduleWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyScheduleWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.DAILY_SCHEDULE)
            val daySchedule = GetNextLessonUseCase().getDaySchedule(store.getLessons())
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_daily_schedule)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_sched_header, daySchedule.dayLabel)
            views.setTextViewText(R.id.tv_sched_count, "${daySchedule.lessons.size} ур.")
            views.setViewVisibility(R.id.tv_sched_header, if (size.isTiny) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.tv_sched_count, if (size.isTiny || size.isCompactWidth) View.GONE else View.VISIBLE)

            views.setTextColor(R.id.tv_sched_header, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_sched_count, palette.accentTextColor)

            val rowIds = listOf(
                R.id.tv_sched_1,
                R.id.tv_sched_2,
                R.id.tv_sched_3,
                R.id.tv_sched_4,
                R.id.tv_sched_5,
                R.id.tv_sched_6
            )
            val maxRows = when {
                size.isTiny || size.isCompactHeight -> 2
                size.isExpandedHeight -> 6
                else -> 4
            }

            // Start window from active lesson if there are more lessons than visible rows
            val allLessons = daySchedule.lessons
            val activeIdx = allLessons.indexOfFirst { it.id == daySchedule.activeLessonId }.coerceAtLeast(0)
            val startIdx = if (allLessons.size > maxRows) {
                activeIdx.coerceAtMost(allLessons.size - maxRows)
            } else {
                0
            }
            val visibleLessons = allLessons.drop(startIdx).take(maxRows)

            if (visibleLessons.isEmpty()) {
                views.setViewVisibility(R.id.tv_sched_1, View.VISIBLE)
                views.setTextViewText(R.id.tv_sched_1, "Уроков нет")
                views.setTextColor(R.id.tv_sched_1, palette.secondaryTextColor)
                rowIds.drop(1).forEach { views.setViewVisibility(it, View.GONE) }
            } else {
                rowIds.forEachIndexed { idx, viewId ->
                    val lesson = visibleLessons.getOrNull(idx)
                    if (lesson != null) {
                        val isActive = lesson.id == daySchedule.activeLessonId
                        val prefix = if (isActive) "▸ " else "  "
                        val roomPart = if (!size.isCompactWidth && lesson.room.isNotBlank()) " · ${lesson.room}" else ""
                        val line = if (size.isTiny) {
                            "${lesson.startTime} ${lesson.subject}"
                        } else {
                            "$prefix${lesson.startTime} ${lesson.subject}$roomPart"
                        }
                        views.setViewVisibility(viewId, View.VISIBLE)
                        views.setTextViewText(viewId, line)
                        views.setTextColor(viewId, if (isActive) palette.accentTextColor else palette.primaryTextColor)
                        WidgetThemeHelper.applyAdaptiveTextSize(
                            views,
                            viewId,
                            12f,
                            10.5f,
                            size.isTiny || size.isCompactHeight || size.isCompactWidth
                        )
                    } else {
                        views.setViewVisibility(viewId, View.GONE)
                    }
                }
            }

            val openPi = PendingIntent.getActivity(
                context, 1801,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_TAB, 1)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            manager.updateAppWidget(id, views)
        }
    }
}
