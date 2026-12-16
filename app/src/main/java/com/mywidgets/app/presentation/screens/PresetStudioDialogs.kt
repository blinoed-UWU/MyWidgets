package com.mywidgets.app.presentation.screens

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.presentation.components.WidgetThemePreviewCard
import com.mywidgets.app.presentation.state.DashboardSnapshot
import com.mywidgets.app.presentation.state.getActiveWidgetIds
import com.mywidgets.app.presentation.state.pinWidget
import com.mywidgets.app.presentation.state.refreshWidget
import java.io.File
import java.util.UUID

@Composable
fun PresetManagerDialog(
    kind: WidgetKind,
    store: WidgetStore,
    snapshot: DashboardSnapshot,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    var presets by remember { mutableStateOf(store.getPresets(kind)) }
    var editingPreset by remember { mutableStateOf<WidgetPreset?>(null) }
    val activeIds = remember(kind) { getActiveWidgetIds(context, kind) }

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
                    color = colors.onSurfaceVariant
                )

                Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Обычный пресет", modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium, color = colors.onSurface)
                        Button(onClick = { pinWidget(context, store, kind, null) }) {
                            Text("На экран", fontSize = 12.sp)
                        }
                    }
                }

                presets.forEach { preset ->
                    Card(colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(preset.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = colors.onSurface)
                                IconButton(onClick = { editingPreset = preset }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Редактировать", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = {
                                    store.deletePreset(preset.id)
                                    presets = store.getPresets(kind)
                                    refreshWidget(context, kind)
                                    onChanged()
                                }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Удалить", modifier = Modifier.size(16.dp))
                                }
                            }
                            WidgetThemePreviewCard(preset = preset, snapshot = snapshot)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { pinWidget(context, store, kind, preset.id) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("На экран", fontSize = 12.sp)
                                }
                                if (activeIds.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            activeIds.forEach { wid -> store.bindWidgetInstance(wid, preset.id) }
                                            refreshWidget(context, kind)
                                            Toast.makeText(context, "Применено ко всем на экране (${activeIds.size})", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Ко всем (${activeIds.size})", fontSize = 11.sp)
                                    }
                                }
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
    val colors = MaterialTheme.colorScheme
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

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetTheme.entries, key = { it.id }) { t ->
                        FilterChip(selected = baseTheme == t, onClick = { baseTheme = t }, label = { Text(t.label, fontSize = 11.sp) })
                    }
                }

                Text("Быстрый цвет фона:", fontSize = 12.sp, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(swatches) { hex ->
                        val parsed = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrNull() ?: Color.Gray
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(parsed)
                                .border(1.dp, colors.outline, CircleShape)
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

private fun copyImageToAppDir(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "preset_images").apply { mkdirs() }
    val out = File(dir, "bg_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        out.outputStream().use { output -> input.copyTo(output) }
    }
    out.absolutePath
}.getOrNull()
