package com.mywidgets.app.presentation.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.GeoCity
import com.mywidgets.app.data.remote.WeatherClient
import com.mywidgets.app.domain.model.HabitItem
import com.mywidgets.app.domain.model.QuickLaunchShortcut
import com.mywidgets.app.domain.model.QuickNote
import com.mywidgets.app.domain.model.TodoItem
import com.mywidgets.app.widgets.FocusTimerWidgetProvider
import com.mywidgets.app.widgets.HabitTrackerWidgetProvider
import com.mywidgets.app.widgets.QuickLaunchWidgetProvider
import com.mywidgets.app.widgets.QuickNoteWidgetProvider
import com.mywidgets.app.widgets.TodoChecklistWidgetProvider
import com.mywidgets.app.widgets.WeatherWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun TodoManagerDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var todos by remember { mutableStateOf(store.getTodos()) }
    var newText by remember { mutableStateOf("") }

    fun persist(updated: List<TodoItem>) {
        todos = updated
        store.saveTodos(updated)
        TodoChecklistWidgetProvider.updateAll(context)
        onChanged()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Чеклист дня (${todos.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it },
                        label = { Text("Новая задача") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newText.isNotBlank()) {
                                persist(listOf(TodoItem(UUID.randomUUID().toString(), newText.trim(), false)) + todos)
                                newText = ""
                            }
                        }
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Добавить") }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (todos.isEmpty()) {
                        item {
                            Text("Список задач пуст", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                    }
                    items(todos, key = { it.id }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.done,
                                    onCheckedChange = { checked ->
                                        persist(todos.map { if (it.id == item.id) it.copy(done = checked) else it })
                                    }
                                )
                                Text(
                                    item.text,
                                    fontSize = 13.sp,
                                    color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { persist(todos.filterNot { it.id == item.id }) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Удалить", modifier = Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } }
    )
}

@Composable
fun HabitManagerDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var habits by remember { mutableStateOf(store.getHabits()) }
    var newName by remember { mutableStateOf("") }

    fun persist(updated: List<HabitItem>) {
        habits = updated
        store.saveHabits(updated)
        HabitTrackerWidgetProvider.updateAll(context)
        onChanged()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Привычки (${habits.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Новая привычка") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newName.isNotBlank()) {
                                persist(listOf(HabitItem(UUID.randomUUID().toString(), newName.trim(), 0)) + habits)
                                store.setActiveHabitIndex(0)
                                newName = ""
                            }
                        }
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Добавить") }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (habits.isEmpty()) {
                        item { Text("Добавьте первую привычку", fontSize = 12.sp, color = colors.onSurfaceVariant) }
                    }
                    items(habits.indices.toList(), key = { habits[it].id }) { idx ->
                        val h = habits[idx]
                        val doneToday = store.isHabitDoneToday(h)
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable {
                                store.setActiveHabitIndex(idx)
                                HabitTrackerWidgetProvider.updateAll(context)
                                onChanged()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(h.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        if (doneToday) "✓ Сегодня · Серия: ${h.streak}" else "Серия: ${h.streak}",
                                        fontSize = 11.sp,
                                        color = if (doneToday) colors.primary else colors.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    persist(habits.map { if (it.id == h.id) it.copy(streak = 0, lastCompletedDate = "") else it })
                                }) { Text("0", fontSize = 11.sp) }
                                IconButton(
                                    onClick = { persist(habits.filterNot { it.id == h.id }) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Удалить", modifier = Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } }
    )
}

@Composable
fun QuickNoteManagerDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var notes by remember { mutableStateOf(store.getQuickNotes()) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    fun persist(updated: List<QuickNote>) {
        notes = updated
        store.saveQuickNotes(updated)
        QuickNoteWidgetProvider.updateAll(context)
        onChanged()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Заметки (${notes.size})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (editingId == null) "Заголовок новой заметки" else "Редактировать заголовок") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Текст / формула") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (title.isNotBlank() || body.isNotBlank()) {
                                val updated = if (editingId != null) {
                                    notes.map {
                                        if (it.id == editingId) it.copy(title = title.ifBlank { "Заметка" }, body = body) else it
                                    }
                                } else {
                                    listOf(QuickNote(UUID.randomUUID().toString(), title.ifBlank { "Заметка" }, body)) + notes
                                }
                                persist(updated)
                                if (editingId == null) store.setActiveQuickNoteIndex(0)
                                editingId = null
                                title = ""
                                body = ""
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp)
                    ) { Text(if (editingId == null) "Добавить" else "Сохранить", fontSize = 12.sp) }
                    if (editingId != null) {
                        OutlinedButton(onClick = {
                            editingId = null; title = ""; body = ""
                        }) { Text("Отмена", fontSize = 12.sp) }
                    }
                }

                HorizontalDivider()

                notes.forEachIndexed { idx, note ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable {
                            store.setActiveQuickNoteIndex(idx)
                            editingId = note.id
                            title = note.title
                            body = note.body
                            QuickNoteWidgetProvider.updateAll(context)
                            onChanged()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(note.body, fontSize = 11.sp, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(
                                onClick = { persist(notes.filterNot { it.id == note.id }) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Удалить", modifier = Modifier.size(16.dp), tint = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } }
    )
}

@Composable
fun FocusTimerConfigDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var state by remember { mutableStateOf(store.getFocusTimerState()) }
    val durations = listOf(5, 15, 25, 45, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройка фокус-таймера") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Длительность сессии (мин):", fontSize = 12.sp, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(durations) { mins ->
                        FilterChip(
                            selected = state.durationSeconds == mins * 60,
                            onClick = {
                                val next = state.copy(
                                    isRunning = false,
                                    durationSeconds = mins * 60,
                                    remainingSeconds = mins * 60,
                                    endEpochMs = 0L
                                )
                                state = next
                                store.saveFocusTimerState(next)
                                FocusTimerWidgetProvider.cancelCompletionAlarm(context)
                                FocusTimerWidgetProvider.updateAll(context)
                                onChanged()
                            },
                            label = { Text("$mins м") }
                        )
                    }
                }
                Text("Завершённых сессий: ${state.completedSessions}", fontSize = 13.sp)
                OutlinedButton(
                    onClick = {
                        val next = state.copy(completedSessions = 0)
                        state = next
                        store.saveFocusTimerState(next)
                        FocusTimerWidgetProvider.updateAll(context)
                        onChanged()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Сбросить счётчик сессий", fontSize = 12.sp) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Готово") } }
    )
}

@Composable
fun WeatherCityDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val client = remember { WeatherClient() }
    var query by remember { mutableStateOf("") }
    var cities by remember { mutableStateOf(WeatherClient.PRESET_CITIES) }
    var isBusy by remember { mutableStateOf(false) }

    fun selectCity(city: GeoCity) {
        if (isBusy) return
        isBusy = true
        scope.launch {
            store.saveWeather(
                store.getWeather().copy(
                    city = city.name,
                    latitude = city.latitude,
                    longitude = city.longitude
                )
            )
            val ok = WeatherWidgetProvider.fetchAndRefresh(context)
            onChanged()
            Toast.makeText(
                context,
                if (ok) "Погода для «${city.name}» обновлена" else "Город сохранён (обновится при сети)",
                Toast.LENGTH_SHORT
            ).show()
            isBusy = false
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Город для погоды") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Поиск города") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = !isBusy,
                        onClick = {
                            isBusy = true
                            scope.launch {
                                client.searchCities(query).onSuccess { found ->
                                    cities = found.ifEmpty { WeatherClient.PRESET_CITIES }
                                }.onFailure {
                                    Toast.makeText(context, "Ошибка поиска: ${it.message}", Toast.LENGTH_SHORT).show()
                                }
                                isBusy = false
                            }
                        }
                    ) {
                        if (isBusy) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Rounded.Search, contentDescription = "Найти")
                    }
                }

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(cities, key = { "${it.name}_${it.latitude}_${it.longitude}" }) { city ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().clickable { selectCity(city) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(city.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                if (city.region.isNotBlank()) {
                                    Text(city.region, fontSize = 11.sp, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(
                enabled = !isBusy,
                onClick = {
                    isBusy = true
                    scope.launch {
                        val ok = WeatherWidgetProvider.fetchAndRefresh(context)
                        onChanged()
                        Toast.makeText(context, if (ok) "Погода обновлена" else "Нет подключения к сети", Toast.LENGTH_SHORT).show()
                        isBusy = false
                        onDismiss()
                    }
                }
            ) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Обновить")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } }
    )
}

@Composable
fun QuickLaunchPickerDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var selected by remember { mutableStateOf(store.getQuickLaunchShortcuts()) }
    var installed by remember { mutableStateOf<List<QuickLaunchShortcut>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        installed = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            runCatching { pm.queryIntentActivities(intent, 0) }
                .getOrElse { emptyList() }
                .mapNotNull { ri ->
                    val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                    val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
                    QuickLaunchShortcut(label.take(14), pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        }
        isLoading = false
    }

    val filtered = remember(installed, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) installed else installed.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Текстовый док (${selected.size}/4)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Поиск приложения") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isLoading) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val isChosen = selected.any { it.packageName == app.packageName }
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChosen) colors.primaryContainer else colors.surfaceVariant
                                ),
                                border = if (isChosen) BorderStroke(1.dp, colors.primary) else null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    selected = if (isChosen) {
                                        selected.filterNot { it.packageName == app.packageName }
                                    } else if (selected.size < 4) {
                                        selected + app
                                    } else {
                                        Toast.makeText(context, "Максимум 4 приложения", Toast.LENGTH_SHORT).show()
                                        selected
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(app.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                    if (isChosen) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selected.isNotEmpty(),
                onClick = {
                    store.saveQuickLaunchShortcuts(selected)
                    QuickLaunchWidgetProvider.updateAll(context)
                    onChanged()
                    onDismiss()
                }
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
