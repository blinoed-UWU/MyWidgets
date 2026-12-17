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
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_daily_schedule)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val showHeader = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> false
                WidgetLayoutTier.WIDE_STRIP -> size.heightDp >= 64
                else -> true
            }
            val showCountPill = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE, WidgetLayoutTier.TALL_COLUMN -> false
                WidgetLayoutTier.WIDE_STRIP -> size.isWide && size.heightDp >= 64
                else -> true
            }

            val headerText = if (size.isTallColumn) {
                val shortDay = daySchedule.dayLabel.substringAfter("· ", daySchedule.dayLabel)
                "$shortDay · ${daySchedule.lessons.size}"
            } else {
                daySchedule.dayLabel
            }

            views.setTextViewText(R.id.tv_sched_header, headerText)
            views.setTextViewText(R.id.tv_sched_count, "${daySchedule.lessons.size} ур.")
            views.setViewVisibility(R.id.tv_sched_header, if (showHeader) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.tv_sched_count, if (showCountPill) View.VISIBLE else View.GONE)
            WidgetThemeHelper.setTextSizeSp(
                views,
                R.id.tv_sched_header,
                if (size.isShort || size.isNarrow) 10f else 11f
            )

            views.setTextColor(R.id.tv_sched_header, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_sched_count, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_sched_count, palette.accentTextColor)

            val rowIds = listOf(
                R.id.tv_sched_1,
                R.id.tv_sched_2,
                R.id.tv_sched_3,
                R.id.tv_sched_4,
                R.id.tv_sched_5,
                R.id.tv_sched_6
            )
            val maxRows = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> 2
                WidgetLayoutTier.WIDE_STRIP -> 2
                WidgetLayoutTier.TALL_COLUMN -> when {
                    size.isVeryTall -> 6
                    size.isExpandedHeight -> 5
                    else -> 3
                }
                WidgetLayoutTier.COMPACT_CARD -> 4
                WidgetLayoutTier.STANDARD_CARD -> 4
                WidgetLayoutTier.LARGE_CARD -> 6
            }

            val allLessons = daySchedule.lessons
            val activeIdx = allLessons.indexOfFirst { it.id == daySchedule.activeLessonId }.coerceAtLeast(0)
            val startIdx = if (allLessons.size > maxRows) {
                activeIdx.coerceAtMost(allLessons.size - maxRows)
            } else {
                0
            }
            val visibleLessons = allLessons.drop(startIdx).take(maxRows)

            val rowTextSp = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> 9.5f
                WidgetLayoutTier.WIDE_STRIP -> if (size.isWide) 11.5f else 10.5f
                WidgetLayoutTier.TALL_COLUMN -> 10f
                WidgetLayoutTier.COMPACT_CARD -> 11f
                WidgetLayoutTier.STANDARD_CARD -> 12f
                WidgetLayoutTier.LARGE_CARD -> 12.5f
            }

            if (visibleLessons.isEmpty()) {
                views.setViewVisibility(R.id.tv_sched_1, View.VISIBLE)
                views.setTextViewText(R.id.tv_sched_1, "Уроков нет")
                views.setTextColor(R.id.tv_sched_1, palette.secondaryTextColor)
                WidgetThemeHelper.setTextSizeSp(views, R.id.tv_sched_1, rowTextSp)
                rowIds.drop(1).forEach { views.setViewVisibility(it, View.GONE) }
            } else {
                val showRoom = size.isWide || (size.isCompactCard && size.widthDp >= 165)
                rowIds.forEachIndexed { idx, viewId ->
                    val lesson = visibleLessons.getOrNull(idx)
                    if (lesson != null) {
                        val isActive = lesson.id == daySchedule.activeLessonId
                        val roomPart = if (showRoom && lesson.room.isNotBlank()) " · ${lesson.room}" else ""
                        val line = when {
                            size.isNarrow -> {
                                val marker = if (isActive) "▸" else ""
                                "$marker${lesson.startTime} ${lesson.subject}"
                            }
                            else -> {
                                val prefix = if (isActive) "▸ " else "  "
                                "$prefix${lesson.startTime} ${lesson.subject}$roomPart"
                            }
                        }
                        views.setViewVisibility(viewId, View.VISIBLE)
                        views.setTextViewText(viewId, line)
                        views.setTextColor(viewId, if (isActive) palette.accentTextColor else palette.primaryTextColor)
                        WidgetThemeHelper.setTextSizeSp(views, viewId, rowTextSp)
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
