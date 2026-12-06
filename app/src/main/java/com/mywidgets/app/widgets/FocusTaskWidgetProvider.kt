package com.mywidgets.app.widgets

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
import com.mywidgets.app.domain.model.WidgetKind

class FocusTaskWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_FOCUS_TASK) {
            WidgetStore(context).toggleFocusTaskDone()
            updateAll(context)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_TOGGLE_FOCUS_TASK = "com.mywidgets.app.TOGGLE_FOCUS_TASK"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FocusTaskWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.FOCUS_TASK)
            val task = store.getFocusTask()
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_focus_task)
            val palette = WidgetThemeHelper.applyPreset(views, preset, context)

            views.setViewVisibility(R.id.tv_focus_task_header, if (size.isCompactHeight) View.GONE else View.VISIBLE)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextViewText(R.id.tv_focus_task_check, if (task.done) "●" else "○")
            views.setTextViewText(R.id.tv_focus_task_title, task.title)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_focus_task_title, 15f, 12f, size.isCompactHeight || size.isCompactWidth)

            views.setTextColor(R.id.tv_focus_task_header, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_focus_task_check, palette.accentTextColor)
            views.setTextColor(R.id.tv_focus_task_title, if (task.done) palette.secondaryTextColor else palette.primaryTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getBroadcast(
                    context, 1301,
                    Intent(context, FocusTaskWidgetProvider::class.java).apply { action = ACTION_TOGGLE_FOCUS_TASK },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            manager.updateAppWidget(id, views)
        }
    }
}
