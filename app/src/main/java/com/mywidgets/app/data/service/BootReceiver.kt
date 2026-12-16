package com.mywidgets.app.data.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.presentation.state.refreshAllWidgets

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val relevant = action in setOf(
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_LOCALE_CHANGED
        )
        if (!relevant) return

        runCatching {
            refreshAllWidgets(context.applicationContext)
        }

        // Android 15 (targetSdk 35) restricts FGS launches from background broadcasts on some OEMs.
        // Always guard cleanly so boot/update/timezone events never crash.
        runCatching {
            if (WidgetStore(context.applicationContext).isBackgroundEngineEnabled()) {
                WidgetEngineService.start(context.applicationContext)
            }
        }
    }
}
