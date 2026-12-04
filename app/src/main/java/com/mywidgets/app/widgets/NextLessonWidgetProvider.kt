package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.presentation.MainActivity

class NextLessonWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextLessonWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.NEXT_LESSON)
            val summary = GetNextLessonUseCase()(store.getLessons())
            val sizeMode = WidgetThemeHelper.sizeModeFor(appWidgetManager, appWidgetId)

            val views = RemoteViews(context.packageName, R.layout.widget_next_lesson)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            val headerText = if (summary.isCurrent) "Сейчас идёт" else "Следующий урок"
            val subjectText = summary.currentOrNext?.subject ?: "Нет уроков"
            val roomText = summary.currentOrNext?.room?.takeIf { it.isNotBlank() }?.let { "каб. $it" } ?: ""
            val timeText = summary.currentOrNext?.let { "${it.startTime} – ${it.endTime}" } ?: "--:--"

            views.setTextViewText(R.id.tv_lesson_header, headerText)
            views.setTextViewText(
                R.id.tv_lesson_badge,
                if (sizeMode.isCompactWidth) "${summary.remainingCount} ур." else "Осталось уроков: ${summary.remainingCount}"
            )
            views.setTextViewText(R.id.tv_lesson_subject, subjectText)
            views.setTextViewText(R.id.tv_lesson_time, timeText)
            views.setTextViewText(R.id.tv_lesson_status, summary.statusText)

            if (sizeMode.isCompactHeight) {
                views.setViewVisibility(R.id.tv_lesson_header, View.GONE)
                views.setViewVisibility(R.id.tv_lesson_badge, View.GONE)
                views.setViewVisibility(R.id.tv_lesson_following, View.GONE)
                views.setViewVisibility(R.id.tv_lesson_room, View.GONE)
                views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)
                views.setTextViewTextSize(R.id.tv_lesson_subject, TypedValue.COMPLEX_UNIT_SP, 14f)
                views.setTextViewTextSize(R.id.tv_lesson_time, TypedValue.COMPLEX_UNIT_SP, 11f)
                views.setTextViewTextSize(R.id.tv_lesson_status, TypedValue.COMPLEX_UNIT_SP, 10f)
            } else {
                views.setViewVisibility(R.id.tv_lesson_header, View.VISIBLE)
                views.setViewVisibility(R.id.tv_lesson_badge, View.VISIBLE)
                views.setTextViewTextSize(
                    R.id.tv_lesson_subject,
                    TypedValue.COMPLEX_UNIT_SP,
                    if (sizeMode.isCompactWidth) 15f else 18f
                )
                views.setTextViewTextSize(R.id.tv_lesson_time, TypedValue.COMPLEX_UNIT_SP, 12f)
                views.setTextViewTextSize(R.id.tv_lesson_status, TypedValue.COMPLEX_UNIT_SP, 11f)

                if (roomText.isNotBlank() && !sizeMode.isCompactWidth) {
                    views.setViewVisibility(R.id.tv_lesson_room, View.VISIBLE)
                    views.setTextViewText(R.id.tv_lesson_room, roomText)
                } else {
                    views.setViewVisibility(R.id.tv_lesson_room, View.GONE)
                }

                val following = summary.followingLesson
                if (following != null) {
                    val fRoom = following.room.takeIf { it.isNotBlank() }?.let { " · каб. $it" } ?: ""
                    views.setViewVisibility(R.id.tv_lesson_following, View.VISIBLE)
                    views.setTextViewText(R.id.tv_lesson_following, "Далее: ${following.subject} (${following.startTime})$fRoom")
                } else {
                    views.setViewVisibility(R.id.tv_lesson_following, View.GONE)
                }
            }

            if (sizeMode.isCompactWidth) {
                views.setViewVisibility(R.id.tv_lesson_status, View.GONE)
            } else {
                views.setViewVisibility(R.id.tv_lesson_status, View.VISIBLE)
            }

            views.setTextColor(R.id.tv_lesson_header, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_lesson_badge, palette.accentTextColor)
            views.setTextColor(R.id.tv_lesson_subject, palette.primaryTextColor)
            views.setTextColor(R.id.tv_lesson_room, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_lesson_time, palette.accentTextColor)
            views.setTextColor(R.id.tv_lesson_status, palette.secondaryTextColor)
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
