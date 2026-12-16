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

class QuickLaunchWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickLaunchWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.QUICK_LAUNCH)
            val shortcuts = store.getQuickLaunchShortcuts()
            val size = WidgetThemeHelper.sizeModeFor(manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_quick_launch)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setViewVisibility(
                R.id.tv_launch_header,
                if (size.isTiny || size.isCompactHeight) View.GONE else View.VISIBLE
            )
            views.setTextColor(R.id.tv_launch_header, palette.secondaryTextColor)

            val btnIds = listOf(R.id.btn_launch_1, R.id.btn_launch_2, R.id.btn_launch_3, R.id.btn_launch_4)
            val maxItems = when {
                size.isTiny -> 1
                size.isCompactWidth -> 2
                else -> 4
            }

            val pm = context.packageManager
            btnIds.forEachIndexed { idx, viewId ->
                val item = if (idx < maxItems) shortcuts.getOrNull(idx) else null
                if (item != null) {
                    views.setViewVisibility(viewId, View.VISIBLE)
                    views.setTextViewText(viewId, item.label)
                    views.setTextColor(viewId, palette.primaryTextColor)
                    WidgetThemeHelper.applyAdaptiveTextSize(views, viewId, 11.5f, 10f, size.isCompactWidth || size.isTiny)

                    val launchIntent = pm.getLaunchIntentForPackage(item.packageName)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    } ?: Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val pi = PendingIntent.getActivity(
                        context,
                        2000 + id * 10 + idx,
                        launchIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(viewId, pi)
                } else {
                    views.setViewVisibility(viewId, View.GONE)
                }
            }

            manager.updateAppWidget(id, views)
        }
    }
}
