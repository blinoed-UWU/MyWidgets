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

class NextLessonWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextLessonWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.NEXT_LESSON)
            val summary = GetNextLessonUseCase()(store.getLessons())
            val size = WidgetThemeHelper.sizeModeFor(context, appWidgetManager, appWidgetId)

            val views = RemoteViews(context.packageName, R.layout.widget_next_lesson)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val lesson = summary.currentOrNext
            val headerText = if (summary.isCurrent) "Сейчас идёт" else "Следующий урок"
            val subjectText = lesson?.subject ?: "Нет уроков"
            val rawRoom = lesson?.room?.trim().orEmpty()
            val roomLabel = if (rawRoom.isNotBlank()) "каб. $rawRoom" else ""
            val shortBadge = "${summary.remainingCount} ур."
            val fullBadge = "Осталось уроков: ${summary.remainingCount}"
            val fullRange = lesson?.let { "${it.startTime} – ${it.endTime}" } ?: "--:--"
            val compactRange = lesson?.let { "${it.startTime}–${it.endTime}" } ?: "--:--"
            val startOnly = lesson?.startTime ?: "--:--"
            val following = summary.followingLesson

            views.setTextViewText(R.id.tv_lesson_header, headerText)
            views.setTextViewText(R.id.tv_lesson_subject, subjectText)
            views.setTextViewText(R.id.tv_lesson_room, roomLabel)
            views.setTextViewText(R.id.tv_lesson_badge_inline, shortBadge)

            // Default resets before tier-specific visibility
            views.setViewVisibility(R.id.tv_lesson_badge_inline, View.GONE)
            views.setViewVisibility(R.id.tv_lesson_status_stacked, View.GONE)
            views.setViewVisibility(R.id.tv_lesson_following, View.GONE)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    // True 1x1: compact yet informative (subject + start time + short countdown/room or lessons left)
                    views.setViewVisibility(R.id.row_lesson_top, View.GONE)
                    views.setViewVisibility(R.id.tv_lesson_room, View.GONE)
                    views.setViewVisibility(R.id.tv_lesson_status, View.GONE)
                    views.setViewVisibility(
                        R.id.pb_lesson_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )
                    views.setTextViewText(R.id.tv_lesson_time, startOnly)
                    val microMeta = when {
                        lesson == null -> "Пусто"
                        rawRoom.isNotBlank() -> "${summary.shortStatusText} · $rawRoom"
                        else -> "${summary.shortStatusText} · $shortBadge"
                    }
                    views.setTextViewText(R.id.tv_lesson_status_stacked, microMeta)
                    views.setViewVisibility(R.id.tv_lesson_status_stacked, View.VISIBLE)

                    WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_subject, 1)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_status_stacked, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_subject, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_time, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_status_stacked, 9.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    // 4x1 / 3x1 / 2x1: crisp 2-line strip preserving subject, room, time, countdown status & badge!
                    views.setViewVisibility(R.id.row_lesson_top, View.GONE)
                    views.setViewVisibility(R.id.tv_lesson_badge_inline, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_lesson_status, View.VISIBLE)
                    views.setViewVisibility(
                        R.id.pb_lesson_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )

                    WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_subject, 1)
                    if (size.isWide) {
                        // 3x1 / 4x1 / 5x1
                        views.setViewVisibility(
                            R.id.tv_lesson_room,
                            if (roomLabel.isNotBlank()) View.VISIBLE else View.GONE
                        )
                        views.setTextViewText(R.id.tv_lesson_time, compactRange)
                        views.setTextViewText(R.id.tv_lesson_status, summary.statusText)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_subject, 14.5f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_room, 11f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_badge_inline, 10f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_time, 11.5f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_status, 11f)
                    } else {
                        // 2x1 medium strip
                        views.setViewVisibility(R.id.tv_lesson_room, View.GONE)
                        views.setTextViewText(R.id.tv_lesson_time, startOnly)
                        val compactMeta = if (rawRoom.isNotBlank()) {
                            "${summary.shortStatusText} · $rawRoom"
                        } else {
                            summary.shortStatusText
                        }
                        views.setTextViewText(R.id.tv_lesson_status, compactMeta)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_subject, 13f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_badge_inline, 9.5f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_time, 10.5f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_status, 10f)
                    }
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    // 1x2 / 1x3 / 1x4: rich vertical stack preserving badge, multiline subject, room, time, status & next
                    views.setViewVisibility(R.id.row_lesson_top, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_lesson_header, View.GONE)
                    views.setViewVisibility(R.id.tv_lesson_badge, View.VISIBLE)
                    views.setTextViewText(R.id.tv_lesson_badge, shortBadge)
                    views.setViewVisibility(R.id.tv_lesson_room, View.GONE)
                    views.setViewVisibility(R.id.tv_lesson_status, View.GONE)
                    views.setViewVisibility(
                        R.id.pb_lesson_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )

                    views.setTextViewText(
                        R.id.tv_lesson_time,
                        if (size.widthDp >= 74) compactRange else startOnly
                    )

                    val stackedText = buildString {
                        if (roomLabel.isNotBlank()) {
                            append(roomLabel)
                            append('\n')
                        }
                        append(if (size.isExpandedHeight) summary.statusText else summary.shortStatusText)
                    }
                    views.setTextViewText(R.id.tv_lesson_status_stacked, stackedText)
                    views.setViewVisibility(R.id.tv_lesson_status_stacked, View.VISIBLE)

                    WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_subject, 2)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_status_stacked, 3)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_badge, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_subject, 12.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_time, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_status_stacked, 10f)

                    if (following != null && size.isExpandedHeight) {
                        views.setViewVisibility(R.id.tv_lesson_following, View.VISIBLE)
                        views.setTextViewText(
                            R.id.tv_lesson_following,
                            "Далее:\n${following.subject} (${following.startTime})"
                        )
                        WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_following, 2)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_following, 9.5f)
                    }
                }

                WidgetLayoutTier.COMPACT_CARD -> {
                    // 2x2: keep header, badge, subject, room, active progress, time, short status & following!
                    views.setViewVisibility(R.id.row_lesson_top, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_lesson_header, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_lesson_badge, View.VISIBLE)
                    views.setTextViewText(R.id.tv_lesson_header, if (summary.isCurrent) "Сейчас" else "Далее")
                    views.setTextViewText(R.id.tv_lesson_badge, shortBadge)
                    views.setViewVisibility(
                        R.id.tv_lesson_room,
                        if (roomLabel.isNotBlank()) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.pb_lesson_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )
                    views.setTextViewText(R.id.tv_lesson_time, compactRange)
                    views.setViewVisibility(R.id.tv_lesson_status, View.VISIBLE)
                    views.setTextViewText(R.id.tv_lesson_status, summary.shortStatusText)

                    WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_subject, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_header, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_badge, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_subject, 15f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_room, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_time, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_status, 10.5f)

                    if (following != null) {
                        views.setViewVisibility(R.id.tv_lesson_following, View.VISIBLE)
                        views.setTextViewText(
                            R.id.tv_lesson_following,
                            "Далее: ${following.subject} (${following.startTime})"
                        )
                        WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_following, 1)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_following, 10f)
                    }
                }

                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    // 3x2 / 4x2 / 4x3 / 4x4
                    views.setViewVisibility(R.id.row_lesson_top, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_lesson_header, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_lesson_badge, View.VISIBLE)
                    views.setTextViewText(
                        R.id.tv_lesson_badge,
                        if (size.isExtraWide) fullBadge else shortBadge
                    )
                    views.setViewVisibility(
                        R.id.tv_lesson_room,
                        if (roomLabel.isNotBlank()) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(
                        R.id.pb_lesson_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )
                    views.setTextViewText(R.id.tv_lesson_time, fullRange)
                    views.setViewVisibility(R.id.tv_lesson_status, View.VISIBLE)
                    views.setTextViewText(R.id.tv_lesson_status, summary.statusText)

                    WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_subject, if (size.isLargeCard) 2 else 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_header, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_badge, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_subject, if (size.isLargeCard) 20f else 18f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_room, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_time, 12f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_status, 11.5f)

                    if (following != null) {
                        val fRoom = following.room.takeIf { it.isNotBlank() }?.let { " · каб. $it" } ?: ""
                        views.setViewVisibility(R.id.tv_lesson_following, View.VISIBLE)
                        views.setTextViewText(
                            R.id.tv_lesson_following,
                            "Далее: ${following.subject} (${following.startTime})$fRoom"
                        )
                        WidgetThemeHelper.setMaxLines(views, R.id.tv_lesson_following, 1)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_lesson_following, 10.5f)
                    }
                }
            }

            if (summary.isCurrent) {
                views.setProgressBar(R.id.pb_lesson_progress, 100, summary.progressPercent, false)
                WidgetThemeHelper.applyProgressBarTint(views, R.id.pb_lesson_progress, palette.accentTextColor)
            }

            views.setTextColor(R.id.tv_lesson_header, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_lesson_badge, palette.accentTextColor)
            views.setTextColor(R.id.tv_lesson_badge_inline, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_lesson_badge, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_lesson_badge_inline, palette.accentTextColor)
            views.setTextColor(R.id.tv_lesson_subject, palette.primaryTextColor)
            views.setTextColor(R.id.tv_lesson_room, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_lesson_time, palette.accentTextColor)
            views.setTextColor(R.id.tv_lesson_status, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_lesson_status_stacked, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_lesson_following, palette.secondaryTextColor)

            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_TAB, 1)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context, 101, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
