package com.mywidgets.app.presentation.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.WeatherCodeMapper
import com.mywidgets.app.domain.model.CustomWidgetScript
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.domain.usecase.RunCustomWidgetScriptUseCase
import com.mywidgets.app.domain.usecase.ScriptContext
import com.mywidgets.app.widgets.CustomScriptWidgetProvider
import java.util.UUID

@Composable
fun PythonStudioScreen(store: WidgetStore, externalReloadTick: Int = 0) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val runner = remember { RunCustomWidgetScriptUseCase() }
    val colors = MaterialTheme.colorScheme

    var scripts by remember { mutableStateOf(store.getCustomScripts()) }
    var activeScript by remember { mutableStateOf(store.getActiveScript()) }
    var code by remember(activeScript.id) { mutableStateOf(activeScript.code) }
    var consoleOutput by remember { mutableStateOf("") }
    var lastError by remember { mutableStateOf<String?>(null) }
    var showAiPromptDialog by remember { mutableStateOf(false) }
    var showNewScriptDialog by remember { mutableStateOf(false) }

    LaunchedEffect(externalReloadTick) {
        scripts = store.getCustomScripts()
        activeScript = store.getActiveScript()
        code = activeScript.code
    }

    val aiPrompt = remember {
        """
Ты пишешь код для живого виджета в Android-приложении MyWidgets v2.0 на встроенном Python-движке.
Требования к коду:
1. Выходные строковые переменные виджета:
   - title = "..."   (главный заголовок, короткий)
   - body = "..."    (основной текст, 1–2 строки)
   - badge = "..."   (короткий бейдж справа, до 8 символов)
   - footer = "..."  (необязательная нижняя строка)
2. Встроенные живые переменные (обновляются автоматически на экране, импорты не нужны):
   - time, date, hour, minute, day, month, year, weekday
   - battery (процент заряда 0..100)
   - next_lesson (название следующего урока), lessons_left (сколько осталось)
   - day_progress (процент прошедшего дня 0..100)
   - temp (температура, напр. +12°), weather (условие), city (город)
3. Поддерживаемый синтаксис:
   - присваивание, f-строки f"...", обычные строки, скобки (...)
   - арифметика +, -, *, /, //, %
   - функции now(), time(), date(), len(), int(), str(), abs(), round(), upper(), lower(), min(), max(), print()
   - ветвления if ...: / elif ...: / else: и операторы ==, !=, <, <=, >, >=, and, or, not, in, not in
   - без import, def и циклов for/while.
4. Ответь ТОЛЬКО готовым кодом без пояснений.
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
            Text("Живой Python-виджет", fontSize = 14.sp, color = colors.onSurfaceVariant, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { showAiPromptDialog = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Промпт ИИ", fontSize = 12.sp)
                }
                IconButton(onClick = { showNewScriptDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Новый скрипт")
                }
                if (scripts.size > 1) {
                    IconButton(onClick = {
                        val remaining = scripts.filterNot { it.id == activeScript.id }
                        store.saveCustomScripts(remaining)
                        scripts = store.getCustomScripts()
                        activeScript = scripts.first()
                        store.setActiveScriptId(activeScript.id)
                        code = activeScript.code
                        CustomScriptWidgetProvider.updateAll(context)
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить скрипт", tint = colors.onSurfaceVariant)
                    }
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(scripts, key = { it.id }) { s ->
                FilterChip(
                    selected = s.id == activeScript.id,
                    onClick = {
                        store.setActiveScriptId(s.id)
                        activeScript = s
                        code = s.code
                        lastError = null
                        CustomScriptWidgetProvider.updateAll(context)
                    },
                    label = { Text(s.name, fontSize = 12.sp) }
                )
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
                val weather = store.getWeather()
                val (_, cond) = WeatherCodeMapper.describe(weather.weatherCode)
                val tempStr = if (weather.updatedAtEpochMs > 0L) WeatherCodeMapper.formatTemperature(weather.temperatureC) else "--°"

                val res = runner(
                    code = code,
                    ctx = ScriptContext(
                        batteryPercent = battery,
                        nextLesson = summary.currentOrNext?.subject ?: "Нет уроков",
                        lessonsLeft = summary.remainingCount,
                        temperature = tempStr,
                        weatherCondition = cond,
                        city = weather.city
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
                store.setActiveScriptId(updated.id)
                scripts = all
                activeScript = updated
                consoleOutput = res.consoleOutput
                lastError = res.error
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
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, if (lastError != null) colors.error else colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("${activeScript.lastTitle} [${activeScript.lastBadge}]", fontWeight = FontWeight.Bold, color = colors.onSurface)
                Text(activeScript.lastBody, fontSize = 13.sp, color = colors.onSurfaceVariant)
                if (activeScript.lastFooter.isNotBlank()) {
                    Text(activeScript.lastFooter, fontSize = 11.sp, color = colors.primary)
                }
                if (lastError != null) {
                    Spacer(Modifier.height(4.dp))
                    Text("Ошибка: $lastError", fontSize = 11.sp, color = colors.error)
                }
                if (consoleOutput.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("print: $consoleOutput", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = colors.onSurfaceVariant)
                }
            }
        }
    }

    if (showNewScriptDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewScriptDialog = false },
            title = { Text("Новый Python-скрипт") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Название") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    val created = CustomWidgetScript(
                        id = UUID.randomUUID().toString(),
                        name = name.trim().ifBlank { "Скрипт ${scripts.size + 1}" },
                        code = """
                            title = f"{weekday} · {time}"
                            body = f"{city}: {temp} · Урок: {next_lesson}"
                            badge = f"{battery}%"
                            footer = f"День: {day_progress}%"
                        """.trimIndent(),
                        lastTitle = "Новый скрипт",
                        lastBody = "Нажмите «Запустить»",
                        lastBadge = "PY",
                        lastFooter = ""
                    )
                    val updatedList = scripts + created
                    store.saveCustomScripts(updatedList)
                    store.setActiveScriptId(created.id)
                    scripts = updatedList
                    activeScript = created
                    code = created.code
                    showNewScriptDialog = false
                }) { Text("Создать") }
            },
            dismissButton = { TextButton(onClick = { showNewScriptDialog = false }) { Text("Отмена") } }
        )
    }

    if (showAiPromptDialog) {
        AlertDialog(
            onDismissRequest = { showAiPromptDialog = false },
            title = { Text("Промпт для другой нейросети") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(aiPrompt, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = colors.onSurface)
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

private fun getBatteryPercent(context: Context): Int {
    val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
    val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (level >= 0 && scale > 0) (level * 100) / scale else 100
}
