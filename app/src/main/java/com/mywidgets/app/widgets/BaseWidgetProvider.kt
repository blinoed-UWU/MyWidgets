package com.mywidgets.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.mywidgets.app.data.local.WidgetStore

/**
 * Crash-shielded base AppWidgetProvider that handles lifecycle cleanup (`onDeleted`)
 * and consistent resizing (`onAppWidgetOptionsChanged`) across all Android 8–16 OEM launchers.
 */
abstract class BaseWidgetProvider : AppWidgetProvider() {

    protected abstract fun renderInstance(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    )

    protected open fun onCustomAction(context: Context, intent: Intent) = Unit

    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            super.onReceive(context, intent)
            onCustomAction(context, intent)
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            runCatching { renderInstance(context, appWidgetManager, id) }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        runCatching { renderInstance(context, appWidgetManager, appWidgetId) }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        runCatching {
            WidgetStore(context).unbindWidgetInstances(appWidgetIds)
        }
        super.onDeleted(context, appWidgetIds)
    }
}
