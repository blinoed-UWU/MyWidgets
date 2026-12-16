package com.mywidgets.app.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.service.WidgetEngineService
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.CountdownEvent
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.presentation.components.WidgetThemePreviewCard
import com.mywidgets.app.presentation.state.DashboardSnapshot
import com.mywidgets.app.presentation.state.loadSnapshotAsync
import com.mywidgets.app.presentation.state.pinWidget
import com.mywidgets.app.presentation.state.refreshWidget
import com.mywidgets.app.widgets.AsciiShapeWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.FocusTaskWidgetProvider
import com.mywidgets.app.widgets.QuickCounterWidgetProvider
import java.time.LocalDate

private enum class WidgetCategory(val label: String) {
    ALL("Все (20)"),
    STUDY("Учёба"),
    PRODUCTIVITY("Продуктивность"),
    WEATHER_TIME("Погода и время"),
    DESIGN("Дизайн и код")
}

private fun WidgetKind.category(): WidgetCategory = when (this) {
    WidgetKind.NEXT_LESSON, WidgetKind.DAILY_SCHEDULE, WidgetKind.FOCUS_TIMER, WidgetKind.QUICK_NOTE -> WidgetCategory.STUDY
    WidgetKind.FOCUS_TASK, WidgetKind.TODO_CHECKLIST, WidgetKind.HABIT_TRACKER,
    WidgetKind.QUICK_COUNTER, WidgetKind.COUNTDOWN, WidgetKind.QUICK_LAUNCH -> WidgetCategory.PRODUCTIVITY
    WidgetKind.WEATHER_MINIMAL, WidgetKind.CLOCK, WidgetKind.WEEK_STRIP,
    WidgetKind.DAY_PROGRESS, WidgetKind.YEAR_PROGRESS, WidgetKind.MONTH_DOT_MATRIX -> WidgetCategory.WEATHER_TIME
    WidgetKind.ASCII_SHAPE, WidgetKind.DEVICE_STATS, WidgetKind.QUOTE_CALM, WidgetKind.CUSTOM_PYTHON -> WidgetCategory.DESIGN
}

@Composable
fun WidgetsHomeScreen(
    store: WidgetStore,
    externalReloadTick: Int = 0,
    onNavigateTab: (Int) -> Unit
) {
    val context = LocalContext.current
    var snapshotTick by remember { mutableIntStateOf(0) }
    var snapshotState by remember { mutableStateOf<DashboardSnapshot?>(null) }

    LaunchedEffect(snapshotTick, externalReloadTick) {
        snapshotState = loadSnapshotAsync(context, store)
    }

    val snapshot = snapshotState
    if (snapshot == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WidgetCategory.ALL) }
    var presetManagerKind by remember { mutableStateOf<WidgetKind?>(null) }
    var showAsciiPicker by remember { mutableStateOf(false) }
    var showFocusTaskDialog by remember { mutableStateOf(false) }
    var showCounterDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var showCountdownDialog by remember { mutableStateOf(false) }
    var showTodoDialog by remember { mutableStateOf(false) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var showQuickLaunchDialog by remember { mutableStateOf(false) }

    val visibleWidgets = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        WidgetKind.entries.filter { kind ->
            val matchesCat = selectedCategory == WidgetCategory.ALL || kind.category() == selectedCategory
            val matchesQuery = q.isEmpty() ||
                kind.title.lowercase().contains(q) ||
                kind.subtitle.lowercase().contains(q)
            matchesCat && matchesQuery
        }
    }

    val colors = MaterialTheme.colorScheme

    // Adaptive grid: 1 column on phones, 2-3 balanced columns on foldables, landscape, and tablets
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 330.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "bg_engine_card", span = { GridItemSpan(maxLineSpan) }) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Фоновый движок и живые виджеты", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.onSurface)
                        Text("Живое вращение 3D-фигур, уроки, погода и авто-тема", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                    Switch(
                        checked = snapshot.bgEngineEnabled,
                        onCheckedChange = { enabled ->
                            store.setBackgroundEngineEnabled(enabled)
                            if (enabled) WidgetEngineService.start(context) else WidgetEngineService.stop(context)
                            snapshotTick++
                        }
                    )
                }
            }
        }

        item(key = "search_bar", span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Поиск среди 20 виджетов...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Очистить")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "category_filter", span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WidgetCategory.entries, key = { it.name }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, fontSize = 12.sp) }
                    )
                }
            }
        }

        items(visibleWidgets, key = { it.id }) { kind ->
            val currentTheme = snapshot.themes[kind] ?: WidgetTheme.AUTO
            val defaultPreset = remember(kind, currentTheme) {
                WidgetPreset("default_${kind.id}", kind, "Обычный", currentTheme)
            }
            val savedCount = snapshot.presetCounts[kind] ?: 0

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kind.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(kind.subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { presetManagerKind = kind }) {
                            Icon(Icons.Rounded.Palette, contentDescription = "Пресеты", tint = colors.primary)
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    WidgetThemePreviewCard(preset = defaultPreset, snapshot = snapshot)

                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(WidgetTheme.entries, key = { it.id }) { t ->
                            FilterChip(
                                selected = currentTheme == t,
                                onClick = {
                                    store.setWidgetTheme(kind, t)
                                    refreshWidget(context, kind)
                                    snapshotTick++
                                },
                                label = { Text(t.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (savedCount > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text("Своих пресетов: $savedCount", fontSize = 11.sp, color = colors.primary)
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { pinWidget(context, store, kind, null) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("На экран", fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { presetManagerKind = kind },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("Пресеты", fontSize = 12.sp, maxLines = 1) }

                        when (kind) {
                            WidgetKind.NEXT_LESSON, WidgetKind.DAILY_SCHEDULE -> OutlinedButton(
                                onClick = { onNavigateTab(1) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Уроки", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.WEATHER_MINIMAL -> OutlinedButton(
                                onClick = { showWeatherDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Город", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.QUICK_LAUNCH -> OutlinedButton(
                                onClick = { showQuickLaunchDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Прилож.", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.FOCUS_TASK -> OutlinedButton(
                                onClick = { showFocusTaskDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Изм.", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.ASCII_SHAPE -> OutlinedButton(
                                onClick = { showAsciiPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Фигура", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.QUICK_COUNTER -> OutlinedButton(
                                onClick = { showCounterDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Имя", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.TODO_CHECKLIST -> OutlinedButton(
                                onClick = { showTodoDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Список", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.HABIT_TRACKER -> OutlinedButton(
                                onClick = { showHabitDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Список", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.COUNTDOWN -> OutlinedButton(
                                onClick = { showCountdownDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Дата", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.FOCUS_TIMER -> OutlinedButton(
                                onClick = { showTimerDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Время", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.QUICK_NOTE -> OutlinedButton(
                                onClick = { showNoteDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Заметки", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.CUSTOM_PYTHON -> OutlinedButton(
                                onClick = { onNavigateTab(2) },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                            ) { Text("Код", fontSize = 12.sp, maxLines = 1) }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    if (showFocusTaskDialog) {
        var title by remember { mutableStateOf(snapshot.focusTask.title) }
        AlertDialog(
            onDismissRequest = { showFocusTaskDialog = false },
            title = { Text("Главная задача дня") },
            text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Задача") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    store.saveFocusTask(snapshot.focusTask.copy(title = title.trim(), done = false))
                    FocusTaskWidgetProvider.updateAll(context)
                    snapshotTick++
                    showFocusTaskDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showFocusTaskDialog = false }) { Text("Отмена") } }
        )
    }

    if (showAsciiPicker) {
        var selectedShape by remember { mutableStateOf(snapshot.asciiShape) }
        AlertDialog(
            onDismissRequest = { showAsciiPicker = false },
            title = { Text("Выберите 3D ASCII фигуру") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AsciiShape.entries.forEach { shape ->
                        FilterChip(
                            selected = selectedShape == shape,
                            onClick = { selectedShape = shape },
                            label = { Text(shape.label) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    store.setAsciiShape(selectedShape)
                    AsciiShapeWidgetProvider.updateAll(context)
                    snapshotTick++
                    showAsciiPicker = false
                }) { Text("Применить") }
            },
            dismissButton = { TextButton(onClick = { showAsciiPicker = false }) { Text("Отмена") } }
        )
    }

    if (showCounterDialog) {
        var label by remember { mutableStateOf(snapshot.counterLabel) }
        AlertDialog(
            onDismissRequest = { showCounterDialog = false },
            title = { Text("Название счётчика") },
            text = { OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Например: Подтягивания") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    store.setQuickCounterLabel(label)
                    QuickCounterWidgetProvider.updateAll(context)
                    snapshotTick++
                    showCounterDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showCounterDialog = false }) { Text("Отмена") } }
        )
    }

    presetManagerKind?.let { kind ->
        PresetManagerDialog(
            kind = kind,
            store = store,
            snapshot = snapshot,
            onChanged = { snapshotTick++ },
            onDismiss = { presetManagerKind = null }
        )
    }

    if (showTodoDialog) {
        TodoManagerDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showTodoDialog = false }
        )
    }

    if (showNoteDialog) {
        QuickNoteManagerDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showNoteDialog = false }
        )
    }

    if (showHabitDialog) {
        HabitManagerDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showHabitDialog = false }
        )
    }

    if (showTimerDialog) {
        FocusTimerConfigDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showTimerDialog = false }
        )
    }

    if (showWeatherDialog) {
        WeatherCityDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showWeatherDialog = false }
        )
    }

    if (showQuickLaunchDialog) {
        QuickLaunchPickerDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showQuickLaunchDialog = false }
        )
    }

    if (showCountdownDialog) {
        var title by remember { mutableStateOf(snapshot.countdown.title) }
        var dateInput by remember { mutableStateOf(snapshot.countdown.targetDateIso) }
        val parsed = DateParser.parseFlexibleDate(dateInput)
        val previewDelta = parsed?.let { DateParser.computeDaysFrom(LocalDate.now(), it) }

        AlertDialog(
            onDismissRequest = { showCountdownDialog = false },
            title = { Text("Обратный отсчёт") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Событие") }, singleLine = true)
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        label = { Text("Дата (ГГГГ-ММ-ДД или ДД.ММ.ГГГГ)") },
                        singleLine = true,
                        isError = parsed == null
                    )
                    Text(
                        text = if (previewDelta != null) CountdownWidgetProvider.formatDaysLabel(previewDelta) else "Неверный формат даты",
                        fontSize = 12.sp,
                        color = if (previewDelta != null) colors.primary else colors.error
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { OutlinedButton(onClick = { dateInput = LocalDate.now().plusDays(30).toString() }) { Text("+30д", fontSize = 11.sp) } }
                        item { OutlinedButton(onClick = { dateInput = LocalDate.now().plusYears(1).toString() }) { Text("+1г", fontSize = 11.sp) } }
                        item { OutlinedButton(onClick = { dateInput = "2028-06-01" }) { Text("2028", fontSize = 11.sp) } }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = parsed != null,
                    onClick = {
                        if (parsed != null) {
                            store.saveCountdown(CountdownEvent("c1", title.ifBlank { "Событие" }, parsed.toString()))
                            CountdownWidgetProvider.updateAll(context)
                            snapshotTick++
                            showCountdownDialog = false
                        }
                    }
                ) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showCountdownDialog = false }) { Text("Отмена") } }
        )
    }
}
