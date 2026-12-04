package com.mywidgets.app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.remember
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
import com.mywidgets.app.domain.usecase.AsciiShapeRenderer
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.presentation.state.DashboardSnapshot
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

@Composable
fun WidgetThemePreviewCard(preset: WidgetPreset, snapshot: DashboardSnapshot) {
    val customBg = parseComposeColor(preset.bgColorHex)
    val bgModifier = when {
        customBg != null -> Modifier
            .background(customBg, RoundedCornerShape(18.dp))
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
        preset.baseTheme == WidgetTheme.LIGHT -> Modifier
            .background(Color.White, RoundedCornerShape(18.dp))
            .border(1.dp, Color(0x18000000), RoundedCornerShape(18.dp))
        preset.baseTheme == WidgetTheme.DARK -> Modifier
            .background(Color(0xFF101218), RoundedCornerShape(18.dp))
            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp))
        else -> Modifier
            .background(
                Brush.linearGradient(listOf(Color(0x99FFFFFF), Color(0x66DDE5F5))),
                RoundedCornerShape(18.dp)
            )
            .border(1.dp, Color(0xAAFFFFFF), RoundedCornerShape(18.dp))
    }
    val primaryColor = parseComposeColor(preset.primaryTextColorHex)
        ?: if (preset.baseTheme == WidgetTheme.DARK) Color(0xFFF9FAFB) else Color(0xFF111827)
    val secondaryColor = parseComposeColor(preset.secondaryTextColorHex)
        ?: if (preset.baseTheme == WidgetTheme.DARK) Color(0xFF9CA3AF) else Color(0xFF4B5563)
    val accentColor = parseComposeColor(preset.accentColorHex)
        ?: if (preset.baseTheme == WidgetTheme.DARK) Color(0xFF818CF8) else Color(0xFF4338CA)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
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
                WidgetKind.ASCII_SHAPE -> {
                    val previewAscii = remember(snapshot.asciiShape) {
                        AsciiShapeRenderer.render(snapshot.asciiShape, 0.45f, 6)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(snapshot.asciiShape.label, fontSize = 11.sp, color = secondaryColor)
                        Text(if (snapshot.asciiShape == AsciiShape.DICE) "Бросить" else "3D", fontSize = 11.sp, color = accentColor, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        previewAscii,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        color = primaryColor
                    )
                }
                WidgetKind.CLOCK -> {
                    val now = LocalDateTime.now()
                    Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), fontSize = 28.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Text(now.format(DateTimeFormatter.ofPattern("EEEE, d MMM", Locale("ru"))), fontSize = 12.sp, color = secondaryColor)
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
                    val now = LocalDateTime.now()
                    val pct = ((now.hour * 60 + now.minute) / 1440f).coerceIn(0f, 1f)
                    Text("День: ${(pct * 100).toInt()}%", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { pct }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)))
                }
                WidgetKind.HABIT_TRACKER -> {
                    Text("Привычка", fontSize = 11.sp, color = secondaryColor)
                    Text(snapshot.habit.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = primaryColor)
                    Text("Серия: ${snapshot.habit.streak} · [+1]", fontSize = 12.sp, color = accentColor)
                }
                WidgetKind.COUNTDOWN -> {
                    val target = DateParser.parseFlexibleDate(snapshot.countdown.targetDateIso) ?: LocalDate.now().plusDays(7)
                    val days = ChronoUnit.DAYS.between(LocalDate.now(), target).coerceAtLeast(0)
                    Text(snapshot.countdown.title, fontSize = 12.sp, color = secondaryColor)
                    Text(if (days == 0L) "Сегодня!" else "$days дн.", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = primaryColor)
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
