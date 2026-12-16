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
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_habit_tracker)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_habit_name, habit.name)
            views.setTextViewText(
                R.id.tv_habit_streak,
                if (doneToday) "✓ Серия: ${habit.streak}" else "Серия: ${habit.streak}"
            )
            views.setTextViewText(R.id.btn_habit_plus, if (doneToday) "✓" else "+1")

            views.setViewVisibility(R.id.tv_habit_label, if (size.isTiny || size.isCompactHeight) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.btn_habit_next, if (size.isTiny) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_habit_name, 16f, 12.5f, size.isTiny || size.isCompactHeight || size.isCompactWidth)

            views.setTextColor(R.id.tv_habit_label, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_habit_next, palette.accentTextColor)
            views.setTextColor(R.id.tv_habit_name, palette.primaryTextColor)
            views.setTextColor(R.id.tv_habit_streak, if (doneToday) palette.accentTextColor else palette.secondaryTextColor)
            views.setTextColor(R.id.btn_habit_plus, palette.accentTextColor)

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
