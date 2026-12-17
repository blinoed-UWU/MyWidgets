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

class QuickNoteWidgetProvider : BaseWidgetProvider() {

    override fun onCustomAction(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT_NOTE) {
            WidgetStore(context).cycleNextQuickNote()
            updateAll(context)
        }
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_NEXT_NOTE = "com.mywidgets.app.NEXT_NOTE"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QuickNoteWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.QUICK_NOTE)
            val note = store.getCurrentQuickNote()
            val size = WidgetThemeHelper.sizeModeFor(context, appWidgetManager, appWidgetId)

            val views = RemoteViews(context.packageName, R.layout.widget_quick_note)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_note_title, note.title)
            views.setTextViewText(R.id.tv_note_body, note.body)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.btn_note_next, View.GONE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_note_body, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_title, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_body, 9.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.btn_note_next, View.VISIBLE)
                    views.setTextViewText(R.id.btn_note_next, if (size.isWide) "Далее →" else "→")
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_note_body, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_title, 12f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_body, 11f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.btn_note_next, View.VISIBLE)
                    views.setTextViewText(R.id.btn_note_next, "→")
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_note_body, if (size.isExpandedHeight) 7 else 4)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_title, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_body, 10.5f)
                }

                WidgetLayoutTier.COMPACT_CARD -> {
                    views.setViewVisibility(R.id.btn_note_next, View.VISIBLE)
                    views.setTextViewText(R.id.btn_note_next, "→")
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_note_body, 4)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_title, 12.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_body, 11.5f)
                }

                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.btn_note_next, View.VISIBLE)
                    views.setTextViewText(R.id.btn_note_next, "Далее →")
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_note_body, if (size.isLargeCard) 8 else 4)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_title, 13.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_note_body, 12.5f)
                }
            }

            views.setTextColor(R.id.tv_note_title, palette.primaryTextColor)
            views.setTextColor(R.id.tv_note_body, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_note_next, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_note_next, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.btn_note_next,
                PendingIntent.getBroadcast(
                    context, 301,
                    Intent(context, QuickNoteWidgetProvider::class.java).apply { action = ACTION_NEXT_NOTE },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 302,
                    Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_OPEN_TAB, 0)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
