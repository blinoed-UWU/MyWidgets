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
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.GeoCity
import com.mywidgets.app.data.remote.WeatherClient
import com.mywidgets.app.domain.model.GoalSavingsState
import com.mywidgets.app.domain.model.HabitItem
import com.mywidgets.app.domain.model.OwnerProfile
import com.mywidgets.app.domain.model.QuickLaunchShortcut
import com.mywidgets.app.domain.model.QuickNote
import com.mywidgets.app.domain.model.TodoItem
import com.mywidgets.app.domain.model.WorldClockCity
import com.mywidgets.app.widgets.CustomScriptWidgetProvider
import com.mywidgets.app.widgets.FocusTimerWidgetProvider
import com.mywidgets.app.widgets.GoalSavingsWidgetProvider
import com.mywidgets.app.widgets.HabitTrackerWidgetProvider
import com.mywidgets.app.widgets.OwnerCardWidgetProvider
import com.mywidgets.app.widgets.QuickLaunchWidgetProvider
import com.mywidgets.app.widgets.QuickNoteWidgetProvider
import com.mywidgets.app.widgets.SmartBriefWidgetProvider
import com.mywidgets.app.widgets.TodoChecklistWidgetProvider
import com.mywidgets.app.widgets.WaterTrackerWidgetProvider
import com.mywidgets.app.widgets.WeatherWidgetProvider
import com.mywidgets.app.widgets.WorldClockWidgetProvider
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
    val doneCount = remember(todos) { todos.count { it.done } }

    fun persist(updated: List<TodoItem>) {
        todos = updated
        store.saveTodos(updated)
        TodoChecklistWidgetProvider.updateAll(context)
        SmartBriefWidgetProvider.updateAll(context)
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
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Добавить задачу", tint = colors.primary) }
                }

                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (todos.isEmpty()) {
                        item {
                            Text("Список задач пуст — добавьте первую задачу выше.", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                    }
                    items(todos, key = { it.id }) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.done,
                                    onCheckedChange = { checked ->
                                        persist(todos.map { if (it.id == item.id) it.copy(done = checked) else it })
                                    }
                                )
                                Text(
                                    text = item.text,
                                    fontSize = 13.sp,
                                    color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
                                    textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { persist(todos.filterNot { it.id == item.id }) }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Удалить задачу ${item.text}",
                                        modifier = Modifier.size(18.dp),
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                if (doneCount > 0) {
                    TextButton(
                        onClick = { persist(todos.filterNot { it.done }) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Убрать выполненные ($doneCount)", fontSize = 12.sp)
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
    var activeHabitId by remember { mutableStateOf(store.getCurrentHabit().id) }
    var newName by remember { mutableStateOf("") }

    fun persist(updated: List<HabitItem>) {
        habits = updated
        store.saveHabits(updated)
        activeHabitId = store.getCurrentHabit().id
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
                                val created = HabitItem(UUID.randomUUID().toString(), newName.trim(), 0)
                                store.saveHabits(listOf(created) + habits)
                                store.setActiveHabitIndex(0)
                                habits = store.getHabits()
                                activeHabitId = created.id
                                HabitTrackerWidgetProvider.updateAll(context)
                                onChanged()
                                newName = ""
                            }
                        }
                    ) { Icon(Icons.Rounded.Add, contentDescription = "Добавить привычку", tint = colors.primary) }
                }

                Text(
                    "Нажмите на привычку, чтобы выбрать её активной на виджете.",
                    fontSize = 11.sp,
                    color = colors.onSurfaceVariant
                )
                HorizontalDivider()

                LazyColumn(
                    modifier = Modifier.heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (habits.isEmpty()) {
                        item { Text("Добавьте первую привычку выше.", fontSize = 12.sp, color = colors.onSurfaceVariant) }
                    }
                    items(habits.indices.toList(), key = { habits[it].id }) { idx ->
                        val h = habits[idx]
                        val doneToday = store.isHabitDoneToday(h)
                        val isActive = h.id == activeHabitId
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isActive) colors.primaryContainer.copy(alpha = 0.6f) else colors.surfaceVariant
                            ),
                            border = if (isActive) BorderStroke(1.dp, colors.primary) else null,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable(role = Role.Button) {
                                store.setActiveHabitIndex(idx)
                                activeHabitId = h.id
                                HabitTrackerWidgetProvider.updateAll(context)
                                onChanged()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            h.name,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = colors.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isActive) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = colors.primary
                                            ) {
                                                Text(
                                                    "Виджет",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        if (doneToday) "✓ Сегодня · Серия: ${h.streak}" else "Серия: ${h.streak}",
                                        fontSize = 11.sp,
                                        color = if (doneToday) colors.primary else colors.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = {
                                    persist(habits.map { if (it.id == h.id) it.copy(streak = 0, lastCompletedDate = "") else it })
                                }) { Text("Сброс", fontSize = 11.sp) }
                                IconButton(
                                    onClick = { persist(habits.filterNot { it.id == h.id }) }
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Удалить привычку ${h.name}",
                                        modifier = Modifier.size(18.dp),
                                        tint = colors.onSurfaceVariant
                                    )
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
    var activeNoteId by remember { mutableStateOf(store.getCurrentQuickNote().id) }
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    fun persist(updated: List<QuickNote>) {
        notes = updated
        store.saveQuickNotes(updated)
        activeNoteId = store.getCurrentQuickNote().id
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
                                val createdId = UUID.randomUUID().toString()
                                val updated = if (editingId != null) {
                                    notes.map {
                                        if (it.id == editingId) it.copy(title = title.ifBlank { "Заметка" }, body = body) else it
                                    }
                                } else {
                                    listOf(QuickNote(createdId, title.ifBlank { "Заметка" }, body)) + notes
                                }
                                store.saveQuickNotes(updated)
                                if (editingId == null) store.setActiveQuickNoteIndex(0)
                                notes = updated
                                activeNoteId = store.getCurrentQuickNote().id
                                QuickNoteWidgetProvider.updateAll(context)
                                onChanged()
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

                if (notes.isEmpty()) {
                    Text("Заметок пока нет.", fontSize = 12.sp, color = colors.onSurfaceVariant)
                }

                notes.forEachIndexed { idx, note ->
                    val isActive = note.id == activeNoteId
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) colors.primaryContainer.copy(alpha = 0.6f) else colors.surfaceVariant
                        ),
                        border = if (isActive) BorderStroke(1.dp, colors.primary) else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            store.setActiveQuickNoteIndex(idx)
                            activeNoteId = note.id
                            editingId = note.id
                            title = note.title
                            body = note.body
                            QuickNoteWidgetProvider.updateAll(context)
                            onChanged()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    note.title,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    note.body,
                                    fontSize = 11.sp,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (editingId == note.id) {
                                        editingId = null; title = ""; body = ""
                                    }
                                    persist(notes.filterNot { it.id == note.id })
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Удалить заметку ${note.title}",
                                    modifier = Modifier.size(18.dp),
                                    tint = colors.onSurfaceVariant
                                )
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
    val durations = remember { listOf(5, 15, 25, 45, 60) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Настройка фокус-таймера") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Длительность сессии (мин):", fontSize = 12.sp, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(durations, key = { it }) { mins ->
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
                Text("Завершённых сессий: ${state.completedSessions}", fontSize = 13.sp, color = colors.onSurface)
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
            SmartBriefWidgetProvider.updateAll(context)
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
                        else Icon(Icons.Rounded.Search, contentDescription = "Найти город")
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
                            modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) { selectCity(city) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(city.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurface)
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
                        SmartBriefWidgetProvider.updateAll(context)
                        onChanged()
                        Toast.makeText(context, if (ok) "Погода обновлена" else "Нет подключения к сети", Toast.LENGTH_SHORT).show()
                        isBusy = false
                        onDismiss()
                    }
                }
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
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

    val installedPackages = remember(installed) {
        installed.mapTo(HashSet(installed.size)) { it.packageName }
    }
    val hasUninstalledSelected = !isLoading && selected.any { it.packageName !in installedPackages }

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
                if (selected.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(selected, key = { it.packageName }) { chosen ->
                            val isMissing = !isLoading && chosen.packageName !in installedPackages
                            InputChip(
                                selected = true,
                                onClick = {
                                    selected = selected.filterNot { it.packageName == chosen.packageName }
                                },
                                label = {
                                    Text(
                                        text = if (isMissing) "${chosen.label} (удалено)" else chosen.label,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Убрать ${chosen.label}",
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                colors = if (isMissing) {
                                    InputChipDefaults.inputChipColors(
                                        selectedContainerColor = colors.errorContainer,
                                        selectedLabelColor = colors.onErrorContainer,
                                        selectedTrailingIconColor = colors.onErrorContainer
                                    )
                                } else {
                                    InputChipDefaults.inputChipColors()
                                },
                                border = if (isMissing) {
                                    InputChipDefaults.inputChipBorder(
                                        enabled = true,
                                        selected = true,
                                        selectedBorderColor = colors.error
                                    )
                                } else {
                                    InputChipDefaults.inputChipBorder(enabled = true, selected = true)
                                }
                            )
                        }
                    }
                    if (hasUninstalledSelected) {
                        Text(
                            "Нажмите на удалённое приложение выше, чтобы освободить слот.",
                            fontSize = 11.sp,
                            color = colors.error
                        )
                    }
                }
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
                        if (filtered.isEmpty()) {
                            item {
                                Text("Приложения не найдены", fontSize = 12.sp, color = colors.onSurfaceVariant)
                            }
                        }
                        items(filtered, key = { it.packageName }) { app ->
                            val isChosen = selected.any { it.packageName == app.packageName }
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isChosen) colors.primaryContainer else colors.surfaceVariant
                                ),
                                border = if (isChosen) BorderStroke(1.dp, colors.primary) else null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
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
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        app.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isChosen) colors.onPrimaryContainer else colors.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isChosen) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = "Выбрано",
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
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

@Composable
fun WaterTrackerConfigDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val initial = remember { store.getWaterState() }
    var goalMl by remember { mutableStateOf(initial.goalMl) }
    var stepMl by remember { mutableStateOf(initial.stepMl) }
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Норма воды") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Дневная норма: $goalMl мл", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(1500, 2000, 2500, 3000)) { g ->
                        FilterChip(
                            selected = goalMl == g,
                            onClick = { goalMl = g },
                            label = { Text("${g} мл", fontSize = 12.sp) }
                        )
                    }
                }
                Text("Шаг одного нажатия: +$stepMl мл", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(200, 250, 300, 500).forEach { s ->
                        FilterChip(
                            selected = stepMl == s,
                            onClick = { stepMl = s },
                            label = { Text("+$s", fontSize = 12.sp) }
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        store.resetWaterToday()
                        WaterTrackerWidgetProvider.updateAll(context)
                        CustomScriptWidgetProvider.updateAll(context)
                        onChanged()
                        Toast.makeText(context, "Счётчик воды сброшен", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Сбросить сегодня (0 мл)", fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(onClick = {
                store.saveWaterConfig(goalMl, stepMl)
                WaterTrackerWidgetProvider.updateAll(context)
                onChanged()
                onDismiss()
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private val WORLD_CLOCK_CATALOG = listOf(
    WorldClockCity("Москва", "Europe/Moscow"),
    WorldClockCity("Санкт-Петербург", "Europe/Moscow"),
    WorldClockCity("Екатеринбург", "Asia/Yekaterinburg"),
    WorldClockCity("Новосибирск", "Asia/Novosibirsk"),
    WorldClockCity("Владивосток", "Asia/Vladivostok"),
    WorldClockCity("Алматы", "Asia/Almaty"),
    WorldClockCity("Лондон", "Europe/London"),
    WorldClockCity("Берлин", "Europe/Berlin"),
    WorldClockCity("Стамбул", "Europe/Istanbul"),
    WorldClockCity("Дубай", "Asia/Dubai"),
    WorldClockCity("Токио", "Asia/Tokyo"),
    WorldClockCity("Нью-Йорк", "America/New_York")
)

@Composable
fun WorldClockConfigDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(store.getWorldClockCities()) }
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Мировое время (${selected.size}/3)") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(WORLD_CLOCK_CATALOG, key = { it.label }) { city ->
                    val isChosen = selected.any { it.label == city.label }
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isChosen) colors.primaryContainer else colors.surfaceVariant
                        ),
                        border = if (isChosen) BorderStroke(1.dp, colors.primary) else null,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button) {
                            selected = if (isChosen) {
                                selected.filterNot { it.label == city.label }
                            } else if (selected.size < 3) {
                                selected + city
                            } else {
                                Toast.makeText(context, "Максимум 3 города", Toast.LENGTH_SHORT).show()
                                selected
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(city.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                                Text(city.zoneId, fontSize = 10.5.sp, color = colors.onSurfaceVariant)
                            }
                            if (isChosen) {
                                Icon(Icons.Rounded.Check, contentDescription = "Выбрано", tint = colors.primary, modifier = Modifier.size(18.dp))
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
                    store.saveWorldClockCities(selected)
                    WorldClockWidgetProvider.updateAll(context)
                    onChanged()
                    onDismiss()
                }
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
fun GoalSavingsConfigDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val initial = remember { store.getGoalSavings() }
    var title by remember { mutableStateOf(initial.title) }
    var currentStr by remember { mutableStateOf(initial.currentAmount.toString()) }
    var targetStr by remember { mutableStateOf(initial.targetAmount.toString()) }
    var stepStr by remember { mutableStateOf(initial.stepAmount.toString()) }
    var currency by remember { mutableStateOf(initial.currency) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Копилка и цель") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Название цели") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = currentStr, onValueChange = { currentStr = it.filter(Char::isDigit) }, label = { Text("Сейчас") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = targetStr, onValueChange = { targetStr = it.filter(Char::isDigit) }, label = { Text("Цель") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = stepStr, onValueChange = { stepStr = it.filter(Char::isDigit) }, label = { Text("Шаг кнопки (+ / −)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("₽", "$", "€", "₸", "★").forEach { sym ->
                        FilterChip(
                            selected = currency == sym,
                            onClick = { currency = sym },
                            label = { Text(sym, fontSize = 13.sp) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                store.saveGoalSavings(
                    GoalSavingsState(
                        title = title.ifBlank { "Цель" },
                        currentAmount = currentStr.toLongOrNull() ?: initial.currentAmount,
                        targetAmount = (targetStr.toLongOrNull() ?: initial.targetAmount).coerceAtLeast(1L),
                        stepAmount = (stepStr.toLongOrNull() ?: initial.stepAmount).coerceAtLeast(1L),
                        currency = currency
                    )
                )
                GoalSavingsWidgetProvider.updateAll(context)
                onChanged()
                onDismiss()
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
fun OwnerProfileDialog(
    store: WidgetStore,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val initial = remember { store.getOwnerProfile() }
    var name by remember { mutableStateOf(initial.name) }
    var handle by remember { mutableStateOf(initial.handle) }
    var bio by remember { mutableStateOf(initial.bio) }
    var contact by remember { mutableStateOf(initial.contact) }
    var emergencyNote by remember { mutableStateOf(initial.emergencyNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Обо мне (Визитка)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Имя") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Никнейм / @handle") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Статус / о себе") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Контакт / Telegram / GitHub") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = emergencyNote, onValueChange = { emergencyNote = it }, label = { Text("ICE / экстренный контакт (необяз.)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                store.saveOwnerProfile(
                    OwnerProfile(
                        name = name,
                        handle = handle,
                        bio = bio,
                        contact = contact,
                        emergencyNote = emergencyNote
                    )
                )
                OwnerCardWidgetProvider.updateAll(context)
                CustomScriptWidgetProvider.updateAll(context)
                onChanged()
                onDismiss()
                Toast.makeText(context, "Профиль обновлён", Toast.LENGTH_SHORT).show()
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}
