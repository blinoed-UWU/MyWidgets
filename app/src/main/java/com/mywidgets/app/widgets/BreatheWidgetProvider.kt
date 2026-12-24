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

class BreatheWidgetProvider : BaseWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val store = WidgetStore(context)
        when (intent.action) {
            ACTION_TOGGLE -> {
                store.toggleBreatheActive()
                updateAll(context)
                return
            }
            ACTION_NEXT -> {
                store.advanceBreathePhase()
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
        private const val ACTION_TOGGLE = "com.mywidgets.app.BREATHE_TOGGLE"
        private const val ACTION_NEXT = "com.mywidgets.app.BREATHE_NEXT"

        private val PHASE_LABELS = listOf("Вдох · 4с", "Пауза · 4с", "Выдох · 4с", "Пауза · 4с")

        fun hasActiveWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return manager.getAppWidgetIds(ComponentName(context, BreatheWidgetProvider::class.java)).isNotEmpty()
        }

        fun phaseLabel(index: Int): String = PHASE_LABELS[index.coerceIn(0, 3)]

        fun phaseDots(index: Int): String = (0..3).joinToString(" ") { i ->
            when {
                i < index -> "●"
                i == index -> "◉"
                else -> "○"
            }
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, BreatheWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.BREATHE_BOX)
            val state = store.getBreatheState()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_breathe_box)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val phase = phaseLabel(state.phaseIndex)
            val dots = phaseDots(state.phaseIndex)

            views.setTextViewText(R.id.tv_breathe_phase, phase)
            views.setTextViewText(R.id.tv_breathe_dots, dots)
            views.setTextViewText(R.id.tv_breathe_cycles, "Ц: ${state.cyclesToday}")
            views.setTextViewText(R.id.btn_breathe_toggle, if (state.active) "Пауза" else "Старт")

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_breathe_label, View.GONE)
                    views.setViewVisibility(R.id.btn_breathe_next, View.GONE)
                    views.setTextViewText(R.id.tv_breathe_cycles, "${state.cyclesToday}")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_breathe_phase, 12.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_breathe_dots, 10f)
                }
                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_breathe_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_breathe_next, if (size.isWide) View.VISIBLE else View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_breathe_phase, if (size.isWide) 15.5f else 13.5f)
                }
                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_breathe_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_breathe_next, View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_breathe_phase, 13.5f)
                }
                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_breathe_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_breathe_next, View.VISIBLE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_breathe_phase, if (size.isLargeCard) 22f else 19f)
                }
            }

            views.setTextColor(R.id.tv_breathe_label, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_breathe_cycles, palette.accentTextColor)
            views.setTextColor(R.id.tv_breathe_phase, palette.primaryTextColor)
            views.setTextColor(R.id.tv_breathe_dots, palette.accentTextColor)
            views.setTextColor(R.id.btn_breathe_toggle, palette.accentTextColor)
            views.setTextColor(R.id.btn_breathe_next, palette.secondaryTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_breathe_cycles, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_breathe_toggle, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_breathe_toggle,
                PendingIntent.getBroadcast(
                    context, 2401,
                    Intent(context, BreatheWidgetProvider::class.java).apply { action = ACTION_TOGGLE },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_breathe_next,
                PendingIntent.getBroadcast(
                    context, 2402,
                    Intent(context, BreatheWidgetProvider::class.java).apply { action = ACTION_NEXT },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 2403,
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
