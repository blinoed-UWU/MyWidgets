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

class QuickCounterWidgetProvider : BaseWidgetProvider() {

    override fun onCustomAction(context: Context, intent: Intent) {
        val store = WidgetStore(context)
        when (intent.action) {
            ACTION_PLUS -> { store.adjustQuickCounter(1); updateAll(context) }
            ACTION_MINUS -> { store.adjustQuickCounter(-1); updateAll(context) }
            ACTION_RESET -> { store.resetQuickCounter(); updateAll(context) }
        }
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_PLUS = "com.mywidgets.app.QC_PLUS"
        private const val ACTION_MINUS = "com.mywidgets.app.QC_MINUS"
        private const val ACTION_RESET = "com.mywidgets.app.QC_RESET"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickCounterWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.QUICK_COUNTER)
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val layoutRes = if (size.isWideStrip) {
                R.layout.widget_quick_counter_strip
            } else {
                R.layout.widget_quick_counter
            }
            val views = RemoteViews(context.packageName, layoutRes)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_counter_label, store.getQuickCounterLabel())
            views.setTextViewText(R.id.tv_counter_value, store.getQuickCounterValue().toString())

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_counter_label, View.GONE)
                    views.setViewVisibility(R.id.btn_counter_reset, View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_counter_value, 18f)
                    val hPx = WidgetThemeHelper.dpToPx(context, 6)
                    val vPx = WidgetThemeHelper.dpToPx(context, 5)
                    views.setViewPadding(R.id.btn_counter_minus, hPx, vPx, hPx, vPx)
                    views.setViewPadding(R.id.btn_counter_plus, hPx, vPx, hPx, vPx)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.btn_counter_minus, 13f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.btn_counter_plus, 13f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_counter_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_counter_reset, if (size.isWide) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.btn_counter_reset, "Сброс")
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_counter_label, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_counter_label, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_counter_value, if (size.isWide) 22f else 18f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_counter_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_counter_reset, View.GONE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_counter_label, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_counter_label, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_counter_value, 22f)
                    val hPx = WidgetThemeHelper.dpToPx(context, 6)
                    val vPx = WidgetThemeHelper.dpToPx(context, 6)
                    views.setViewPadding(R.id.btn_counter_minus, hPx, vPx, hPx, vPx)
                    views.setViewPadding(R.id.btn_counter_plus, hPx, vPx, hPx, vPx)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.btn_counter_minus, 13f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.btn_counter_plus, 13f)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_counter_label, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_counter_reset, View.VISIBLE)
                    views.setTextViewText(R.id.btn_counter_reset, if (size.isCompactCard) "↺" else "Сброс")
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_counter_label, 1)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_counter_label, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_counter_value,
                        when (size.tier) {
                            WidgetLayoutTier.LARGE_CARD -> 30f
                            WidgetLayoutTier.STANDARD_CARD -> 26f
                            else -> 22f
                        }
                    )
                    val hPx = WidgetThemeHelper.dpToPx(context, 12)
                    val vPx = WidgetThemeHelper.dpToPx(context, 6)
                    views.setViewPadding(R.id.btn_counter_minus, hPx, vPx, hPx, vPx)
                    views.setViewPadding(R.id.btn_counter_plus, hPx, vPx, hPx, vPx)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.btn_counter_minus, 14f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.btn_counter_plus, 14f)
                }
            }

            views.setTextColor(R.id.tv_counter_label, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_counter_value, palette.primaryTextColor)
            views.setTextColor(R.id.btn_counter_minus, palette.accentTextColor)
            views.setTextColor(R.id.btn_counter_plus, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_counter_minus, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_counter_plus, palette.accentTextColor)
            views.setTextColor(R.id.btn_counter_reset, palette.secondaryTextColor)

            val openPi = PendingIntent.getActivity(
                context, 1104,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)
            views.setOnClickPendingIntent(R.id.tv_counter_label, openPi)

            views.setOnClickPendingIntent(
                R.id.btn_counter_plus,
                PendingIntent.getBroadcast(
                    context, 1101,
                    Intent(context, QuickCounterWidgetProvider::class.java).apply { action = ACTION_PLUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_counter_minus,
                PendingIntent.getBroadcast(
                    context, 1102,
                    Intent(context, QuickCounterWidgetProvider::class.java).apply { action = ACTION_MINUS },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.btn_counter_reset,
                PendingIntent.getBroadcast(
                    context, 1103,
                    Intent(context, QuickCounterWidgetProvider::class.java).apply { action = ACTION_RESET },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            manager.updateAppWidget(id, views)
        }
    }
}
