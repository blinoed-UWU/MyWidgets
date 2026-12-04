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
import com.mywidgets.app.presentation.MainActivity

class QuickNoteWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_NOTE) {
            WidgetStore(context).cycleNextQuickNote()
            updateAll(context)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    companion object {
        private const val ACTION_NEXT_NOTE = "com.mywidgets.app.NEXT_NOTE"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickNoteWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.QUICK_NOTE)
            val note = store.getCurrentQuickNote()

            val views = RemoteViews(context.packageName, R.layout.widget_quick_note)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            views.setTextViewText(R.id.tv_note_title, note.title)
            views.setTextViewText(R.id.tv_note_body, note.body)

            views.setTextColor(R.id.tv_note_title, palette.primaryTextColor)
            views.setTextColor(R.id.tv_note_body, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_note_next, palette.accentTextColor)

            val nextPi = PendingIntent.getBroadcast(
                context, 301,
                Intent(context, QuickNoteWidgetProvider::class.java).apply { action = ACTION_NEXT_NOTE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openAppPi = PendingIntent.getActivity(
                context, 302,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_TAB, 0)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            views.setOnClickPendingIntent(R.id.btn_note_next, nextPi)
            views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
