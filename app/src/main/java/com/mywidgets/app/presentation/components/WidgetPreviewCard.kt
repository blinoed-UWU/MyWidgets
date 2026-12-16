package com.mywidgets.app.presentation.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.mywidgets.app.widgets.CountdownWidgetProvider
import java.util.Locale
import kotlin.math.roundToInt

private val CardShape = RoundedCornerShape(18.dp)
private val PillShape = RoundedCornerShape(10.dp)
private val ProgressShape = RoundedCornerShape(4.dp)
private val BlurLightBrush = Brush.linearGradient(listOf(Color(0xAAFFFFFF), Color(0x77DDE5F5)))
private val BlurDarkBrush = Brush.linearGradient(listOf(Color(0xAA181C28), Color(0x88242C42)))
private val LightBgModifier = Modifier
    .background(Color.White, CardShape)
    .border(1.dp, Color(0x18000000), CardShape)
private val DarkBgModifier = Modifier
    .background(Color(0xFF101218), CardShape)
    .border(1.dp, Color(0x28FFFFFF), CardShape)
private val BlurLightBgModifier = Modifier
    .background(BlurLightBrush, CardShape)
    .border(1.dp, Color(0xAAFFFFFF), CardShape)
private val BlurDarkBgModifier = Modifier
    .background(BlurDarkBrush, CardShape)
    .border(1.dp, Color(0x44FFFFFF), CardShape)

@Composable
fun WidgetThemePreviewCard(preset: WidgetPreset, snapshot: DashboardSnapshot) {
    val systemDark = isSystemInDarkTheme()
    val resolvedTheme = when (preset.baseTheme) {
        WidgetTheme.AUTO -> if (systemDark) WidgetTheme.DARK else WidgetTheme.LIGHT
        else -> preset.baseTheme
    }
    val useDarkPalette = resolvedTheme == WidgetTheme.DARK || (resolvedTheme == WidgetTheme.BLUR && systemDark)

    val customBg = parseComposeColor(preset.bgColorHex)
    val bgModifier = when {
        customBg != null -> Modifier
            .background(customBg, CardShape)
            .border(1.dp, Color(0x33FFFFFF), CardShape)
        resolvedTheme == WidgetTheme.LIGHT -> LightBgModifier
        resolvedTheme == WidgetTheme.DARK -> DarkBgModifier
        systemDark -> BlurDarkBgModifier
        else -> BlurLightBgModifier
    }

    val primaryColor = parseComposeColor(preset.primaryTextColorHex)
        ?: if (useDarkPalette) Color(0xFFF9FAFB) else Color(0xFF111827)
    val secondaryColor = parseComposeColor(preset.secondaryTextColorHex)
        ?: if (useDarkPalette) Color(0xFF9CA3AF) else Color(0xFF4B5563)
    val accentColor = parseComposeColor(preset.accentColorHex)
        ?: if (useDarkPalette) Color(0xFF818CF8) else Color(0xFF4338CA)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .then(bgModifier)
            .padding(14.dp)
    ) {
        Column {
            when (preset.kind) {
                WidgetKind.NEXT_LESSON -> {
                    val summary = snapshot.nextLesson
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (summary.isCurrent) "Сейчас идёт" else "Следующий урок", fontSize = 11.sp, color = secondaryColor)
                        Text("Осталось: ${summary.remainingCount}", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(summary.currentOrNext?.subject ?: "Нет уроков", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        val r = summary.currentOrNext?.room.orEmpty()
                        if (r.isNotBlank()) Text("каб. $r", fontSize = 11.sp, color = secondaryColor)
                    }
                    Text("${summary.currentOrNext?.let { "${it.startTime} – ${it.endTime}" } ?: "--:--"} · ${summary.statusText}", fontSize = 12.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    summary.followingLesson?.let { next ->
                        Text("Далее: ${next.subject} (${next.startTime})", fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                WidgetKind.DAILY_SCHEDULE -> {
                    val sched = snapshot.daySchedule
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(sched.dayLabel, fontSize = 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                        Text("${sched.lessons.size} ур.", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    if (sched.lessons.isEmpty()) {
                        Text("Уроков нет", fontSize = 12.sp, color = secondaryColor)
                    } else {
                        sched.lessons.take(3).forEach { l ->
                            val isActive = l.id == sched.activeLessonId
                            val roomStr = if (l.room.isNotBlank()) " · ${l.room}" else ""
                            Text(
                                "${if (isActive) "▸ " else "  "}${l.startTime} ${l.subject}$roomStr",
                                fontSize = 12.sp,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isActive) accentColor else primaryColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                WidgetKind.WEATHER_MINIMAL -> {
                    val w = snapshot.weather
                    val (sym, cond) = WeatherCodeMapper.describe(w.weatherCode)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(w.city, fontSize = 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                        Text("↻", fontSize = 12.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    val tempStr = if (w.updatedAtEpochMs > 0L) "${WeatherCodeMapper.formatTemperature(w.temperatureC)} $sym" else "—° $sym"
                    Text(tempStr, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    val detailStr = if (w.updatedAtEpochMs > 0L) {
                        "$cond · Ощущ. ${WeatherCodeMapper.formatTemperature(w.feelsLikeC)} · ${w.windSpeedMs.roundToInt()} м/с"
                    } else {
                        "Нажмите «Город» для обновления"
                    }
                    Text(detailStr, fontSize = 11.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                WidgetKind.MONTH_DOT_MATRIX -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.monthTitle, fontSize = 11.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                        Text("ост. ${snapshot.monthDaysLeft} дн.", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        snapshot.monthMatrix,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = primaryColor
                    )
                }
                WidgetKind.QUICK_LAUNCH -> {
                    Text("Быстрый запуск", fontSize = 10.sp, color = secondaryColor, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        snapshot.quickLaunchShortcuts.take(4).forEach { s ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(PillShape)
                                    .background(accentColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(s.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                WidgetKind.FOCUS_TASK -> {
                    Text("Главная задача", fontSize = 11.sp, color = secondaryColor)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${if (snapshot.focusTask.done) "●" else "○"}  ${snapshot.focusTask.title}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (snapshot.focusTask.done) secondaryColor else primaryColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                WidgetKind.ASCII_SHAPE -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.asciiShape.label, fontSize = 11.sp, color = secondaryColor)
                        Text(if (snapshot.asciiShape == AsciiShape.DICE) "Бросить" else "3D", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        snapshot.previewAscii,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        color = primaryColor
                    )
                }
                WidgetKind.CLOCK -> {
                    Text(snapshot.clockTime, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Text(snapshot.clockDate, fontSize = 12.sp, color = secondaryColor)
                }
                WidgetKind.WEEK_STRIP -> {
                    Text(snapshot.weekTitle, fontSize = 11.sp, color = secondaryColor)
                    Spacer(Modifier.height(4.dp))
                    Text(snapshot.weekStrip, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                WidgetKind.YEAR_PROGRESS -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.yearLabel, fontSize = 11.sp, color = secondaryColor)
                        Text("Мес: ${snapshot.monthProgressPct}%", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Text("Год: ${(snapshot.yearProgressPct * 100).toInt()}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { snapshot.yearProgressPct }, color = accentColor, modifier = Modifier.fillMaxWidth().height(6.dp).clip(ProgressShape))
                }
                WidgetKind.DEVICE_STATS -> {
                    Text("Устройство", fontSize = 11.sp, color = secondaryColor)
                    Text("Заряд: ${snapshot.batteryPct}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Text("ОЗУ: ${snapshot.freeRamGb} ГБ · Диск: ${snapshot.freeDiskGb} ГБ", fontSize = 11.sp, color = accentColor)
                }
                WidgetKind.TODO_CHECKLIST -> {
                    Text("Чеклист дня", fontSize = 11.sp, color = secondaryColor)
                    if (snapshot.todos.isEmpty()) {
                        Text("Список пуст", fontSize = 12.sp, color = secondaryColor)
                    } else {
                        snapshot.todos.forEach { t ->
                            Text("${if (t.done) "☑" else "☐"} ${t.text}", fontSize = 12.sp, color = if (t.done) secondaryColor else primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                WidgetKind.QUICK_COUNTER -> {
                    Text(snapshot.counterLabel, fontSize = 11.sp, color = secondaryColor)
                    Text("${snapshot.counterValue}   [−] [+]", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                }
                WidgetKind.QUOTE_CALM -> {
                    Text(snapshot.quote.second, fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    Text(snapshot.quote.first, fontSize = 13.sp, color = primaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                WidgetKind.DAY_PROGRESS -> {
                    Text("День: ${(snapshot.dayProgressPct * 100).toInt()}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { snapshot.dayProgressPct }, color = accentColor, modifier = Modifier.fillMaxWidth().height(6.dp).clip(ProgressShape))
                }
                WidgetKind.HABIT_TRACKER -> {
                    Text("Привычка", fontSize = 11.sp, color = secondaryColor)
                    Text(snapshot.habit.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val prefix = if (snapshot.habitDoneToday) "✓ Выполнено · Серия:" else "Серия:"
                    Text("$prefix ${snapshot.habit.streak}", fontSize = 12.sp, color = accentColor)
                }
                WidgetKind.COUNTDOWN -> {
                    Text(snapshot.countdown.title, fontSize = 12.sp, color = secondaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(CountdownWidgetProvider.formatDaysLabel(snapshot.countdownDeltaDays), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                }
                WidgetKind.FOCUS_TIMER -> {
                    val st = snapshot.timerState
                    val rem = st.computeRemainingSeconds()
                    Text("Фокус-таймер · ${st.durationSeconds / 60}м · Сессий: ${st.completedSessions}", fontSize = 11.sp, color = secondaryColor)
                    Text(String.format(Locale.US, "%02d:%02d", rem / 60, rem % 60), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                }
                WidgetKind.QUICK_NOTE -> {
                    Text(snapshot.quickNote.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(snapshot.quickNote.body, fontSize = 12.sp, color = secondaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                WidgetKind.CUSTOM_PYTHON -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.activeScript.lastTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(snapshot.activeScript.lastBadge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accentColor)
                    }
                    Text(snapshot.activeScript.lastBody, fontSize = 12.sp, color = secondaryColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (preset.customText.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(preset.customText, fontSize = 11.sp, color = accentColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (!preset.imagePath.isNullOrBlank()) {
                Text("📷 Своё фото на фоне", fontSize = 10.sp, color = secondaryColor)
            }
        }
    }
}

private fun parseComposeColor(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val norm = if (hex.startsWith("#")) hex.trim() else "#${hex.trim()}"
    return runCatching { Color(android.graphics.Color.parseColor(norm)) }.getOrNull()
}
