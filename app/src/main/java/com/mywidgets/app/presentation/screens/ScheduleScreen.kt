package com.mywidgets.app.presentation.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.ScheduleSyncClient
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.widgets.DailyScheduleWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

@Composable
fun ScheduleScreen(store: WidgetStore, externalReloadTick: Int = 0) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncClient = remember { ScheduleSyncClient() }
    val colors = MaterialTheme.colorScheme

    var lessons by remember { mutableStateOf(store.getLessons()) }
    var selectedDay by remember { mutableIntStateOf(LocalDate.now().dayOfWeek.value.coerceIn(1, 7)) }
    var syncUrl by remember { mutableStateOf(store.getScheduleSyncUrl()) }
    var syncStatus by remember { mutableStateOf(store.getLastMoyaShkolaSync()) }
    var isSyncing by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(externalReloadTick) {
        lessons = store.getLessons()
        syncUrl = store.getScheduleSyncUrl()
        syncStatus = store.getLastMoyaShkolaSync()
    }

    fun persistLessons(updated: List<Lesson>) {
        lessons = updated
        store.saveLessons(updated)
        NextLessonWidgetProvider.updateAll(context)
        DailyScheduleWidgetProvider.updateAll(context)
    }

    val summary = remember(lessons) { GetNextLessonUseCase()(lessons) }
    val days = listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб", 7 to "Вс")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Реальное расписание («Моя Школа»)", fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.onSurface)
                    Text(syncStatus, fontSize = 12.sp, color = colors.onSurfaceVariant)

                    OutlinedTextField(
                        value = syncUrl,
                        onValueChange = {
                            syncUrl = it
                            store.setScheduleSyncUrl(it)
                        },
                        label = { Text("Ссылка на календарь (.ics / JSON)") },
                        singleLine = true,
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
                                        Toast.makeText(context, err.message ?: "Ошибка", Toast.LENGTH_SHORT).show()
                                    }
                                    isSyncing = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Обновить", fontSize = 13.sp)
                            }
                        }
                        OutlinedButton(
                            onClick = { showPasteDialog = true },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Вставить текстом", fontSize = 12.sp) }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Доступ к уведомлениям", fontSize = 11.sp)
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
                            Text("Android 13+ ⋮", fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.primaryContainer),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        if (summary.isCurrent) "Сейчас идёт:" else "Следующий урок:",
                        fontSize = 12.sp,
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${summary.currentOrNext?.subject ?: "Уроков нет"}${summary.currentOrNext?.room?.takeIf { it.isNotBlank() }?.let { " (каб. $it)" } ?: ""}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimaryContainer
                    )
                    Text(
                        "${summary.currentOrNext?.let { "${it.startTime} – ${it.endTime}" } ?: "--:--"} · ${summary.statusText} · Осталось: ${summary.remainingCount}",
                        fontSize = 13.sp,
                        color = colors.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(days) { (dow, label) ->
                        FilterChip(
                            selected = selectedDay == dow,
                            onClick = { selectedDay = dow },
                            label = { Text(label) }
                        )
                    }
                }
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Добавить урок")
                }
            }
        }

        val dayLessons = lessons
            .filter { it.dayOfWeek == selectedDay }
            .sortedBy { DateParser.normalizeTimeOrNull(it.startTime) ?: "99:99" }

        if (dayLessons.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("В этот день уроков нет", fontSize = 13.sp, color = colors.onSurfaceVariant)
                        TextButton(onClick = { showAddDialog = true }) { Text("+ Добавить") }
                    }
                }
            }
        } else {
            items(dayLessons, key = { it.id }) { lesson ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.clickable { editingLesson = lesson }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lesson.subject, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = colors.onSurface)
                            val roomLabel = if (lesson.room.isNotBlank()) " · каб. ${lesson.room}" else ""
                            Text("${lesson.startTime} – ${lesson.endTime}$roomLabel", fontSize = 13.sp, color = colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingLesson = lesson }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Изменить", tint = colors.primary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = {
                            persistLessons(lessons.filterNot { it.id == lesson.id })
                        }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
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
                    minLines = 6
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
        var subject by remember(initial) { mutableStateOf(initial?.subject ?: "") }
        var start by remember(initial) { mutableStateOf(initial?.startTime ?: "08:30") }
        var end by remember(initial) { mutableStateOf(initial?.endTime ?: "09:15") }
        var room by remember(initial) { mutableStateOf(initial?.room ?: "") }
        val normStart = DateParser.normalizeTimeOrNull(start)
        val normEnd = DateParser.normalizeTimeOrNull(end)
        val valid = subject.isNotBlank() && normStart != null && normEnd != null

        AlertDialog(
            onDismissRequest = { showAddDialog = false; editingLesson = null },
            title = { Text(if (initial == null) "Добавить урок" else "Редактировать урок") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Предмет") }, singleLine = true)
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Кабинет (необязательно)") }, singleLine = true)
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it },
                        label = { Text("Начало (ЧЧ:ММ)") },
                        singleLine = true,
                        isError = normStart == null
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it },
                        label = { Text("Конец (ЧЧ:ММ)") },
                        singleLine = true,
                        isError = normEnd == null
                    )
                    if (normStart == null || normEnd == null) {
                        Text("Укажите время в формате ЧЧ:ММ (например 08:30)", fontSize = 11.sp, color = colors.error)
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
