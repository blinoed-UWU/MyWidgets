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
import com.mywidgets.app.domain.model.MoodLevel
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetLayoutTier
import com.mywidgets.app.presentation.MainActivity
import java.time.LocalDate

class MoodCheckInWidgetProvider : BaseWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SET_MOOD) {
            val mood = MoodLevel.fromId(intent.getStringExtra(EXTRA_MOOD_ID))
            if (mood != null) {
                WidgetStore(context).setTodayMood(mood)
                updateAll(context)
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_SET_MOOD = "com.mywidgets.app.MOOD_SET"
        private const val EXTRA_MOOD_ID = "mood_id"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MoodCheckInWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun moodPi(context: Context, reqCode: Int, mood: MoodLevel): PendingIntent =
            PendingIntent.getBroadcast(
                context, reqCode,
                Intent(context, MoodCheckInWidgetProvider::class.java).apply {
                    action = ACTION_SET_MOOD
                    putExtra(EXTRA_MOOD_ID, mood.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.MOOD_CHECKIN)
            val today = LocalDate.now()
            val history = store.getMoodHistory().associateBy { it.dateIso }
            val todayMood = history[today.toString()]?.mood
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val strip = (6 downTo 0).joinToString("  ") { offset ->
                val key = today.minusDays(offset.toLong()).toString()
                history[key]?.mood?.symbol ?: "·"
            }

            val views = RemoteViews(context.packageName, R.layout.widget_mood_checkin)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_mood_today, todayMood?.let { "${it.symbol} ${it.label}" } ?: "Отметь")
            views.setTextViewText(R.id.tv_mood_strip, strip)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_mood_title, View.GONE)
                    views.setViewVisibility(R.id.tv_mood_strip, View.GONE)
                    views.setViewVisibility(R.id.btn_mood_tired, View.GONE)
                    views.setViewVisibility(R.id.btn_mood_flow, View.GONE)
                    views.setTextViewText(R.id.tv_mood_today, todayMood?.symbol ?: "?")
                }
                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_mood_title, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_mood_strip, View.GONE)
                    views.setViewVisibility(R.id.btn_mood_tired, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_mood_flow, View.VISIBLE)
                }
                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_mood_title, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_mood_strip, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_mood_tired, View.GONE)
                    views.setViewVisibility(R.id.btn_mood_flow, View.GONE)
                    views.setTextViewText(R.id.tv_mood_strip, strip.replace("  ", "\n"))
                }
                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_mood_title, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_mood_strip, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_mood_tired, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_mood_flow, View.VISIBLE)
                }
            }

            views.setTextColor(R.id.tv_mood_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_mood_today, palette.accentTextColor)
            views.setTextColor(R.id.tv_mood_strip, palette.secondaryTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_mood_today, palette.accentTextColor)

            listOf(
                R.id.btn_mood_great to MoodLevel.GREAT,
                R.id.btn_mood_ok to MoodLevel.OK,
                R.id.btn_mood_tired to MoodLevel.TIRED,
                R.id.btn_mood_flow to MoodLevel.FLOW
            ).forEachIndexed { idx, (viewId, mood) ->
                val isSelected = mood == todayMood
                views.setTextColor(viewId, if (isSelected) palette.accentTextColor else palette.primaryTextColor)
                WidgetThemeHelper.applyPillTint(views, viewId, if (isSelected) palette.accentTextColor else palette.secondaryTextColor)
                views.setOnClickPendingIntent(viewId, moodPi(context, 2501 + idx, mood))
            }

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 2506,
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
