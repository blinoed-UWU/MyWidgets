package com.mywidgets.app.presentation.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.presentation.components.WidgetPreviewSize
import com.mywidgets.app.presentation.components.WidgetSizePreviewSelector
import com.mywidgets.app.presentation.components.WidgetThemePreviewCard
import com.mywidgets.app.presentation.components.parseComposeColor
import com.mywidgets.app.presentation.state.DashboardSnapshot
import com.mywidgets.app.presentation.state.getActiveWidgetIds
import com.mywidgets.app.presentation.state.pinWidget
import com.mywidgets.app.presentation.state.refreshWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private enum class ColorRole(val label: String, val swatches: List<String>) {
    BACKGROUND(
        label = "Фон",
        swatches = listOf(
            "#0A0B0F", "#16161A", "#1C2232", "#1E1410", "#10241D",
            "#25142B", "#FFFFFF", "#F6F4EF", "#EAF0FA", "#FEF3C7"
        )
    ),
    PRIMARY_TEXT(
        label = "Текст",
        swatches = listOf(
            "#FFFFFF", "#F8FAFC", "#FEF3C7", "#E0E7FF", "#D1FAE5",
            "#0F172A", "#1A1D24", "#1F2937", "#3F2A1D", "#1E3A8A"
        )
    ),
    SECONDARY_TEXT(
        label = "Подписи",
        swatches = listOf(
            "#9CA3AF", "#94A3B8", "#CBD5E1", "#D6B48F", "#A7F3D0",
            "#475569", "#5D6575", "#6B7280", "#78350F", "#4338CA"
        )
    ),
    ACCENT(
        label = "Акцент",
        swatches = listOf(
            "#6E8EFF", "#2F50D8", "#D71921", "#F59E0B", "#10B981",
            "#06B6D4", "#EC4899", "#A855F7", "#F97316", "#111827"
        )
    )
}

private data class StarterPalette(
    val id: String,
    val name: String,
    val baseTheme: WidgetTheme,
    val bgHex: String,
    val primaryHex: String,
    val secondaryHex: String,
    val accentHex: String,
    val previewDotBg: Color,
    val previewDotAccent: Color
)

private val STARTER_PALETTES = listOf(
    StarterPalette(
        id = "oled_black",
        name = "Чёрный OLED",
        baseTheme = WidgetTheme.OLED,
        bgHex = "#000000",
        primaryHex = "#FFFFFF",
        secondaryHex = "#B0B0B6",
        accentHex = "#FFFFFF",
        previewDotBg = Color(0xFF000000),
        previewDotAccent = Color(0xFFFFFFFF)
    ),
    StarterPalette(
        id = "liquid_glass",
        name = "Liquid Glass",
        baseTheme = WidgetTheme.LIQUID_GLASS,
        bgHex = "",
        primaryHex = "",
        secondaryHex = "",
        accentHex = "#2997FF",
        previewDotBg = Color(0xFFDBEAFE),
        previewDotAccent = Color(0xFF2997FF)
    ),
    StarterPalette(
        id = "frosted_glass",
        name = "Матовое стекло",
        baseTheme = WidgetTheme.BLUR,
        bgHex = "",
        primaryHex = "",
        secondaryHex = "",
        accentHex = "#5B7CFA",
        previewDotBg = Color(0xFFDCE5F8),
        previewDotAccent = Color(0xFF5B7CFA)
    ),
    StarterPalette(
        id = "nordic_paper",
        name = "Nordic Paper",
        baseTheme = WidgetTheme.LIGHT,
        bgHex = "#F6F4EF",
        primaryHex = "#1A1D24",
        secondaryHex = "#5D6575",
        accentHex = "#2F50D8",
        previewDotBg = Color(0xFFF6F4EF),
        previewDotAccent = Color(0xFF2F50D8)
    ),
    StarterPalette(
        id = "sunset_amber",
        name = "Sunset Amber",
        baseTheme = WidgetTheme.DARK,
        bgHex = "#1E1410",
        primaryHex = "#FEF3C7",
        secondaryHex = "#D6B48F",
        accentHex = "#F59E0B",
        previewDotBg = Color(0xFF1E1410),
        previewDotAccent = Color(0xFFF59E0B)
    ),
    StarterPalette(
        id = "nothing_red",
        name = "Nothing Red",
        baseTheme = WidgetTheme.OLED,
        bgHex = "#000000",
        primaryHex = "#FFFFFF",
        secondaryHex = "#9CA3AF",
        accentHex = "#D71921",
        previewDotBg = Color(0xFF000000),
        previewDotAccent = Color(0xFFD71921)
    ),
    StarterPalette(
        id = "mono_ink",
        name = "Контраст Ink",
        baseTheme = WidgetTheme.MONO_INK,
        bgHex = "#FFFFFF",
        primaryHex = "#000000",
        secondaryHex = "#3F3F46",
        accentHex = "#000000",
        previewDotBg = Color(0xFFFFFFFF),
        previewDotAccent = Color(0xFF000000)
    ),
    StarterPalette(
        id = "nord_frost",
        name = "Норд Frost",
        baseTheme = WidgetTheme.NORD,
        bgHex = "#1E2638",
        primaryHex = "#ECEFF4",
        secondaryHex = "#A5B4C7",
        accentHex = "#88C0D0",
        previewDotBg = Color(0xFF1E2638),
        previewDotAccent = Color(0xFF88C0D0)
    ),
    StarterPalette(
        id = "emerald_velvet",
        name = "Изумруд Velvet",
        baseTheme = WidgetTheme.EMERALD,
        bgHex = "#0A2019",
        primaryHex = "#ECFDF5",
        secondaryHex = "#86B8A7",
        accentHex = "#34D399",
        previewDotBg = Color(0xFF0A2019),
        previewDotAccent = Color(0xFF34D399)
    )
)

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
    var previewSize by remember { mutableStateOf(WidgetPreviewSize.SIZE_4X1) }
    val activeIds = remember(kind) { getActiveWidgetIds(context, kind) }

    if (editingPreset != null) {
        PresetEditorDialog(
            initial = editingPreset!!,
            snapshot = snapshot,
            initialPreviewSize = previewSize,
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
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Студия пресетов", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (activeIds.isNotEmpty()) "${kind.title} · на экране: ${activeIds.size}" else kind.title,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Предпросмотр сетки:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant
                )
                WidgetSizePreviewSelector(
                    selected = previewSize,
                    onSelect = { previewSize = it }
                )

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                    border = BorderStroke(1.dp, colors.outline)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Обычный стиль",
                                modifier = Modifier.weight(1f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = colors.onSurface
                            )
                            Button(
                                onClick = { pinWidget(context, store, kind, null) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("На экран", fontSize = 12.sp)
                            }
                        }
                        WidgetThemePreviewCard(
                            preset = WidgetPreset(
                                id = "default_${kind.id}",
                                kind = kind,
                                name = "Обычный",
                                baseTheme = store.getWidgetTheme(kind)
                            ),
                            snapshot = snapshot,
                            previewSize = previewSize
                        )
                    }
                }

                presets.forEach { preset ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant),
                        border = BorderStroke(1.dp, colors.outline)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    preset.name,
                                    modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { editingPreset = preset }) {
                                    Icon(
                                        Icons.Rounded.Edit,
                                        contentDescription = "Редактировать пресет ${preset.name}",
                                        modifier = Modifier.size(19.dp),
                                        tint = colors.primary
                                    )
                                }
                                IconButton(onClick = {
                                    store.deletePreset(preset.id)
                                    presets = store.getPresets(kind)
                                    refreshWidget(context, kind)
                                    onChanged()
                                }) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Удалить пресет ${preset.name}",
                                        modifier = Modifier.size(19.dp),
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            }
                            WidgetThemePreviewCard(
                                preset = preset,
                                snapshot = snapshot,
                                previewSize = previewSize
                            )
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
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
    initialPreviewSize: WidgetPreviewSize = WidgetPreviewSize.SIZE_4X1,
    onSave: (WidgetPreset) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    var name by remember { mutableStateOf(initial.name) }
    var baseTheme by remember { mutableStateOf(initial.baseTheme) }
    var bgColor by remember { mutableStateOf(initial.bgColorHex ?: "") }
    var primaryColor by remember { mutableStateOf(initial.primaryTextColorHex ?: "") }
    var secondaryColor by remember { mutableStateOf(initial.secondaryTextColorHex ?: "") }
    var accentColor by remember { mutableStateOf(initial.accentColorHex ?: "") }
    var customText by remember { mutableStateOf(initial.customText) }
    var imagePath by remember { mutableStateOf(initial.imagePath) }
    var isImportingImage by remember { mutableStateOf(false) }

    var previewSize by remember { mutableStateOf(initialPreviewSize) }
    var selectedRole by remember { mutableStateOf(ColorRole.BACKGROUND) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            isImportingImage = true
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) { copyImageToAppDir(context, uri) }
                isImportingImage = false
                if (savedPath != null) {
                    imagePath = savedPath
                } else {
                    Toast.makeText(context, "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val bgInvalid = bgColor.isNotBlank() && parseComposeColor(bgColor) == null
    val primaryInvalid = primaryColor.isNotBlank() && parseComposeColor(primaryColor) == null
    val secondaryInvalid = secondaryColor.isNotBlank() && parseComposeColor(secondaryColor) == null
    val accentInvalid = accentColor.isNotBlank() && parseComposeColor(accentColor) == null
    val hasAnyInvalidHex = bgInvalid || primaryInvalid || secondaryInvalid || accentInvalid

    val activeHex = when (selectedRole) {
        ColorRole.BACKGROUND -> bgColor
        ColorRole.PRIMARY_TEXT -> primaryColor
        ColorRole.SECONDARY_TEXT -> secondaryColor
        ColorRole.ACCENT -> accentColor
    }
    val activeHexInvalid = when (selectedRole) {
        ColorRole.BACKGROUND -> bgInvalid
        ColorRole.PRIMARY_TEXT -> primaryInvalid
        ColorRole.SECONDARY_TEXT -> secondaryInvalid
        ColorRole.ACCENT -> accentInvalid
    }
    fun setActiveHex(value: String) {
        when (selectedRole) {
            ColorRole.BACKGROUND -> bgColor = value
            ColorRole.PRIMARY_TEXT -> primaryColor = value
            ColorRole.SECONDARY_TEXT -> secondaryColor = value
            ColorRole.ACCENT -> accentColor = value
        }
    }

    fun normalizeHexOrNull(raw: String): String? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        val withHash = if (t.startsWith("#")) t else "#$t"
        return withHash.uppercase()
    }

    val draft = WidgetPreset(
        id = initial.id,
        kind = initial.kind,
        name = name.ifBlank { "Пресет" },
        baseTheme = baseTheme,
        bgColorHex = normalizeHexOrNull(bgColor),
        primaryTextColorHex = normalizeHexOrNull(primaryColor),
        secondaryTextColorHex = normalizeHexOrNull(secondaryColor),
        accentColorHex = normalizeHexOrNull(accentColor),
        customText = customText,
        imagePath = imagePath
    )

    val hasAnyCustomColors = bgColor.isNotBlank() || primaryColor.isNotBlank() ||
        secondaryColor.isNotBlank() || accentColor.isNotBlank()

    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("Редактор пресета", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Size Previewer
                WidgetSizePreviewSelector(
                    selected = previewSize,
                    onSelect = { previewSize = it }
                )
                WidgetThemePreviewCard(
                    preset = draft,
                    snapshot = snapshot,
                    previewSize = previewSize
                )

                // 1-Tap Curated Starter Palettes
                Text(
                    "Готовые палитры (в 1 нажатие)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(STARTER_PALETTES, key = { it.id }) { pal ->
                        val isMatch = baseTheme == pal.baseTheme &&
                            bgColor.equals(pal.bgHex, ignoreCase = true) &&
                            primaryColor.equals(pal.primaryHex, ignoreCase = true) &&
                            secondaryColor.equals(pal.secondaryHex, ignoreCase = true) &&
                            accentColor.equals(pal.accentHex, ignoreCase = true)
                        FilterChip(
                            selected = isMatch,
                            onClick = {
                                baseTheme = pal.baseTheme
                                bgColor = pal.bgHex
                                primaryColor = pal.primaryHex
                                secondaryColor = pal.secondaryHex
                                accentColor = pal.accentHex
                            },
                            leadingIcon = {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(pal.previewDotBg)
                                            .border(0.75.dp, colors.outline, CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(pal.previewDotAccent)
                                    )
                                }
                            },
                            label = { Text(pal.name, fontSize = 11.sp) }
                        )
                    }
                }

                HorizontalDivider()

                // Base theme selector
                Text("Базовая тема", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WidgetTheme.entries, key = { it.id }) { t ->
                        FilterChip(
                            selected = baseTheme == t,
                            onClick = { baseTheme = t },
                            label = { Text(t.label, fontSize = 11.sp) }
                        )
                    }
                }

                // 4-Role Color Picker with segmented role selector + swatches + instant Reset
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Цвета элементов", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                    if (hasAnyCustomColors) {
                        TextButton(
                            onClick = {
                                bgColor = ""
                                primaryColor = ""
                                secondaryColor = ""
                                accentColor = ""
                            }
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("Сбросить все", fontSize = 11.sp)
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ColorRole.entries, key = { it.name }) { role ->
                        val roleHex = when (role) {
                            ColorRole.BACKGROUND -> bgColor
                            ColorRole.PRIMARY_TEXT -> primaryColor
                            ColorRole.SECONDARY_TEXT -> secondaryColor
                            ColorRole.ACCENT -> accentColor
                        }
                        val roleInvalid = when (role) {
                            ColorRole.BACKGROUND -> bgInvalid
                            ColorRole.PRIMARY_TEXT -> primaryInvalid
                            ColorRole.SECONDARY_TEXT -> secondaryInvalid
                            ColorRole.ACCENT -> accentInvalid
                        }
                        val dotColor = parseComposeColor(roleHex)
                        val isRoleSelected = selectedRole == role
                        FilterChip(
                            selected = isRoleSelected,
                            onClick = { selectedRole = role },
                            leadingIcon = when {
                                roleInvalid -> {
                                    {
                                        Icon(
                                            Icons.Rounded.ErrorOutline,
                                            contentDescription = "Неверный HEX для ${role.label}",
                                            tint = colors.error,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                dotColor != null -> {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                                .border(0.75.dp, colors.outline, CircleShape)
                                        )
                                    }
                                }
                                else -> null
                            },
                            colors = if (roleInvalid) {
                                FilterChipDefaults.filterChipColors(
                                    labelColor = colors.error,
                                    selectedLabelColor = colors.error,
                                    selectedContainerColor = colors.errorContainer.copy(alpha = 0.55f)
                                )
                            } else {
                                FilterChipDefaults.filterChipColors()
                            },
                            border = if (roleInvalid) {
                                FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isRoleSelected,
                                    borderColor = colors.error,
                                    selectedBorderColor = colors.error,
                                    borderWidth = 1.5.dp,
                                    selectedBorderWidth = 1.5.dp
                                )
                            } else {
                                FilterChipDefaults.filterChipBorder(enabled = true, selected = isRoleSelected)
                            },
                            label = { Text(role.label, fontSize = 11.sp) }
                        )
                    }
                }
                if (hasAnyInvalidHex && !activeHexInvalid) {
                    Text(
                        "Исправьте неверный HEX-код на вкладке с красной отметкой.",
                        fontSize = 11.sp,
                        color = colors.error
                    )
                }

                // Swatch strip for the selected color role (48dp touch targets with crisp 34dp visual discs)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // First item: "Auto / Reset" swatch for current role
                    item(key = "reset_role") {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { setActiveHex("") }
                                .semantics { contentDescription = "Сбросить цвет роли ${selectedRole.label}" },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceVariant,
                                border = BorderStroke(
                                    width = if (activeHex.isBlank()) 2.dp else 1.dp,
                                    color = if (activeHex.isBlank()) colors.primary else colors.outline
                                ),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp),
                                        tint = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    items(selectedRole.swatches, key = { "${selectedRole.name}_$it" }) { hex ->
                        val parsed = parseComposeColor(hex) ?: Color.Gray
                        val isChosen = activeHex.trim().equals(hex, ignoreCase = true)
                        val checkTint = if (parsed.luminance() > 0.5f) Color(0xFF0F172A) else Color.White
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button) { setActiveHex(hex) }
                                .semantics { contentDescription = "Цвет $hex для ${selectedRole.label}" },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(parsed)
                                    .border(
                                        width = if (isChosen) 2.5.dp else 1.dp,
                                        color = if (isChosen) colors.primary else colors.outline,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isChosen) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = checkTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Exact HEX input for the currently selected role (with validation & reset)
                OutlinedTextField(
                    value = activeHex,
                    onValueChange = { setActiveHex(it) },
                    label = { Text("${selectedRole.label} (#HEX, пусто = авто)") },
                    singleLine = true,
                    isError = activeHexInvalid,
                    supportingText = if (activeHexInvalid) {
                        { Text("Введите 6-значный цвет, например #16161A", fontSize = 11.sp) }
                    } else null,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название пресета") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customText,
                    onValueChange = { customText = it },
                    label = { Text("Своя подпись на виджете (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        enabled = !isImportingImage,
                        onClick = { imagePicker.launch("image/*") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isImportingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (imagePath == null) "Фото на фон" else "Сменить фото", fontSize = 12.sp)
                        }
                    }
                    if (imagePath != null) {
                        TextButton(onClick = { imagePath = null }) { Text("Убрать фото") }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !hasAnyInvalidHex && !isImportingImage,
                onClick = { onSave(draft) }
            ) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Отмена") }
        }
    )
}

/**
 * Copies and downsamples the user-picked gallery image into app-private preset storage off the UI thread,
 * applying EXIF rotation so both home-screen widgets and Compose previews display upright thumbnails.
 */
private fun copyImageToAppDir(context: Context, uri: Uri): String? = runCatching {
    val dir = File(context.filesDir, "preset_images").apply { mkdirs() }
    val tempFile = File(dir, "tmp_${System.currentTimeMillis()}.img")
    context.contentResolver.openInputStream(uri)?.use { input ->
        tempFile.outputStream().use { output -> input.copyTo(output) }
    } ?: return null

    val maxDim = 960
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(tempFile.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        tempFile.delete()
        return null
    }

    var sample = 1
    while (bounds.outWidth / (sample * 2) >= maxDim && bounds.outHeight / (sample * 2) >= maxDim) {
        sample *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = BitmapFactory.decodeFile(tempFile.absolutePath, decodeOpts)
    val rotation = runCatching {
        when (ExifInterface(tempFile.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)
    tempFile.delete()

    raw ?: return null
    val oriented = if (rotation != 0f) {
        val m = Matrix().apply { postRotate(rotation) }
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
            if (it !== raw) raw.recycle()
        }
    } else {
        raw
    }

    val scale = minOf(maxDim.toFloat() / oriented.width.coerceAtLeast(1), maxDim.toFloat() / oriented.height.coerceAtLeast(1), 1f)
    val finalBmp = if (scale < 1f) {
        Bitmap.createScaledBitmap(
            oriented,
            (oriented.width * scale).toInt().coerceAtLeast(1),
            (oriented.height * scale).toInt().coerceAtLeast(1),
            true
        ).also { if (it !== oriented) oriented.recycle() }
    } else {
        oriented
    }

    val out = File(dir, "bg_${System.currentTimeMillis()}.jpg")
    out.outputStream().use { stream ->
        finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, stream)
    }
    finalBmp.recycle()
    out.absolutePath
}.getOrNull()
