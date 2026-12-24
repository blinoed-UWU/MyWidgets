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
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetLayoutTier
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetSizeClassifier
import com.mywidgets.app.domain.model.WidgetSizeMode
import com.mywidgets.app.domain.model.WidgetTheme
import java.io.File
import kotlin.math.roundToInt

object WidgetThemeHelper {

    data class Palette(
        val backgroundRes: Int,
        val primaryTextColor: Int,
        val secondaryTextColor: Int,
        val accentTextColor: Int
    )

    private val bitmapCache = object : LruCache<String, Bitmap>(4 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /**
     * Resolves accurate 2D widget dimensions for the current orientation across Pixel Launcher,
     * Samsung One UI, and Xiaomi HyperOS/MIUI (using OPTION_APPWIDGET_SIZES on API 31+ with
     * portrait/landscape MIN/MAX fallback).
     */
    fun sizeModeFor(context: Context, manager: AppWidgetManager, appWidgetId: Int): WidgetSizeMode {
        val opts = manager.getAppWidgetOptions(appWidgetId)
        val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

        val reportedSizes: List<Pair<Int, Int>> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val list: ArrayList<SizeF>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    opts.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, SizeF::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    opts.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
                }
                list?.mapNotNull { sf ->
                    val w = sf.width.roundToInt()
                    val h = sf.height.roundToInt()
                    if (w > 0 && h > 0) w to h else null
                } ?: emptyList()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val maxH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)

        return WidgetSizeClassifier.resolveAndClassify(
            minW = minW,
            maxW = maxW,
            minH = minH,
            maxH = maxH,
            isLandscape = isLandscape,
            reportedSizes = reportedSizes
        )
    }

    fun applyResponsivePadding(
        context: Context,
        views: RemoteViews,
        size: WidgetSizeMode,
        contentViewId: Int = R.id.widget_content,
        horizOverrideDp: Int? = null,
        vertOverrideDp: Int? = null
    ) {
        val defaultHoriz = when (size.tier) {
            WidgetLayoutTier.TINY_SQUARE -> 6
            WidgetLayoutTier.WIDE_STRIP -> if (size.isWide) 12 else 8
            WidgetLayoutTier.TALL_COLUMN -> 6
            WidgetLayoutTier.COMPACT_CARD -> 10
            WidgetLayoutTier.STANDARD_CARD, WidgetLayoutTier.LARGE_CARD -> 12
        }
        val defaultVert = when (size.tier) {
            WidgetLayoutTier.TINY_SQUARE -> 5
            WidgetLayoutTier.WIDE_STRIP -> 5
            WidgetLayoutTier.TALL_COLUMN -> 9
            WidgetLayoutTier.COMPACT_CARD -> 10
            WidgetLayoutTier.STANDARD_CARD, WidgetLayoutTier.LARGE_CARD -> 11
        }
        val isCompact = runCatching { WidgetStore(context).isCompactWidgetPadding() }.getOrDefault(false)
        val rawHoriz = horizOverrideDp ?: defaultHoriz
        val rawVert = vertOverrideDp ?: defaultVert
        val finalHoriz = if (isCompact && horizOverrideDp == null) (rawHoriz - 2).coerceAtLeast(4) else rawHoriz
        val finalVert = if (isCompact && vertOverrideDp == null) (rawVert - 2).coerceAtLeast(4) else rawVert
        val hPx = dpToPx(context, finalHoriz)
        val vPx = dpToPx(context, finalVert)
        views.setViewPadding(contentViewId, hPx, vPx, hPx, vPx)
    }

    fun dpToPx(context: Context, dp: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp.toFloat(),
        context.resources.displayMetrics
    ).toInt()

    fun setTextSizeSp(views: RemoteViews, viewId: Int, sp: Float) {
        views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, sp)
    }

    fun setMaxLines(views: RemoteViews, viewId: Int, maxLines: Int) {
        views.setInt(viewId, "setMaxLines", maxLines.coerceAtLeast(1))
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

    fun applyPillTint(views: RemoteViews, viewId: Int, accentColor: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                // Use opaque RGB so default SRC_IN tint replaces hue while preserving the drawable's alpha (#26 = ~15%)
                val opaqueHue = Color.rgb(
                    Color.red(accentColor),
                    Color.green(accentColor),
                    Color.blue(accentColor)
                )
                views.setColorStateList(
                    viewId,
                    "setBackgroundTintList",
                    ColorStateList.valueOf(opaqueHue)
                )
            }
        }
    }

    fun applyProgressBarTint(views: RemoteViews, progressBarId: Int, accentColor: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val opaqueHue = Color.rgb(
                    Color.red(accentColor),
                    Color.green(accentColor),
                    Color.blue(accentColor)
                )
                views.setColorStateList(
                    progressBarId,
                    "setProgressTintList",
                    ColorStateList.valueOf(opaqueHue)
                )
                // Background track layer in widget_progress_bar.xml already carries #26 (~15%) alpha
                views.setColorStateList(
                    progressBarId,
                    "setProgressBackgroundTintList",
                    ColorStateList.valueOf(opaqueHue)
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

    private val hexColorCache = LruCache<String, Int>(64)

    private val PALETTE_LIGHT = Palette(
        backgroundRes = R.drawable.widget_bg_light,
        primaryTextColor = Color.parseColor("#111827"),
        secondaryTextColor = Color.parseColor("#6B7280"),
        accentTextColor = Color.parseColor("#4C6EF5")
    )

    private val PALETTE_DARK = Palette(
        backgroundRes = R.drawable.widget_bg_dark,
        primaryTextColor = Color.parseColor("#F9FAFB"),
        secondaryTextColor = Color.parseColor("#9CA3AF"),
        accentTextColor = Color.parseColor("#818CF8")
    )

    private val PALETTE_OLED = Palette(
        backgroundRes = R.drawable.widget_bg_oled,
        primaryTextColor = Color.WHITE,
        secondaryTextColor = Color.parseColor("#B0B0B6"),
        accentTextColor = Color.WHITE
    )

    private val PALETTE_BLUR_LIGHT = Palette(
        backgroundRes = R.drawable.widget_bg_blur,
        primaryTextColor = Color.parseColor("#0F172A"),
        secondaryTextColor = Color.parseColor("#334155"),
        accentTextColor = Color.parseColor("#3B5BDB")
    )

    private val PALETTE_BLUR_DARK = Palette(
        backgroundRes = R.drawable.widget_bg_blur_dark,
        primaryTextColor = Color.parseColor("#F8FAFC"),
        secondaryTextColor = Color.parseColor("#CBD5E1"),
        accentTextColor = Color.parseColor("#A5B4FC")
    )

    private val PALETTE_LIQUID_LIGHT = Palette(
        backgroundRes = R.drawable.widget_bg_liquid_glass,
        primaryTextColor = Color.parseColor("#0A0F1C"),
        secondaryTextColor = Color.parseColor("#28344A"),
        accentTextColor = Color.parseColor("#0066CC")
    )

    private val PALETTE_LIQUID_DARK = Palette(
        backgroundRes = R.drawable.widget_bg_liquid_glass_dark,
        primaryTextColor = Color.WHITE,
        secondaryTextColor = Color.parseColor("#D1D9E6"),
        accentTextColor = Color.parseColor("#5AC8FA")
    )

    private val PALETTE_MONO_INK = Palette(
        backgroundRes = R.drawable.widget_bg_mono_ink,
        primaryTextColor = Color.BLACK,
        secondaryTextColor = Color.parseColor("#3F3F46"),
        accentTextColor = Color.BLACK
    )

    private val PALETTE_PAPER = Palette(
        backgroundRes = R.drawable.widget_bg_paper,
        primaryTextColor = Color.parseColor("#292524"),
        secondaryTextColor = Color.parseColor("#78716C"),
        accentTextColor = Color.parseColor("#B45309")
    )

    private val PALETTE_NORD = Palette(
        backgroundRes = R.drawable.widget_bg_nord,
        primaryTextColor = Color.parseColor("#ECEFF4"),
        secondaryTextColor = Color.parseColor("#A5B4C7"),
        accentTextColor = Color.parseColor("#88C0D0")
    )

    private val PALETTE_EMERALD = Palette(
        backgroundRes = R.drawable.widget_bg_emerald,
        primaryTextColor = Color.parseColor("#ECFDF5"),
        secondaryTextColor = Color.parseColor("#86B8A7"),
        accentTextColor = Color.parseColor("#34D399")
    )

    fun paletteFor(context: Context, theme: WidgetTheme): Palette =
        when (resolveTheme(context, theme)) {
            WidgetTheme.LIGHT -> PALETTE_LIGHT
            WidgetTheme.DARK, WidgetTheme.AUTO -> PALETTE_DARK
            WidgetTheme.OLED -> PALETTE_OLED
            WidgetTheme.MONO_INK -> PALETTE_MONO_INK
            WidgetTheme.PAPER -> PALETTE_PAPER
            WidgetTheme.NORD -> PALETTE_NORD
            WidgetTheme.EMERALD -> PALETTE_EMERALD
            WidgetTheme.BLUR -> if (isSystemNightMode(context)) PALETTE_BLUR_DARK else PALETTE_BLUR_LIGHT
            WidgetTheme.LIQUID_GLASS -> if (isSystemNightMode(context)) PALETTE_LIQUID_DARK else PALETTE_LIQUID_LIGHT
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

        val cornerRadiusDp = runCatching { WidgetStore(context).getWidgetCornerStyle().radiusDp }.getOrDefault(22f)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                views.setViewOutlinePreferredRadius(R.id.widget_root, cornerRadiusDp, TypedValue.COMPLEX_UNIT_DIP)
            }
        }

        val roundedPhoto = if (!imgPath.isNullOrBlank()) {
            getOrDecodeRoundedBitmap(imgPath, maxDim = 360, tintOverlay = customBg)
        } else {
            null
        }

        when {
            roundedPhoto != null -> {
                clearRootBgTint(views)
                views.setInt(R.id.widget_root, "setBackgroundResource", 0)
                views.setImageViewBitmap(R.id.widget_bg_image, roundedPhoto)
                views.setViewVisibility(R.id.widget_bg_image, View.VISIBLE)
            }
            customBg != null -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewVisibility(R.id.widget_bg_image, View.GONE)
                    views.setInt(R.id.widget_root, "setBackgroundResource", R.drawable.widget_bg_tint)
                    runCatching {
                        views.setColorStateList(
                            R.id.widget_root,
                            "setBackgroundTintList",
                            ColorStateList.valueOf(customBg)
                        )
                    }
                } else {
                    val bmpW = (size?.widthDp ?: 180).coerceIn(64, 360)
                    val bmpH = (size?.heightDp ?: 110).coerceIn(56, 360)
                    views.setInt(R.id.widget_root, "setBackgroundResource", 0)
                    views.setImageViewBitmap(
                        R.id.widget_bg_image,
                        getOrCreateSolidRoundedBitmap(customBg, bmpW, bmpH, cornerRadiusDp)
                    )
                    views.setViewVisibility(R.id.widget_bg_image, View.VISIBLE)
                }
            }
            else -> {
                clearRootBgTint(views)
                views.setInt(R.id.widget_root, "setBackgroundResource", base.backgroundRes)
                views.setViewVisibility(R.id.widget_bg_image, View.GONE)
            }
        }

        if (size != null) {
            applyResponsivePadding(context, views, size)
        }

        val showCustomOverlay = preset.customText.isNotBlank() &&
            (size == null || (!size.isShort && !size.isNarrow))
        if (showCustomOverlay) {
            views.setViewVisibility(R.id.tv_custom_overlay, View.VISIBLE)
            views.setTextViewText(R.id.tv_custom_overlay, preset.customText)
            views.setTextColor(R.id.tv_custom_overlay, secondary)
        } else {
            views.setViewVisibility(R.id.tv_custom_overlay, View.GONE)
        }

        return Palette(base.backgroundRes, primary, secondary, accent)
    }

    private fun clearRootBgTint(views: RemoteViews) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                views.setColorStateList(R.id.widget_root, "setBackgroundTintList", null)
            }
        }
    }

    private fun parseHex(hex: String?): Int? {
        if (hex.isNullOrBlank()) return null
        val normalized = if (hex.startsWith("#")) hex.trim() else "#${hex.trim()}"
        synchronized(hexColorCache) {
            hexColorCache.get(normalized)?.let { return it }
        }
        val parsed = runCatching { Color.parseColor(normalized) }.getOrNull() ?: return null
        synchronized(hexColorCache) {
            hexColorCache.put(normalized, parsed)
        }
        return parsed
    }

    private fun getOrCreateSolidRoundedBitmap(
        color: Int,
        widthDp: Int,
        heightDp: Int,
        cornerRadiusDp: Float = 22f
    ): Bitmap {
        // Bucket aspect dimensions in steps of 24 to keep LRU cache compact while preventing clipped corners
        val w = ((widthDp + 23) / 24 * 24).coerceIn(64, 360)
        val h = ((heightDp + 23) / 24 * 24).coerceIn(56, 360)
        val rKey = cornerRadiusDp.roundToInt()
        val key = "solid_${color}_${w}x${h}_r$rKey"
        bitmapCache.get(key)?.let { if (!it.isRecycled) return it }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val radius = cornerRadiusDp.coerceAtMost(minOf(w, h) * 0.38f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, paint)

        // Subtle contrast border based on luminance
        val lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
            this.color = if (lum > 0.55) Color.argb(28, 0, 0, 0) else Color.argb(40, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(0.75f, 0.75f, w - 0.75f, h - 0.75f), radius, radius, strokePaint)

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
