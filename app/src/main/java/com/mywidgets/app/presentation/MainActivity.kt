package com.mywidgets.app.presentation

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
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
import com.mywidgets.app.presentation.screens.PythonStudioScreen
import com.mywidgets.app.presentation.screens.ScheduleScreen
import com.mywidgets.app.presentation.screens.WidgetsHomeScreen
import com.mywidgets.app.presentation.state.refreshAllWidgets
import com.mywidgets.app.presentation.theme.MyWidgetsTheme
import kotlinx.coroutines.launch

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

            MyWidgetsTheme(mode = appThemeMode) {
                MyWidgetsApp(
                    selectedTab = openTabState,
                    onTabSelected = { openTabState = it },
                    appThemeMode = appThemeMode,
                    onCycleAppTheme = {
                        val all = AppThemeMode.entries
                        val next = all[(all.indexOf(appThemeMode) + 1) % all.size]
                        store.setAppThemeMode(next)
                        appThemeMode = next
                        refreshAllWidgets(context)
                        Toast.makeText(context, "Тема: ${next.label}", Toast.LENGTH_SHORT).show()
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
    onCycleAppTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { WidgetStore(context) }
    val updater = remember { GitHubUpdater() }
    val colors = MaterialTheme.colorScheme

    var pendingRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isUpdating by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        updater.checkForUpdate().onSuccess { info ->
            if (info.isNewer) pendingRelease = info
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
                        Text("v${BuildConfig.VERSION_NAME}", fontSize = 11.sp, color = colors.primary)
                    }
                },
                actions = {
                    IconButton(onClick = onCycleAppTheme) {
                        Icon(
                            imageVector = when (appThemeMode) {
                                AppThemeMode.AUTO -> Icons.Rounded.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            },
                            contentDescription = "Тема: ${appThemeMode.label}"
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
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = "Обновления")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = colors.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { onTabSelected(0) },
                    icon = { Icon(Icons.Rounded.Widgets, null) },
                    label = { Text("Виджеты") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { onTabSelected(1) },
                    icon = { Icon(Icons.Rounded.Schedule, null) },
                    label = { Text("Уроки") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { onTabSelected(2) },
                    icon = { Icon(Icons.Rounded.Code, null) },
                    label = { Text("Python") }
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
