package com.mywidgets.app.widgets

import android.app.AlarmManager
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
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.WidgetKind

class FocusTimerWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val store = WidgetStore(context)
        when (intent.action) {
            ACTION_TOGGLE -> {
                val state = store.getFocusTimerState()
                val next = state.copy(isRunning = !state.isRunning)
                store.saveFocusTimerState(next)
                if (next.isRunning) scheduleTick(context) else cancelTick(context)
                updateAll(context)
            }
            ACTION_RESET -> {
                val state = store.getFocusTimerState()
                store.saveFocusTimerState(state.copy(isRunning = false, remainingSeconds = 25 * 60))
                cancelTick(context)
                updateAll(context)
            }
            ACTION_TICK -> {
                val state = store.getFocusTimerState()
                if (state.isRunning) {
                    val left = state.remainingSeconds - 60
                    if (left <= 0) {
                        store.saveFocusTimerState(FocusTimerState(false, 25 * 60, state.completedSessions + 1))
                        cancelTick(context)
                    } else {
                        store.saveFocusTimerState(state.copy(remainingSeconds = left))
                        scheduleTick(context)
                    }
                    updateAll(context)
                }
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_TOGGLE = "com.mywidgets.app.TIMER_TOGGLE"
        private const val ACTION_RESET = "com.mywidgets.app.TIMER_RESET"
        private const val ACTION_TICK = "com.mywidgets.app.TIMER_TICK"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FocusTimerWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun scheduleTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.set(AlarmManager.RTC, System.currentTimeMillis() + 60_000L, tickPendingIntent(context))
        }

        private fun cancelTick(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(tickPendingIntent(context))
        }

        private fun tickPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, FocusTimerWidgetProvider::class.java).apply { action = ACTION_TICK }
            return PendingIntent.getBroadcast(context, 203, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.FOCUS_TIMER)
            val state = store.getFocusTimerState()
            val size = WidgetThemeHelper.sizeModeFor(appWidgetManager, appWidgetId)

            val views = RemoteViews(context.packageName, R.layout.widget_focus_timer)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            val mins = state.remainingSeconds / 60
            val secs = state.remainingSeconds % 60
            views.setTextViewText(R.id.tv_timer_value, String.format("%02d:%02d", mins, secs))
            views.setTextViewText(R.id.tv_timer_sessions, "Сессий: ${state.completedSessions}")
            views.setTextViewText(R.id.btn_timer_toggle, if (state.isRunning) "Пауза" else "Старт")

            views.setViewVisibility(R.id.tv_timer_title, if (size.isCompactHeight) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.tv_timer_sessions, if (size.isCompactHeight || size.isCompactWidth) View.GONE else View.VISIBLE)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_timer_value, 24f, 18f, size.isCompactHeight || size.isCompactWidth)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextColor(R.id.tv_timer_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_timer_sessions, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_timer_value, palette.primaryTextColor)
            views.setTextColor(R.id.btn_timer_toggle, palette.accentTextColor)
            views.setTextColor(R.id.btn_timer_reset, palette.secondaryTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_timer_toggle,
                PendingIntent.getBroadcast(
                    context, 201,
                    Intent(context, FocusTimerWidgetProvider::class.java).apply { action = ACTION_TOGGLE },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_timer_reset,
                PendingIntent.getBroadcast(
                    context, 202,
                    Intent(context, FocusTimerWidgetProvider::class.java).apply { action = ACTION_RESET },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
