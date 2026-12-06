package com.mywidgets.app.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.util.LruCache
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import java.io.File

object WidgetThemeHelper {

    data class Palette(
        val backgroundRes: Int,
        val primaryTextColor: Int,
        val secondaryTextColor: Int,
        val accentTextColor: Int
    )

    data class WidgetSizeMode(
        val isCompactHeight: Boolean,
        val isCompactWidth: Boolean
    )

    private val bitmapCache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun sizeModeFor(manager: AppWidgetManager, appWidgetId: Int): WidgetSizeMode {
        val opts = manager.getAppWidgetOptions(appWidgetId)
        val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
        val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        return WidgetSizeMode(
            isCompactHeight = minH in 1..95,
            isCompactWidth = minW in 1..135
        )
    }

    fun applyAdaptiveTextSize(
        views: RemoteViews,
        viewId: Int,
        normalSp: Float,
        compactSp: Float,
        isCompact: Boolean
    ) {
        views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, if (isCompact) compactSp else normalSp)
    }

    fun resolveTheme(theme: WidgetTheme, context: Context? = null): WidgetTheme {
        if (theme != WidgetTheme.AUTO) return theme
        val cfg = context?.resources?.configuration ?: Resources.getSystem().configuration
        val isNight = (cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return if (isNight) WidgetTheme.DARK else WidgetTheme.LIGHT
    }

    fun paletteFor(theme: WidgetTheme, context: Context? = null): Palette =
        when (resolveTheme(theme, context)) {
            WidgetTheme.LIGHT -> Palette(
                backgroundRes = R.drawable.widget_bg_light,
                primaryTextColor = Color.parseColor("#111827"),
                secondaryTextColor = Color.parseColor("#6B7280"),
                accentTextColor = Color.parseColor("#4C6EF5")
            )
            WidgetTheme.DARK, WidgetTheme.AUTO -> Palette(
                backgroundRes = R.drawable.widget_bg_dark,
                primaryTextColor = Color.parseColor("#F9FAFB"),
                secondaryTextColor = Color.parseColor("#9CA3AF"),
                accentTextColor = Color.parseColor("#818CF8")
            )
            WidgetTheme.BLUR -> Palette(
                backgroundRes = R.drawable.widget_bg_blur,
                primaryTextColor = Color.parseColor("#0F172A"),
                secondaryTextColor = Color.parseColor("#334155"),
                accentTextColor = Color.parseColor("#4338CA")
            )
        }

    fun applyPreset(views: RemoteViews, preset: WidgetPreset, context: Context? = null): Palette {
        val base = paletteFor(preset.baseTheme, context)
        val primary = parseHex(preset.primaryTextColorHex) ?: base.primaryTextColor
        val secondary = parseHex(preset.secondaryTextColorHex) ?: base.secondaryTextColor
        val accent = parseHex(preset.accentColorHex) ?: base.accentTextColor
        val customBg = parseHex(preset.bgColorHex)

        if (customBg != null) {
            views.setInt(R.id.widget_bg_image, "setImageResource", R.drawable.widget_bg_tint)
            views.setInt(R.id.widget_bg_image, "setColorFilter", customBg)
            views.setViewVisibility(R.id.widget_bg_image, View.VISIBLE)
            views.setInt(R.id.widget_root, "setBackgroundResource", 0)
        } else {
            views.setInt(R.id.widget_root, "setBackgroundResource", base.backgroundRes)
            views.setViewVisibility(R.id.widget_bg_image, View.GONE)
        }

        val imgPath = preset.imagePath
        if (!imgPath.isNullOrBlank()) {
            val bmp = getOrDecodeBitmap(imgPath, 480)
            if (bmp != null) {
                views.setInt(R.id.widget_bg_image, "setColorFilter", 0)
                views.setImageViewBitmap(R.id.widget_bg_image, bmp)
                views.setViewVisibility(R.id.widget_bg_image, View.VISIBLE)
            }
        }

        if (preset.customText.isNotBlank()) {
            views.setViewVisibility(R.id.tv_custom_overlay, View.VISIBLE)
            views.setTextViewText(R.id.tv_custom_overlay, preset.customText)
            views.setTextColor(R.id.tv_custom_overlay, secondary)
        } else {
            views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)
        }

        return Palette(base.backgroundRes, primary, secondary, accent)
    }

    private fun parseHex(hex: String?): Int? {
        if (hex.isNullOrBlank()) return null
        val normalized = if (hex.startsWith("#")) hex.trim() else "#${hex.trim()}"
        return runCatching { Color.parseColor(normalized) }.getOrNull()
    }

    private fun getOrDecodeBitmap(path: String, maxDim: Int): Bitmap? {
        bitmapCache.get(path)?.let { if (!it.isRecycled) return it }
        val decoded = decodeScaledBitmap(path, maxDim) ?: return null
        bitmapCache.put(path, decoded)
        return decoded
    }

    private fun decodeScaledBitmap(path: String, maxDim: Int): Bitmap? = runCatching {
        val file = File(path)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, decodeOpts)
    }.getOrNull()
}
