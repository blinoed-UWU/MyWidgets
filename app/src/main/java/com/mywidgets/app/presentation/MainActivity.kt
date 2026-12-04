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
import androidx.compose.material.icons.rounded.Code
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
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.BuildConfig
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.GitHubUpdater
import com.mywidgets.app.data.remote.ReleaseInfo
import com.mywidgets.app.data.service.WidgetEngineService
import com.mywidgets.app.presentation.screens.PythonStudioScreen
import com.mywidgets.app.presentation.screens.ScheduleScreen
import com.mywidgets.app.presentation.screens.WidgetsHomeScreen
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
            MyWidgetsTheme {
                MyWidgetsApp(
                    selectedTab = openTabState,
                    onTabSelected = { openTabState = it }
                )
            }
        }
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
