package com.mywidgets.app.presentation.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.BuildConfig
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.WeatherCodeMapper
import com.mywidgets.app.domain.model.CustomWidgetScript
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.domain.usecase.RunCustomWidgetScriptUseCase
import com.mywidgets.app.domain.usecase.ScriptContext
import com.mywidgets.app.widgets.CustomScriptWidgetProvider
import java.util.UUID

private data class ScriptVariableChip(
    val token: String,
    val hint: String
)

private data class PythonTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val code: String
)

private val INSERTABLE_VARIABLES = listOf(
    ScriptVariableChip("{time}", "время"),
    ScriptVariableChip("{next_lesson}", "урок"),
    ScriptVariableChip("{temp}", "погода"),
    ScriptVariableChip("{battery}", "заряд"),
    ScriptVariableChip("{day_progress}", "% дня"),
    ScriptVariableChip("{lessons_left}", "осталось"),
    ScriptVariableChip("{weekday}", "день"),
    ScriptVariableChip("{date}", "дата"),
    ScriptVariableChip("{city}", "город"),
    ScriptVariableChip("{weather}", "небо"),
    ScriptVariableChip("{owner}", "имя"),
    ScriptVariableChip("{water_ml}", "вода")
)

private val PYTHON_TEMPLATES = listOf(
    PythonTemplate(
        id = "study_day",
        title = "Учебный радар",
        subtitle = "Адаптивное приветствие, следующий урок и остаток дня",
        code = """
            if hour < 12:
                title = f"Утро · {next_lesson}"
            elif hour < 18:
                title = f"Урок: {next_lesson}"
            else:
                title = f"Вечер · {city}"
            body = f"День {day_progress}% · {temp} · Заряд {battery}%"
            badge = f"{lessons_left} ур."
            footer = f"{weekday}, {time}"
        """.trimIndent()
    ),
    PythonTemplate(
        id = "weather_battery",
        title = "Погода + Заряд",
        subtitle = "Город, температура, небо и предупреждение о низком заряде",
        code = """
            title = f"{city} · {temp}"
            if battery <= 20:
                body = f"Пора зарядить ({battery}%) · {weather}"
                badge = "LOW"
            else:
                body = f"{weather} · Батарея {battery}%"
                badge = f"{battery}%"
            footer = f"Обновлено в {time}"
        """.trimIndent()
    ),
    PythonTemplate(
        id = "minimal_clock",
        title = "Минимал-статус",
        subtitle = "Чистое время, день недели и процент прожитого дня",
        code = """
            title = f"{time} · {weekday}"
            body = f"Прошло {day_progress}% дня · {date}"
            badge = f"{day_progress}%"
            footer = f"След. урок: {next_lesson}"
        """.trimIndent()
    ),
    PythonTemplate(
        id = "focus_brief",
        title = "Короткий бриф",
        subtitle = "Всё важное в две строки без лишних деталей",
        code = """
            if lessons_left > 0:
                title = next_lesson
                badge = f"ещё {lessons_left}"
            else:
                title = "Уроки завершены"
                badge = "ГОТОВО"
            body = f"{temp}, {weather} · Заряд {battery}%"
            footer = f"{weekday} · {time}"
        """.trimIndent()
    ),
    PythonTemplate(
        id = "owner_water",
        title = "Профиль и вода",
        subtitle = "Имя из «Обо мне», вода за день, город и температура",
        code = """
            title = f"{owner} · {time}"
            body = f"Вода: {water_ml} мл · {temp} ({city})"
            badge = f"{battery}%"
            footer = owner_bio
        """.trimIndent()
    )
)

@Composable
fun PythonStudioScreen(store: WidgetStore, externalReloadTick: Int = 0) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val runner = remember { RunCustomWidgetScriptUseCase() }
    val colors = MaterialTheme.colorScheme

    var scripts by remember { mutableStateOf(store.getCustomScripts()) }
    var activeScript by remember { mutableStateOf(store.getActiveScript()) }
    var codeValue by remember(activeScript.id) {
        mutableStateOf(TextFieldValue(activeScript.code, TextRange(activeScript.code.length)))
    }
    var consoleOutput by remember { mutableStateOf("") }
    var lastError by remember { mutableStateOf<String?>(null) }
    var showAiPromptDialog by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var showNewScriptDialog by remember { mutableStateOf(false) }

    LaunchedEffect(externalReloadTick) {
        scripts = store.getCustomScripts()
        activeScript = store.getActiveScript()
        codeValue = TextFieldValue(activeScript.code, TextRange(activeScript.code.length))
    }

    fun insertTokenAtCursor(token: String) {
        val text = codeValue.text
        val start = codeValue.selection.min.coerceIn(0, text.length)
        val end = codeValue.selection.max.coerceIn(0, text.length)
        val updated = buildString(text.length + token.length) {
            append(text, 0, start)
            append(token)
            append(text, end, text.length)
        }
        val nextCursor = start + token.length
        codeValue = TextFieldValue(updated, TextRange(nextCursor))
    }

    fun runAndSaveCode(codeToRun: String) {
        val battery = getBatteryPercent(context)
        val summary = GetNextLessonUseCase()(store.getLessons())
        val weather = store.getWeather()
        val (_, cond) = WeatherCodeMapper.describe(weather.weatherCode)
        val tempStr = if (weather.updatedAtEpochMs > 0L) {
            WeatherCodeMapper.formatTemperature(weather.temperatureC, store.isUseFahrenheit())
        } else "--°"
        val owner = store.getOwnerProfile()
        val water = store.getWaterState()

        val res = runner(
            code = codeToRun,
            ctx = ScriptContext(
                batteryPercent = battery,
                nextLesson = summary.currentOrNext?.subject ?: "Нет уроков",
                lessonsLeft = summary.remainingCount,
                temperature = tempStr,
                weatherCondition = cond,
                city = weather.city,
                ownerName = owner.name,
                ownerBio = owner.bio,
                waterMl = water.currentMl
            )
        )
        val updated = activeScript.copy(
            code = codeToRun,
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
    }

    val aiPrompt = remember {
        """
Ты пишешь код для живого виджета в Android-приложении MyWidgets v${BuildConfig.VERSION_NAME} на встроенном Python-движке.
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
   - owner (имя из профиля), owner_bio (статус), water_ml (вода за день в мл)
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
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header action strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = { showTemplatesDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Шаблоны", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = { showAiPromptDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Промпт ИИ", fontSize = 12.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showNewScriptDialog = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Новый скрипт", tint = colors.primary)
                }
                if (scripts.size > 1) {
                    IconButton(onClick = {
                        val remaining = scripts.filterNot { it.id == activeScript.id }
                        store.saveCustomScripts(remaining)
                        scripts = store.getCustomScripts()
                        activeScript = scripts.first()
                        store.setActiveScriptId(activeScript.id)
                        codeValue = TextFieldValue(activeScript.code, TextRange(activeScript.code.length))
                        lastError = null
                        CustomScriptWidgetProvider.updateAll(context)
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Удалить текущий скрипт", tint = colors.onSurfaceVariant)
                    }
                }
            }
        }

        // Script selector chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(scripts, key = { it.id }) { s ->
                FilterChip(
                    selected = s.id == activeScript.id,
                    onClick = {
                        store.setActiveScriptId(s.id)
                        activeScript = s
                        codeValue = TextFieldValue(s.code, TextRange(s.code.length))
                        lastError = null
                        CustomScriptWidgetProvider.updateAll(context)
                    },
                    label = { Text(s.name, fontSize = 12.sp) }
                )
            }
        }

        // 1-tap insertable variable chips for phone keyboard ergonomics
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Вставить переменную в курсор",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(INSERTABLE_VARIABLES, key = { it.token }) { chip ->
                    AssistChip(
                        onClick = { insertTokenAtCursor(chip.token) },
                        label = {
                            Text(
                                text = chip.token,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = colors.surfaceVariant,
                            labelColor = colors.primary
                        ),
                        border = BorderStroke(1.dp, colors.outline)
                    )
                }
            }
        }

        // Code editor
        OutlinedTextField(
            value = codeValue,
            onValueChange = { codeValue = it },
            modifier = Modifier.fillMaxWidth().weight(1f),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 19.sp
            ),
            placeholder = {
                Text(
                    "title = f\"Привет · {time}\"\nbody = f\"Урок: {next_lesson}\"",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            },
            shape = RoundedCornerShape(16.dp)
        )

        Button(
            onClick = {
                runAndSaveCode(codeValue.text)
                Toast.makeText(context, "Python-виджет обновлён", Toast.LENGTH_SHORT).show()
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Запустить и обновить виджет")
        }

        // Live widget result preview
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            border = BorderStroke(1.dp, if (lastError != null) colors.error else colors.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = activeScript.lastTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (activeScript.lastBadge.isNotBlank()) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (lastError != null) colors.errorContainer else colors.primaryContainer
                        ) {
                            Text(
                                text = activeScript.lastBadge,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lastError != null) colors.onErrorContainer else colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = activeScript.lastBody,
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (activeScript.lastFooter.isNotBlank()) {
                    Text(
                        text = activeScript.lastFooter,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lastError != null) {
                    Spacer(Modifier.height(2.dp))
                    Text("Ошибка: $lastError", fontSize = 11.sp, color = colors.error)
                }
                if (consoleOutput.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "print: $consoleOutput",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showTemplatesDialog) {
        AlertDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = { Text("Готовые шаблоны") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Выберите шаблон, чтобы подставить рабочий код в редактор и сразу запустить его:",
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant
                    )
                    PYTHON_TEMPLATES.forEach { tpl ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    codeValue = TextFieldValue(tpl.code, TextRange(tpl.code.length))
                                    runAndSaveCode(tpl.code)
                                    Toast.makeText(context, "Шаблон «${tpl.title}» применён", Toast.LENGTH_SHORT).show()
                                    showTemplatesDialog = false
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(tpl.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colors.onSurface)
                                Text(tpl.subtitle, fontSize = 12.sp, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTemplatesDialog = false }) { Text("Закрыть") }
            }
        )
    }

    if (showNewScriptDialog) {
        var name by remember { mutableStateOf("") }
        var chosenTemplate by remember { mutableStateOf(PYTHON_TEMPLATES.first()) }
        AlertDialog(
            onDismissRequest = { showNewScriptDialog = false },
            title = { Text("Новый Python-скрипт") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Название скрипта") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Стартовый шаблон:", fontSize = 12.sp, color = colors.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(PYTHON_TEMPLATES, key = { it.id }) { tpl ->
                            FilterChip(
                                selected = chosenTemplate.id == tpl.id,
                                onClick = { chosenTemplate = tpl },
                                label = { Text(tpl.title, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val created = CustomWidgetScript(
                        id = UUID.randomUUID().toString(),
                        name = name.trim().ifBlank { "Скрипт ${scripts.size + 1}" },
                        code = chosenTemplate.code,
                        lastTitle = chosenTemplate.title,
                        lastBody = "Нажмите «Запустить»",
                        lastBadge = "PY",
                        lastFooter = ""
                    )
                    val updatedList = scripts + created
                    store.saveCustomScripts(updatedList)
                    store.setActiveScriptId(created.id)
                    scripts = updatedList
                    activeScript = created
                    codeValue = TextFieldValue(created.code, TextRange(created.code.length))
                    lastError = null
                    showNewScriptDialog = false
                }) { Text("Создать") }
            },
            dismissButton = { TextButton(onClick = { showNewScriptDialog = false }) { Text("Отмена") } }
        )
    }

    if (showAiPromptDialog) {
        AlertDialog(
            onDismissRequest = { showAiPromptDialog = false },
            title = { Text("Промпт для нейросети") },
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
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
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
