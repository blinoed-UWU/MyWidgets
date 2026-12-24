package com.mywidgets.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.remote.WeatherCodeMapper
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.presentation.state.DashboardSnapshot
import com.mywidgets.app.widgets.BreatheWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.GoalSavingsWidgetProvider
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class WidgetPreviewSize(val id: String, val label: String, val hint: String) {
    AUTO("auto", "Авто", "Карточка"),
    SIZE_1X1("1x1", "1×1", "Плитка 1×1"),
    SIZE_4X1("4x1", "4×1", "Полоса 4×1"),
    SIZE_1X2("1x2", "1×2", "Колонка 1×2"),
    SIZE_2X2("2x2", "2×2", "Квадрат 2×2"),
    SIZE_4X2("4x2", "4×2", "Карточка 4×2")
}

private val EXPLICIT_PREVIEW_SIZES = listOf(
    WidgetPreviewSize.SIZE_1X1,
    WidgetPreviewSize.SIZE_4X1,
    WidgetPreviewSize.SIZE_1X2,
    WidgetPreviewSize.SIZE_2X2,
    WidgetPreviewSize.SIZE_4X2
)

private val ALL_PREVIEW_SIZES = WidgetPreviewSize.entries

private val CardShape = RoundedCornerShape(20.dp)
private val TrayShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(10.dp)
private val MicroPillShape = RoundedCornerShape(7.dp)
private val ProgressShape = RoundedCornerShape(999.dp)

private val BlurLightBrush = Brush.linearGradient(listOf(Color(0xDAFFFFFF), Color(0xACE6ECF8), Color(0xCCF4F7FC)))
private val BlurDarkBrush = Brush.linearGradient(listOf(Color(0xDA141720), Color(0xB81C2130)))
private val LiquidLightBrush = Brush.linearGradient(listOf(Color(0xB8ECF4FF), Color(0x78FFFFFF), Color(0xA6DBEAFE)))
private val LiquidDarkBrush = Brush.linearGradient(listOf(Color(0xBA101624), Color(0x8A1B253A), Color(0xB00D1320)))
private val LiquidLightBorderBrush = Brush.linearGradient(listOf(Color(0xF5FFFFFF), Color(0x6693C5FD), Color(0xD8FFFFFF)))
private val LiquidDarkBorderBrush = Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x4060A5FA), Color(0x70FFFFFF)))
private val LiquidLightGleam = Brush.verticalGradient(listOf(Color(0x88FFFFFF), Color(0x00FFFFFF)))
private val LiquidDarkGleam = Brush.verticalGradient(listOf(Color(0x42FFFFFF), Color(0x00FFFFFF)))

private val LightBgModifier = Modifier
    .background(Color.White, CardShape)
    .border(1.dp, Color(0x1C000000), CardShape)

// Aligned with res/drawable/widget_bg_dark.xml (#16161A)
private val DarkBgModifier = Modifier
    .background(Color(0xFF16161A), CardShape)
    .border(1.dp, Color(0x28FFFFFF), CardShape)

// Aligned with res/drawable/widget_bg_oled.xml (#000000)
private val OledBgModifier = Modifier
    .background(Color.Black, CardShape)
    .border(0.85.dp, Color(0x26FFFFFF), CardShape)

private val PaperBrush = Brush.verticalGradient(listOf(Color(0xFFF8F4EB), Color(0xFFF2ECE0)))
private val NordBrush = Brush.linearGradient(listOf(Color(0xFF1E2638), Color(0xFF151C2B)))
private val EmeraldBrush = Brush.linearGradient(listOf(Color(0xFF0A2019), Color(0xFF06130F)))

private val MonoInkBgModifier = Modifier
    .background(Color.White, CardShape)
    .border(1.25.dp, Color(0xCC000000), CardShape)

private val PaperBgModifier = Modifier
    .background(PaperBrush, CardShape)
    .border(1.dp, Color(0x2678716C), CardShape)

private val NordBgModifier = Modifier
    .background(NordBrush, CardShape)
    .border(1.dp, Color(0x3088C0D0), CardShape)

private val EmeraldBgModifier = Modifier
    .background(EmeraldBrush, CardShape)
    .border(1.dp, Color(0x3334D399), CardShape)

private val BlurLightBgModifier = Modifier
    .background(BlurLightBrush, CardShape)
    .border(1.2.dp, Color(0xCCFFFFFF), CardShape)

private val BlurDarkBgModifier = Modifier
    .background(BlurDarkBrush, CardShape)
    .border(1.2.dp, Color(0x38FFFFFF), CardShape)

private val LiquidLightBgModifier = Modifier
    .background(LiquidLightBrush, CardShape)
    .border(1.4.dp, LiquidLightBorderBrush, CardShape)

private val LiquidDarkBgModifier = Modifier
    .background(LiquidDarkBrush, CardShape)
    .border(1.3.dp, LiquidDarkBorderBrush, CardShape)

private val PhotoScrimDark = Color(0x66000000)
private val PhotoScrimLight = Color(0x52FFFFFF)
private val CustomLightBorder = Color(0x26000000)
private val CustomDarkBorder = Color(0x33FFFFFF)

@Composable
fun WidgetSizePreviewSelector(
    selected: WidgetPreviewSize,
    onSelect: (WidgetPreviewSize) -> Unit,
    includeAuto: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sizes = if (includeAuto) ALL_PREVIEW_SIZES else EXPLICIT_PREVIEW_SIZES
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(sizes, key = { it.id }) { size ->
            FilterChip(
                selected = selected == size,
                onClick = { onSelect(size) },
                label = {
                    Text(
                        text = size.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected == size) FontWeight.SemiBold else FontWeight.Normal,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                    )
                }
            )
        }
    }
}

@Composable
fun WidgetThemePreviewCard(
    preset: WidgetPreset,
    snapshot: DashboardSnapshot,
    previewSize: WidgetPreviewSize = WidgetPreviewSize.AUTO
) {
    val colors = MaterialTheme.colorScheme
    if (previewSize == WidgetPreviewSize.AUTO) {
        WidgetSurfaceTile(
            preset = preset,
            snapshot = snapshot,
            previewSize = WidgetPreviewSize.AUTO,
            modifier = Modifier.fillMaxWidth()
        )
        return
    }

    // Visual preview stage that faithfully showcases 1x1 / 4x1 / 1x2 / 2x2 / 4x2 proportions
    Surface(
        shape = TrayShape,
        color = colors.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {

        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = previewSize.hint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = when (previewSize) {
                        WidgetPreviewSize.SIZE_1X1 -> "компактный"
                        WidgetPreviewSize.SIZE_4X1 -> "1 строка · все данные"
                        WidgetPreviewSize.SIZE_1X2 -> "1 колонка · стек"
                        WidgetPreviewSize.SIZE_2X2 -> "квадрат"
                        WidgetPreviewSize.SIZE_4X2 -> "полный вид"
                        WidgetPreviewSize.AUTO -> ""
                    },
                    fontSize = 10.sp,
                    color = colors.primary
                )
            }

            val tileModifier = when (previewSize) {
                WidgetPreviewSize.SIZE_1X1 -> Modifier.width(108.dp).heightIn(min = 104.dp)
                WidgetPreviewSize.SIZE_4X1 -> Modifier.fillMaxWidth().heightIn(min = 72.dp)
                WidgetPreviewSize.SIZE_1X2 -> Modifier.width(116.dp).heightIn(min = 166.dp)
                WidgetPreviewSize.SIZE_2X2 -> Modifier.width(178.dp).heightIn(min = 148.dp)
                WidgetPreviewSize.SIZE_4X2 -> Modifier.fillMaxWidth().heightIn(min = 144.dp)
                WidgetPreviewSize.AUTO -> Modifier.fillMaxWidth()
            }

            WidgetSurfaceTile(
                preset = preset,
                snapshot = snapshot,
                previewSize = previewSize,
                modifier = tileModifier
            )
        }
    }
}

@Composable
private fun WidgetSurfaceTile(
    preset: WidgetPreset,
    snapshot: DashboardSnapshot,
    previewSize: WidgetPreviewSize,
    modifier: Modifier
) {
    val systemDark = isSystemInDarkTheme()
    val resolvedTheme = when (preset.baseTheme) {
        WidgetTheme.AUTO -> if (systemDark) WidgetTheme.DARK else WidgetTheme.LIGHT
        else -> preset.baseTheme
    }
    val customBg = remember(preset.bgColorHex) { parseComposeColor(preset.bgColorHex) }
    val photoBitmap = rememberPresetImageBitmap(preset.imagePath)

    val cornerShape = remember(snapshot.cornerStyle) { RoundedCornerShape(snapshot.cornerStyle.radiusDp.dp) }

    val useDarkPalette = when {
        customBg != null -> customBg.luminance() < 0.5f
        resolvedTheme == WidgetTheme.DARK || resolvedTheme == WidgetTheme.OLED ||
            resolvedTheme == WidgetTheme.NORD || resolvedTheme == WidgetTheme.EMERALD -> true
        (resolvedTheme == WidgetTheme.BLUR || resolvedTheme == WidgetTheme.LIQUID_GLASS) && systemDark -> true
        else -> false
    }

    val adaptiveBorderColor = when {
        photoBitmap != null -> if (useDarkPalette) CustomDarkBorder else CustomLightBorder
        customBg != null -> if (customBg.luminance() > 0.5f) CustomLightBorder else CustomDarkBorder
        else -> null
    }

    val bgModifier = when {
        photoBitmap != null -> Modifier.border(1.dp, adaptiveBorderColor ?: CustomDarkBorder, cornerShape)
        customBg != null -> Modifier
            .background(customBg, cornerShape)
            .border(1.dp, adaptiveBorderColor ?: CustomDarkBorder, cornerShape)
        resolvedTheme == WidgetTheme.LIGHT -> Modifier.background(Color.White, cornerShape).border(1.dp, Color(0x1C000000), cornerShape)
        resolvedTheme == WidgetTheme.DARK -> Modifier.background(Color(0xFF16161A), cornerShape).border(1.dp, Color(0x26FFFFFF), cornerShape)
        resolvedTheme == WidgetTheme.OLED -> Modifier.background(Color.Black, cornerShape).border(0.85.dp, Color(0x26FFFFFF), cornerShape)
        resolvedTheme == WidgetTheme.MONO_INK -> Modifier.background(Color.White, cornerShape).border(1.25.dp, Color(0xCC000000), cornerShape)
        resolvedTheme == WidgetTheme.PAPER -> Modifier.background(PaperBrush, cornerShape).border(1.dp, Color(0x2678716C), cornerShape)
        resolvedTheme == WidgetTheme.NORD -> Modifier.background(NordBrush, cornerShape).border(1.dp, Color(0x3088C0D0), cornerShape)
        resolvedTheme == WidgetTheme.EMERALD -> Modifier.background(EmeraldBrush, cornerShape).border(1.dp, Color(0x3334D399), cornerShape)
        resolvedTheme == WidgetTheme.LIQUID_GLASS -> if (systemDark) {
            Modifier.background(LiquidDarkBrush, cornerShape).border(1.3.dp, LiquidDarkBorderBrush, cornerShape)
        } else {
            Modifier.background(LiquidLightBrush, cornerShape).border(1.4.dp, LiquidLightBorderBrush, cornerShape)
        }
        systemDark -> Modifier.background(BlurDarkBrush, cornerShape).border(1.2.dp, Color(0x38FFFFFF), cornerShape)
        else -> Modifier.background(BlurLightBrush, cornerShape).border(1.2.dp, Color(0xCCFFFFFF), cornerShape)
    }

    val isOled = resolvedTheme == WidgetTheme.OLED && customBg == null && photoBitmap == null
    val isLiquidGlass = resolvedTheme == WidgetTheme.LIQUID_GLASS && customBg == null && photoBitmap == null
    val isMonoInk = resolvedTheme == WidgetTheme.MONO_INK && customBg == null && photoBitmap == null
    val isPaper = resolvedTheme == WidgetTheme.PAPER && customBg == null && photoBitmap == null
    val isNord = resolvedTheme == WidgetTheme.NORD && customBg == null && photoBitmap == null
    val isEmerald = resolvedTheme == WidgetTheme.EMERALD && customBg == null && photoBitmap == null

    val primaryColor = remember(preset.primaryTextColorHex, useDarkPalette, isOled, isMonoInk, isPaper, isNord, isEmerald) {
        parseComposeColor(preset.primaryTextColorHex)
            ?: when {
                isOled -> Color.White
                isMonoInk -> Color.Black
                isPaper -> Color(0xFF292524)
                isNord -> Color(0xFFECEFF4)
                isEmerald -> Color(0xFFECFDF5)
                useDarkPalette -> Color(0xFFF9FAFB)
                else -> Color(0xFF111827)
            }
    }
    val secondaryColor = remember(preset.secondaryTextColorHex, useDarkPalette, isOled, isLiquidGlass, isMonoInk, isPaper, isNord, isEmerald) {
        parseComposeColor(preset.secondaryTextColorHex)
            ?: when {
                isOled -> Color(0xFFB0B0B6)
                isMonoInk -> Color(0xFF3F3F46)
                isPaper -> Color(0xFF78716C)
                isNord -> Color(0xFFA5B4C7)
                isEmerald -> Color(0xFF86B8A7)
                isLiquidGlass && useDarkPalette -> Color(0xFFD1D9E6)
                isLiquidGlass -> Color(0xFF28344A)
                useDarkPalette -> Color(0xFF9CA3AF)
                else -> Color(0xFF4B5563)
            }
    }
    val accentColor = remember(preset.accentColorHex, useDarkPalette, isOled, isLiquidGlass, isMonoInk, isPaper, isNord, isEmerald) {
        parseComposeColor(preset.accentColorHex)
            ?: when {
                isOled -> Color.White
                isMonoInk -> Color.Black
                isPaper -> Color(0xFFB45309)
                isNord -> Color(0xFF88C0D0)
                isEmerald -> Color(0xFF34D399)
                isLiquidGlass && useDarkPalette -> Color(0xFF5AC8FA)
                isLiquidGlass -> Color(0xFF0066CC)
                useDarkPalette -> Color(0xFF818CF8)
                else -> Color(0xFF3B5BDB)
            }
    }

    val padH = when (previewSize) {
        WidgetPreviewSize.SIZE_1X1, WidgetPreviewSize.SIZE_1X2 -> 9.dp
        WidgetPreviewSize.SIZE_4X1 -> 12.dp
        else -> 14.dp
    }
    val padV = when (previewSize) {
        WidgetPreviewSize.SIZE_1X1, WidgetPreviewSize.SIZE_4X1 -> 8.dp
        else -> 12.dp
    }

    Box(
        modifier = modifier
            .clip(cornerShape)
            .then(bgModifier)
    ) {
        if (photoBitmap != null) {
            Image(
                bitmap = photoBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            val scrim = customBg?.copy(alpha = 0.45f)
                ?: if (useDarkPalette) PhotoScrimDark else PhotoScrimLight
            Box(modifier = Modifier.matchParentSize().background(scrim))
        }

        if (isLiquidGlass) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(if (systemDark) LiquidDarkGleam else LiquidLightGleam)
            )
        }


        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = padH, vertical = padV),
            verticalArrangement = Arrangement.spacedBy(if (previewSize == WidgetPreviewSize.SIZE_4X1) 3.dp else 4.dp)
        ) {
            WidgetPreviewBody(
                kind = preset.kind,
                snapshot = snapshot,
                previewSize = previewSize,
                primaryColor = primaryColor,
                secondaryColor = secondaryColor,
                accentColor = accentColor
            )

            val showCustomOverlay = preset.customText.isNotBlank() &&
                previewSize != WidgetPreviewSize.SIZE_1X1 &&
                previewSize != WidgetPreviewSize.SIZE_4X1 &&
                previewSize != WidgetPreviewSize.SIZE_1X2
            if (showCustomOverlay) {
                Text(
                    text = preset.customText,
                    fontSize = 10.sp,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AccentPill(
    text: String,
    accentColor: Color,
    compact: Boolean = false
) {
    Box(
        modifier = Modifier
            .clip(if (compact) MicroPillShape else PillShape)
            .background(accentColor.copy(alpha = 0.16f))
            .padding(horizontal = if (compact) 5.dp else 7.dp, vertical = if (compact) 1.dp else 2.dp)
    ) {
        Text(
            text = text,
            fontSize = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            color = accentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
        )
    }
}

@Composable
private fun WidgetPreviewBody(
    kind: WidgetKind,
    snapshot: DashboardSnapshot,
    previewSize: WidgetPreviewSize,
    primaryColor: Color,
    secondaryColor: Color,
    accentColor: Color
) {
    val is1x1 = previewSize == WidgetPreviewSize.SIZE_1X1
    val is4x1 = previewSize == WidgetPreviewSize.SIZE_4X1
    val is1x2 = previewSize == WidgetPreviewSize.SIZE_1X2
    val is2x2 = previewSize == WidgetPreviewSize.SIZE_2X2
    val tnum = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")

    when (kind) {
        WidgetKind.SMART_BRIEF -> {
            val summary = snapshot.nextLesson
            val lesson = summary.currentOrNext
            val w = snapshot.weather
            val (sym, _) = WeatherCodeMapper.describe(w.weatherCode)
            val hasWeather = w.updatedAtEpochMs > 0L
            val weatherPill = if (hasWeather) "${WeatherCodeMapper.formatTemperature(w.temperatureC, snapshot.useFahrenheit)} $sym" else sym
            val weatherMicro = if (hasWeather) WeatherCodeMapper.formatTemperature(w.temperatureC, snapshot.useFahrenheit) else sym
            val roomShort = lesson?.room?.takeIf { it.isNotBlank() }
            val metaText = if (snapshot.openTodosCount > 0) "${snapshot.openTodosCount} зад. · ${snapshot.batteryPct}%" else "✓ · ${snapshot.batteryPct}%"

            when {
                is1x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(snapshot.briefDateShort, fontSize = 9.sp, color = secondaryColor, maxLines = 1)
                        AccentPill(weatherMicro, accentColor, compact = true)
                    }
                    Text(lesson?.subject ?: "Свободно", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (lesson != null) "${lesson.startTime} · ${summary.shortStatusText}" else metaText,
                        fontSize = 9.sp,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tnum
                    )
                }
                is4x1 -> {
                    val topLine = if (lesson != null) {
                        val r = if (roomShort != null) " ($roomShort)" else ""
                        "${snapshot.briefDateFull} · ${lesson.subject}$r"
                    } else {
                        "${snapshot.briefDateFull} · Свободный день"
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(topLine, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        AccentPill(weatherPill, accentColor, compact = true)
                    }
                    if (summary.isCurrent) {
                        LinearProgressIndicator(
                            progress = { snapshot.activeLessonProgress },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (lesson != null) "${lesson.startTime}–${lesson.endTime} · ${summary.statusText}" else summary.statusText,
                            fontSize = 11.sp,
                            color = secondaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = tnum,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(metaText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = accentColor, style = tnum)
                    }
                }
                is1x2 -> {
                    Text("${snapshot.briefDateShort} · $weatherMicro", fontSize = 10.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(lesson?.subject ?: "Свободно", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (summary.isCurrent) {
                        LinearProgressIndicator(
                            progress = { snapshot.activeLessonProgress },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                    if (lesson != null) {
                        val roomPart = if (roomShort != null) " · каб. $roomShort" else ""
                        Text("${lesson.startTime}–${lesson.endTime}\n${summary.shortStatusText}$roomPart", fontSize = 10.sp, lineHeight = 13.sp, color = secondaryColor, style = tnum)
                    }
                    Text(metaText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = accentColor, style = tnum)
                }
                else -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(snapshot.briefDateFull, fontSize = 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                        AccentPill(weatherPill, accentColor, compact = is2x2)
                    }
                    val titleStr = if (lesson != null) {
                        if (roomShort != null && !is2x2) "${lesson.subject} · каб. $roomShort" else lesson.subject
                    } else {
                        "Свободный день"
                    }
                    Text(titleStr, fontSize = if (is2x2) 15.sp else 17.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (summary.isCurrent) {
                        LinearProgressIndicator(
                            progress = { snapshot.activeLessonProgress },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val secStr = if (lesson != null) {
                            if (is2x2) "${lesson.startTime} · ${summary.shortStatusText}${if (roomShort != null) " · $roomShort" else ""}"
                            else "${lesson.startTime}–${lesson.endTime} · ${summary.statusText}"
                        } else {
                            summary.statusText
                        }
                        Text(secStr, fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, style = tnum, modifier = Modifier.weight(1f))
                        if (!is2x2) {
                            Spacer(Modifier.width(6.dp))
                            Text(metaText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = accentColor, style = tnum)
                        }
                    }
                    if (is2x2) {
                        Text(metaText, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = accentColor, style = tnum)
                    }
                }
            }
        }

        WidgetKind.NEXT_LESSON -> {
            val summary = snapshot.nextLesson
            val subject = summary.currentOrNext?.subject ?: "Нет уроков"
            val room = summary.currentOrNext?.room.orEmpty()
            val timeRange = summary.currentOrNext?.let { "${it.startTime}–${it.endTime}" } ?: "--:--"
            val shortTime = summary.currentOrNext?.startTime ?: "--:--"

            when {
                is1x1 -> {
                    AccentPill("${summary.remainingCount} ур.", accentColor, compact = true)
                    Text(subject, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (room.isNotBlank()) "$shortTime · ${summary.shortStatusText} · $room" else "$shortTime · ${summary.shortStatusText}",
                        fontSize = 10.sp,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tnum
                    )
                }
                is4x1 -> {
                    // Wide 1-row strip: preserves Subject + Room + Remaining pill on Row 1, Time + Countdown Status on Row 2
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            subject,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (room.isNotBlank()) {
                            Text("каб. $room", fontSize = 11.sp, color = secondaryColor, maxLines = 1)
                        }
                        AccentPill("${summary.remainingCount} ур.", accentColor, compact = true)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$timeRange · ${summary.statusText}", fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, style = tnum, modifier = Modifier.weight(1f))
                    }
                    if (summary.isCurrent) {
                        LinearProgressIndicator(
                            progress = { snapshot.activeLessonProgress.coerceIn(0f, 1f) },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                }
                is1x2 -> {
                    // Tall 1-col column: stacks Badge -> Subject -> Room -> Time -> Status -> Progress
                    AccentPill("${summary.remainingCount} ур.", accentColor, compact = true)
                    Text(subject, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (room.isNotBlank()) {
                        Text("каб. $room", fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Medium)
                    }
                    Text(timeRange, fontSize = 11.sp, color = secondaryColor, maxLines = 1, style = tnum)
                    Text(summary.statusText, fontSize = 10.sp, color = secondaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (summary.isCurrent) {
                        LinearProgressIndicator(
                            progress = { snapshot.activeLessonProgress.coerceIn(0f, 1f) },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                }
                else -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (summary.isCurrent) "Сейчас идёт" else "Следующий урок", fontSize = 11.sp, color = secondaryColor)
                        AccentPill("Ост: ${summary.remainingCount}", accentColor, compact = is2x2)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(subject, fontSize = if (is2x2) 15.sp else 17.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (room.isNotBlank()) {
                            Spacer(Modifier.width(6.dp))
                            Text("каб. $room", fontSize = 11.sp, color = secondaryColor)
                        }
                    }
                    Text("$timeRange · ${summary.statusText}", fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, style = tnum)
                    if (summary.isCurrent) {
                        LinearProgressIndicator(
                            progress = { snapshot.activeLessonProgress.coerceIn(0f, 1f) },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                    summary.followingLesson?.let { next ->
                        Text("Далее: ${next.subject} (${next.startTime})", fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, style = tnum)
                    }
                }
            }
        }

        WidgetKind.DAILY_SCHEDULE -> {
            val sched = snapshot.daySchedule
            val maxRows = when {
                is1x1 || is4x1 -> 2
                is1x2 || is2x2 -> 3
                else -> 4
            }
            if (!is1x1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(sched.dayLabel, fontSize = if (is1x2) 10.sp else 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    AccentPill("${sched.lessons.size} ур.", accentColor, compact = true)
                }
            }
            if (sched.lessons.isEmpty()) {
                Text("Уроков нет", fontSize = 11.sp, color = secondaryColor)
            } else {
                sched.lessons.take(maxRows).forEach { l ->
                    val isActive = l.id == sched.activeLessonId
                    val roomStr = if (!is1x1 && !is1x2 && l.room.isNotBlank()) " · ${l.room}" else ""
                    val prefix = if (isActive) "▸ " else ""
                    val line = if (is1x1 || is1x2) "$prefix${l.startTime} ${l.subject}" else "$prefix${l.startTime} ${l.subject}$roomStr"
                    Text(
                        text = line,
                        fontSize = if (is1x1 || is1x2) 10.sp else 12.sp,
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isActive) accentColor else primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tnum
                    )
                }
            }
        }

        WidgetKind.WEATHER_MINIMAL -> {
            val w = snapshot.weather
            val (sym, cond) = WeatherCodeMapper.describe(w.weatherCode)
            val tempStr = if (w.updatedAtEpochMs > 0L) "${WeatherCodeMapper.formatTemperature(w.temperatureC, snapshot.useFahrenheit)} $sym" else "—° $sym"
            val detailStr = if (w.updatedAtEpochMs > 0L) {
                "$cond · Ощущ. ${WeatherCodeMapper.formatTemperature(w.feelsLikeC, snapshot.useFahrenheit)} · ${w.windSpeedMs.roundToInt()} м/с"
            } else {
                "Нажмите «Город» для обновления"
            }

            when {
                is1x1 -> {
                    Text(w.city, fontSize = 10.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(tempStr, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text(cond, fontSize = 10.sp, color = accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                is4x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${w.city}  $tempStr", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                        Text("↻", fontSize = 13.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Text(detailStr, fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                is1x2 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(w.city, fontSize = 10.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                        Text("↻", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Text(tempStr, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text(detailStr, fontSize = 10.sp, color = secondaryColor, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
                else -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(w.city, fontSize = 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                        Text("↻", fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Text(tempStr, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text(detailStr, fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        WidgetKind.MONTH_DOT_MATRIX -> {
            when {
                is1x1 -> {
                    Text(snapshot.monthShortTitle, fontSize = 10.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(snapshot.monthMicroMatrix, fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 12.sp, color = primaryColor)
                    Text("ост. ${snapshot.monthDaysLeft} дн.", fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Bold)
                }
                is4x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(snapshot.monthTitle, fontSize = 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                        AccentPill("ост. ${snapshot.monthDaysLeft} дн.", accentColor, compact = true)
                    }
                    Text(snapshot.monthCompactMatrix, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = primaryColor, maxLines = 1)
                }
                is1x2 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.monthShortTitle, fontSize = 10.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                        Text("${snapshot.monthDaysLeft}д", fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Text(snapshot.monthNarrowMatrix, fontFamily = FontFamily.Monospace, fontSize = 9.sp, lineHeight = 11.sp, color = primaryColor)
                }
                else -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.monthTitle, fontSize = 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
                        Text("ост. ${snapshot.monthDaysLeft} дн.", fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        snapshot.monthMatrix,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = primaryColor
                    )
                }
            }
        }

        WidgetKind.QUICK_LAUNCH -> {
            val apps = snapshot.quickLaunchShortcuts
            when {
                is1x1 -> {
                    val first = apps.firstOrNull()?.label ?: "MyWidgets"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(PillShape)
                            .background(accentColor.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(first, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                is1x2 -> {

        Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                        apps.take(4).forEach { s ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(PillShape)
                                    .background(accentColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(s.label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                else -> {
                    if (!is4x1) {
                        Text("Быстрый запуск", fontSize = 10.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        apps.take(if (is2x2) 2 else 4).forEach { s ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(PillShape)
                                    .background(accentColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(s.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        WidgetKind.FOCUS_TASK -> {
            if (!is1x1 && !is4x1) {
                Text("Главная задача", fontSize = 11.sp, color = secondaryColor)
            }
            Text(
                text = "${if (snapshot.focusTask.done) "●" else "○"}  ${snapshot.focusTask.title}",
                fontSize = when {
                    is1x1 -> 12.sp
                    is1x2 -> 13.sp
                    else -> 15.sp
                },
                fontWeight = FontWeight.Bold,
                color = if (snapshot.focusTask.done) secondaryColor else primaryColor,
                maxLines = if (is1x2) 4 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        WidgetKind.ASCII_SHAPE -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (!is1x1) {
                    Text(snapshot.asciiShape.label, fontSize = 10.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                AccentPill(if (snapshot.asciiShape == AsciiShape.DICE) "Бросить" else "3D", accentColor, compact = true)
            }
            Text(
                snapshot.previewAscii,
                fontFamily = FontFamily.Monospace,
                fontSize = if (is1x1 || is4x1 || is1x2) 7.sp else 9.sp,
                lineHeight = if (is1x1 || is4x1 || is1x2) 8.sp else 10.sp,
                maxLines = if (is4x1) 4 else 7,
                color = primaryColor
            )
        }

        WidgetKind.CLOCK -> {
            when {
                is1x1 -> {
                    Text(snapshot.clockTime, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text(snapshot.clockDate, fontSize = 10.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                is4x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Text(snapshot.clockTime, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                        Text(snapshot.clockDate, fontSize = 12.sp, color = secondaryColor, maxLines = 1)
                    }
                }
                else -> {
                    Text(snapshot.clockTime, fontSize = if (is1x2) 22.sp else 28.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text(snapshot.clockDate, fontSize = 12.sp, color = secondaryColor, maxLines = if (is1x2) 2 else 1)
                }
            }
        }

        WidgetKind.WEEK_STRIP -> {
            when {
                is1x1 -> {
                    Text(snapshot.weekTitle, fontSize = 10.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(snapshot.clockDate, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 2)
                }
                is1x2 -> {
                    Text(snapshot.weekTitle, fontSize = 10.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        snapshot.weekStripVertical,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }
                else -> {
                    if (!is4x1) {
                        Text(snapshot.weekTitle, fontSize = 11.sp, color = secondaryColor)
                    }
                    Text(
                        snapshot.weekStrip,
                        fontFamily = FontFamily.Monospace,
                        fontSize = if (is2x2) 10.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        WidgetKind.YEAR_PROGRESS -> {
            val yearPct = (snapshot.yearProgressPct * 100).toInt()
            if (is4x1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${snapshot.yearLabel} · Год $yearPct%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    AccentPill("Мес: ${snapshot.monthProgressPct}%", accentColor, compact = true)
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(snapshot.yearLabel, fontSize = 11.sp, color = secondaryColor, style = tnum)
                    if (!is1x1) Text("Мес: ${snapshot.monthProgressPct}%", fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Bold, style = tnum)
                }
                Text(if (is1x1) "$yearPct%" else "Год: $yearPct%", fontSize = if (is1x1) 20.sp else 17.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
            }
            LinearProgressIndicator(
                progress = { snapshot.yearProgressPct },
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(ProgressShape)
            )
        }

        WidgetKind.DEVICE_STATS -> {
            when {
                is1x1 -> {
                    Text("Заряд", fontSize = 10.sp, color = secondaryColor)
                    Text("${snapshot.batteryPct}%", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text("${snapshot.freeRamGb}Г ОЗУ", fontSize = 10.sp, color = accentColor, style = tnum)
                }
                is4x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Заряд: ${snapshot.batteryPct}%", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                        AccentPill("ОЗУ ${snapshot.freeRamGb}Г", accentColor, compact = true)
                    }
                    Text("Свободно на диске: ${snapshot.freeDiskGb} ГБ", fontSize = 11.sp, color = secondaryColor, style = tnum)
                }
                is1x2 -> {
                    Text("Устройство", fontSize = 10.sp, color = secondaryColor)
                    Text("${snapshot.batteryPct}%", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text("ОЗУ: ${snapshot.freeRamGb} ГБ\nДиск: ${snapshot.freeDiskGb} ГБ", fontSize = 10.sp, lineHeight = 14.sp, color = accentColor, style = tnum)
                }
                else -> {
                    Text("Устройство", fontSize = 11.sp, color = secondaryColor)
                    Text("Заряд: ${snapshot.batteryPct}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text("ОЗУ: ${snapshot.freeRamGb} ГБ · Диск: ${snapshot.freeDiskGb} ГБ", fontSize = 11.sp, color = accentColor, style = tnum)
                }
            }
        }

        WidgetKind.TODO_CHECKLIST -> {
            if (!is1x1 && !is4x1) {
                Text("Чеклист дня", fontSize = 11.sp, color = secondaryColor)
            }
            if (snapshot.todos.isEmpty()) {
                Text("Список пуст", fontSize = 11.sp, color = secondaryColor)
            } else {
                val limit = when {
                    is1x1 || is4x1 -> 2
                    previewSize == WidgetPreviewSize.SIZE_4X2 -> 4
                    else -> 3
                }
                snapshot.todos.take(limit).forEach { t ->
                    Text(
                        "${if (t.done) "☑" else "☐"} ${t.text}",
                        fontSize = if (is1x1 || is1x2) 10.sp else 12.sp,
                        color = if (t.done) secondaryColor else primaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        WidgetKind.QUICK_COUNTER -> {
            when {
                is1x1 -> {
                    Text("${snapshot.counterValue}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    Text("[−]  [+]", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = accentColor)
                }
                is4x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {

        Column(modifier = Modifier.weight(1f)) {
                            Text(snapshot.counterLabel, fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${snapshot.counterValue}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                        }
                        AccentPill("[−]  [+]  Сброс", accentColor)
                    }
                }
                else -> {
                    Text(snapshot.counterLabel, fontSize = 11.sp, color = secondaryColor, maxLines = if (is1x2) 2 else 1)
                    Text("${snapshot.counterValue}   [−] [+]", fontSize = if (is1x2) 15.sp else 18.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                }
            }
        }

        WidgetKind.QUOTE_CALM -> {
            if (!is1x1) {
                AccentPill(snapshot.quote.second, accentColor, compact = true)
            }
            Text(
                snapshot.quote.first,
                fontSize = if (is1x1 || is1x2) 11.sp else 13.sp,
                color = primaryColor,
                maxLines = if (is1x2) 5 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        WidgetKind.DAY_PROGRESS -> {
            val pct = (snapshot.dayProgressPct * 100).toInt()
            if (is4x1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${snapshot.clockDate} · День $pct%", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, style = tnum, modifier = Modifier.weight(1f))
                    AccentPill("${snapshot.batteryPct}%", accentColor, compact = true)
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (is1x1) "$pct%" else "День: $pct%", fontSize = if (is1x1) 20.sp else 17.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    AccentPill("${snapshot.batteryPct}%", accentColor, compact = true)
                }
            }
            LinearProgressIndicator(
                progress = { snapshot.dayProgressPct },
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(ProgressShape)
            )
        }

        WidgetKind.HABIT_TRACKER -> {
            val statusStr = if (snapshot.habitDoneToday) "✓ Серия: ${snapshot.habit.streak}" else "Серия: ${snapshot.habit.streak}"
            when {
                is1x1 -> {
                    Text(snapshot.habit.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    AccentPill(if (snapshot.habitDoneToday) "✓ ${snapshot.habit.streak}" else "+1 · ${snapshot.habit.streak}", accentColor, compact = true)
                }
                is4x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {

        Column(modifier = Modifier.weight(1f)) {
                            Text(snapshot.habit.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(statusStr, fontSize = 11.sp, color = secondaryColor)
                        }
                        AccentPill(if (snapshot.habitDoneToday) "✓  →" else "+1  →", accentColor)
                    }
                }
                else -> {
                    Text("Привычка", fontSize = 11.sp, color = secondaryColor)
                    Text(snapshot.habit.name, fontSize = if (is1x2) 13.sp else 16.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = if (is1x2) 3 else 1, overflow = TextOverflow.Ellipsis)
                    Text(statusStr, fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        WidgetKind.COUNTDOWN -> {
            val daysLabel = CountdownWidgetProvider.formatDaysLabel(snapshot.countdownDeltaDays)
            if (is4x1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {

        Column(modifier = Modifier.weight(1f)) {
                        Text(snapshot.countdown.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(snapshot.countdown.targetDateIso, fontSize = 10.sp, color = secondaryColor, style = tnum)
                    }
                    Text(daysLabel, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = accentColor, style = tnum)
                }
            } else {
                Text(snapshot.countdown.title, fontSize = if (is1x1) 10.sp else 12.sp, color = secondaryColor, maxLines = if (is1x2) 2 else 1, overflow = TextOverflow.Ellipsis)
                Text(daysLabel, fontSize = if (is1x1 || is1x2) 16.sp else 20.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                if (!is1x1) {
                    Text(snapshot.countdown.targetDateIso, fontSize = 10.sp, color = accentColor, style = tnum)
                }
            }
        }

        WidgetKind.FOCUS_TIMER -> {
            val st = snapshot.timerState
            val rem = st.computeRemainingSeconds()
            val formatted = String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60)
            val actionLabel = if (st.isRunning) "Пауза" else "Старт"
            val timerProgress = (st.progressPercent() / 100f).coerceIn(0f, 1f)
            when {
                is1x1 -> {
                    Text(formatted, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    AccentPill(if (st.isRunning) "⏸" else "▶", accentColor, compact = true)
                }
                is4x1 -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(formatted, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                        AccentPill("$actionLabel · Сброс · ${st.durationSeconds / 60}м", accentColor)
                    }
                    if (timerProgress > 0f) {
                        LinearProgressIndicator(
                            progress = { timerProgress },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                }
                else -> {
                    Text(
                        if (is1x2) "Фокус · ${st.durationSeconds / 60}м" else "Фокус-таймер · ${st.durationSeconds / 60}м · Сессий: ${st.completedSessions}",
                        fontSize = 10.sp,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(formatted, fontSize = if (is1x2) 20.sp else 22.sp, fontWeight = FontWeight.Bold, color = primaryColor, style = tnum)
                    if (timerProgress > 0f) {
                        LinearProgressIndicator(
                            progress = { timerProgress },
                            color = accentColor,
                            trackColor = accentColor.copy(alpha = 0.18f),
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(ProgressShape)
                        )
                    }
                    AccentPill("$actionLabel · Сброс", accentColor, compact = is1x2)
                }
            }
        }

        WidgetKind.QUICK_NOTE -> {
            Text(snapshot.quickNote.title, fontSize = if (is1x1) 12.sp else 14.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(snapshot.quickNote.body, fontSize = if (is1x1 || is1x2) 10.sp else 12.sp, color = secondaryColor, maxLines = if (is1x2) 5 else 2, overflow = TextOverflow.Ellipsis)
        }

        WidgetKind.CUSTOM_PYTHON -> {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(snapshot.activeScript.lastTitle, fontSize = if (is1x1 || is1x2) 12.sp else 15.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (snapshot.activeScript.lastBadge.isNotBlank()) {
                    Spacer(Modifier.width(4.dp))
                    AccentPill(snapshot.activeScript.lastBadge, accentColor, compact = true)
                }
            }
            Text(snapshot.activeScript.lastBody, fontSize = if (is1x1 || is1x2) 10.sp else 12.sp, color = secondaryColor, maxLines = if (is1x2) 4 else 2, overflow = TextOverflow.Ellipsis)
            if (!is1x1 && snapshot.activeScript.lastFooter.isNotBlank()) {
                Text(snapshot.activeScript.lastFooter, fontSize = 10.sp, color = accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        WidgetKind.WATER_TRACKER -> {
            val wt = snapshot.waterState
            val pct = ((wt.currentMl * 100.0) / wt.goalMl.coerceAtLeast(1)).toInt().coerceIn(0, 100)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (!is1x1) {
                    Text("Вода сегодня", fontSize = 10.5.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                }
                AccentPill("$pct%", accentColor, compact = is1x1)
            }
            Text(
                if (is1x1 || is1x2) "${wt.currentMl} мл" else "${wt.currentMl} / ${wt.goalMl} мл",
                fontSize = if (is1x1) 16.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                style = tnum
            )
            LinearProgressIndicator(
                progress = { (pct / 100f).coerceIn(0f, 1f) },
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(ProgressShape)
            )
            if (!is1x1) {
                AccentPill("−  +${wt.stepMl}${if (!is1x2) "  +500" else ""}", accentColor, compact = is1x2)
            }
        }

        WidgetKind.WORLD_CLOCK -> {
            val fmt = remember(snapshot.use12HourClock) {
                DateTimeFormatter.ofPattern(if (snapshot.use12HourClock) "hh:mm a" else "HH:mm")
            }
            val cities = snapshot.worldClockCities
            if (!is1x1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Мировое время", fontSize = 10.5.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                    AccentPill("↻", accentColor, compact = true)
                }
            }
            if (is4x1) {
                val line = cities.take(3).joinToString("  |  ") { c ->
                    val zt = runCatching { ZonedDateTime.now(ZoneId.of(c.zoneId)) }.getOrElse { ZonedDateTime.now() }
                    "${c.label} · ${zt.format(fmt)}"
                }
                Text(line, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, style = tnum)
            } else {
                val count = if (is1x1) 1 else 3
                cities.take(count).forEachIndexed { idx, c ->
                    val zt = runCatching { ZonedDateTime.now(ZoneId.of(c.zoneId)) }.getOrElse { ZonedDateTime.now() }
                    Text(
                        "${c.label} · ${zt.format(fmt)}",
                        fontSize = if (idx == 0) (if (is1x1) 13.sp else 14.sp) else 11.5.sp,
                        fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == 0) primaryColor else secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = tnum
                    )
                }
            }
        }

        WidgetKind.BREATHE_BOX -> {
            val b = snapshot.breatheState
            val phase = BreatheWidgetProvider.phaseLabel(b.phaseIndex)
            val dots = BreatheWidgetProvider.phaseDots(b.phaseIndex)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (!is1x1) {
                    Text("Дыхание 4-4-4", fontSize = 10.5.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                }
                AccentPill("Ц: ${b.cyclesToday}", accentColor, compact = is1x1)
            }
            Text(phase, fontSize = if (is1x1) 13.sp else 18.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1)
            Text(dots, fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.Bold)
            if (!is1x1) {
                AccentPill(if (b.active) "Пауза · Шаг →" else "Старт · Шаг →", accentColor, compact = is1x2)
            }
        }

        WidgetKind.MOOD_CHECKIN -> {
            val m = snapshot.todayMood
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (!is1x1) {
                    Text("Настроение", fontSize = 10.5.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                }
                AccentPill(m?.let { "${it.symbol} ${it.label}" } ?: "Отметь", accentColor, compact = is1x1)
            }
            Text(
                if (is1x1) "☀  ◔" else "☀     ◔     ☁     ⚡",
                fontSize = if (is1x1) 15.sp else 17.sp,
                color = primaryColor,
                maxLines = 1
            )
            if (!is1x1 && !is4x1) {
                Text(snapshot.moodWeekStrip, fontSize = 11.5.sp, color = secondaryColor, maxLines = 1)
            }
        }

        WidgetKind.GOAL_SAVINGS -> {
            val g = snapshot.goalSavings
            val pct = ((g.currentAmount * 100.0) / g.targetAmount.coerceAtLeast(1L)).toInt().coerceIn(0, 100)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (!is1x1) {
                    Text(g.title, fontSize = 10.5.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                AccentPill("$pct%", accentColor, compact = is1x1)
            }
            Text(
                if (is1x1 || is1x2) "${GoalSavingsWidgetProvider.formatAmount(g.currentAmount)} ${g.currency}"
                else "${GoalSavingsWidgetProvider.formatAmount(g.currentAmount)} / ${GoalSavingsWidgetProvider.formatAmount(g.targetAmount)} ${g.currency}",
                fontSize = if (is1x1) 13.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = tnum
            )
            LinearProgressIndicator(
                progress = { (pct / 100f).coerceIn(0f, 1f) },
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f),
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(ProgressShape)
            )
            if (!is1x1) {
                AccentPill("−${GoalSavingsWidgetProvider.formatAmount(g.stepAmount)}  +${GoalSavingsWidgetProvider.formatAmount(g.stepAmount)}", accentColor, compact = is1x2)
            }
        }

        WidgetKind.OWNER_CARD -> {
            val op = snapshot.ownerProfile
            if (!is1x1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Визитка", fontSize = 10.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                    if (op.handle.isNotBlank()) {
                        AccentPill(op.handle, accentColor, compact = true)
                    }
                }
            }
            Text(op.name, fontSize = if (is1x1) 14.sp else 18.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (op.bio.isNotBlank()) {
                Text(op.bio, fontSize = if (is1x1) 9.5.sp else 11.5.sp, color = secondaryColor, maxLines = if (is4x1) 1 else 2, overflow = TextOverflow.Ellipsis)
            }
            if (!is1x1 && op.contact.isNotBlank()) {
                Text(op.contact, fontSize = 10.5.sp, color = accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

fun parseComposeColor(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val trimmed = hex.trim()
    val norm = if (trimmed.startsWith("#")) trimmed else "#$trimmed"
    if (norm.length != 7 && norm.length != 9) return null
    return runCatching { Color(android.graphics.Color.parseColor(norm)) }.getOrNull()
}
