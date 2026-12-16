package com.mywidgets.app.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.WidgetKind
import java.util.Locale

class FocusTimerWidgetProvider : BaseWidgetProvider() {

    override fun onCustomAction(context: Context, intent: Intent) {
        val store = WidgetStore(context)
        val now = System.currentTimeMillis()
        when (intent.action) {
            ACTION_TOGGLE -> {
                val state = store.getFocusTimerState()
                if (state.isRunning) {
                    val left = state.computeRemainingSeconds(now)
                    if (left <= 0) {
                        store.saveFocusTimerState(
                            state.copy(
                                isRunning = false,
                                remainingSeconds = state.durationSeconds,
                                endEpochMs = 0L,
                                completedSessions = state.completedSessions + 1
                            )
                        )
                    } else {
                        store.saveFocusTimerState(
                            state.copy(
                                isRunning = false,
                                remainingSeconds = left,
                                endEpochMs = 0L
                            )
                        )
                    }
                    cancelCompletionAlarm(context)
                } else {
                    val startSecs = state.remainingSeconds.takeIf { it > 0 } ?: state.durationSeconds
                    val endAt = now + startSecs * 1000L
                    store.saveFocusTimerState(
                        state.copy(
                            isRunning = true,
                            remainingSeconds = startSecs,
                            endEpochMs = endAt
                        )
                    )
                    scheduleCompletionAlarm(context, endAt)
                }
                updateAll(context)
            }
            ACTION_RESET -> {
                val state = store.getFocusTimerState()
                store.saveFocusTimerState(
                    state.copy(
                        isRunning = false,
                        remainingSeconds = state.durationSeconds,
                        endEpochMs = 0L
                    )
                )
                cancelCompletionAlarm(context)
                updateAll(context)
            }
            ACTION_CYCLE_DURATION -> {
                val state = store.getFocusTimerState()
                val presetsMins = listOf(15, 25, 45, 5)
                val curMins = (state.durationSeconds / 60).coerceAtLeast(1)
                val nextIdx = (presetsMins.indexOf(curMins) + 1) % presetsMins.size
                val nextSecs = presetsMins[nextIdx] * 60
                store.saveFocusTimerState(
                    state.copy(
                        isRunning = false,
                        durationSeconds = nextSecs,
                        remainingSeconds = nextSecs,
                        endEpochMs = 0L
                    )
                )
                cancelCompletionAlarm(context)
                updateAll(context)
            }
            ACTION_COMPLETE -> {
                completeIfExpired(context)
            }
        }
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_TOGGLE = "com.mywidgets.app.TIMER_TOGGLE"
        private const val ACTION_RESET = "com.mywidgets.app.TIMER_RESET"
        private const val ACTION_CYCLE_DURATION = "com.mywidgets.app.TIMER_DURATION"
        private const val ACTION_COMPLETE = "com.mywidgets.app.TIMER_COMPLETE"

        fun completeIfExpired(context: Context) {
            val store = WidgetStore(context)
            val state = store.getFocusTimerState()
            if (state.isRunning && state.endEpochMs > 0L && System.currentTimeMillis() >= state.endEpochMs) {
                store.saveFocusTimerState(
                    FocusTimerState(
                        isRunning = false,
                        durationSeconds = state.durationSeconds,
                        remainingSeconds = state.durationSeconds,
                        endEpochMs = 0L,
                        completedSessions = state.completedSessions + 1
                    )
                )
                cancelCompletionAlarm(context)
                updateAll(context)
            }
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FocusTimerWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        fun scheduleCompletionAlarm(context: Context, triggerAtEpochMs: Long) {
            runCatching {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                // setWindow avoids SCHEDULE_EXACT_ALARM SecurityException on Android 12–16
                alarmManager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtEpochMs,
                    15_000L,
                    completionPendingIntent(context)
                )
            }
        }

        fun cancelCompletionAlarm(context: Context) {
            runCatching {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarmManager.cancel(completionPendingIntent(context))
            }
        }

        private fun completionPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, FocusTimerWidgetProvider::class.java).apply { action = ACTION_COMPLETE }
            return PendingIntent.getBroadcast(
                context,
                204,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.FOCUS_TIMER)
            val now = System.currentTimeMillis()
            var state = store.getFocusTimerState()
            val remaining = state.computeRemainingSeconds(now)

            if (state.isRunning && remaining <= 0) {
                state = state.copy(
                    isRunning = false,
                    remainingSeconds = state.durationSeconds,
                    endEpochMs = 0L,
                    completedSessions = state.completedSessions + 1
                )
                store.saveFocusTimerState(state)
                cancelCompletionAlarm(context)
            }

            val size = WidgetThemeHelper.sizeModeFor(appWidgetManager, appWidgetId)
            val views = RemoteViews(context.packageName, R.layout.widget_focus_timer)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val displayRemaining = state.computeRemainingSeconds(now)
            val mins = displayRemaining / 60
            val secs = displayRemaining % 60
            views.setTextViewText(R.id.tv_timer_value, String.format(Locale.US, "%02d:%02d", mins, secs))
            views.setTextViewText(R.id.tv_timer_sessions, "Сессий: ${state.completedSessions}")
            views.setTextViewText(R.id.btn_timer_toggle, if (state.isRunning) "Пауза" else "Старт")
            views.setTextViewText(R.id.btn_timer_duration, "${state.durationSeconds / 60}м")

            if (state.isRunning && displayRemaining > 0) {
                val targetBase = SystemClock.elapsedRealtime() + displayRemaining * 1000L
                views.setViewVisibility(R.id.tv_timer_value, View.GONE)
                views.setViewVisibility(R.id.ch_timer_value, View.VISIBLE)
                views.setChronometerCountDown(R.id.ch_timer_value, true)
                views.setChronometer(R.id.ch_timer_value, targetBase, null, true)
            } else {
                views.setViewVisibility(R.id.ch_timer_value, View.GONE)
                views.setViewVisibility(R.id.tv_timer_value, View.VISIBLE)
                views.setChronometer(R.id.ch_timer_value, SystemClock.elapsedRealtime(), null, false)
            }

            views.setViewVisibility(R.id.tv_timer_title, if (size.isTiny || size.isCompactHeight) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.tv_timer_sessions, if (size.isTiny || size.isCompactHeight || size.isCompactWidth) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.btn_timer_reset, if (size.isTiny) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.btn_timer_duration, if (size.isTiny || size.isCompactWidth) View.GONE else View.VISIBLE)

            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_timer_value, 26f, 18f, size.isTiny || size.isCompactHeight || size.isCompactWidth)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.ch_timer_value, 26f, 18f, size.isTiny || size.isCompactHeight || size.isCompactWidth)

            views.setTextColor(R.id.tv_timer_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_timer_sessions, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_timer_value, palette.primaryTextColor)
            views.setTextColor(R.id.ch_timer_value, palette.primaryTextColor)
            views.setTextColor(R.id.btn_timer_toggle, palette.accentTextColor)
            views.setTextColor(R.id.btn_timer_reset, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_timer_duration, palette.accentTextColor)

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
            views.setOnClickPendingIntent(
                R.id.btn_timer_duration,
                PendingIntent.getBroadcast(
                    context, 203,
                    Intent(context, FocusTimerWidgetProvider::class.java).apply { action = ACTION_CYCLE_DURATION },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
