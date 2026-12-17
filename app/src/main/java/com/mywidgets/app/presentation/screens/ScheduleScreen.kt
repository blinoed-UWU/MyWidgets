package com.mywidgets.app.presentation.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.ScheduleSyncClient
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.widgets.DailyScheduleWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import com.mywidgets.app.widgets.SmartBriefWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val DAYS_SHORT = listOf(
    1 to "Пн",
    2 to "Вт",
    3 to "Ср",
    4 to "Чт",
    5 to "Пт",
    6 to "Сб",
    7 to "Вс"
)

private val DAY_FULL_NAMES = mapOf(
    1 to "Понедельник",
    2 to "Вторник",
    3 to "Среда",
    4 to "Четверг",
    5 to "Пятница",
    6 to "Суббота",
    7 to "Воскресенье"
)

private val LESSON_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm")
private val CardCorner18 = RoundedCornerShape(18.dp)
private val CardCorner16 = RoundedCornerShape(16.dp)
private val PillShape = RoundedCornerShape(999.dp)
private val ProgressClip = RoundedCornerShape(999.dp)

private enum class ScheduleActionConfirm {
    RESET_TEMPLATE,
    CLEAR_DAY,
    CLEAR_ALL
}

@Composable
fun ScheduleScreen(store: WidgetStore, externalReloadTick: Int = 0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncClient = remember { ScheduleSyncClient() }
    val lessonUseCase = remember { GetNextLessonUseCase() }
    val colors = MaterialTheme.colorScheme

    var lessons by remember { mutableStateOf(store.getLessons()) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val todayDow = now.dayOfWeek.value.coerceIn(1, 7)
    var selectedDay by remember { mutableIntStateOf(LocalDate.now().dayOfWeek.value.coerceIn(1, 7)) }
    var syncUrl by remember { mutableStateOf(store.getScheduleSyncUrl()) }
    var syncStatus by remember { mutableStateOf(store.getLastMoyaShkolaSync()) }
    var isSyncing by remember { mutableStateOf(false) }
    var syncExpanded by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var pendingConfirm by remember { mutableStateOf<ScheduleActionConfirm?>(null) }

    LaunchedEffect(externalReloadTick) {
        lessons = store.getLessons()
        syncUrl = store.getScheduleSyncUrl()
        syncStatus = store.getLastMoyaShkolaSync()
        now = LocalDateTime.now()
    }

    // Gentle live ticker so active lesson progress bar stays accurate while user is on the tab
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            now = LocalDateTime.now()
        }
    }

    fun persistLessons(updated: List<Lesson>) {
        lessons = updated
        store.saveLessons(updated)
        NextLessonWidgetProvider.updateAll(context)
        DailyScheduleWidgetProvider.updateAll(context)
        SmartBriefWidgetProvider.updateAll(context)
    }

    val summary = remember(lessons, now) { lessonUseCase(lessons, now) }
    val activeLessonProgress = remember(summary, now) {
        if (!summary.isCurrent) null else computeLessonProgress(summary.currentOrNext, now.toLocalTime())
    }
    val dayLessons = remember(lessons, selectedDay) {
        lessons
            .filter { it.dayOfWeek == selectedDay }
            .sortedBy { DateParser.normalizeTimeOrNull(it.startTime) ?: "99:99" }
    }
    val daySpanLabel = remember(dayLessons) { buildDaySpanLabel(dayLessons) }
    val dayCounts = remember(lessons) { lessons.groupingBy { it.dayOfWeek }.eachCount() }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Live Current / Next Lesson Hero Card with real-time progress bar
        item(key = "live_lesson_hero") {
            Card(
                shape = CardCorner18,
                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (summary.isCurrent) colors.secondary else colors.primary)
                            )
                            Text(
                                text = if (summary.isCurrent) "Идёт урок сейчас" else "Следующий урок",
                                fontSize = 12.sp,
                                color = colors.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            shape = PillShape,
                            color = colors.surface.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = "Осталось: ${summary.remainingCount}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = summary.currentOrNext?.subject ?: "Уроков нет",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.onPrimaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val room = summary.currentOrNext?.room.orEmpty()
                        if (room.isNotBlank()) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "каб. $room",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    val timeRange = summary.currentOrNext?.let { "${it.startTime} – ${it.endTime}" } ?: "--:--"
                    Text(
                        text = "$timeRange · ${summary.statusText}",
                        fontSize = 13.sp,
                        color = colors.onPrimaryContainer.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                    )

                    if (activeLessonProgress != null) {
                        Spacer(Modifier.height(2.dp))
                        LinearProgressIndicator(
                            progress = { activeLessonProgress.fraction },
                            color = colors.primary,
                            trackColor = colors.onPrimaryContainer.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(ProgressClip)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Прошло ${activeLessonProgress.elapsedMinutes} мин (${(activeLessonProgress.fraction * 100).toInt()}%)",
                                fontSize = 11.sp,
                                color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = "Осталось ${activeLessonProgress.remainingMinutes} мин",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                            )
                        }
                    }

                    summary.followingLesson?.let { next ->
                        val nextRoom = if (next.room.isNotBlank()) " · каб. ${next.room}" else ""
                        Text(
                            text = "Далее: ${next.subject} (${next.startTime}$nextRoom)",
                            fontSize = 12.sp,
                            color = colors.onPrimaryContainer.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }
            }
        }

        // 2. Collapsible Sync / Import Card
        item(key = "sync_card") {
            Card(
                shape = CardCorner18,
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button) { syncExpanded = !syncExpanded }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceVariant,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Sync,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Синхронизация и импорт («Моя Школа»)",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                syncStatus,
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = if (syncExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = if (syncExpanded) "Свернуть синхронизацию" else "Раскрыть синхронизацию",
                            tint = colors.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = syncExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = syncUrl,
                                onValueChange = {
                                    syncUrl = it
                                    store.setScheduleSyncUrl(it)
                                },
                                label = { Text("Ссылка на календарь (.ics / JSON)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        if (isSyncing) return@Button
                                        isSyncing = true
                                        scope.launch {
                                            val res = syncClient.fetchFromUrl(syncUrl)
                                            res.onSuccess { fetched ->
                                                persistLessons(fetched)
                                                syncStatus = "Синхронизировано уроков: ${fetched.size}"
                                                store.setLastMoyaShkolaSync(syncStatus)
                                                Toast.makeText(context, "Обновлено уроков: ${fetched.size}", Toast.LENGTH_SHORT).show()
                                            }.onFailure { err ->
                                                Toast.makeText(context, err.message ?: "Ошибка синхронизации", Toast.LENGTH_SHORT).show()
                                            }
                                            isSyncing = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.onPrimary
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Обновить", fontSize = 13.sp)
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showPasteDialog = true },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Вставить текстом", fontSize = 12.sp)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Доступ к уведомлениям", fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                            )
                                        }
                                        Toast.makeText(
                                            context,
                                            "На Android 13+: нажмите ⋮ сверху → «Разрешить ограниченные настройки»",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Android 13+", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Day Selector Row + Add & Overflow Menu
        item(key = "day_selector") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(DAYS_SHORT, key = { it.first }) { (dow, label) ->
                        val count = dayCounts[dow] ?: 0
                        val chipLabel = if (dow == todayDow) "$label •" else label
                        FilterChip(
                            selected = selectedDay == dow,
                            onClick = { selectedDay = dow },
                            label = {
                                Text(
                                    text = if (count > 0) "$chipLabel $count" else chipLabel,
                                    fontSize = 12.sp,
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                                )
                            }
                        )
                    }
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Добавить урок", tint = colors.primary)
                }
                Box {
                    IconButton(onClick = { showOverflowMenu = true }) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Действия с расписанием",
                            tint = colors.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { showOverflowMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Сбросить шаблон") },
                            leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                pendingConfirm = ScheduleActionConfirm.RESET_TEMPLATE
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Очистить этот день") },
                            enabled = dayLessons.isNotEmpty(),
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                            onClick = {
                                showOverflowMenu = false
                                pendingConfirm = ScheduleActionConfirm.CLEAR_DAY
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Очистить всё расписание", color = colors.error) },
                            enabled = lessons.isNotEmpty(),
                            leadingIcon = {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = colors.error)
                            },
                            onClick = {
                                showOverflowMenu = false
                                pendingConfirm = ScheduleActionConfirm.CLEAR_ALL
                            }
                        )
                    }
                }
            }
        }

        // 4. Day Summary Header
        item(key = "day_summary_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = DAY_FULL_NAMES[selectedDay] ?: "День",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onBackground
                    )
                    if (selectedDay == todayDow) {
                        Surface(
                            shape = PillShape,
                            color = colors.secondaryContainer
                        ) {
                            Text(
                                text = "Сегодня",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (dayLessons.isEmpty()) {
                        "Выходной"
                    } else {
                        "${formatLessonsCountRu(dayLessons.size)}$daySpanLabel"
                    },
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        // 5. Day Lessons List or Empty State
        if (dayLessons.isEmpty()) {
            item(key = "empty_day") {
                Card(
                    shape = CardCorner16,
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "В этот день уроков нет",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface
                            )
                            Text(
                                "Добавьте первый урок или импортируйте расписание",
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { showAddDialog = true }) {
                            Text("Добавить")
                        }
                    }
                }
            }
        } else {
            itemsIndexed(dayLessons, key = { _, it -> it.id }) { idx, lesson ->
                val isCurrentLesson = selectedDay == todayDow &&
                    summary.isCurrent &&
                    summary.currentOrNext?.id == lesson.id
                val lessonProgress = if (isCurrentLesson) activeLessonProgress else null
                val indexNumber = idx + 1

                Card(
                    shape = CardCorner16,
                    colors = CardDefaults.cardColors(
                        containerColor = if (isCurrentLesson) colors.primaryContainer.copy(alpha = 0.55f) else colors.surface
                    ),
                    border = BorderStroke(
                        width = if (isCurrentLesson) 1.5.dp else 1.dp,
                        color = if (isCurrentLesson) colors.primary else colors.outline
                    ),
                    modifier = Modifier.clickable(role = Role.Button) { editingLesson = lesson }
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isCurrentLesson) colors.primary else colors.surfaceVariant,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = indexNumber.toString(),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrentLesson) colors.onPrimary else colors.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = lesson.subject,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (isCurrentLesson) {
                                        Surface(
                                            shape = PillShape,
                                            color = colors.secondaryContainer
                                        ) {
                                            Text(
                                                "Сейчас",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                val roomLabel = if (lesson.room.isNotBlank()) " · каб. ${lesson.room}" else ""
                                Text(
                                    text = "${lesson.startTime} – ${lesson.endTime}$roomLabel",
                                    fontSize = 13.sp,
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                                )
                            }
                            IconButton(onClick = { editingLesson = lesson }) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = "Изменить урок ${lesson.subject}",
                                    tint = colors.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            IconButton(onClick = {
                                persistLessons(lessons.filterNot { it.id == lesson.id })
                            }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Удалить урок ${lesson.subject}",
                                    tint = colors.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        if (lessonProgress != null) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { lessonProgress.fraction },
                                color = colors.primary,
                                trackColor = colors.outline.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp)
                                    .height(5.dp)
                                    .clip(ProgressClip)
                            )
                        }
                    }
                }
            }
        }
    }

    // Confirmation dialog for Reset Template / Clear Day / Clear All
    pendingConfirm?.let { action ->
        val (title, message, confirmLabel, isDestructive) = when (action) {
            ScheduleActionConfirm.RESET_TEMPLATE -> Quad(
                "Сбросить к шаблону?",
                "Текущее расписание будет заменено стандартным шаблоном на учебную неделю.",
                "Сбросить",
                false
            )
            ScheduleActionConfirm.CLEAR_DAY -> Quad(
                "Очистить ${DAY_FULL_NAMES[selectedDay]?.lowercase() ?: "день"}?",
                "Все уроки (${dayLessons.size}) за этот день будут удалены.",
                "Очистить день",
                true
            )
            ScheduleActionConfirm.CLEAR_ALL -> Quad(
                "Очистить всё расписание?",
                "Все сохранённые уроки (${lessons.size}) будут удалены с виджетов и из приложения.",
                "Удалить всё",
                true
            )
        }
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            title = { Text(title) },
            text = { Text(message, fontSize = 13.sp, color = colors.onSurfaceVariant) },
            confirmButton = {
                Button(
                    colors = if (isDestructive) {
                        ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    onClick = {
                        when (action) {
                            ScheduleActionConfirm.RESET_TEMPLATE -> {
                                lessons = store.resetLessonsToDefault()
                                NextLessonWidgetProvider.updateAll(context)
                                DailyScheduleWidgetProvider.updateAll(context)
                                SmartBriefWidgetProvider.updateAll(context)
                                Toast.makeText(context, "Загружен стандартный шаблон", Toast.LENGTH_SHORT).show()
                            }
                            ScheduleActionConfirm.CLEAR_DAY -> {
                                persistLessons(lessons.filterNot { it.dayOfWeek == selectedDay })
                                Toast.makeText(context, "День очищен", Toast.LENGTH_SHORT).show()
                            }
                            ScheduleActionConfirm.CLEAR_ALL -> {
                                persistLessons(emptyList())
                                Toast.makeText(context, "Расписание очищено", Toast.LENGTH_SHORT).show()
                            }
                        }
                        pendingConfirm = null
                    }
                ) { Text(confirmLabel) }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) { Text("Отмена") }
            }
        )
    }

    if (showPasteDialog) {
        var rawText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Импорт расписания текстом") },
            text = {
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    label = { Text("Понедельник\n1. Алгебра 08:30-09:15 каб. 204\n2. Физика 09:25-10:10 (305)") },
                    minLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = syncClient.parseSmartText(rawText)
                    if (parsed.isNotEmpty()) {
                        persistLessons(parsed)
                        syncStatus = "Импортировано уроков: ${parsed.size}"
                        store.setLastMoyaShkolaSync(syncStatus)
                        Toast.makeText(context, "Импортировано: ${parsed.size}", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Не найдено строк со временем ЧЧ:ММ-ЧЧ:ММ", Toast.LENGTH_SHORT).show()
                    }
                    showPasteDialog = false
                }) { Text("Импорт") }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Отмена") } }
        )
    }

    if (showAddDialog || editingLesson != null) {
        val initial = editingLesson
        val suggestedSlot = remember(initial, dayLessons) {
            if (initial != null) {
                initial.startTime to initial.endTime
            } else {
                suggestNextLessonSlot(dayLessons)
            }
        }
        var subject by remember(initial) { mutableStateOf(initial?.subject ?: "") }
        var start by remember(initial, suggestedSlot) { mutableStateOf(suggestedSlot.first) }
        var end by remember(initial, suggestedSlot) { mutableStateOf(suggestedSlot.second) }
        var room by remember(initial) { mutableStateOf(initial?.room ?: "") }
        val normStart = DateParser.normalizeTimeOrNull(start)
        val normEnd = DateParser.normalizeTimeOrNull(end)
        val startLocal = normStart?.let { parseLocalTimeSafe(it) }
        val endLocal = normEnd?.let { parseLocalTimeSafe(it) }
        val orderValid = startLocal != null && endLocal != null && endLocal.isAfter(startLocal)
        val valid = subject.isNotBlank() && orderValid

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingLesson = null },
            title = { Text(if (initial == null) "Добавить урок" else "Редактировать урок") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Предмет") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text("Кабинет (необязательно)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = start,
                            onValueChange = { start = it },
                            label = { Text("Начало") },
                            singleLine = true,
                            isError = normStart == null,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = end,
                            onValueChange = { end = it },
                            label = { Text("Конец") },
                            singleLine = true,
                            isError = normEnd == null || (normStart != null && !orderValid),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    when {
                        normStart == null || normEnd == null -> {
                            Text("Формат времени: ЧЧ:ММ (например 08:30)", fontSize = 11.sp, color = colors.error)
                        }
                        !orderValid -> {
                            Text("Время окончания должно быть позже начала", fontSize = 11.sp, color = colors.error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = valid,
                    onClick = {
                        if (normStart != null && normEnd != null) {
                            val updated = if (initial != null) {
                                lessons.map {
                                    if (it.id == initial.id) {
                                        it.copy(
                                            subject = subject.trim(),
                                            startTime = normStart,
                                            endTime = normEnd,
                                            room = room.trim()
                                        )
                                    } else it
                                }
                            } else {
                                lessons + Lesson(
                                    id = UUID.randomUUID().toString(),
                                    dayOfWeek = selectedDay,
                                    subject = subject.trim(),
                                    startTime = normStart,
                                    endTime = normEnd,
                                    room = room.trim()
                                )
                            }
                            persistLessons(updated)
                        }
                        showAddDialog = false
                        editingLesson = null
                    }
                ) { Text(if (initial == null) "Добавить" else "Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; editingLesson = null }) { Text("Отмена") }
            }
        )
    }
}

private data class LessonProgressInfo(
    val fraction: Float,
    val elapsedMinutes: Long,
    val remainingMinutes: Long
)

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

private fun parseLocalTimeSafe(hhmm: String): LocalTime? = runCatching {
    val norm = DateParser.normalizeTimeOrNull(hhmm) ?: return null
    LocalTime.parse(norm, LESSON_TIME_FMT)
}.getOrNull()

private fun computeLessonProgress(lesson: Lesson?, now: LocalTime): LessonProgressInfo? {
    lesson ?: return null
    val start = parseLocalTimeSafe(lesson.startTime) ?: return null
    val end = parseLocalTimeSafe(lesson.endTime) ?: return null
    val totalSec = Duration.between(start, end).seconds
    if (totalSec <= 0L) return null
    val elapsedSec = Duration.between(start, now).seconds.coerceIn(0L, totalSec)
    val remainingMin = ((totalSec - elapsedSec + 59L) / 60L).coerceAtLeast(1L)
    val elapsedMin = (elapsedSec / 60L).coerceAtLeast(0L)
    return LessonProgressInfo(
        fraction = (elapsedSec.toFloat() / totalSec.toFloat()).coerceIn(0f, 1f),
        elapsedMinutes = elapsedMin,
        remainingMinutes = remainingMin
    )
}

private fun buildDaySpanLabel(dayLessons: List<Lesson>): String {
    if (dayLessons.isEmpty()) return ""
    val firstStart = dayLessons.first().startTime
    val lastEnd = dayLessons.last().endTime
    return " · $firstStart – $lastEnd"
}

private fun suggestNextLessonSlot(dayLessons: List<Lesson>): Pair<String, String> {
    val lastEnd = dayLessons.lastOrNull()?.endTime?.let { parseLocalTimeSafe(it) }
        ?: return "08:30" to "09:15"
    val nextStart = lastEnd.plusMinutes(10)
    val nextEnd = nextStart.plusMinutes(45)
    return if (nextEnd.isAfter(nextStart)) {
        nextStart.format(LESSON_TIME_FMT) to nextEnd.format(LESSON_TIME_FMT)
    } else {
        "08:30" to "09:15"
    }
}

private fun formatLessonsCountRu(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val word = when {
        mod100 in 11..14 -> "уроков"
        mod10 == 1 -> "урок"
        mod10 in 2..4 -> "урока"
        else -> "уроков"
    }
    return "$count $word"
}
