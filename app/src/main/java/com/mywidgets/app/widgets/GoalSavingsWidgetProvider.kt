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
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

class GoalSavingsWidgetProvider : BaseWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val store = WidgetStore(context)
        val cur = store.getGoalSavings()
        when (intent.action) {
            ACTION_PLUS -> {
                store.adjustGoalSavings(cur.stepAmount)
                updateAll(context)
                return
            }
            ACTION_MINUS -> {
                store.adjustGoalSavings(-cur.stepAmount)
                updateAll(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_PLUS = "com.mywidgets.app.GOAL_PLUS"
        private const val ACTION_MINUS = "com.mywidgets.app.GOAL_MINUS"
        private val numFmt = DecimalFormat("#,###", DecimalFormatSymbols(Locale("ru")).apply { groupingSeparator = ' ' })

        fun formatAmount(value: Long): String = numFmt.format(value)

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, GoalSavingsWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.GOAL_SAVINGS)
            val state = store.getGoalSavings()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val pct = ((state.currentAmount * 100.0) / state.targetAmount.coerceAtLeast(1L)).toInt().coerceIn(0, 100)

            val views = RemoteViews(context.packageName, R.layout.widget_goal_savings)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_goal_title, state.title)
            views.setTextViewText(R.id.tv_goal_pct, "$pct%")
            views.setProgressBar(R.id.pb_goal_progress, 100, pct, false)
            views.setTextViewText(R.id.btn_goal_minus, "−${formatAmount(state.stepAmount)}")
            views.setTextViewText(R.id.btn_goal_plus, "+${formatAmount(state.stepAmount)}")

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_goal_title, View.GONE)
                    views.setViewVisibility(R.id.btn_goal_minus, View.GONE)
                    views.setTextViewText(R.id.tv_goal_value, "${formatAmount(state.currentAmount)} ${state.currency}")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_goal_value, 13f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_goal_pct, 9f)
                }
                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_goal_title, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_goal_minus, View.VISIBLE)
                    views.setTextViewText(
                        R.id.tv_goal_value,
                        "${formatAmount(state.currentAmount)} / ${formatAmount(state.targetAmount)} ${state.currency}"
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_goal_value, if (size.isWide) 15f else 12.5f)
                }
                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_goal_title, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_goal_minus, View.GONE)
                    views.setTextViewText(R.id.tv_goal_value, "${formatAmount(state.currentAmount)} ${state.currency}")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_goal_value, 13.5f)
                }
                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_goal_title, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_goal_minus, View.VISIBLE)
                    views.setTextViewText(
                        R.id.tv_goal_value,
                        if (size.isCompactCard) "${formatAmount(state.currentAmount)} ${state.currency}"
                        else "${formatAmount(state.currentAmount)} / ${formatAmount(state.targetAmount)} ${state.currency}"
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_goal_value, if (size.isLargeCard) 20f else 16.5f)
                }
            }

            views.setTextColor(R.id.tv_goal_title, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_goal_value, palette.primaryTextColor)
            views.setTextColor(R.id.tv_goal_pct, palette.accentTextColor)
            views.setTextColor(R.id.btn_goal_minus, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_goal_plus, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_goal_pct, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_goal_minus, palette.secondaryTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_goal_plus, palette.accentTextColor)
            WidgetThemeHelper.applyProgressBarTint(views, R.id.pb_goal_progress, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_goal_plus,
                PendingIntent.getBroadcast(
                    context, 2601,
                    Intent(context, GoalSavingsWidgetProvider::class.java).apply { action = ACTION_PLUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_goal_minus,
                PendingIntent.getBroadcast(
                    context, 2602,
                    Intent(context, GoalSavingsWidgetProvider::class.java).apply { action = ACTION_MINUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 2603,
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
