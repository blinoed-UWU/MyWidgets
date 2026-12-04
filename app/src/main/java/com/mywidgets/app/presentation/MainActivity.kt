package com.mywidgets.app.presentation

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.BuildConfig
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.GitHubUpdater
import com.mywidgets.app.data.remote.ReleaseInfo
import com.mywidgets.app.data.remote.ScheduleSyncClient
import com.mywidgets.app.data.service.WidgetEngineService
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.CountdownEvent
import com.mywidgets.app.domain.model.CustomWidgetScript
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.HabitItem
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.model.NextLessonSummary
import com.mywidgets.app.domain.model.QuickNote
import com.mywidgets.app.domain.model.TodoItem
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.domain.usecase.AsciiShapeRenderer
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.domain.usecase.RunCustomWidgetScriptUseCase
import com.mywidgets.app.domain.usecase.ScriptContext
import com.mywidgets.app.widgets.AsciiShapeWidgetProvider
import com.mywidgets.app.widgets.ClockWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.CustomScriptWidgetProvider
import com.mywidgets.app.widgets.DayProgressWidgetProvider
import com.mywidgets.app.widgets.FocusTimerWidgetProvider
import com.mywidgets.app.widgets.HabitTrackerWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import com.mywidgets.app.widgets.QuickCounterWidgetProvider
import com.mywidgets.app.widgets.QuickNoteWidgetProvider
import com.mywidgets.app.widgets.QuoteCalmWidgetProvider
import com.mywidgets.app.widgets.TodoChecklistWidgetProvider
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID

/**
 * Pre-parsed snapshot of all widget data so LazyColumn scrolls at 120 FPS
 * without any SharedPreferences or JSON parsing inside composition.
 */
data class DashboardSnapshot(
    val themes: Map<WidgetKind, WidgetTheme>,
    val presetCounts: Map<WidgetKind, Int>,
    val nextLesson: NextLessonSummary,
    val asciiShape: AsciiShape,
    val todos: List<TodoItem>,
    val counterLabel: String,
    val counterValue: Int,
    val quote: Pair<String, String>,
    val habit: HabitItem,
    val countdown: CountdownEvent,
    val timerState: FocusTimerState,
    val quickNote: QuickNote,
    val activeScript: CustomWidgetScript,
    val bgEngineEnabled: Boolean
)

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }

    private var openTabState by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestHighestRefreshRate()
        handleIntent(intent)
        WidgetEngineService.start(this)

        setContent {
            val darkScheme = darkColorScheme(
                primary = Color(0xFF6C8CFF),
                onPrimary = Color(0xFF0A0D14),
                background = Color(0xFF0D0F14),
                onBackground = Color(0xFFF3F4F6),
                surface = Color(0xFF161922),
                onSurface = Color(0xFFF3F4F6),
                surfaceVariant = Color(0xFF202432),
                onSurfaceVariant = Color(0xFF9CA3AF),
                outline = Color(0xFF2D3346)
            )
            MaterialTheme(colorScheme = darkScheme) {
                MyWidgetsApp(
                    selectedTab = openTabState,
                    onTabSelected = { openTabState = it }
                )
            }
        }
    }

    private fun requestHighestRefreshRate() {
        runCatching {
            val disp: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay
            val currentMode = disp?.mode ?: return
            val bestMode = disp.supportedModes
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.modeId != currentMode.modeId) {
                val attrs = window.attributes
                attrs.preferredDisplayModeId = bestMode.modeId
                window.attributes = attrs
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (intent.hasExtra(EXTRA_OPEN_TAB)) {
            openTabState = intent.getIntExtra(EXTRA_OPEN_TAB, 0).coerceIn(0, 2)
        }
    }
}

private fun loadSnapshot(store: WidgetStore): DashboardSnapshot {
    val allPresets = store.getAllPresets()
    return DashboardSnapshot(
        themes = WidgetKind.entries.associateWith { store.getWidgetTheme(it) },
        presetCounts = WidgetKind.entries.associateWith { k -> allPresets.count { it.kind == k } },
        nextLesson = GetNextLessonUseCase()(store.getLessons()),
        asciiShape = store.getAsciiShape(),
        todos = store.getTodos().take(3),
        counterLabel = store.getQuickCounterLabel(),
        counterValue = store.getQuickCounterValue(),
        quote = store.getCurrentQuote(),
        habit = store.getCurrentHabit(),
        countdown = store.getCountdown(),
        timerState = store.getFocusTimerState(),
        quickNote = store.getCurrentQuickNote(),
        activeScript = store.getActiveScript(),
        bgEngineEnabled = store.isBackgroundEngineEnabled()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyWidgetsApp(selectedTab: Int, onTabSelected: (Int) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { WidgetStore(context) }
    val updater = remember { GitHubUpdater() }

    var pendingRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isUpdating by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        updater.checkForUpdate().onSuccess { info ->
            if (info.isNewer) pendingRelease = info
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0D0F14),
                    titleContentColor = Color(0xFFF3F4F6)
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when (selectedTab) {
                                0 -> "MyWidgets"
                                1 -> "Мои уроки"
                                else -> "Python-студия"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("v${BuildConfig.VERSION_NAME}", fontSize = 11.sp, color = Color(0xFF6C8CFF))
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            Toast.makeText(context, "Проверяю обновления...", Toast.LENGTH_SHORT).show()
                            updater.checkForUpdate().onSuccess { info ->
                                if (info.isNewer) {
                                    pendingRelease = info
                                } else {
                                    Toast.makeText(context, "Установлена последняя версия (${BuildConfig.VERSION_NAME})", Toast.LENGTH_SHORT).show()
                                }
                            }.onFailure {
                                Toast.makeText(context, "Не удалось проверить: ${it.message}", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = "Обновления")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF12151E)) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF6C8CFF),
                    selectedTextColor = Color(0xFF6C8CFF),
                    unselectedIconColor = Color(0xFF9CA3AF),
                    unselectedTextColor = Color(0xFF9CA3AF),
                    indicatorColor = Color(0xFF202432)
                )
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { onTabSelected(0) },
                    icon = { Icon(Icons.Rounded.Widgets, null) },
                    label = { Text("Виджеты") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { onTabSelected(1) },
                    icon = { Icon(Icons.Rounded.Schedule, null) },
                    label = { Text("Уроки") },
                    colors = itemColors
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { onTabSelected(2) },
                    icon = { Icon(Icons.Rounded.Code, null) },
                    label = { Text("Python") },
                    colors = itemColors
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> WidgetsHomeScreen(store = store, onNavigateTab = onTabSelected)
                1 -> ScheduleScreen(store = store)
                else -> PythonStudioScreen(store = store)
            }
        }
    }

    pendingRelease?.let { release ->
        AlertDialog(
            onDismissRequest = { if (!isUpdating) pendingRelease = null },
            title = { Text("Доступно обновление v${release.versionName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        release.notes.ifBlank { "Вышла новая версия MyWidgets на GitHub." },
                        fontSize = 13.sp,
                        color = Color(0xFFD1D5DB)
                    )
                    if (isUpdating) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Загрузка ${(downloadProgress * 100).toInt()}%...", fontSize = 12.sp, color = Color(0xFF8CA6FF))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isUpdating,
                    onClick = {
                        isUpdating = true
                        scope.launch {
                            updater.downloadAndInstall(context, release.downloadUrl) { p ->
                                downloadProgress = p
                            }.onFailure { err ->
                                Toast.makeText(context, "Ошибка: ${err.message}", Toast.LENGTH_LONG).show()
                            }
                            isUpdating = false
                            pendingRelease = null
                        }
                    }
                ) { Text("Установить") }
            },
            dismissButton = {
                if (!isUpdating) {
                    TextButton(onClick = { pendingRelease = null }) { Text("Позже") }
                }
            }
        )
    }
}

@Composable
fun WidgetsHomeScreen(store: WidgetStore, onNavigateTab: (Int) -> Unit) {
    val context = LocalContext.current
    var snapshotTick by remember { mutableIntStateOf(0) }
    val snapshot = remember(snapshotTick) { loadSnapshot(store) }

    var presetManagerKind by remember { mutableStateOf<WidgetKind?>(null) }
    var showAsciiPicker by remember { mutableStateOf(false) }
    var showCounterDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var showCountdownDialog by remember { mutableStateOf(false) }
    var showTodoDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "bg_engine_card") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161922)),
                border = BorderStroke(1.dp, Color(0xFF252A38))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Фоновый движок и FPS виджетов", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text("Живое вращение 3D-фигур и обновление уроков во время игр", fontSize = 11.sp, color = Color(0xFF9CA3AF))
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

        items(WidgetKind.entries, key = { it.id }) { kind ->
            val currentTheme = snapshot.themes[kind] ?: WidgetTheme.DARK
            val defaultPreset = remember(kind, currentTheme) {
                WidgetPreset("default_${kind.id}", kind, "Обычный", currentTheme)
            }
            val savedCount = snapshot.presetCounts[kind] ?: 0

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161922)),
                border = BorderStroke(1.dp, Color(0xFF252A38))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(kind.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF3F4F6))
                            Spacer(Modifier.height(2.dp))
                            Text(kind.subtitle, fontSize = 12.sp, color = Color(0xFF9CA3AF))
                        }
                        IconButton(onClick = { presetManagerKind = kind }) {
                            Icon(Icons.Rounded.Palette, contentDescription = "Пресеты", tint = Color(0xFF8CA6FF))
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    WidgetThemePreviewCard(preset = defaultPreset, snapshot = snapshot)

                    Spacer(Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WidgetTheme.entries.forEach { t ->
                            FilterChip(
                                selected = currentTheme == t,
                                onClick = {
                                    store.setWidgetTheme(kind, t)
                                    refreshWidget(context, kind)
                                    snapshotTick++
                                },
                                label = { Text(t.label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Color(0xFF252E4A),
                                    selectedLabelColor = Color(0xFF8CA6FF)
                                )
                            )
                        }
                    }

                    if (savedCount > 0) {
                        Spacer(Modifier.height(4.dp))
                        Text("Своих пресетов: $savedCount", fontSize = 11.sp, color = Color(0xFF8CA6FF))
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { pinWidget(context, store, kind, null) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("На экран", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        OutlinedButton(
                            onClick = { presetManagerKind = kind },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("Пресеты", fontSize = 12.sp) }

                        when (kind) {
                            WidgetKind.NEXT_LESSON -> OutlinedButton(
                                onClick = { onNavigateTab(1) },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Уроки", fontSize = 12.sp) }
                            WidgetKind.ASCII_SHAPE -> OutlinedButton(
                                onClick = { showAsciiPicker = true },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Фигура", fontSize = 12.sp) }
                            WidgetKind.QUICK_COUNTER -> OutlinedButton(
                                onClick = { showCounterDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Имя", fontSize = 12.sp) }
                            WidgetKind.TODO_CHECKLIST -> OutlinedButton(
                                onClick = { showTodoDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("+", fontSize = 13.sp) }
                            WidgetKind.HABIT_TRACKER -> OutlinedButton(
                                onClick = { showHabitDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("+", fontSize = 13.sp) }
                            WidgetKind.COUNTDOWN -> OutlinedButton(
                                onClick = { showCountdownDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Дата", fontSize = 12.sp) }
                            WidgetKind.QUICK_NOTE -> OutlinedButton(
                                onClick = { showNoteDialog = true },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("+", fontSize = 13.sp) }
                            WidgetKind.CUSTOM_PYTHON -> OutlinedButton(
                                onClick = { onNavigateTab(2) },
                                shape = RoundedCornerShape(12.dp)
                            ) { Text("Код", fontSize = 12.sp) }
                            else -> Unit
                        }
                    }
                }
            }
        }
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
            text = {
                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Например: Подтягивания") }, singleLine = true)
            },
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
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTodoDialog = false },
            title = { Text("Новая задача в чеклист") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Задача") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) {
                        val updated = listOf(TodoItem(UUID.randomUUID().toString(), text.trim(), false)) + store.getTodos()
                        store.saveTodos(updated)
                        TodoChecklistWidgetProvider.updateAll(context)
                        snapshotTick++
                    }
                    showTodoDialog = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showTodoDialog = false }) { Text("Отмена") } }
        )
    }

    if (showNoteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Новая заметка") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Заголовок") }, singleLine = true)
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Текст / формула") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() || body.isNotBlank()) {
                        val updated = listOf(QuickNote(UUID.randomUUID().toString(), title.ifBlank { "Заметка" }, body)) + store.getQuickNotes()
                        store.saveQuickNotes(updated)
                        QuickNoteWidgetProvider.updateAll(context)
                        snapshotTick++
                    }
                    showNoteDialog = false
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("Отмена") } }
        )
    }

    if (showHabitDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showHabitDialog = false },
            title = { Text("Новая привычка") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название (напр. Зарядка)") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val updated = listOf(HabitItem(UUID.randomUUID().toString(), name.trim(), 0)) + store.getHabits()
                        store.saveHabits(updated)
                        HabitTrackerWidgetProvider.updateAll(context)
                        snapshotTick++
                    }
                    showHabitDialog = false
                }) { Text("Добавить") }
            },
            dismissButton = { TextButton(onClick = { showHabitDialog = false }) { Text("Отмена") } }
        )
    }

    if (showCountdownDialog) {
        var title by remember { mutableStateOf(snapshot.countdown.title) }
        var dateInput by remember { mutableStateOf(snapshot.countdown.targetDateIso) }
        val parsed = DateParser.parseFlexibleDate(dateInput)
        val previewDays = parsed?.let { ChronoUnit.DAYS.between(LocalDate.now(), it).coerceAtLeast(0) }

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
                        text = if (previewDays != null) "Осталось: $previewDays дн." else "Неверный формат даты",
                        fontSize = 12.sp,
                        color = if (previewDays != null) Color(0xFF8CA6FF) else Color(0xFFF87171)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { dateInput = LocalDate.now().plusDays(30).toString() }) { Text("+30д", fontSize = 11.sp) }
                        OutlinedButton(onClick = { dateInput = LocalDate.now().plusYears(1).toString() }) { Text("+1г", fontSize = 11.sp) }
                        OutlinedButton(onClick = { dateInput = "2028-06-01" }) { Text("2028", fontSize = 11.sp) }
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

@Composable
fun PresetManagerDialog(
    kind: WidgetKind,
    store: WidgetStore,
    snapshot: DashboardSnapshot,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var presets by remember { mutableStateOf(store.getPresets(kind)) }
    var editingPreset by remember { mutableStateOf<WidgetPreset?>(null) }

    if (editingPreset != null) {
        PresetEditorDialog(
            initial = editingPreset!!,
            snapshot = snapshot,
            onSave = { saved ->
                store.savePreset(saved)
                presets = store.getPresets(kind)
                refreshWidget(context, kind)
                onChanged()
                editingPreset = null
            },
            onCancel = { editingPreset = null }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Пресеты: ${kind.title}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Можно добавить на рабочий стол одновременно и обычный виджет, и несколько своих пресетов.",
                    fontSize = 12.sp,
                    color = Color(0xFF9CA3AF)
                )

                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202432))) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Обычный пресет", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                        Button(onClick = { pinWidget(context, store, kind, null) }) {
                            Text("На экран", fontSize = 12.sp)
                        }
                    }
                }

                presets.forEach { preset ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202432))) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(preset.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                IconButton(onClick = { editingPreset = preset }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = {
                                    store.deletePreset(preset.id)
                                    presets = store.getPresets(kind)
                                    refreshWidget(context, kind)
                                    onChanged()
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                                }
                            }
                            WidgetThemePreviewCard(preset = preset, snapshot = snapshot)
                            Button(
                                onClick = { pinWidget(context, store, kind, preset.id) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Добавить этот пресет на экран", fontSize = 12.sp)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        editingPreset = WidgetPreset(
                            id = UUID.randomUUID().toString(),
                            kind = kind,
                            name = "Мой пресет ${presets.size + 1}",
                            baseTheme = store.getWidgetTheme(kind)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Создать свой пресет")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Готово") }
        }
    )
}

@Composable
fun PresetEditorDialog(
    initial: WidgetPreset,
    snapshot: DashboardSnapshot,
    onSave: (WidgetPreset) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial.name) }
    var baseTheme by remember { mutableStateOf(initial.baseTheme) }
    var bgColor by remember { mutableStateOf(initial.bgColorHex ?: "") }
    var primaryColor by remember { mutableStateOf(initial.primaryTextColorHex ?: "") }
    var secondaryColor by remember { mutableStateOf(initial.secondaryTextColorHex ?: "") }
    var accentColor by remember { mutableStateOf(initial.accentColorHex ?: "") }
    var customText by remember { mutableStateOf(initial.customText) }
    var imagePath by remember { mutableStateOf(initial.imagePath) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyImageToAppDir(context, uri)
            if (savedPath != null) imagePath = savedPath
        }
    }

    val draft = WidgetPreset(
        id = initial.id,
        kind = initial.kind,
        name = name.ifBlank { "Пресет" },
        baseTheme = baseTheme,
        bgColorHex = bgColor.ifBlank { null },
        primaryTextColorHex = primaryColor.ifBlank { null },
        secondaryTextColorHex = secondaryColor.ifBlank { null },
        accentColorHex = accentColor.ifBlank { null },
        customText = customText,
        imagePath = imagePath
    )

    val swatches = listOf("#101218", "#1E293B", "#31102F", "#0F291E", "#FFFFFF", "#F8FAFC", "#6C8CFF", "#F59E0B", "#EC4899", "#10B981")

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Редактор пресета") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetThemePreviewCard(preset = draft, snapshot = snapshot)

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название пресета") }, singleLine = true)
                OutlinedTextField(value = customText, onValueChange = { customText = it }, label = { Text("Свой текст на виджете") }, singleLine = true)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetTheme.entries.forEach { t ->
                        FilterChip(selected = baseTheme == t, onClick = { baseTheme = t }, label = { Text(t.label, fontSize = 11.sp) })
                    }
                }

                Text("Быстрый цвет фона:", fontSize = 12.sp, color = Color(0xFF9CA3AF))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(swatches) { hex ->
                        val parsed = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull() ?: Color.Gray
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(parsed)
                                .border(1.dp, Color.White, CircleShape)
                                .clickable { bgColor = hex }
                        )
                    }
                }

                OutlinedTextField(value = bgColor, onValueChange = { bgColor = it }, label = { Text("Цвет фона (#HEX)") }, singleLine = true)
                OutlinedTextField(value = primaryColor, onValueChange = { primaryColor = it }, label = { Text("Цвет главного текста (#HEX)") }, singleLine = true)
                OutlinedTextField(value = secondaryColor, onValueChange = { secondaryColor = it }, label = { Text("Цвет подписей (#HEX)") }, singleLine = true)
                OutlinedTextField(value = accentColor, onValueChange = { accentColor = it }, label = { Text("Цвет акцента (#HEX)") }, singleLine = true)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Image, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (imagePath == null) "Картинка" else "Сменить", fontSize = 12.sp)
                    }
                    if (imagePath != null) {
                        TextButton(onClick = { imagePath = null }) { Text("Убрать") }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Отмена") }
        }
    )
}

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

@Composable
fun PythonStudioScreen(store: WidgetStore) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val runner = remember { RunCustomWidgetScriptUseCase() }
    var activeScript by remember { mutableStateOf(store.getActiveScript()) }
    var code by remember(activeScript.id) { mutableStateOf(activeScript.code) }
    var consoleOutput by remember { mutableStateOf("") }
    var showAiPromptDialog by remember { mutableStateOf(false) }

    val aiPrompt = remember {
        """
Ты пишешь код для виджета в Android-приложении MyWidgets на упрощённом Python-движке.
Требования к коду:
1. Выходными полями виджета являются строковые переменные:
   - title = "..."   (главный заголовок, короткий)
   - body = "..."    (основной текст, 1–2 строки)
   - badge = "..."   (короткий бейдж справа, до 8 символов)
   - footer = "..."  (необязательная нижняя строка)
2. Доступные встроенные переменные (уже определены, импортировать ничего не нужно):
   - time, date, hour, minute, day, month, year, weekday
   - battery (процент заряда 0..100)
   - next_lesson (название следующего урока)
   - lessons_left (сколько уроков осталось)
   - day_progress (процент прошедшего дня 0..100)
3. Разрешённый синтаксис:
   - присваивание переменных, f-строки f"...", обычные строки, +, -, *, /
   - функции now(), time(), date(), len(...), print(...)
   - одноуровневые условия if ...: ... else: ... (без import, def, циклов for/while).
4. Ответь ТОЛЬКО готовым кодом без лишних пояснений.
        """.trimIndent()
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Python-виджет", fontSize = 14.sp, color = Color(0xFF9CA3AF))
            OutlinedButton(
                onClick = { showAiPromptDialog = true },
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Промпт для ИИ", fontSize = 12.sp)
            }
        }

        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            modifier = Modifier.fillMaxWidth().weight(1f),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            shape = RoundedCornerShape(16.dp)
        )

        Button(
            onClick = {
                val battery = getBatteryPercent(context)
                val summary = GetNextLessonUseCase()(store.getLessons())
                val res = runner(
                    code = code,
                    ctx = ScriptContext(
                        batteryPercent = battery,
                        nextLesson = summary.currentOrNext?.subject ?: "Нет уроков",
                        lessonsLeft = summary.remainingCount
                    )
                )
                val updated = activeScript.copy(
                    code = code,
                    lastTitle = res.title,
                    lastBody = res.body,
                    lastBadge = res.badge,
                    lastFooter = res.footer
                )
                val all = store.getCustomScripts().map { if (it.id == updated.id) updated else it }
                store.saveCustomScripts(all)
                activeScript = updated
                consoleOutput = res.consoleOutput
                CustomScriptWidgetProvider.updateAll(context)
                Toast.makeText(context, "Python-виджет обновлён", Toast.LENGTH_SHORT).show()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.PlayArrow, null)
            Spacer(Modifier.width(6.dp))
            Text("Запустить и обновить виджет")
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161922)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("${activeScript.lastTitle} [${activeScript.lastBadge}]", fontWeight = FontWeight.Bold)
                Text(activeScript.lastBody, fontSize = 13.sp, color = Color(0xFFD1D5DB))
                if (activeScript.lastFooter.isNotBlank()) {
                    Text(activeScript.lastFooter, fontSize = 11.sp, color = Color(0xFF8CA6FF))
                }
                if (consoleOutput.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("print: $consoleOutput", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF9CA3AF))
                }
            }
        }
    }

    if (showAiPromptDialog) {
        AlertDialog(
            onDismissRequest = { showAiPromptDialog = false },
            title = { Text("Промпт для другой нейросети") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(aiPrompt, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Color(0xFFD1D5DB))
                }
            },
            confirmButton = {
                Button(onClick = {
                    clipboard.setText(AnnotatedString(aiPrompt))
                    Toast.makeText(context, "Промпт скопирован", Toast.LENGTH_SHORT).show()
                    showAiPromptDialog = false
                }) {
                    Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Скопировать")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAiPromptDialog = false }) { Text("Закрыть") }
            }
        )
    }
}

private fun copyImageToAppDir(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "preset_images").apply { mkdirs() }
    val out = File(dir, "bg_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        out.outputStream().use { output -> input.copyTo(output) }
    }
    out.absolutePath
}.getOrNull()

private fun parseComposeColor(hex: String?): Color? {
    if (hex.isNullOrBlank()) return null
    val norm = if (hex.startsWith("#")) hex.trim() else "#${hex.trim()}"
    return runCatching { Color(android.graphics.Color.parseColor(norm)) }.getOrNull()
}

private fun getBatteryPercent(context: Context): Int {
    val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
    val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (level >= 0 && scale > 0) (level * 100) / scale else 100
}

private fun refreshWidget(context: Context, kind: WidgetKind) {
    when (kind) {
        WidgetKind.NEXT_LESSON -> NextLessonWidgetProvider.updateAll(context)
        WidgetKind.ASCII_SHAPE -> AsciiShapeWidgetProvider.updateAll(context)
        WidgetKind.CLOCK -> ClockWidgetProvider.updateAll(context)
        WidgetKind.TODO_CHECKLIST -> TodoChecklistWidgetProvider.updateAll(context)
        WidgetKind.QUICK_COUNTER -> QuickCounterWidgetProvider.updateAll(context)
        WidgetKind.QUOTE_CALM -> QuoteCalmWidgetProvider.updateAll(context)
        WidgetKind.DAY_PROGRESS -> DayProgressWidgetProvider.updateAll(context)
        WidgetKind.HABIT_TRACKER -> HabitTrackerWidgetProvider.updateAll(context)
        WidgetKind.COUNTDOWN -> CountdownWidgetProvider.updateAll(context)
        WidgetKind.FOCUS_TIMER -> FocusTimerWidgetProvider.updateAll(context)
        WidgetKind.QUICK_NOTE -> QuickNoteWidgetProvider.updateAll(context)
        WidgetKind.CUSTOM_PYTHON -> CustomScriptWidgetProvider.updateAll(context)
    }
}

private fun pinWidget(context: Context, store: WidgetStore, kind: WidgetKind, presetId: String?) {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) {
        Toast.makeText(context, "Добавьте виджет через меню рабочего стола", Toast.LENGTH_SHORT).show()
        return
    }
    store.setPendingPresetForPin(kind, presetId)
    val cls = when (kind) {
        WidgetKind.NEXT_LESSON -> NextLessonWidgetProvider::class.java
        WidgetKind.ASCII_SHAPE -> AsciiShapeWidgetProvider::class.java
        WidgetKind.CLOCK -> ClockWidgetProvider::class.java
        WidgetKind.TODO_CHECKLIST -> TodoChecklistWidgetProvider::class.java
        WidgetKind.QUICK_COUNTER -> QuickCounterWidgetProvider::class.java
        WidgetKind.QUOTE_CALM -> QuoteCalmWidgetProvider::class.java
        WidgetKind.DAY_PROGRESS -> DayProgressWidgetProvider::class.java
        WidgetKind.HABIT_TRACKER -> HabitTrackerWidgetProvider::class.java
        WidgetKind.COUNTDOWN -> CountdownWidgetProvider::class.java
        WidgetKind.FOCUS_TIMER -> FocusTimerWidgetProvider::class.java
        WidgetKind.QUICK_NOTE -> QuickNoteWidgetProvider::class.java
        WidgetKind.CUSTOM_PYTHON -> CustomScriptWidgetProvider::class.java
    }
    manager.requestPinAppWidget(ComponentName(context, cls), null, null)
}
