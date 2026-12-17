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

class HabitTrackerWidgetProvider : BaseWidgetProvider() {

    override fun onCustomAction(context: Context, intent: Intent) {
        val store = WidgetStore(context)
        when (intent.action) {
            ACTION_PLUS -> { store.toggleOrIncrementCurrentHabit(); updateAll(context) }
            ACTION_NEXT -> { store.cycleNextHabit(); updateAll(context) }
        }
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_PLUS = "com.mywidgets.app.HABIT_PLUS"
        private const val ACTION_NEXT = "com.mywidgets.app.HABIT_NEXT"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HabitTrackerWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.HABIT_TRACKER)
            val habit = store.getCurrentHabit()
            val doneToday = store.isHabitDoneToday(habit)
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val layoutRes = if (size.isWideStrip) {
                R.layout.widget_habit_tracker_strip
            } else {
                R.layout.widget_habit_tracker
            }

            val views = RemoteViews(context.packageName, layoutRes)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_habit_name, habit.name)
            views.setTextViewText(R.id.btn_habit_plus, if (doneToday) "✓" else "+1")

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_habit_label, View.GONE)
                    views.setViewVisibility(R.id.btn_habit_next, View.GONE)
                    views.setTextViewText(
                        R.id.tv_habit_streak,
                        if (doneToday) "✓${habit.streak}" else "${habit.streak}д"
                    )
                    val hPx = WidgetThemeHelper.dpToPx(context, 6)
                    val vPx = WidgetThemeHelper.dpToPx(context, 5)
                    views.setViewPadding(R.id.btn_habit_plus, hPx, vPx, hPx, vPx)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_habit_name, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_name, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_streak, 10f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_habit_label, View.GONE)
                    views.setViewVisibility(R.id.btn_habit_next, if (size.isWide) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_habit_streak,
                        if (doneToday) "✓ Серия: ${habit.streak}" else "Серия: ${habit.streak}"
                    )
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_habit_name, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_name, if (size.isWide) 14.5f else 12.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_streak, 11f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_habit_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_habit_next, View.VISIBLE)
                    views.setTextViewText(R.id.tv_habit_label, "Прив.")
                    views.setTextViewText(
                        R.id.tv_habit_streak,
                        if (doneToday) "✓${habit.streak}" else "${habit.streak}д"
                    )
                    val hPx = WidgetThemeHelper.dpToPx(context, 6)
                    val vPx = WidgetThemeHelper.dpToPx(context, 5)
                    views.setViewPadding(R.id.btn_habit_next, hPx, vPx, hPx, vPx)
                    views.setViewPadding(R.id.btn_habit_plus, hPx, vPx, hPx, vPx)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_habit_name, if (size.isExpandedHeight) 4 else 3)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_label, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_name, 12.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_streak, 10f)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_habit_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_habit_next, View.VISIBLE)
                    views.setTextViewText(R.id.tv_habit_label, "Привычка")
                    views.setTextViewText(
                        R.id.tv_habit_streak,
                        if (doneToday) "✓ Серия: ${habit.streak}" else "Серия: ${habit.streak}"
                    )
                    val nextHPx = WidgetThemeHelper.dpToPx(context, 10)
                    val plusHPx = WidgetThemeHelper.dpToPx(context, 12)
                    val vPx = WidgetThemeHelper.dpToPx(context, 6)
                    views.setViewPadding(R.id.btn_habit_next, nextHPx, vPx, nextHPx, vPx)
                    views.setViewPadding(R.id.btn_habit_plus, plusHPx, vPx, plusHPx, vPx)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_habit_name, if (size.isLargeCard) 3 else 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_label, 11f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_habit_name,
                        if (size.isCompactCard) 14f else 17f
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_habit_streak, 12f)
                }
            }

            views.setTextColor(R.id.tv_habit_label, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_habit_next, palette.accentTextColor)
            views.setTextColor(R.id.tv_habit_name, palette.primaryTextColor)
            views.setTextColor(R.id.tv_habit_streak, if (doneToday) palette.accentTextColor else palette.secondaryTextColor)
            views.setTextColor(R.id.btn_habit_plus, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_habit_plus, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_habit_plus,
                PendingIntent.getBroadcast(
                    context, 601,
                    Intent(context, HabitTrackerWidgetProvider::class.java).apply { action = ACTION_PLUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_habit_next,
                PendingIntent.getBroadcast(
                    context, 602,
                    Intent(context, HabitTrackerWidgetProvider::class.java).apply { action = ACTION_NEXT },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 603,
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
