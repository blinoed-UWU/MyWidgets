package com.mywidgets.app.presentation.screens

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.domain.usecase.RunCustomWidgetScriptUseCase
import com.mywidgets.app.domain.usecase.ScriptContext
import com.mywidgets.app.widgets.CustomScriptWidgetProvider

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

private fun getBatteryPercent(context: Context): Int {
    val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
    val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (level >= 0 && scale > 0) (level * 100) / scale else 100
}
