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
import com.mywidgets.app.presentation.MainActivity

class TodoChecklistWidgetProvider : BaseWidgetProvider() {

    override fun onCustomAction(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE_TODO) {
            val idx = intent.getIntExtra(EXTRA_INDEX, -1)
            if (idx >= 0) {
                WidgetStore(context).toggleTodoAt(idx)
                updateAll(context)
            }
        }
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_TOGGLE_TODO = "com.mywidgets.app.TOGGLE_TODO"
        private const val EXTRA_INDEX = "extra_index"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodoChecklistWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.TODO_CHECKLIST)
            val todos = store.getTodos()
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_todo_checklist)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)
            views.setTextColor(R.id.tv_todo_header, palette.secondaryTextColor)
            views.setViewVisibility(R.id.tv_todo_header, if (size.isTiny || size.isCompactHeight) View.GONE else View.VISIBLE)

            val rowIds = listOf(R.id.tv_todo_1, R.id.tv_todo_2, R.id.tv_todo_3)
            val maxRows = when {
                size.isTiny -> 2
                size.isCompactHeight -> 2
                else -> 3
            }
            if (todos.isEmpty()) {
                views.setViewVisibility(R.id.tv_todo_1, View.VISIBLE)
                views.setTextViewText(R.id.tv_todo_1, "Список пуст")
                views.setTextColor(R.id.tv_todo_1, palette.secondaryTextColor)
                views.setViewVisibility(R.id.tv_todo_2, View.GONE)
                views.setViewVisibility(R.id.tv_todo_3, View.GONE)
            } else {
                rowIds.forEachIndexed { idx, viewId ->
                    val item = if (idx < maxRows) todos.getOrNull(idx) else null
                    if (item != null) {
                        views.setViewVisibility(viewId, View.VISIBLE)
                        val prefix = if (item.done) "☑" else "☐"
                        views.setTextViewText(viewId, "$prefix ${item.text}")
                        views.setTextColor(viewId, if (item.done) palette.secondaryTextColor else palette.primaryTextColor)
                        WidgetThemeHelper.applyAdaptiveTextSize(views, viewId, 13f, 11f, size.isTiny || size.isCompactHeight || size.isCompactWidth)

                        val pi = PendingIntent.getBroadcast(
                            context,
                            900 + idx,
                            Intent(context, TodoChecklistWidgetProvider::class.java).apply {
                                action = ACTION_TOGGLE_TODO
                                putExtra(EXTRA_INDEX, idx)
                            },
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(viewId, pi)
                    } else {
                        views.setViewVisibility(viewId, View.GONE)
                    }
                }
            }

            val openPi = PendingIntent.getActivity(
                context, 910,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.tv_todo_header, openPi)

            manager.updateAppWidget(id, views)
        }
    }
}
