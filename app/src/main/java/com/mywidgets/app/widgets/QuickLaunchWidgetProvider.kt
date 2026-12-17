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
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val layoutRes = when (size.tier) {
                WidgetLayoutTier.TALL_COLUMN -> R.layout.widget_quick_launch_vertical
                WidgetLayoutTier.COMPACT_CARD, WidgetLayoutTier.LARGE_CARD -> R.layout.widget_quick_launch_grid
                else -> R.layout.widget_quick_launch
            }

            val views = RemoteViews(context.packageName, layoutRes)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            if (layoutRes == R.layout.widget_quick_launch_grid) {
                views.setViewVisibility(R.id.row_launch_2, if (shortcuts.size > 2) View.VISIBLE else View.GONE)
            }

            val showHeader = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE, WidgetLayoutTier.WIDE_STRIP -> false
                WidgetLayoutTier.TALL_COLUMN -> size.isExpandedHeight
                else -> true
            }
            views.setViewVisibility(R.id.tv_launch_header, if (showHeader) View.VISIBLE else View.GONE)
            views.setTextColor(R.id.tv_launch_header, palette.secondaryTextColor)

            val btnIds = listOf(R.id.btn_launch_1, R.id.btn_launch_2, R.id.btn_launch_3, R.id.btn_launch_4)
            val maxItems = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> 1
                WidgetLayoutTier.WIDE_STRIP -> if (size.isWide) 4 else 2
                WidgetLayoutTier.TALL_COLUMN -> when {
                    size.isVeryTall -> 4
                    size.isExpandedHeight -> 3
                    else -> 2
                }
                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> 4
            }

            val textSp = when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> 11f
                WidgetLayoutTier.WIDE_STRIP -> if (size.isWide) 11.5f else 11f
                WidgetLayoutTier.TALL_COLUMN -> 10f
                WidgetLayoutTier.COMPACT_CARD -> 11f
                WidgetLayoutTier.STANDARD_CARD -> 12f
                WidgetLayoutTier.LARGE_CARD -> 13f
            }

            val openAppPi = PendingIntent.getActivity(
                context,
                2099,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

            val pm = context.packageManager
            btnIds.forEachIndexed { idx, viewId ->
                val item = if (idx < maxItems) shortcuts.getOrNull(idx) else null
                if (item != null) {
                    views.setViewVisibility(viewId, View.VISIBLE)
                    views.setTextViewText(viewId, item.label)
                    views.setTextColor(viewId, palette.primaryTextColor)
                    WidgetThemeHelper.applyPillTint(views, viewId, palette.accentTextColor)
                    WidgetThemeHelper.setTextSizeSp(views, viewId, textSp)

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
