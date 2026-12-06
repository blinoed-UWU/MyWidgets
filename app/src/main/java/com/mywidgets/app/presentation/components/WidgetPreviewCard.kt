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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.presentation.state.DashboardSnapshot

private val CardShape = RoundedCornerShape(18.dp)
private val ProgressShape = RoundedCornerShape(4.dp)
private val BlurBrush = Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x66DDE5F5)))
private val LightBgModifier = Modifier
    .background(Color.White, CardShape)
    .border(1.dp, Color(0x18000000), CardShape)
private val DarkBgModifier = Modifier
    .background(Color(0xFF101218), CardShape)
    .border(1.dp, Color(0x28FFFFFF), CardShape)
private val BlurBgModifier = Modifier
    .background(BlurBrush, CardShape)
    .border(1.dp, Color(0xAAFFFFFF), CardShape)

@Composable
fun WidgetThemePreviewCard(preset: WidgetPreset, snapshot: DashboardSnapshot) {
    val systemDark = isSystemInDarkTheme()
    val resolvedTheme = when (preset.baseTheme) {
        WidgetTheme.AUTO -> if (systemDark) WidgetTheme.DARK else WidgetTheme.LIGHT
        else -> preset.baseTheme
    }

    val customBg = parseComposeColor(preset.bgColorHex)
    val bgModifier = when {
        customBg != null -> Modifier
            .background(customBg, CardShape)
            .border(1.dp, Color(0x33FFFFFF), CardShape)
        resolvedTheme == WidgetTheme.LIGHT -> LightBgModifier
        resolvedTheme == WidgetTheme.DARK -> DarkBgModifier
        else -> BlurBgModifier
    }

    val primaryColor = parseComposeColor(preset.primaryTextColorHex)
        ?: if (resolvedTheme == WidgetTheme.DARK) Color(0xFFF9FAFB) else Color(0xFF111827)
    val secondaryColor = parseComposeColor(preset.secondaryTextColorHex)
        ?: if (resolvedTheme == WidgetTheme.DARK) Color(0xFF9CA3AF) else Color(0xFF4B5563)
    val accentColor = parseComposeColor(preset.accentColorHex)
        ?: if (resolvedTheme == WidgetTheme.DARK) Color(0xFF818CF8) else Color(0xFF4338CA)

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
                        Text("Осталось уроков: ${summary.remainingCount}", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(summary.currentOrNext?.subject ?: "Нет уроков", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                        val r = summary.currentOrNext?.room.orEmpty()
                        if (r.isNotBlank()) Text("каб. $r", fontSize = 11.sp, color = secondaryColor)
                    }
                    Text("${summary.currentOrNext?.let { "${it.startTime} – ${it.endTime}" } ?: "--:--"} · ${summary.statusText}", fontSize = 12.sp, color = secondaryColor)
                    summary.followingLesson?.let { next ->
                        Text("Далее: ${next.subject} (${next.startTime})", fontSize = 11.sp, color = secondaryColor)
                    }
                }
                WidgetKind.FOCUS_TASK -> {
                    Text("Главная задача", fontSize = 11.sp, color = secondaryColor)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${if (snapshot.focusTask.done) "●" else "○"}  ${snapshot.focusTask.title}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (snapshot.focusTask.done) secondaryColor else primaryColor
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
                    Text(snapshot.weekStrip, fontFamily = FontFamily.Monospace, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                }
                WidgetKind.YEAR_PROGRESS -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.yearLabel, fontSize = 11.sp, color = secondaryColor)
                        Text("Мес: ${snapshot.monthProgressPct}%", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Text("Год: ${(snapshot.yearProgressPct * 100).toInt()}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { snapshot.yearProgressPct }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(ProgressShape))
                }
                WidgetKind.DEVICE_STATS -> {
                    Text("Устройство", fontSize = 11.sp, color = secondaryColor)
                    Text("Заряд: ${snapshot.batteryPct}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Text("ОЗУ: ${snapshot.freeRamGb} ГБ · Диск: ${snapshot.freeDiskGb} ГБ", fontSize = 11.sp, color = accentColor)
                }
                WidgetKind.TODO_CHECKLIST -> {
                    Text("Чеклист дня", fontSize = 11.sp, color = secondaryColor)
                    snapshot.todos.forEach { t ->
                        Text("${if (t.done) "☑" else "☐"} ${t.text}", fontSize = 12.sp, color = if (t.done) secondaryColor else primaryColor)
                    }
                }
                WidgetKind.QUICK_COUNTER -> {
                    Text(snapshot.counterLabel, fontSize = 11.sp, color = secondaryColor)
                    Text("${snapshot.counterValue}   [−] [+]", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                }
                WidgetKind.QUOTE_CALM -> {
                    Text(snapshot.quote.second, fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    Text(snapshot.quote.first, fontSize = 13.sp, color = primaryColor, maxLines = 2)
                }
                WidgetKind.DAY_PROGRESS -> {
                    Text("День: ${(snapshot.dayProgressPct * 100).toInt()}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { snapshot.dayProgressPct }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(ProgressShape))
                }
                WidgetKind.HABIT_TRACKER -> {
                    Text("Привычка", fontSize = 11.sp, color = secondaryColor)
                    Text(snapshot.habit.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Text("Серия: ${snapshot.habit.streak} · [+1]", fontSize = 12.sp, color = accentColor)
                }
                WidgetKind.COUNTDOWN -> {
                    Text(snapshot.countdown.title, fontSize = 12.sp, color = secondaryColor)
                    Text(if (snapshot.countdownDays == 0L) "Сегодня!" else "${snapshot.countdownDays} дн.", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                }
                WidgetKind.FOCUS_TIMER -> {
                    val st = snapshot.timerState
                    Text("Фокус-таймер · Сессий: ${st.completedSessions}", fontSize = 11.sp, color = secondaryColor)
                    Text(String.format("%02d:%02d", st.remainingSeconds / 60, st.remainingSeconds % 60), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                }
                WidgetKind.QUICK_NOTE -> {
                    Text(snapshot.quickNote.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Text(snapshot.quickNote.body, fontSize = 12.sp, color = secondaryColor, maxLines = 2)
                }
                WidgetKind.CUSTOM_PYTHON -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.activeScript.lastTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                        Text(snapshot.activeScript.lastBadge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accentColor)
                    }
                    Text(snapshot.activeScript.lastBody, fontSize = 12.sp, color = secondaryColor, maxLines = 2)
                }
            }
            if (preset.customText.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(preset.customText, fontSize = 11.sp, color = accentColor)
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
