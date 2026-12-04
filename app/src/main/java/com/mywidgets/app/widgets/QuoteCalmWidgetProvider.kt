package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind

class QuoteCalmWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_QUOTE) {
            WidgetStore(context).cycleNextQuote()
            updateAll(context)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    companion object {
        private const val ACTION_NEXT_QUOTE = "com.mywidgets.app.NEXT_QUOTE"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuoteCalmWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.QUOTE_CALM)
            val (quote, tag) = store.getCurrentQuote()

            val views = RemoteViews(context.packageName, R.layout.widget_quote_calm)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            views.setTextViewText(R.id.tv_quote_tag, tag)
            views.setTextViewText(R.id.tv_quote_text, quote)
            views.setTextColor(R.id.tv_quote_tag, palette.accentTextColor)
            views.setTextColor(R.id.tv_quote_text, palette.primaryTextColor)

            val nextPi = PendingIntent.getBroadcast(
                context, 1201,
                Intent(context, QuoteCalmWidgetProvider::class.java).apply { action = ACTION_NEXT_QUOTE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, nextPi)

            manager.updateAppWidget(id, views)
        }
    }
}
