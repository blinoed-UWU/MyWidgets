package com.mywidgets.app.widgets

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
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
        val minW: Int,
        val minH: Int,
        val isTiny: Boolean,
        val isCompactHeight: Boolean,
        val isCompactWidth: Boolean,
        val isExpandedHeight: Boolean
    )

    private val bitmapCache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun sizeModeFor(manager: AppWidgetManager, appWidgetId: Int): WidgetSizeMode {
        val opts = manager.getAppWidgetOptions(appWidgetId)
        val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180)
        val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
        val validW = minW > 0
        val validH = minH > 0
        return WidgetSizeMode(
            minW = minW,
            minH = minH,
            isTiny = (validW && minW < 95) || (validH && minH < 68),
            isCompactHeight = validH && minH < 108,
            isCompactWidth = validW && minW < 155,
            isExpandedHeight = validH && minH >= 175
        )
    }

    fun applyResponsivePadding(
        context: Context,
        views: RemoteViews,
        size: WidgetSizeMode,
        contentViewId: Int = R.id.widget_content,
        tinyDp: Int = 6,
        compactDp: Int = 8,
        normalDp: Int = 12
    ) {
        val dp = when {
            size.isTiny -> tinyDp
            size.isCompactHeight || size.isCompactWidth -> compactDp
            else -> normalDp
        }
        val px = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            context.resources.displayMetrics
        ).toInt()
        views.setViewPadding(contentViewId, px, px, px, px)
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

    fun applyProgressBarTint(views: RemoteViews, progressBarId: Int, accentColor: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                views.setColorStateList(
                    progressBarId,
                    "setProgressTintList",
                    ColorStateList.valueOf(accentColor)
                )
                val bgTint = Color.argb(
                    45,
                    Color.red(accentColor),
                    Color.green(accentColor),
                    Color.blue(accentColor)
                )
                views.setColorStateList(
                    progressBarId,
                    "setProgressBackgroundTintList",
                    ColorStateList.valueOf(bgTint)
                )
            }
        }
    }

    fun isSystemNightMode(context: Context): Boolean {
        val cfg = context.resources.configuration
        return (cfg.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    }

    fun resolveTheme(context: Context, theme: WidgetTheme): WidgetTheme {
        if (theme != WidgetTheme.AUTO) return theme
        return if (isSystemNightMode(context)) WidgetTheme.DARK else WidgetTheme.LIGHT
    }

    fun paletteFor(context: Context, theme: WidgetTheme): Palette =
        when (resolveTheme(context, theme)) {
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
            WidgetTheme.BLUR -> {
                if (isSystemNightMode(context)) {
                    Palette(
                        backgroundRes = R.drawable.widget_bg_blur_dark,
                        primaryTextColor = Color.parseColor("#F8FAFC"),
                        secondaryTextColor = Color.parseColor("#CBD5E1"),
                        accentTextColor = Color.parseColor("#A5B4FC")
                    )
                } else {
                    Palette(
                        backgroundRes = R.drawable.widget_bg_blur,
                        primaryTextColor = Color.parseColor("#0F172A"),
                        secondaryTextColor = Color.parseColor("#334155"),
                        accentTextColor = Color.parseColor("#4338CA")
                    )
                }
            }
        }

    fun applyPreset(
        context: Context,
        views: RemoteViews,
        preset: WidgetPreset,
        size: WidgetSizeMode? = null
    ): Palette {
        val base = paletteFor(context, preset.baseTheme)
        val primary = parseHex(preset.primaryTextColorHex) ?: base.primaryTextColor
        val secondary = parseHex(preset.secondaryTextColorHex) ?: base.secondaryTextColor
        val accent = parseHex(preset.accentColorHex) ?: base.accentTextColor
        val customBg = parseHex(preset.bgColorHex)
        val imgPath = preset.imagePath

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                views.setViewOutlinePreferredRadius(R.id.widget_root, 22f, TypedValue.COMPLEX_UNIT_DIP)
            }
        }

        val roundedPhoto = if (!imgPath.isNullOrBlank()) {
            getOrDecodeRoundedBitmap(imgPath, maxDim = 320, tintOverlay = customBg)
        } else {
            null
        }

        when {
            roundedPhoto != null -> {
                views.setInt(R.id.widget_root, "setBackgroundResource", 0)
                views.setImageViewBitmap(R.id.widget_bg_image, roundedPhoto)
                views.setViewVisibility(R.id.widget_bg_image, View.VISIBLE)
            }
            customBg != null -> {
                views.setInt(R.id.widget_root, "setBackgroundResource", 0)
                views.setImageViewBitmap(R.id.widget_bg_image, getOrCreateSolidRoundedBitmap(customBg))
                views.setViewVisibility(R.id.widget_bg_image, View.VISIBLE)
            }
            else -> {
                views.setInt(R.id.widget_root, "setBackgroundResource", base.backgroundRes)
                views.setViewVisibility(R.id.widget_bg_image, View.GONE)
            }
        }

        if (size != null) {
            applyResponsivePadding(context, views, size)
        }

        if (preset.customText.isNotBlank() && size?.isCompactHeight != true && size?.isTiny != true) {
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

    private fun getOrCreateSolidRoundedBitmap(color: Int): Bitmap {
        val key = "solid_$color"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 22f, 22f, paint)
        bitmapCache.put(key, bmp)
        return bmp
    }

    private fun getOrDecodeRoundedBitmap(path: String, maxDim: Int, tintOverlay: Int?): Bitmap? {
        val key = "img_${path}_${maxDim}_${tintOverlay ?: 0}"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }
        val decoded = decodeRoundedBitmap(path, maxDim, tintOverlay) ?: return null
        bitmapCache.put(key, decoded)
        return decoded
    }

    private fun decodeRoundedBitmap(path: String, maxDim: Int, tintOverlay: Int?): Bitmap? = runCatching {
        val file = File(path)
        if (!file.exists()) return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
        var sample = 1
        while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) {
            sample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val raw = BitmapFactory.decodeFile(path, decodeOpts) ?: return null
        val w = raw.width.coerceAtMost(maxDim)
        val h = raw.height.coerceAtMost(maxDim)
        val scaled = if (raw.width != w || raw.height != h) {
            Bitmap.createScaledBitmap(raw, w, h, true).also { if (it !== raw) raw.recycle() }
        } else {
            raw
        }

        val out = Bitmap.createBitmap(scaled.width, scaled.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val rect = RectF(0f, 0f, scaled.width.toFloat(), scaled.height.toFloat())
        val radius = minOf(scaled.width, scaled.height) * 0.14f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radius, radius, paint)

        if (tintOverlay != null) {
            val overlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    115,
                    Color.red(tintOverlay),
                    Color.green(tintOverlay),
                    Color.blue(tintOverlay)
                )
            }
            canvas.drawRoundRect(rect, radius, radius, overlayPaint)
        }
        scaled.recycle()
        out
    }.getOrNull()
}
