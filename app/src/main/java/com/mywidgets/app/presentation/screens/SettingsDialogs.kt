package com.mywidgets.app.presentation.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.BuildConfig
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.service.WidgetEngineService
import com.mywidgets.app.domain.model.AppThemeMode
import com.mywidgets.app.domain.model.EngineRefreshMode
import com.mywidgets.app.domain.model.WidgetCornerStyle
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.presentation.components.widgetThemeSwatchColor
import com.mywidgets.app.presentation.state.getActiveWidgetIds
import com.mywidgets.app.presentation.state.refreshAllWidgets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val MYWIDGETS_SITE_URL = "https://blinoed-uwu.github.io/MyWidgets/"
const val MYWIDGETS_GITHUB_URL = "https://github.com/blinoed-UWU/MyWidgets"
const val MYWIDGETS_RELEASES_URL = "https://github.com/blinoed-UWU/MyWidgets/releases"
const val MYWIDGETS_OEM_URL = "https://github.com/blinoed-UWU/MyWidgets/blob/main/docs/OEM_SETUP.md"

private fun openUrl(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }.onFailure {
        Toast.makeText(context, "Не удалось открыть ссылку", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SettingsAndBackupDialog(
    store: WidgetStore,
    appThemeMode: AppThemeMode,
    onSetAppTheme: (AppThemeMode) -> Unit,
    onBackupImported: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val systemDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    val pinnedTotal = remember {
        WidgetKind.entries.sumOf { getActiveWidgetIds(context, it).size }
    }
    val hasNotifAccess = remember {
        runCatching {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            enabled?.contains(context.packageName) == true
        }.getOrDefault(false)
    }
    val canInstallOta = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else true
    }

    var bgEnabled by remember { mutableStateOf(store.isBackgroundEngineEnabled()) }
    var cornerStyle by remember { mutableStateOf(store.getWidgetCornerStyle()) }
    var compactPadding by remember { mutableStateOf(store.isCompactWidgetPadding()) }
    var useFahrenheit by remember { mutableStateOf(store.isUseFahrenheit()) }
    var use12h by remember { mutableStateOf(store.isUse12HourClock()) }
    var sundayFirst by remember { mutableStateOf(store.isWeekStartsSunday()) }
    var refreshMode by remember { mutableStateOf(store.getEngineRefreshMode()) }
    var autoCheckUpdates by remember { mutableStateOf(store.isAutoCheckUpdates()) }
    var ownerProfile by remember { mutableStateOf(store.getOwnerProfile()) }
    var isBackupBusy by remember { mutableStateOf(false) }

    var showAboutDialog by remember { mutableStateOf(false) }
    var showOwnerDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showOwnerDialog) {
        OwnerProfileDialog(
            store = store,
            onChanged = {
                ownerProfile = store.getOwnerProfile()
                onBackupImported()
            },
            onDismiss = { showOwnerDialog = false }
        )
        return
    }

    if (showAboutDialog) {
        AboutAndDeveloperDialog(
            ownerProfile = ownerProfile,
            onEditOwner = {
                showAboutDialog = false
                showOwnerDialog = true
            },
            onDismiss = { showAboutDialog = false }
        )
        return
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Сбросить настройки?") },
            text = {
                Text(
                    "Оформление, углы, формат времени и частота обновления вернутся к значениям по умолчанию. Ваши уроки, заметки, пресеты и скрипты сохранятся.",
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error),
                    onClick = {
                        store.resetSettingsToDefaults()
                        onSetAppTheme(AppThemeMode.AUTO)
                        bgEnabled = true
                        cornerStyle = WidgetCornerStyle.STANDARD
                        compactPadding = false
                        useFahrenheit = false
                        use12h = false
                        sundayFirst = false
                        refreshMode = EngineRefreshMode.BALANCED
                        autoCheckUpdates = true
                        WidgetEngineService.start(context)
                        refreshAllWidgets(context)
                        onBackupImported()
                        showResetConfirm = false
                        Toast.makeText(context, "Настройки сброшены", Toast.LENGTH_SHORT).show()
                    }
                ) { Text("Сбросить") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Отмена") }
            }
        )
        return
    }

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
        title = { Text("Настройки", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // --- Статус системы ---
                Text("Статус системы", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        StatusRow("Виджетов на экране", "$pinnedTotal шт.", ok = pinnedTotal > 0)
                        StatusRow("Уведомления «Моя Школа»", if (hasNotifAccess) "Вкл" else "Не выдан", ok = hasNotifAccess)
                        StatusRow("Установка OTA-обновлений", if (canInstallOta) "Разрешена" else "Требуется", ok = canInstallOta)
                    }
                }

                HorizontalDivider()

                // --- Внешний вид ---
                Text("Внешний вид", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                Text("Тема приложения", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AppThemeMode.entries, key = { it.id }) { mode ->
                        FilterChip(
                            selected = appThemeMode == mode,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetAppTheme(mode)
                            },
                            label = { Text(mode.label, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Применить тему ко всем ${WidgetKind.entries.size} виджетам", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetTheme.entries, key = { it.id }) { wt ->
                        val dotColor = widgetThemeSwatchColor(wt, systemDark)
                        FilterChip(
                            selected = false,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                WidgetKind.entries.forEach { kind -> store.setWidgetTheme(kind, wt) }
                                refreshAllWidgets(context)
                                onBackupImported()
                                Toast.makeText(context, "Всем виджетам задана тема: ${wt.label}", Toast.LENGTH_SHORT).show()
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
                            label = { Text(wt.label, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Скругление углов виджетов", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetCornerStyle.entries.forEach { st ->
                        FilterChip(
                            selected = cornerStyle == st,
                            onClick = {
                                cornerStyle = st
                                store.setWidgetCornerStyle(st)
                                refreshAllWidgets(context)
                                onBackupImported()
                            },
                            label = { Text(st.label, fontSize = 11.5.sp) }
                        )
                    }
                }

                SettingSwitchRow(
                    title = "Компактные отступы",
                    subtitle = "Больше места для текста в сетках 1×1 и 4×1",
                    checked = compactPadding,
                    onCheckedChange = {
                        compactPadding = it
                        store.setCompactWidgetPadding(it)
                        refreshAllWidgets(context)
                        onBackupImported()
                    }
                )

                HorizontalDivider()

                // --- Формат и единицы ---
                Text("Формат и единицы", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !useFahrenheit,
                        onClick = {
                            useFahrenheit = false
                            store.setUseFahrenheit(false)
                            refreshAllWidgets(context)
                            onBackupImported()
                        },
                        label = { Text("°C", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = useFahrenheit,
                        onClick = {
                            useFahrenheit = true
                            store.setUseFahrenheit(true)
                            refreshAllWidgets(context)
                            onBackupImported()
                        },
                        label = { Text("°F", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = !use12h,
                        onClick = {
                            use12h = false
                            store.setUse12HourClock(false)
                            refreshAllWidgets(context)
                            onBackupImported()
                        },
                        label = { Text("24ч", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = use12h,
                        onClick = {
                            use12h = true
                            store.setUse12HourClock(true)
                            refreshAllWidgets(context)
                            onBackupImported()
                        },
                        label = { Text("12ч", fontSize = 12.sp) }
                    )
                }

                SettingSwitchRow(
                    title = "Неделя с воскресенья",
                    subtitle = "Для «Матрицы месяца» и «Недельной полосы»",
                    checked = sundayFirst,
                    onCheckedChange = {
                        sundayFirst = it
                        store.setWeekStartsSunday(it)
                        refreshAllWidgets(context)
                        onBackupImported()
                    }
                )

                HorizontalDivider()

                // --- Движок и обновления ---
                Text("Движок и обновления", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                SettingSwitchRow(
                    title = "Фоновый движок",
                    subtitle = "Живые уроки, дыхание, таймер и 3D-фигуры",
                    checked = bgEnabled,
                    onCheckedChange = { enabled ->
                        bgEnabled = enabled
                        store.setBackgroundEngineEnabled(enabled)
                        if (enabled) WidgetEngineService.start(context) else WidgetEngineService.stop(context)
                    }
                )

                Text("Частота фоновых обновлений", fontSize = 11.5.sp, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EngineRefreshMode.entries, key = { it.id }) { m ->
                        FilterChip(
                            selected = refreshMode == m,
                            onClick = {
                                refreshMode = m
                                store.setEngineRefreshMode(m)
                            },
                            label = { Text(m.label, fontSize = 11.5.sp) }
                        )
                    }
                }

                SettingSwitchRow(
                    title = "Автопроверка обновлений",
                    subtitle = "Проверять новые релизы на GitHub при запуске",
                    checked = autoCheckUpdates,
                    onCheckedChange = {
                        autoCheckUpdates = it
                        store.setAutoCheckUpdates(it)
                    }
                )

                OutlinedButton(
                    onClick = {
                        refreshAllWidgets(context)
                        Toast.makeText(context, "Все ${WidgetKind.entries.size} виджетов обновлены", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Обновить все ${WidgetKind.entries.size} виджетов", fontSize = 12.sp)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Батарея", fontSize = 11.5.sp) }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Уведомления", fontSize = 11.5.sp) }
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
                ) { Text("Ограниченные настройки (Android 13+)", fontSize = 12.sp) }

                HorizontalDivider()

                // --- Обо мне (Профиль владельца) ---
                Text("Обо мне (профиль владельца)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.onPrimaryContainer)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ownerProfile.name, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                            Text(
                                listOf(ownerProfile.handle, ownerProfile.bio).filter { it.isNotBlank() }.joinToString(" · "),
                                fontSize = 11.sp,
                                color = colors.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        TextButton(onClick = { showOwnerDialog = true }) {
                            Text("Изм.", fontSize = 12.sp)
                        }
                    }
                }

                HorizontalDivider()

                // --- Сайт и О приложении и разработчике ---
                Text("Сайт и информация", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                Button(
                    onClick = { openUrl(context, MYWIDGETS_SITE_URL) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Открыть интерактивный сайт", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showAboutDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("О приложении и разработчике", fontSize = 12.sp)
                }

                HorizontalDivider()

                // --- Резервная копия ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Резервная копия", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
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
                TextButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Сбросить настройки", fontSize = 12.sp, color = colors.error)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !isBackupBusy, onClick = onDismiss) { Text("Готово") }
        }
    )
}

@Composable
private fun StatusRow(label: String, value: String, ok: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 11.5.sp, color = colors.onSurfaceVariant)
        Text(
            value,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (ok) colors.primary else colors.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.onSurface)
            Text(subtitle, fontSize = 11.sp, color = colors.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
        )
    }
}

@Composable
fun AboutAndDeveloperDialog(
    ownerProfile: com.mywidgets.app.domain.model.OwnerProfile,
    onEditOwner: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("О приложении и разработчике", fontSize = 17.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("MyWidgets", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onSurface)
                        Text(
                            "Версия ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary
                        )
                        Text(
                            "${WidgetKind.entries.size} виджетов · ${WidgetTheme.entries.size} тем · Android 8–16 (API 26–35) · MIT · Без рекламы и трекеров",
                            fontSize = 11.5.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Text("Разработчик", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Mark (blinoed-UWU)", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                        Text(
                            "Создано с упором на чистую типографику, стекло, скорость и полную свободу настройки под себя.",
                            fontSize = 12.sp,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { openUrl(context, MYWIDGETS_SITE_URL) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Сайт", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { openUrl(context, MYWIDGETS_GITHUB_URL) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("GitHub", fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { openUrl(context, MYWIDGETS_RELEASES_URL) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Релизы", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(MYWIDGETS_SITE_URL))
                            Toast.makeText(context, "Ссылка на сайт скопирована", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Копировать", fontSize = 12.sp)
                    }
                }

                TextButton(
                    onClick = { openUrl(context, MYWIDGETS_OEM_URL) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Инструкция для Xiaomi, Samsung и Huawei (OEM_SETUP)", fontSize = 11.5.sp)
                }

                HorizontalDivider()

                Text("Обо мне (ваш профиль на виджете «Визитка»)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.primary)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(ownerProfile.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                            if (ownerProfile.handle.isNotBlank()) {
                                Text(ownerProfile.handle, fontSize = 11.sp, color = colors.primary, fontWeight = FontWeight.Medium)
                            }
                        }
                        if (ownerProfile.bio.isNotBlank()) {
                            Text(ownerProfile.bio, fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                        if (ownerProfile.contact.isNotBlank()) {
                            Text(ownerProfile.contact, fontSize = 11.sp, color = colors.primary)
                        }
                        TextButton(
                            onClick = onEditOwner,
                            modifier = Modifier.align(Alignment.End)
                        ) { Text("Редактировать профиль", fontSize = 12.sp) }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}
