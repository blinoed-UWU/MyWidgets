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

class QuoteCalmWidgetProvider : BaseWidgetProvider() {

    override fun onCustomAction(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT_QUOTE) {
            WidgetStore(context).cycleNextQuote()
            updateAll(context)
        }
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_NEXT_QUOTE = "com.mywidgets.app.NEXT_QUOTE"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuoteCalmWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.QUOTE_CALM)
            val (quote, tag) = store.getCurrentQuote()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_quote_calm)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_quote_tag, tag)
            views.setTextViewText(R.id.tv_quote_text, quote)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_quote_tag, View.GONE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_quote_text, 3)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_quote_text, 10.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_quote_tag, if (size.isWide) View.VISIBLE else View.GONE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_quote_text, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_quote_tag, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_quote_text, if (size.isWide) 12.5f else 11.5f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_quote_tag, View.VISIBLE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_quote_text, if (size.isExpandedHeight) 8 else 5)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_quote_tag, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_quote_text, 11f)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_quote_tag, View.VISIBLE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_quote_text, if (size.isLargeCard) 6 else 3)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_quote_tag, 10f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_quote_text,
                        when (size.tier) {
                            WidgetLayoutTier.LARGE_CARD -> 15f
                            WidgetLayoutTier.STANDARD_CARD -> 13.5f
                            else -> 12f
                        }
                    )
                }
            }

            views.setTextColor(R.id.tv_quote_tag, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_quote_tag, palette.accentTextColor)
            views.setTextColor(R.id.tv_quote_text, palette.primaryTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getBroadcast(
                    context, 1201,
                    Intent(context, QuoteCalmWidgetProvider::class.java).apply { action = ACTION_NEXT_QUOTE },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            manager.updateAppWidget(id, views)
        }
    }
}
