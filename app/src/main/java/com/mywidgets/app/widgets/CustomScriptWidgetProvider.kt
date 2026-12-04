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
import com.mywidgets.app.presentation.MainActivity

class CustomScriptWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateWidget(context, appWidgetManager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CustomScriptWidgetProvider::class.java))
            ids.forEach { updateWidget(context, manager, it) }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.CUSTOM_PYTHON)
            val script = store.getActiveScript()
            val size = WidgetThemeHelper.sizeModeFor(appWidgetManager, appWidgetId)

            val views = RemoteViews(context.packageName, R.layout.widget_custom_script)
            val palette = WidgetThemeHelper.applyPreset(views, preset)

            views.setTextViewText(R.id.tv_custom_title, script.lastTitle)
            views.setTextViewText(R.id.tv_custom_body, script.lastBody)
            views.setTextViewText(R.id.tv_custom_badge, script.lastBadge)
            if (script.lastFooter.isNotBlank() && !size.isCompactHeight) {
                views.setViewVisibility(R.id.tv_custom_footer, View.VISIBLE)
                views.setTextViewText(R.id.tv_custom_footer, script.lastFooter)
            } else {
                views.setViewVisibility(R.id.tv_custom_footer, View.GONE)
            }

            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_custom_title, 14f, 12f, size.isCompactHeight)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_custom_body, 12f, 10f, size.isCompactHeight)
            if (size.isCompactHeight) views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)

            views.setTextColor(R.id.tv_custom_title, palette.primaryTextColor)
            views.setTextColor(R.id.tv_custom_body, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_custom_badge, palette.accentTextColor)
            views.setTextColor(R.id.tv_custom_footer, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 401,
                    Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_OPEN_TAB, 2)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
