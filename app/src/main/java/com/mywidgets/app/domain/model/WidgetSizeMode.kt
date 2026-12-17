package com.mywidgets.app.domain.model

enum class WidgetLayoutTier {
    TINY_SQUARE,    // 1x1: isNarrow && isShort
    WIDE_STRIP,     // 2x1 / 3x1 / 4x1 / 5x1: !isNarrow && isShort
    TALL_COLUMN,    // 1x2 / 1x3 / 1x4: isNarrow && !isShort
    COMPACT_CARD,   // 2x2: isMediumWidth && !isShort && !isExpandedHeight
    STANDARD_CARD,  // 3x2 / 4x2: isWide && !isShort && !isExpandedHeight
    LARGE_CARD      // 2x3 / 3x3 / 4x3 / 4x4: !isNarrow && isExpandedHeight
}

data class WidgetSizeMode(
    val widthDp: Int,
    val heightDp: Int,
    val tier: WidgetLayoutTier,
    val isNarrow: Boolean,
    val isMediumWidth: Boolean,
    val isWide: Boolean,
    val isShort: Boolean,
    val isExpandedHeight: Boolean
) {
    val isTinySquare: Boolean get() = tier == WidgetLayoutTier.TINY_SQUARE
    val isWideStrip: Boolean get() = tier == WidgetLayoutTier.WIDE_STRIP
    val isTallColumn: Boolean get() = tier == WidgetLayoutTier.TALL_COLUMN
    val isCompactCard: Boolean get() = tier == WidgetLayoutTier.COMPACT_CARD
    val isStandardCard: Boolean get() = tier == WidgetLayoutTier.STANDARD_CARD
    val isLargeCard: Boolean get() = tier == WidgetLayoutTier.LARGE_CARD
    val isExtraWide: Boolean get() = widthDp >= 260
    val isVeryTall: Boolean get() = heightDp >= 240
}

/**
 * Pure-Kotlin 2D widget dimension resolver & classifier (JVM JUnit testable, zero Android deps).
 * Handles portrait/landscape AppWidgetManager options and Android 12+ OPTION_APPWIDGET_SIZES
 * consistently across Pixel Launcher, Samsung One UI, and Xiaomi HyperOS/MIUI.
 */
object WidgetSizeClassifier {
    const val DEFAULT_WIDTH_DP = 180
    const val DEFAULT_HEIGHT_DP = 110
    const val NARROW_MAX_EXCLUSIVE = 105
    const val WIDE_MIN_INCLUSIVE = 200
    const val SHORT_MAX_EXCLUSIVE = 95
    const val EXPANDED_HEIGHT_MIN_INCLUSIVE = 175

    fun resolveDimensions(
        minW: Int,
        maxW: Int,
        minH: Int,
        maxH: Int,
        isLandscape: Boolean,
        reportedSizes: List<Pair<Int, Int>> = emptyList()
    ): Pair<Int, Int> {
        val validSizes = reportedSizes.filter { it.first > 0 && it.second > 0 }
        if (validSizes.isNotEmpty()) {
            val chosen = when {
                validSizes.size == 1 -> validSizes.first()
                isLandscape -> validSizes.maxByOrNull { it.first - it.second } ?: validSizes.first()
                else -> validSizes.maxByOrNull { it.second - it.first } ?: validSizes.first()
            }
            return chosen
        }

        val (effMinW, effMaxW) = if (minW > 0 && maxW > 0) {
            minOf(minW, maxW) to maxOf(minW, maxW)
        } else {
            minW to maxW
        }
        val (effMinH, effMaxH) = if (minH > 0 && maxH > 0) {
            minOf(minH, maxH) to maxOf(minH, maxH)
        } else {
            minH to maxH
        }

        // Standard Android launcher contract:
        // Portrait uses (minWidth, maxHeight); Landscape uses (maxWidth, minHeight).
        val rawW = if (isLandscape) {
            if (effMaxW > 0) effMaxW else effMinW
        } else {
            if (effMinW > 0) effMinW else effMaxW
        }
        val rawH = if (isLandscape) {
            if (effMinH > 0) effMinH else effMaxH
        } else {
            if (effMaxH > 0) effMaxH else effMinH
        }

        val width = if (rawW > 0) rawW else DEFAULT_WIDTH_DP
        val height = if (rawH > 0) rawH else DEFAULT_HEIGHT_DP
        return width to height
    }

    fun classify(widthDp: Int, heightDp: Int): WidgetSizeMode {
        val w = if (widthDp > 0) widthDp else DEFAULT_WIDTH_DP
        val h = if (heightDp > 0) heightDp else DEFAULT_HEIGHT_DP

        val isNarrow = w < NARROW_MAX_EXCLUSIVE
        val isWide = w >= WIDE_MIN_INCLUSIVE
        val isMediumWidth = !isNarrow && !isWide
        val isShort = h < SHORT_MAX_EXCLUSIVE
        val isExpandedHeight = h >= EXPANDED_HEIGHT_MIN_INCLUSIVE

        val tier = when {
            isNarrow && isShort -> WidgetLayoutTier.TINY_SQUARE
            !isNarrow && isShort -> WidgetLayoutTier.WIDE_STRIP
            isNarrow && !isShort -> WidgetLayoutTier.TALL_COLUMN
            isExpandedHeight -> WidgetLayoutTier.LARGE_CARD
            isWide -> WidgetLayoutTier.STANDARD_CARD
            else -> WidgetLayoutTier.COMPACT_CARD
        }

        return WidgetSizeMode(
            widthDp = w,
            heightDp = h,
            tier = tier,
            isNarrow = isNarrow,
            isMediumWidth = isMediumWidth,
            isWide = isWide,
            isShort = isShort,
            isExpandedHeight = isExpandedHeight
        )
    }

    fun resolveAndClassify(
        minW: Int,
        maxW: Int,
        minH: Int,
        maxH: Int,
        isLandscape: Boolean,
        reportedSizes: List<Pair<Int, Int>> = emptyList()
    ): WidgetSizeMode {
        val (w, h) = resolveDimensions(minW, maxW, minH, maxH, isLandscape, reportedSizes)
        return classify(w, h)
    }
}
