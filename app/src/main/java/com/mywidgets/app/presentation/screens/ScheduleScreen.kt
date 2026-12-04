package com.mywidgets.app.presentation.screens

import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.ScheduleSyncClient
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

@Composable
fun ScheduleScreen(store: WidgetStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val syncClient = remember { ScheduleSyncClient() }

    var lessons by remember { mutableStateOf(store.getLessons()) }
    var selectedDay by remember { mutableIntStateOf(LocalDate.now().dayOfWeek.value.coerceIn(1, 6)) }
    var syncUrl by remember { mutableStateOf(store.getScheduleSyncUrl()) }
    var isSyncing by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }

    val summary = remember(lessons) { GetNextLessonUseCase()(lessons) }
    val days = listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб")

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161922)),
                border = BorderStroke(1.dp, Color(0xFF252A38))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Реальное расписание («Моя Школа»)", fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    Text(store.getLastMoyaShkolaSync(), fontSize = 12.sp, color = Color(0xFF9CA3AF))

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
                                        lessons = fetched
                                        store.saveLessons(fetched)
                                        store.setLastMoyaShkolaSync("Синхронизировано уроков: ${fetched.size}")
                                        NextLessonWidgetProvider.updateAll(context)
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

                    OutlinedButton(
                        onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Настройки доступа к уведомлениям", fontSize = 12.sp)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2133))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        if (summary.isCurrent) "Сейчас идёт:" else "Следующий урок:",
                        fontSize = 12.sp,
                        color = Color(0xFF8CA6FF),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "${summary.currentOrNext?.subject ?: "Уроков нет"}${summary.currentOrNext?.room?.takeIf { it.isNotBlank() }?.let { " (каб. $it)" } ?: ""}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${summary.currentOrNext?.let { "${it.startTime} – ${it.endTime}" } ?: "--:--"} · ${summary.statusText} · Осталось: ${summary.remainingCount}",
                        fontSize = 13.sp,
                        color = Color(0xFFD1D5DB)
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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

        val dayLessons = lessons.filter { it.dayOfWeek == selectedDay }.sortedBy { it.startTime }
        items(dayLessons, key = { it.id }) { lesson ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161922))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lesson.subject, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        val roomLabel = if (lesson.room.isNotBlank()) " · каб. ${lesson.room}" else ""
                        Text("${lesson.startTime} – ${lesson.endTime}$roomLabel", fontSize = 13.sp, color = Color(0xFF9CA3AF))
                    }
                    IconButton(onClick = {
                        val updated = lessons.filterNot { it.id == lesson.id }
                        lessons = updated
                        store.saveLessons(updated)
                        NextLessonWidgetProvider.updateAll(context)
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить", tint = Color(0xFF6B7280))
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
                    label = { Text("Понедельник\n1. Алгебра 08:30-09:15\n2. Физика 09:25-10:10") },
                    minLines = 6
                )
            },
            confirmButton = {
                Button(onClick = {
                    val parsed = syncClient.parseSmartText(rawText)
                    if (parsed.isNotEmpty()) {
                        lessons = parsed
                        store.saveLessons(parsed)
                        store.setLastMoyaShkolaSync("Импортировано уроков: ${parsed.size}")
                        NextLessonWidgetProvider.updateAll(context)
                        Toast.makeText(context, "Импортировано: ${parsed.size}", Toast.LENGTH_SHORT).show()
                    }
                    showPasteDialog = false
                }) { Text("Импорт") }
            },
            dismissButton = { TextButton(onClick = { showPasteDialog = false }) { Text("Отмена") } }
        )
    }

    if (showAddDialog) {
        var subject by remember { mutableStateOf("") }
        var start by remember { mutableStateOf("08:30") }
        var end by remember { mutableStateOf("09:15") }
        var room by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Добавить урок") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Предмет") })
                    OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Кабинет (необязательно)") })
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Начало (ЧЧ:ММ)") })
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("Конец (ЧЧ:ММ)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.isNotBlank()) {
                        val updated = lessons + Lesson(UUID.randomUUID().toString(), selectedDay, subject.trim(), start.trim(), end.trim(), room.trim())
                        lessons = updated
                        store.saveLessons(updated)
                        NextLessonWidgetProvider.updateAll(context)
                    }
                    showAddDialog = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Отмена") } }
        )
    }
}
