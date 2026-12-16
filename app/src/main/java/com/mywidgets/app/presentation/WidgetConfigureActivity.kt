package com.mywidgets.app.presentation

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.presentation.components.WidgetThemePreviewCard
import com.mywidgets.app.presentation.state.DashboardSnapshot
import com.mywidgets.app.presentation.state.kindForProviderClassName
import com.mywidgets.app.presentation.state.loadSnapshotAsync
import com.mywidgets.app.presentation.state.refreshWidget
import com.mywidgets.app.presentation.theme.MyWidgetsTheme

/**
 * Universal widget configuration & reconfiguration screen.
 * Works across Android 8.0–16 and all OEM launchers (Xiaomi HyperOS/MIUI, Samsung One UI,
 * Huawei EMUI, ColorOS, Nothing OS, Pixel, Nova) so users can bind any Preset or Theme
 * directly to a specific placed widget instance.
 */
class WidgetConfigureActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val resultCancel = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(Activity.RESULT_CANCELED, resultCancel)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val appWidgetInfo = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)
        val kind = kindForProviderClassName(appWidgetInfo?.provider?.className) ?: WidgetKind.NEXT_LESSON
        val store = WidgetStore(this)

        // Seamless 1-tap pinning on Android 8–11 when user pinned from inside MyWidgets
        val pendingPreset = store.consumePendingPresetForPin(kind)
        if (pendingPreset != null) {
            applyAndFinish(store, kind, pendingPreset)
            return
        }

        setContent {
            val appTheme = remember { store.getAppThemeMode() }
            MyWidgetsTheme(mode = appTheme) {
                val colors = MaterialTheme.colorScheme
                var snapshot by remember { mutableStateOf<DashboardSnapshot?>(null) }
                val presets = remember { store.getPresets(kind) }

                LaunchedEffect(Unit) {
                    snapshot = loadSnapshotAsync(this@WidgetConfigureActivity, store)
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
                                Column {
                                    Text("Настройка виджета", fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                                    Text(kind.title, fontSize = 12.sp, color = colors.onSurfaceVariant)
                                }
                            },
                            actions = {
                                TextButton(onClick = { finish() }) {
                                    Text("Отмена")
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    val snap = snapshot
                    if (snap == null) {
                        Box(
                            modifier = Modifier.padding(innerPadding).fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    } else {
                        LazyColumn(
                            modifier = Modifier.padding(innerPadding).fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = colors.surface),
                                    border = BorderStroke(1.dp, colors.outline)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("Быстрый стиль для этого виджета", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(WidgetTheme.entries, key = { it.id }) { theme ->
                                                FilterChip(
                                                    selected = false,
                                                    onClick = { applyAndFinish(store, kind, "theme:${theme.id}") },
                                                    label = { Text(theme.label) }
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = { applyAndFinish(store, kind, null) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Использовать обычный (общая тема)")
                                        }
                                    }
                                }
                            }

                            if (presets.isNotEmpty()) {
                                item {
                                    Text(
                                        "Ваши сохранённые пресеты (${presets.size})",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                                items(presets, key = { it.id }) { preset ->
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                                        border = BorderStroke(1.dp, colors.outline)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(preset.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                                            WidgetThemePreviewCard(preset = preset, snapshot = snap)
                                            OutlinedButton(
                                                onClick = { applyAndFinish(store, kind, preset.id) },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Text("Применить «${preset.name}»")
                                            }
                                        }
                                    }
                                }
                            } else {
                                item {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Вы можете создавать свои цветовые и фото-пресеты в основном приложении MyWidgets.",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun applyAndFinish(store: WidgetStore, kind: WidgetKind, presetId: String?) {
        store.bindWidgetInstance(appWidgetId, presetId)
        refreshWidget(this, kind)
        val resultOk = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(Activity.RESULT_OK, resultOk)
        finish()
    }
}
