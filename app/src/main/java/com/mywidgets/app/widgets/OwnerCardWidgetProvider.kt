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

class OwnerCardWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, OwnerCardWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.OWNER_CARD)
            val profile = store.getOwnerProfile()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)

            val views = RemoteViews(context.packageName, R.layout.widget_owner_card)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_owner_name, profile.name)
            views.setTextViewText(R.id.tv_owner_handle, profile.handle)
            views.setTextViewText(R.id.tv_owner_bio, profile.bio)
            views.setTextViewText(R.id.tv_owner_contact, profile.contact)
            val hasIce = profile.emergencyNote.isNotBlank()
            views.setTextViewText(R.id.tv_owner_ice, "ICE: ${profile.emergencyNote}")

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_owner_label, View.GONE)
                    views.setViewVisibility(R.id.tv_owner_handle, View.GONE)
                    views.setViewVisibility(R.id.tv_owner_bio, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_owner_contact, View.GONE)
                    views.setViewVisibility(R.id.tv_owner_ice, View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_owner_name, 14f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_owner_bio, 9.5f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_owner_bio, 2)
                }
                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_owner_label, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_owner_handle, if (profile.handle.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_bio, if (profile.bio.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_contact, if (size.isWide && profile.contact.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_ice, View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_owner_name, 16f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_owner_bio, 1)
                }
                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_owner_label, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_owner_handle, View.GONE)
                    views.setViewVisibility(R.id.tv_owner_bio, if (profile.bio.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_contact, if (profile.contact.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_ice, if (hasIce) View.VISIBLE else View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_owner_name, 15f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_owner_bio, 3)
                }
                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_owner_label, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_owner_handle, if (profile.handle.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_bio, if (profile.bio.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_contact, if (profile.contact.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_owner_ice, if (hasIce) View.VISIBLE else View.GONE)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_owner_name, if (size.isLargeCard) 22f else 19f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_owner_bio, if (size.isLargeCard) 3 else 2)
                }
            }

            views.setTextColor(R.id.tv_owner_label, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_owner_handle, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_owner_handle, palette.accentTextColor)
            views.setTextColor(R.id.tv_owner_name, palette.primaryTextColor)
            views.setTextColor(R.id.tv_owner_bio, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_owner_contact, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 2701,
                    Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_OPEN_PROFILE, true)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            manager.updateAppWidget(id, views)
        }
    }
}
