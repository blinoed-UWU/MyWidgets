package com.mywidgets.app.presentation.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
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
import com.mywidgets.app.presentation.components.WidgetPreviewSize
import com.mywidgets.app.presentation.components.WidgetSizePreviewSelector
import com.mywidgets.app.presentation.components.WidgetThemePreviewCard
import com.mywidgets.app.presentation.components.widgetThemeSwatchColor
import com.mywidgets.app.presentation.state.DashboardSnapshot
import com.mywidgets.app.presentation.state.loadSnapshotAsync
import com.mywidgets.app.presentation.state.pinWidget
import com.mywidgets.app.presentation.state.refreshWidget
import com.mywidgets.app.widgets.AsciiShapeWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.FocusTaskWidgetProvider
import com.mywidgets.app.widgets.QuickCounterWidgetProvider
import java.time.LocalDate

private enum class WidgetCategory(val baseLabel: String) {
    ALL("Все"),
    STUDY("Учёба"),
    PRODUCTIVITY("Продуктивность"),
    LIFE("Жизнь"),
    WEATHER_TIME("Погода и время"),
    DESIGN("Дизайн и код");

    fun displayLabel(totalCount: Int): String =
        if (this == ALL) "$baseLabel ($totalCount)" else baseLabel
}

private fun WidgetKind.category(): WidgetCategory = when (this) {
    WidgetKind.SMART_BRIEF, WidgetKind.FOCUS_TASK, WidgetKind.TODO_CHECKLIST,
    WidgetKind.HABIT_TRACKER, WidgetKind.QUICK_COUNTER, WidgetKind.COUNTDOWN,
    WidgetKind.QUICK_LAUNCH -> WidgetCategory.PRODUCTIVITY
    WidgetKind.NEXT_LESSON, WidgetKind.DAILY_SCHEDULE, WidgetKind.FOCUS_TIMER,
    WidgetKind.QUICK_NOTE -> WidgetCategory.STUDY
    WidgetKind.WATER_TRACKER, WidgetKind.BREATHE_BOX, WidgetKind.MOOD_CHECKIN,
    WidgetKind.GOAL_SAVINGS, WidgetKind.OWNER_CARD -> WidgetCategory.LIFE
    WidgetKind.WEATHER_MINIMAL, WidgetKind.CLOCK, WidgetKind.WORLD_CLOCK,
    WidgetKind.WEEK_STRIP, WidgetKind.DAY_PROGRESS, WidgetKind.YEAR_PROGRESS,
    WidgetKind.MONTH_DOT_MATRIX -> WidgetCategory.WEATHER_TIME
    WidgetKind.ASCII_SHAPE, WidgetKind.DEVICE_STATS, WidgetKind.QUOTE_CALM,
    WidgetKind.CUSTOM_PYTHON -> WidgetCategory.DESIGN
}

private val HomeCardShape = RoundedCornerShape(22.dp)
private val BannerShape = RoundedCornerShape(20.dp)
private val ActionButtonShape = RoundedCornerShape(12.dp)
private val SearchShape = RoundedCornerShape(16.dp)
private val BadgePillShape = RoundedCornerShape(999.dp)
private val CompactButtonPadding = PaddingValues(horizontal = 11.dp, vertical = 9.dp)

@Composable
fun WidgetsHomeScreen(
    store: WidgetStore,
    externalReloadTick: Int = 0,
    onNavigateTab: (Int) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var snapshotTick by remember { mutableIntStateOf(0) }
    var snapshotState by remember { mutableStateOf<DashboardSnapshot?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                snapshotTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
    var previewSize by remember { mutableStateOf(WidgetPreviewSize.AUTO) }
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
    var showWaterDialog by remember { mutableStateOf(false) }
    var showWorldClockDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showOwnerDialog by remember { mutableStateOf(false) }

    val totalWidgetCount = WidgetKind.entries.size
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
    val haptics = LocalHapticFeedback.current
    val systemDark = isSystemInDarkTheme()

    // Adaptive grid: 1 column on phones, 2-3 balanced columns on foldables, landscape, and tablets
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 330.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "bg_engine_card", span = { GridItemSpan(maxLineSpan) }) {
            Card(
                shape = BannerShape,
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Фоновый движок",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = colors.onSurface
                            )
                            if (snapshot.totalPinnedWidgets > 0) {
                                Surface(
                                    shape = BadgePillShape,
                                    color = colors.secondaryContainer
                                ) {
                                    Text(
                                        text = "На экране: ${snapshot.totalPinnedWidgets}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSecondaryContainer,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            "Живые уроки, сводка дня, погода, таймер и 3D-фигуры",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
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
                placeholder = { Text("Поиск среди $totalWidgetCount виджетов...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Очистить поиск")
                        }
                    }
                },
                singleLine = true,
                shape = SearchShape,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "category_filter", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WidgetCategory.entries, key = { it.name }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayLabel(totalWidgetCount), fontSize = 12.sp) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Сетка:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariant
                    )
                    WidgetSizePreviewSelector(
                        selected = previewSize,
                        onSelect = { previewSize = it },
                        includeAuto = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (visibleWidgets.isEmpty()) {
            item(key = "empty_search", span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    shape = HomeCardShape,
                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Виджеты по запросу «${searchQuery.trim()}» не найдены",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = colors.onSurface
                        )
                        TextButton(onClick = {
                            searchQuery = ""
                            selectedCategory = WidgetCategory.ALL
                        }) {
                            Text("Показать все ($totalWidgetCount)")
                        }
                    }
                }
            }
        }

        items(visibleWidgets, key = { it.id }) { kind ->
            val currentTheme = snapshot.themes[kind] ?: WidgetTheme.AUTO
            val defaultPreset = remember(kind, currentTheme) {
                WidgetPreset("default_${kind.id}", kind, "Обычный", currentTheme)
            }
            val savedCount = snapshot.presetCounts[kind] ?: 0
            val activeCount = snapshot.activeCounts[kind] ?: 0

            Card(
                shape = HomeCardShape,
                colors = CardDefaults.cardColors(containerColor = colors.surface),
                border = BorderStroke(
                    width = if (activeCount > 0) 1.25.dp else 1.dp,
                    color = if (activeCount > 0) colors.primary.copy(alpha = 0.45f) else colors.outline
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    kind.title,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (activeCount > 0) {
                                    Surface(
                                        shape = BadgePillShape,
                                        color = colors.secondaryContainer
                                    ) {
                                        Text(
                                            text = "На экране: $activeCount",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSecondaryContainer,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                kind.subtitle,
                                fontSize = 12.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { presetManagerKind = kind }) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = "Студия пресетов для «${kind.title}»",
                                tint = colors.primary
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.85f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                    ) {
                        WidgetThemePreviewCard(
                            preset = defaultPreset,
                            snapshot = snapshot,
                            previewSize = previewSize
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(WidgetTheme.entries, key = { it.id }) { t ->
                            val dotColor = widgetThemeSwatchColor(t, systemDark)
                            FilterChip(
                                selected = currentTheme == t,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    store.setWidgetTheme(kind, t)
                                    refreshWidget(context, kind)
                                    snapshotTick++
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(0.8.dp, colors.outline, CircleShape)
                                    )
                                },
                                label = { Text(t.label, fontSize = 11.sp) }
                            )
                        }
                    }

                    if (savedCount > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Своих пресетов: $savedCount",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { pinWidget(context, store, kind, null) },
                            shape = ActionButtonShape,
                            contentPadding = CompactButtonPadding,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("На экран", fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { presetManagerKind = kind },
                            shape = ActionButtonShape,
                            contentPadding = CompactButtonPadding
                        ) { Text("Пресеты", fontSize = 12.sp, maxLines = 1) }

                        when (kind) {
                            WidgetKind.SMART_BRIEF, WidgetKind.NEXT_LESSON, WidgetKind.DAILY_SCHEDULE -> OutlinedButton(
                                onClick = { onNavigateTab(1) },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Уроки", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.WEATHER_MINIMAL -> OutlinedButton(
                                onClick = { showWeatherDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Город", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.QUICK_LAUNCH -> OutlinedButton(
                                onClick = { showQuickLaunchDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Прилож.", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.FOCUS_TASK -> OutlinedButton(
                                onClick = { showFocusTaskDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Изм.", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.ASCII_SHAPE -> OutlinedButton(
                                onClick = { showAsciiPicker = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Фигура", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.QUICK_COUNTER -> OutlinedButton(
                                onClick = { showCounterDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Имя", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.TODO_CHECKLIST -> OutlinedButton(
                                onClick = { showTodoDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Список", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.HABIT_TRACKER -> OutlinedButton(
                                onClick = { showHabitDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Список", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.COUNTDOWN -> OutlinedButton(
                                onClick = { showCountdownDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Дата", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.FOCUS_TIMER -> OutlinedButton(
                                onClick = { showTimerDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Время", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.QUICK_NOTE -> OutlinedButton(
                                onClick = { showNoteDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Заметки", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.CUSTOM_PYTHON -> OutlinedButton(
                                onClick = { onNavigateTab(2) },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Код", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.WATER_TRACKER -> OutlinedButton(
                                onClick = { showWaterDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Норма", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.WORLD_CLOCK -> OutlinedButton(
                                onClick = { showWorldClockDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Города", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.GOAL_SAVINGS -> OutlinedButton(
                                onClick = { showGoalDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Цель", fontSize = 12.sp, maxLines = 1) }
                            WidgetKind.OWNER_CARD -> OutlinedButton(
                                onClick = { showOwnerDialog = true },
                                shape = ActionButtonShape,
                                contentPadding = CompactButtonPadding
                            ) { Text("Профиль", fontSize = 12.sp, maxLines = 1) }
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
            text = { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Задача") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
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
            text = { OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Например: Подтягивания") }, singleLine = true, modifier = Modifier.fillMaxWidth()) },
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

    if (showWaterDialog) {
        WaterTrackerConfigDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showWaterDialog = false }
        )
    }

    if (showWorldClockDialog) {
        WorldClockConfigDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showWorldClockDialog = false }
        )
    }

    if (showGoalDialog) {
        GoalSavingsConfigDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showGoalDialog = false }
        )
    }

    if (showOwnerDialog) {
        OwnerProfileDialog(
            store = store,
            onChanged = { snapshotTick++ },
            onDismiss = { showOwnerDialog = false }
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
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Событие") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = dateInput,
                        onValueChange = { dateInput = it },
                        label = { Text("Дата (ГГГГ-ММ-ДД или ДД.ММ.ГГГГ)") },
                        singleLine = true,
                        isError = parsed == null,
                        modifier = Modifier.fillMaxWidth()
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
