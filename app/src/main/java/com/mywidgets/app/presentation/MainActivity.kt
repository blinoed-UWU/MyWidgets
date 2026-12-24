package com.mywidgets.app.presentation

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Display
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.mywidgets.app.BuildConfig
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.GitHubUpdater
import com.mywidgets.app.data.remote.ReleaseInfo
import com.mywidgets.app.data.service.AppVisibility
import com.mywidgets.app.data.service.WidgetEngineService
import com.mywidgets.app.domain.model.AppThemeMode
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.presentation.screens.PythonStudioScreen
import com.mywidgets.app.presentation.screens.ScheduleScreen
import com.mywidgets.app.presentation.screens.WidgetsHomeScreen
import com.mywidgets.app.presentation.state.refreshAllWidgets
import com.mywidgets.app.presentation.theme.MyWidgetsTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            val context = LocalContext.current
            val store = remember { WidgetStore(context) }
            var appThemeMode by remember { mutableStateOf(store.getAppThemeMode()) }
            var globalReloadTick by remember { mutableIntStateOf(0) }

            MyWidgetsTheme(mode = appThemeMode) {
                MyWidgetsApp(
                    selectedTab = openTabState,
                    onTabSelected = { openTabState = it },
                    appThemeMode = appThemeMode,
                    globalReloadTick = globalReloadTick,
                    onSetAppTheme = { next ->
                        store.setAppThemeMode(next)
                        appThemeMode = next
                        refreshAllWidgets(context)
                        Toast.makeText(context, "Тема: ${next.label}", Toast.LENGTH_SHORT).show()
                    },
                    onBackupImported = {
                        appThemeMode = store.getAppThemeMode()
                        refreshAllWidgets(context)
                        globalReloadTick++
                    }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.isForeground.set(true)
    }

    override fun onStop() {
        AppVisibility.isForeground.set(false)
        super.onStop()
    }

    private fun requestHighestRefreshRate() {
        runCatching {
            @Suppress("DEPRECATION")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyWidgetsApp(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    appThemeMode: AppThemeMode,
    globalReloadTick: Int,
    onSetAppTheme: (AppThemeMode) -> Unit,
    onBackupImported: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { WidgetStore(context) }
    val updater = remember { GitHubUpdater() }
    val colors = MaterialTheme.colorScheme

    var pendingRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isUpdating by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Throttle automatic startup update checks to once per 30 min to avoid GitHub API 403 rate limits
    LaunchedEffect(Unit) {
        val now = System.currentTimeMillis()
        if (now - store.getLastAutoUpdateCheckMs() > 30 * 60_000L) {
            store.setLastAutoUpdateCheckMs(now)
            updater.checkForUpdate().onSuccess { info ->
                if (info.isNewer) pendingRelease = info
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onBackground
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (selectedTab) {
                                0 -> "MyWidgets"
                                1 -> "Мои уроки"
                                else -> "Python-студия"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.primaryContainer
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val all = AppThemeMode.entries
                        val next = all[(all.indexOf(appThemeMode) + 1) % all.size]
                        onSetAppTheme(next)
                    }) {
                        Icon(
                            imageVector = when (appThemeMode) {
                                AppThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            },
                            contentDescription = "Переключить тему (сейчас: ${appThemeMode.label})"
                        )
                    }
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
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = "Проверить обновления")
                    }
                    IconButton(onClick = { showSettingsDialog = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки и резервная копия")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = colors.surface,
                tonalElevation = 0.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { onTabSelected(0) },
                    icon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                    label = { Text("Виджеты") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { onTabSelected(1) },
                    icon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                    label = { Text("Уроки") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { onTabSelected(2) },
                    icon = { Icon(Icons.Rounded.Code, contentDescription = null) },
                    label = { Text("Python") }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> WidgetsHomeScreen(
                    store = store,
                    externalReloadTick = globalReloadTick,
                    onNavigateTab = onTabSelected
                )
                1 -> ScheduleScreen(store = store, externalReloadTick = globalReloadTick)
                else -> PythonStudioScreen(store = store, externalReloadTick = globalReloadTick)
            }
        }
    }

    if (showSettingsDialog) {
        SettingsAndBackupDialog(
            store = store,
            appThemeMode = appThemeMode,
            onSetAppTheme = onSetAppTheme,
            onBackupImported = {
                onBackupImported()
                showSettingsDialog = false
            },
            onDismiss = { showSettingsDialog = false }
        )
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
                        color = colors.onSurfaceVariant
                    )
                    if (isUpdating) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Загрузка ${(downloadProgress * 100).toInt()}%...", fontSize = 12.sp, color = colors.primary)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isUpdating,
                    onClick = {
                        isUpdating = true
                        downloadProgress = 0f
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
private fun SettingsAndBackupDialog(
    store: WidgetStore,
    appThemeMode: AppThemeMode,
    onSetAppTheme: (AppThemeMode) -> Unit,
    onBackupImported: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    var bgEnabled by remember { mutableStateOf(store.isBackgroundEngineEnabled()) }
    var isBackupBusy by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            isBackupBusy = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val payload = store.exportAllToJson().toByteArray(Charsets.UTF_8)
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload)
                        } ?: return@runCatching false
                        true
                    }.getOrDefault(false)
                }
                isBackupBusy = false
                Toast.makeText(
                    context,
                    if (ok) "Резервная копия сохранена" else "Не удалось сохранить файл",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isBackupBusy = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: return@runCatching false
                        store.importAllFromJson(text)
                    }.getOrDefault(false)
                }
                isBackupBusy = false
                if (ok) {
                    Toast.makeText(context, "Настройки и виджеты восстановлены", Toast.LENGTH_SHORT).show()
                    onBackupImported()
                } else {
                    Toast.makeText(context, "Неверный формат файла резервной копии", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isBackupBusy) onDismiss() },
        title = { Text("Настройки и совместимость") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Тема приложения", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = appThemeMode == mode,
                            onClick = { onSetAppTheme(mode) },
                            label = { Text(mode.label, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Применить тему ко всем ${WidgetKind.entries.size} виджетам", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetTheme.entries, key = { it.id }) { wt ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                WidgetKind.entries.forEach { kind -> store.setWidgetTheme(kind, wt) }
                                refreshAllWidgets(context)
                                onBackupImported()
                                Toast.makeText(context, "Всем виджетам задана тема: ${wt.label}", Toast.LENGTH_SHORT).show()
                            },
                            label = { Text(wt.label, fontSize = 12.sp) }
                        )
                    }
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Фоновый движок", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
                        Text("Обновление уроков, таймера и 3D-фигур", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                    Switch(
                        checked = bgEnabled,
                        onCheckedChange = { enabled ->
                            bgEnabled = enabled
                            store.setBackgroundEngineEnabled(enabled)
                            if (enabled) WidgetEngineService.start(context) else WidgetEngineService.stop(context)
                        }
                    )
                }

                OutlinedButton(
                    onClick = {
                        val opened = runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                            true
                        }.getOrDefault(false)
                        if (!opened) {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Оптимизация батареи (Xiaomi / Samsung)", fontSize = 12.sp)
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
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Ограниченные настройки (Android 13+)", fontSize = 12.sp)
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Резервная копия", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                    if (isBackupBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        enabled = !isBackupBusy,
                        onClick = { exportLauncher.launch("MyWidgets-backup.json") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Экспорт JSON", fontSize = 12.sp) }
                    OutlinedButton(
                        enabled = !isBackupBusy,
                        onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Импорт JSON", fontSize = 12.sp) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !isBackupBusy, onClick = onDismiss) { Text("Готово") }
        }
    )
}
