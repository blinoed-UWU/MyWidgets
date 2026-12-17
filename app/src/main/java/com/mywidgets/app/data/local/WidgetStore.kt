package com.mywidgets.app.data.local

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import com.mywidgets.app.domain.model.AppThemeMode
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.CountdownEvent
import com.mywidgets.app.domain.model.CustomWidgetScript
import com.mywidgets.app.domain.model.DicePhase
import com.mywidgets.app.domain.model.DiceRollState
import com.mywidgets.app.domain.model.FocusTask
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.HabitItem
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.model.QuickLaunchShortcut
import com.mywidgets.app.domain.model.QuickNote
import com.mywidgets.app.domain.model.TodoItem
import com.mywidgets.app.domain.model.WeatherSnapshot
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.domain.usecase.DateParser
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.util.UUID

class WidgetStore(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences("my_widgets_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LESSONS = "lessons_json"
        private const val KEY_SCHEDULE_SYNC_URL = "schedule_sync_url"
        private const val KEY_LAST_MOYA_SHKOLA_SYNC = "moya_shkola_sync"
        private const val KEY_CUSTOM_SCRIPTS = "custom_scripts_json"
        private const val KEY_ACTIVE_SCRIPT_ID = "active_script_id"
        private const val KEY_QUICK_NOTES = "quick_notes_json"
        private const val KEY_ACTIVE_NOTE_INDEX = "active_note_index"
        private const val KEY_TIMER_RUNNING = "timer_running"
        private const val KEY_TIMER_DURATION = "timer_duration"
        private const val KEY_TIMER_REMAINING = "timer_remaining"
        private const val KEY_TIMER_END_EPOCH = "timer_end_epoch"
        private const val KEY_TIMER_COMPLETED = "timer_completed"
        private const val KEY_HABITS = "habits_json"
        private const val KEY_ACTIVE_HABIT_INDEX = "active_habit_index"
        private const val KEY_COUNTDOWN = "countdown_json"
        private const val KEY_TODOS = "todos_json"
        private const val KEY_PRESETS = "widget_presets_json"
        private const val KEY_BG_ENGINE_ENABLED = "bg_engine_enabled"
        private const val KEY_ASCII_SHAPE = "ascii_shape"
        private const val KEY_DICE_PHASE = "dice_phase"
        private const val KEY_DICE_VALUE = "dice_value"
        private const val KEY_DICE_STARTED_AT = "dice_started_at"
        private const val KEY_QUICK_COUNTER_LABEL = "quick_counter_label"
        private const val KEY_QUICK_COUNTER_VAL = "quick_counter_val"
        private const val KEY_QUOTE_INDEX = "quote_index"
        private const val KEY_APP_THEME_MODE = "app_theme_mode"
        private const val KEY_FOCUS_TASK_TITLE = "focus_task_title"
        private const val KEY_FOCUS_TASK_DONE = "focus_task_done"
        private const val KEY_WEATHER_JSON = "weather_snapshot_json"
        private const val KEY_QUICK_LAUNCH_JSON = "quick_launch_json"
        private const val KEY_LAST_UPDATE_CHECK_MS = "last_auto_update_check_ms"
    }

    // --- Auto Update Throttle ---
    fun getLastAutoUpdateCheckMs(): Long = prefs.getLong(KEY_LAST_UPDATE_CHECK_MS, 0L)

    fun setLastAutoUpdateCheckMs(ts: Long) {
        prefs.edit().putLong(KEY_LAST_UPDATE_CHECK_MS, ts).apply()
    }

    // --- App Theme ---
    fun getAppThemeMode(): AppThemeMode =
        AppThemeMode.fromId(prefs.getString(KEY_APP_THEME_MODE, AppThemeMode.AUTO.id))

    fun setAppThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_APP_THEME_MODE, mode.id).apply()
    }

    // --- Weather ---
    fun getWeather(): WeatherSnapshot {
        val raw = prefs.getString(KEY_WEATHER_JSON, null) ?: return WeatherSnapshot()
        return runCatching {
            val obj = JSONObject(raw)
            WeatherSnapshot(
                city = obj.optString("city", "Москва").ifBlank { "Москва" },
                latitude = obj.optDouble("latitude", 55.7558),
                longitude = obj.optDouble("longitude", 37.6173),
                temperatureC = obj.optDouble("temperatureC", 0.0),
                feelsLikeC = obj.optDouble("feelsLikeC", 0.0),
                windSpeedMs = obj.optDouble("windSpeedMs", 0.0),
                weatherCode = obj.optInt("weatherCode", 0),
                updatedAtEpochMs = obj.optLong("updatedAtEpochMs", 0L)
            )
        }.getOrElse { WeatherSnapshot() }
    }

    fun saveWeather(snapshot: WeatherSnapshot) {
        val obj = JSONObject().apply {
            put("city", snapshot.city)
            put("latitude", snapshot.latitude)
            put("longitude", snapshot.longitude)
            put("temperatureC", snapshot.temperatureC)
            put("feelsLikeC", snapshot.feelsLikeC)
            put("windSpeedMs", snapshot.windSpeedMs)
            put("weatherCode", snapshot.weatherCode)
            put("updatedAtEpochMs", snapshot.updatedAtEpochMs)
        }
        prefs.edit().putString(KEY_WEATHER_JSON, obj.toString()).apply()
    }

    // --- Quick Launch Dock ---
    fun getQuickLaunchShortcuts(): List<QuickLaunchShortcut> {
        val raw = prefs.getString(KEY_QUICK_LAUNCH_JSON, null)
        if (raw.isNullOrBlank()) {
            return defaultQuickLaunchShortcuts()
        }
        return runCatching {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val label = obj.optString("label").ifBlank { return@mapNotNull null }
                val pkg = obj.optString("packageName").ifBlank { return@mapNotNull null }
                QuickLaunchShortcut(label, pkg)
            }
            if (parsed.isEmpty()) defaultQuickLaunchShortcuts() else parsed.take(4)
        }.getOrElse { defaultQuickLaunchShortcuts() }
    }

    fun saveQuickLaunchShortcuts(items: List<QuickLaunchShortcut>) {
        val arr = JSONArray()
        items.take(4).forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("label", s.label)
                    put("packageName", s.packageName)
                }
            )
        }
        prefs.edit().putString(KEY_QUICK_LAUNCH_JSON, arr.toString()).apply()
    }

    private fun defaultQuickLaunchShortcuts(): List<QuickLaunchShortcut> {
        val pm = appContext.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val installed = runCatching { pm.queryIntentActivities(intent, 0) }.getOrElse { emptyList() }
        val preferred = listOf(
            "org.telegram.messenger" to "Telegram",
            "com.android.chrome" to "Браузер",
            "com.google.android.deskclock" to "Часы",
            "com.android.settings" to "Настройки"
        )
        val matched = mutableListOf<QuickLaunchShortcut>()
        for ((pkg, title) in preferred) {
            if (installed.any { it.activityInfo?.packageName == pkg }) {
                matched.add(QuickLaunchShortcut(title, pkg))
            }
        }
        if (matched.size < 4) {
            for (ri in installed) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == appContext.packageName || matched.any { it.packageName == pkg }) continue
                val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg).take(12)
                matched.add(QuickLaunchShortcut(label, pkg))
                if (matched.size >= 4) break
            }
        }
        if (matched.isEmpty()) {
            matched.add(QuickLaunchShortcut("MyWidgets", appContext.packageName))
        }
        return matched.take(4)
    }

    // --- Focus Task (MIT) ---
    fun getFocusTask(): FocusTask = FocusTask(
        title = prefs.getString(KEY_FOCUS_TASK_TITLE, "Сделать главное дело дня") ?: "Сделать главное дело дня",
        done = prefs.getBoolean(KEY_FOCUS_TASK_DONE, false)
    )

    fun saveFocusTask(task: FocusTask) {
        prefs.edit()
            .putString(KEY_FOCUS_TASK_TITLE, task.title.ifBlank { "Главная задача" })
            .putBoolean(KEY_FOCUS_TASK_DONE, task.done)
            .apply()
    }

    fun toggleFocusTaskDone() {
        val cur = getFocusTask()
        saveFocusTask(cur.copy(done = !cur.done))
    }

    // --- Background Engine ---
    fun isBackgroundEngineEnabled(): Boolean = prefs.getBoolean(KEY_BG_ENGINE_ENABLED, true)

    fun setBackgroundEngineEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BG_ENGINE_ENABLED, enabled).apply()
    }

    // --- ASCII 3D Shape & Dice ---
    fun getAsciiShape(): AsciiShape = AsciiShape.fromId(prefs.getString(KEY_ASCII_SHAPE, AsciiShape.DICE.id))

    fun setAsciiShape(shape: AsciiShape) {
        prefs.edit().putString(KEY_ASCII_SHAPE, shape.id).apply()
    }

    fun getDiceRollState(): DiceRollState {
        val phaseName = prefs.getString(KEY_DICE_PHASE, DicePhase.IDLE.name) ?: DicePhase.IDLE.name
        val phase = runCatching { DicePhase.valueOf(phaseName) }.getOrDefault(DicePhase.IDLE)
        return DiceRollState(
            phase = phase,
            targetValue = prefs.getInt(KEY_DICE_VALUE, 6).coerceIn(1, 6),
            phaseStartedAtMs = prefs.getLong(KEY_DICE_STARTED_AT, 0L)
        )
    }

    fun saveDiceRollState(state: DiceRollState) {
        prefs.edit()
            .putString(KEY_DICE_PHASE, state.phase.name)
            .putInt(KEY_DICE_VALUE, state.targetValue.coerceIn(1, 6))
            .putLong(KEY_DICE_STARTED_AT, state.phaseStartedAtMs)
            .apply()
    }

    // --- Quick Counter ---
    fun getQuickCounterLabel(): String = prefs.getString(KEY_QUICK_COUNTER_LABEL, "Стаканы воды") ?: "Стаканы воды"

    fun setQuickCounterLabel(label: String) {
        prefs.edit().putString(KEY_QUICK_COUNTER_LABEL, label.ifBlank { "Счётчик" }).apply()
    }

    fun getQuickCounterValue(): Int = prefs.getInt(KEY_QUICK_COUNTER_VAL, 0)

    fun adjustQuickCounter(delta: Int) {
        val next = (getQuickCounterValue() + delta).coerceAtLeast(0)
        prefs.edit().putInt(KEY_QUICK_COUNTER_VAL, next).apply()
    }

    fun resetQuickCounter() {
        prefs.edit().putInt(KEY_QUICK_COUNTER_VAL, 0).apply()
    }

    // --- Quotes ---
    private val defaultQuotes = listOf(
        "Сделай маленький шаг сейчас — потом будет легче." to "Фокус",
        "Дисциплина важнее мотивации." to "Принцип",
        "Глубокий вдох 4 сек · выдох 6 сек." to "Дыхание",
        "Одна задача за раз. Без суеты." to "Минимализм",
        "Прогресс каждый день важнее идеала." to "Рост"
    )

    fun getCurrentQuote(): Pair<String, String> {
        val idx = prefs.getInt(KEY_QUOTE_INDEX, 0).coerceIn(0, defaultQuotes.lastIndex)
        return defaultQuotes[idx]
    }

    fun cycleNextQuote() {
        val next = (prefs.getInt(KEY_QUOTE_INDEX, 0) + 1) % defaultQuotes.size
        prefs.edit().putInt(KEY_QUOTE_INDEX, next).apply()
    }

    // --- Default Themes per widget ---
    fun getWidgetTheme(kind: WidgetKind): WidgetTheme {
        return WidgetTheme.fromId(prefs.getString("theme_${kind.id}", WidgetTheme.AUTO.id))
    }

    fun setWidgetTheme(kind: WidgetKind, theme: WidgetTheme) {
        prefs.edit().putString("theme_${kind.id}", theme.id).apply()
    }

    // --- Custom Presets & Per-Instance Binding ---
    fun getAllPresets(): List<WidgetPreset> {
        val raw = prefs.getString(KEY_PRESETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val kind = WidgetKind.entries.find { it.id == obj.optString("kind") } ?: return@mapNotNull null
                WidgetPreset(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    kind = kind,
                    name = obj.optString("name", "Пресет"),
                    baseTheme = WidgetTheme.fromId(obj.optString("baseTheme")),
                    bgColorHex = obj.optString("bgColorHex").ifBlank { null },
                    primaryTextColorHex = obj.optString("primaryTextColorHex").ifBlank { null },
                    secondaryTextColorHex = obj.optString("secondaryTextColorHex").ifBlank { null },
                    accentColorHex = obj.optString("accentColorHex").ifBlank { null },
                    customText = obj.optString("customText", ""),
                    imagePath = obj.optString("imagePath").ifBlank { null }
                )
            }
        }.getOrElse { emptyList() }
    }

    fun getPresets(kind: WidgetKind): List<WidgetPreset> =
        getAllPresets().filter { it.kind == kind }

    fun savePreset(preset: WidgetPreset) {
        val list = getAllPresets().toMutableList()
        val idx = list.indexOfFirst { it.id == preset.id }
        if (idx >= 0) list[idx] = preset else list.add(preset)
        saveAllPresets(list)
        cleanupOrphanedPresetImages(list)
    }

    fun deletePreset(id: String) {
        val remaining = getAllPresets().filterNot { it.id == id }
        saveAllPresets(remaining)
        cleanupOrphanedPresetImages(remaining)
    }

    private fun cleanupOrphanedPresetImages(activePresets: List<WidgetPreset>) {
        runCatching {
            val dir = File(appContext.filesDir, "preset_images")
            if (!dir.exists() || !dir.isDirectory) return
            val activePaths = activePresets.mapNotNull { it.imagePath }.toSet()
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.absolutePath !in activePaths) {
                    file.delete()
                }
            }
        }
    }

    private fun saveAllPresets(list: List<WidgetPreset>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("kind", p.kind.id)
                    put("name", p.name)
                    put("baseTheme", p.baseTheme.id)
                    put("bgColorHex", p.bgColorHex ?: "")
                    put("primaryTextColorHex", p.primaryTextColorHex ?: "")
                    put("secondaryTextColorHex", p.secondaryTextColorHex ?: "")
                    put("accentColorHex", p.accentColorHex ?: "")
                    put("customText", p.customText)
                    put("imagePath", p.imagePath ?: "")
                }
            )
        }
        prefs.edit().putString(KEY_PRESETS, arr.toString()).apply()
    }

    fun setPendingPresetForPin(kind: WidgetKind, presetId: String?) {
        prefs.edit().putString("pending_pin_${kind.id}", presetId ?: "").apply()
    }

    fun peekPendingPresetForPin(kind: WidgetKind): String? {
        val valStr = prefs.getString("pending_pin_${kind.id}", null)
        return valStr?.takeIf { it.isNotBlank() }
    }

    fun consumePendingPresetForPin(kind: WidgetKind): String? {
        val key = "pending_pin_${kind.id}"
        val valStr = prefs.getString(key, null)
        if (!valStr.isNullOrBlank()) {
            prefs.edit().remove(key).apply()
            return valStr
        }
        return null
    }

    fun bindWidgetInstance(appWidgetId: Int, presetId: String?) {
        if (presetId.isNullOrBlank()) {
            prefs.edit().remove("widget_bind_$appWidgetId").apply()
        } else {
            prefs.edit().putString("widget_bind_$appWidgetId", presetId).apply()
        }
    }

    fun unbindWidgetInstances(appWidgetIds: IntArray) {
        if (appWidgetIds.isEmpty()) return
        val editor = prefs.edit()
        appWidgetIds.forEach { id -> editor.remove("widget_bind_$id") }
        editor.apply()
    }

    fun getBoundPresetId(appWidgetId: Int): String? =
        prefs.getString("widget_bind_$appWidgetId", null)?.takeIf { it.isNotBlank() }

    fun getPresetForInstance(appWidgetId: Int, kind: WidgetKind): WidgetPreset {
        var boundId = prefs.getString("widget_bind_$appWidgetId", null)
        if (boundId == null) {
            val pending = consumePendingPresetForPin(kind)
            if (pending != null) {
                bindWidgetInstance(appWidgetId, pending)
                boundId = pending
            }
        }
        if (boundId != null && boundId.startsWith("theme:")) {
            val overrideTheme = WidgetTheme.fromId(boundId.removePrefix("theme:"))
            return WidgetPreset(
                id = boundId,
                kind = kind,
                name = overrideTheme.label,
                baseTheme = overrideTheme
            )
        }
        val found = boundId?.let { id -> getAllPresets().find { it.id == id && it.kind == kind } }
        return found ?: WidgetPreset(
            id = "default_${kind.id}",
            kind = kind,
            name = "Обычный",
            baseTheme = getWidgetTheme(kind)
        )
    }

    // --- Schedule sync ---
    fun getScheduleSyncUrl(): String = prefs.getString(KEY_SCHEDULE_SYNC_URL, "") ?: ""

    fun setScheduleSyncUrl(url: String) {
        prefs.edit().putString(KEY_SCHEDULE_SYNC_URL, url.trim()).apply()
    }

    fun getLastMoyaShkolaSync(): String =
        prefs.getString(KEY_LAST_MOYA_SHKOLA_SYNC, "Укажите ссылку .ics / JSON, вставьте текст из «Моя Школа» или включите уведомления") ?: ""

    fun setLastMoyaShkolaSync(text: String) {
        prefs.edit().putString(KEY_LAST_MOYA_SHKOLA_SYNC, text).apply()
    }

    // --- Lessons ---
    fun getLessons(): List<Lesson> {
        val raw = prefs.getString(KEY_LESSONS, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultLessons()
            saveLessons(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                Lesson(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    dayOfWeek = obj.optInt("dayOfWeek", 1).coerceIn(1, 7),
                    subject = obj.optString("subject", "Урок"),
                    startTime = DateParser.normalizeTimeOrNull(obj.optString("startTime", "08:30")) ?: "08:30",
                    endTime = DateParser.normalizeTimeOrNull(obj.optString("endTime", "09:15")) ?: "09:15",
                    room = obj.optString("room", "")
                )
            }
        }.getOrElse { defaultLessons() }
    }

    fun saveLessons(lessons: List<Lesson>) {
        val arr = JSONArray()
        lessons.forEach { lesson ->
            arr.put(
                JSONObject().apply {
                    put("id", lesson.id)
                    put("dayOfWeek", lesson.dayOfWeek.coerceIn(1, 7))
                    put("subject", lesson.subject)
                    put("startTime", lesson.startTime)
                    put("endTime", lesson.endTime)
                    put("room", lesson.room)
                }
            )
        }
        prefs.edit().putString(KEY_LESSONS, arr.toString()).apply()
    }

    fun resetLessonsToDefault(): List<Lesson> {
        val defs = defaultLessons()
        saveLessons(defs)
        return defs
    }

    private fun defaultLessons(): List<Lesson> {
        val result = mutableListOf<Lesson>()
        val times = listOf(
            "08:30" to "09:15",
            "09:25" to "10:10",
            "10:30" to "11:15",
            "11:35" to "12:20",
            "12:30" to "13:15",
            "13:25" to "14:10"
        )
        val byDay = mapOf(
            1 to listOf("Разговоры о важном", "Алгебра", "Русский язык", "Физика", "История", "Английский язык"),
            2 to listOf("Геометрия", "Литература", "Информатика", "Химия", "Биология", "Физкультура"),
            3 to listOf("Алгебра", "Физика", "Обществознание", "Русский язык", "География", "Английский язык"),
            4 to listOf("Геометрия", "Информатика", "История", "Химия", "Литература", "ОБЗР"),
            5 to listOf("Алгебра", "Английский язык", "Физика", "Биология", "Обществознание", "Физкультура")
        )
        byDay.forEach { (day, subjects) ->
            subjects.forEachIndexed { idx, subject ->
                val (start, end) = times[idx]
                result.add(
                    Lesson(
                        id = "${day}_$idx",
                        dayOfWeek = day,
                        subject = subject,
                        startTime = start,
                        endTime = end,
                        room = "${200 + idx * 3}"
                    )
                )
            }
        }
        return result
    }

    // --- Todos ---
    fun getTodos(): List<TodoItem> {
        val raw = prefs.getString(KEY_TODOS, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                TodoItem("t1", "Сделать домашку по алгебре", false),
                TodoItem("t2", "Повторить конспект по физике", false),
                TodoItem("t3", "Собрать рюкзак", true)
            )
            saveTodos(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                TodoItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    text = obj.optString("text", ""),
                    done = obj.optBoolean("done", false)
                )
            }
        }.getOrElse { emptyList() }
    }

    fun saveTodos(todos: List<TodoItem>) {
        val arr = JSONArray()
        todos.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("text", t.text)
                    put("done", t.done)
                }
            )
        }
        prefs.edit().putString(KEY_TODOS, arr.toString()).apply()
    }

    fun toggleTodoAt(index: Int) {
        val list = getTodos().toMutableList()
        if (index in list.indices) {
            list[index] = list[index].copy(done = !list[index].done)
            saveTodos(list)
        }
    }

    // --- Habits ---
    fun getHabits(): List<HabitItem> {
        val raw = prefs.getString(KEY_HABITS, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                HabitItem("h1", "Вода 2л", 4),
                HabitItem("h2", "Чтение 20 мин", 7),
                HabitItem("h3", "Без соцсетей утром", 2)
            )
            saveHabits(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                HabitItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "Привычка"),
                    streak = obj.optInt("streak", 0).coerceAtLeast(0),
                    lastCompletedDate = obj.optString("lastCompletedDate", "")
                )
            }
        }.getOrElse { emptyList() }
    }

    fun saveHabits(habits: List<HabitItem>) {
        val arr = JSONArray()
        habits.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("name", h.name)
                    put("streak", h.streak.coerceAtLeast(0))
                    put("lastCompletedDate", h.lastCompletedDate)
                }
            )
        }
        prefs.edit().putString(KEY_HABITS, arr.toString()).apply()
    }

    fun setActiveHabitIndex(index: Int) {
        val list = getHabits()
        if (list.isEmpty()) return
        prefs.edit().putInt(KEY_ACTIVE_HABIT_INDEX, index.coerceIn(0, list.lastIndex)).apply()
    }

    fun getCurrentHabit(): HabitItem {
        val list = getHabits()
        if (list.isEmpty()) return HabitItem("empty", "Добавьте привычку", 0)
        val idx = prefs.getInt(KEY_ACTIVE_HABIT_INDEX, 0).coerceIn(0, list.lastIndex)
        return list[idx]
    }

    fun cycleNextHabit() {
        val list = getHabits()
        if (list.isEmpty()) return
        val next = (prefs.getInt(KEY_ACTIVE_HABIT_INDEX, 0) + 1) % list.size
        prefs.edit().putInt(KEY_ACTIVE_HABIT_INDEX, next).apply()
    }

    fun isHabitDoneToday(habit: HabitItem, today: LocalDate = LocalDate.now()): Boolean =
        habit.lastCompletedDate == today.toString()

    /**
     * Prevents accidental multi-tap streak inflation on the same day:
     * first tap marks today done (+1), second tap today toggles today off (-1).
     */
    fun toggleOrIncrementCurrentHabit(today: LocalDate = LocalDate.now()) {
        val list = getHabits().toMutableList()
        if (list.isEmpty()) return
        val idx = prefs.getInt(KEY_ACTIVE_HABIT_INDEX, 0).coerceIn(0, list.lastIndex)
        val cur = list[idx]
        val todayStr = today.toString()
        list[idx] = if (cur.lastCompletedDate == todayStr) {
            cur.copy(streak = (cur.streak - 1).coerceAtLeast(0), lastCompletedDate = "")
        } else {
            cur.copy(streak = cur.streak + 1, lastCompletedDate = todayStr)
        }
        saveHabits(list)
    }

    // --- Countdown ---
    fun getCountdown(): CountdownEvent {
        val raw = prefs.getString(KEY_COUNTDOWN, null)
        if (raw.isNullOrBlank()) {
            val defaultDate = LocalDate.now().plusDays(14).toString()
            val def = CountdownEvent("c1", "Каникулы", defaultDate)
            saveCountdown(def)
            return def
        }
        return runCatching {
            val obj = JSONObject(raw)
            val parsed = DateParser.parseFlexibleDate(obj.optString("targetDateIso", ""))
            CountdownEvent(
                id = obj.optString("id", "c1"),
                title = obj.optString("title", "Событие"),
                targetDateIso = (parsed ?: LocalDate.now().plusDays(7)).toString()
            )
        }.getOrElse { CountdownEvent("c1", "Событие", LocalDate.now().plusDays(7).toString()) }
    }

    fun saveCountdown(event: CountdownEvent) {
        val normalized = DateParser.parseFlexibleDate(event.targetDateIso)?.toString() ?: event.targetDateIso
        val obj = JSONObject().apply {
            put("id", event.id)
            put("title", event.title)
            put("targetDateIso", normalized)
        }
        prefs.edit().putString(KEY_COUNTDOWN, obj.toString()).apply()
    }

    // --- Custom Python Scripts ---
    fun defaultScripts(): List<CustomWidgetScript> = listOf(
        CustomWidgetScript(
            id = "default_py",
            name = "Смарт-статус",
            code = """
                # Виджет на Python для MyWidgets v2.1
                # Переменные: time, date, hour, minute, weekday, battery,
                #             next_lesson, lessons_left, day_progress,
                #             temp, weather, city
                if hour < 12:
                    title = "Доброе утро"
                elif hour < 18:
                    title = f"Урок: {next_lesson}"
                else:
                    title = f"Вечер · {city}"
                body = f"День {day_progress}% · {temp} · Заряд {battery}%"
                badge = f"{lessons_left} ур."
                footer = f"{weekday}, {time}"
            """.trimIndent(),
            lastTitle = "Смарт-статус",
            lastBody = "День, погода и заряд батареи",
            lastBadge = "PY",
            lastFooter = "MyWidgets"
        ),
        CustomWidgetScript(
            id = "weather_study_py",
            name = "Погода и учёба",
            code = """
                title = f"{city}: {temp}"
                body = f"{weather} · След: {next_lesson}"
                badge = f"{battery}%"
                footer = f"Осталось уроков: {lessons_left}"
            """.trimIndent(),
            lastTitle = "Погода и учёба",
            lastBody = "Живой статус погоды и урока",
            lastBadge = "100%",
            lastFooter = "MyWidgets"
        )
    )

    fun getCustomScripts(): List<CustomWidgetScript> {
        val raw = prefs.getString(KEY_CUSTOM_SCRIPTS, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultScripts()
            saveCustomScripts(defaults)
            return defaults
        }
        val parsed = runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                CustomWidgetScript(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = obj.optString("name", "Скрипт"),
                    code = obj.optString("code", ""),
                    lastTitle = obj.optString("lastTitle", "Python-виджет"),
                    lastBody = obj.optString("lastBody", ""),
                    lastBadge = obj.optString("lastBadge", "PY"),
                    lastFooter = obj.optString("lastFooter", "")
                )
            }
        }.getOrElse { emptyList() }
        if (parsed.isEmpty()) {
            val defaults = defaultScripts()
            saveCustomScripts(defaults)
            return defaults
        }
        return parsed
    }

    fun saveCustomScripts(scripts: List<CustomWidgetScript>) {
        val toSave = scripts.ifEmpty { defaultScripts() }
        val arr = JSONArray()
        toSave.forEach { script ->
            arr.put(
                JSONObject().apply {
                    put("id", script.id)
                    put("name", script.name)
                    put("code", script.code)
                    put("lastTitle", script.lastTitle)
                    put("lastBody", script.lastBody)
                    put("lastBadge", script.lastBadge)
                    put("lastFooter", script.lastFooter)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_SCRIPTS, arr.toString()).apply()
    }

    fun setActiveScriptId(id: String) {
        prefs.edit().putString(KEY_ACTIVE_SCRIPT_ID, id).apply()
    }

    fun getActiveScript(): CustomWidgetScript {
        val scripts = getCustomScripts()
        val activeId = prefs.getString(KEY_ACTIVE_SCRIPT_ID, null)
        return scripts.find { it.id == activeId } ?: scripts.first()
    }

    // --- Quick Notes ---
    fun getQuickNotes(): List<QuickNote> {
        val raw = prefs.getString(KEY_QUICK_NOTES, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                QuickNote("n1", "Квадратное уравнение", "D = b² - 4ac, x = (-b ± √D) / 2a"),
                QuickNote("n2", "Подготовка", "Проверить домашку и собрать рюкзак")
            )
            saveQuickNotes(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                QuickNote(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "Заметка"),
                    body = obj.optString("body", "")
                )
            }
        }.getOrElse { emptyList() }
    }

    fun saveQuickNotes(notes: List<QuickNote>) {
        val arr = JSONArray()
        notes.forEach { note ->
            arr.put(
                JSONObject().apply {
                    put("id", note.id)
                    put("title", note.title)
                    put("body", note.body)
                }
            )
        }
        prefs.edit().putString(KEY_QUICK_NOTES, arr.toString()).apply()
    }

    fun setActiveQuickNoteIndex(index: Int) {
        val notes = getQuickNotes()
        if (notes.isEmpty()) return
        prefs.edit().putInt(KEY_ACTIVE_NOTE_INDEX, index.coerceIn(0, notes.lastIndex)).apply()
    }

    fun getCurrentQuickNote(): QuickNote {
        val notes = getQuickNotes()
        if (notes.isEmpty()) return QuickNote("empty", "Быстрая заметка", "Добавьте заметку в приложении")
        val idx = prefs.getInt(KEY_ACTIVE_NOTE_INDEX, 0).coerceIn(0, notes.lastIndex)
        return notes[idx]
    }

    fun cycleNextQuickNote() {
        val notes = getQuickNotes()
        if (notes.isEmpty()) return
        val next = (prefs.getInt(KEY_ACTIVE_NOTE_INDEX, 0) + 1) % notes.size
        prefs.edit().putInt(KEY_ACTIVE_NOTE_INDEX, next).apply()
    }

    // --- Focus Timer ---
    fun getFocusTimerState(): FocusTimerState {
        return FocusTimerState(
            isRunning = prefs.getBoolean(KEY_TIMER_RUNNING, false),
            durationSeconds = prefs.getInt(KEY_TIMER_DURATION, 25 * 60).coerceAtLeast(60),
            remainingSeconds = prefs.getInt(KEY_TIMER_REMAINING, 25 * 60).coerceAtLeast(0),
            endEpochMs = prefs.getLong(KEY_TIMER_END_EPOCH, 0L),
            completedSessions = prefs.getInt(KEY_TIMER_COMPLETED, 0).coerceAtLeast(0)
        )
    }

    fun saveFocusTimerState(state: FocusTimerState) {
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, state.isRunning)
            .putInt(KEY_TIMER_DURATION, state.durationSeconds.coerceAtLeast(60))
            .putInt(KEY_TIMER_REMAINING, state.remainingSeconds.coerceAtLeast(0))
            .putLong(KEY_TIMER_END_EPOCH, state.endEpochMs)
            .putInt(KEY_TIMER_COMPLETED, state.completedSessions.coerceAtLeast(0))
            .apply()
    }

    // --- Full JSON Backup & Restore ---
    fun exportAllToJson(): String {
        val root = JSONObject()
        root.put("formatVersion", 2)
        root.put("appThemeMode", getAppThemeMode().id)
        root.put("bgEngineEnabled", isBackgroundEngineEnabled())
        root.put("asciiShape", getAsciiShape().id)
        root.put("scheduleSyncUrl", getScheduleSyncUrl())
        root.put("focusTaskTitle", getFocusTask().title)
        root.put("focusTaskDone", getFocusTask().done)
        root.put("counterLabel", getQuickCounterLabel())
        root.put("counterValue", getQuickCounterValue())

        val themesObj = JSONObject()
        WidgetKind.entries.forEach { k -> themesObj.put(k.id, getWidgetTheme(k).id) }
        root.put("widgetThemes", themesObj)

        val portablePresets = JSONArray()
        getAllPresets().forEach { p ->
            portablePresets.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("kind", p.kind.id)
                    put("name", p.name)
                    put("baseTheme", p.baseTheme.id)
                    put("bgColorHex", p.bgColorHex ?: "")
                    put("primaryTextColorHex", p.primaryTextColorHex ?: "")
                    put("secondaryTextColorHex", p.secondaryTextColorHex ?: "")
                    put("accentColorHex", p.accentColorHex ?: "")
                    put("customText", p.customText)
                }
            )
        }
        root.put("presets", portablePresets)
        root.put("lessons", JSONArray(prefs.getString(KEY_LESSONS, "[]") ?: "[]"))
        root.put("todos", JSONArray(prefs.getString(KEY_TODOS, "[]") ?: "[]"))
        root.put("habits", JSONArray(prefs.getString(KEY_HABITS, "[]") ?: "[]"))
        root.put("notes", JSONArray(prefs.getString(KEY_QUICK_NOTES, "[]") ?: "[]"))
        root.put("scripts", JSONArray(prefs.getString(KEY_CUSTOM_SCRIPTS, "[]") ?: "[]"))
        root.put("countdown", JSONObject(prefs.getString(KEY_COUNTDOWN, "{}") ?: "{}"))
        val w = getWeather()
        root.put(
            "weather",
            JSONObject().apply {
                put("city", w.city)
                put("latitude", w.latitude)
                put("longitude", w.longitude)
            }
        )
        val shortcutsArr = JSONArray()
        getQuickLaunchShortcuts().forEach { s ->
            shortcutsArr.put(
                JSONObject().apply {
                    put("label", s.label)
                    put("packageName", s.packageName)
                }
            )
        }
        root.put("quickLaunchShortcuts", shortcutsArr)
        val timer = getFocusTimerState()
        root.put(
            "focusTimer",
            JSONObject().apply {
                put("durationSeconds", timer.durationSeconds)
                put("completedSessions", timer.completedSessions)
            }
        )
        return root.toString(2)
    }

    fun importAllFromJson(rawJson: String): Boolean = runCatching {
        val root = JSONObject(rawJson)
        if (!root.has("formatVersion")) return false

        setAppThemeMode(AppThemeMode.fromId(root.optString("appThemeMode")))
        setBackgroundEngineEnabled(root.optBoolean("bgEngineEnabled", true))
        setAsciiShape(AsciiShape.fromId(root.optString("asciiShape")))
        setScheduleSyncUrl(root.optString("scheduleSyncUrl", ""))
        saveFocusTask(
            FocusTask(
                title = root.optString("focusTaskTitle", "Сделать главное дело дня"),
                done = root.optBoolean("focusTaskDone", false)
            )
        )
        setQuickCounterLabel(root.optString("counterLabel", "Стаканы воды"))
        prefs.edit().putInt(KEY_QUICK_COUNTER_VAL, root.optInt("counterValue", 0).coerceAtLeast(0)).apply()

        root.optJSONObject("widgetThemes")?.let { themesObj ->
            WidgetKind.entries.forEach { k ->
                if (themesObj.has(k.id)) {
                    setWidgetTheme(k, WidgetTheme.fromId(themesObj.optString(k.id)))
                }
            }
        }

        root.optJSONArray("presets")?.let { arr ->
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val kind = WidgetKind.entries.find { it.id == o.optString("kind") } ?: return@mapNotNull null
                WidgetPreset(
                    id = o.optString("id", UUID.randomUUID().toString()),
                    kind = kind,
                    name = o.optString("name", "Пресет"),
                    baseTheme = WidgetTheme.fromId(o.optString("baseTheme")),
                    bgColorHex = o.optString("bgColorHex").ifBlank { null },
                    primaryTextColorHex = o.optString("primaryTextColorHex").ifBlank { null },
                    secondaryTextColorHex = o.optString("secondaryTextColorHex").ifBlank { null },
                    accentColorHex = o.optString("accentColorHex").ifBlank { null },
                    customText = o.optString("customText", ""),
                    imagePath = null
                )
            }
            saveAllPresets(list)
        }

        root.optJSONArray("lessons")?.let { prefs.edit().putString(KEY_LESSONS, it.toString()).apply() }
        root.optJSONArray("todos")?.let { prefs.edit().putString(KEY_TODOS, it.toString()).apply() }
        root.optJSONArray("habits")?.let { prefs.edit().putString(KEY_HABITS, it.toString()).apply() }
        root.optJSONArray("notes")?.let { prefs.edit().putString(KEY_QUICK_NOTES, it.toString()).apply() }
        root.optJSONArray("scripts")?.let { prefs.edit().putString(KEY_CUSTOM_SCRIPTS, it.toString()).apply() }
        root.optJSONObject("countdown")?.let {
            if (it.has("targetDateIso")) {
                prefs.edit().putString(KEY_COUNTDOWN, it.toString()).apply()
            }
        }
        root.optJSONObject("weather")?.let { w ->
            saveWeather(
                getWeather().copy(
                    city = w.optString("city", "Москва").ifBlank { "Москва" },
                    latitude = w.optDouble("latitude", 55.7558),
                    longitude = w.optDouble("longitude", 37.6173),
                    updatedAtEpochMs = 0L
                )
            )
        }
        root.optJSONArray("quickLaunchShortcuts")?.let { arr ->
            val items = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val label = o.optString("label").ifBlank { return@mapNotNull null }
                val pkg = o.optString("packageName").ifBlank { return@mapNotNull null }
                QuickLaunchShortcut(label, pkg)
            }
            if (items.isNotEmpty()) saveQuickLaunchShortcuts(items)
        }
        root.optJSONObject("focusTimer")?.let { t ->
            val dur = t.optInt("durationSeconds", 25 * 60).coerceIn(60, 180 * 60)
            val sessions = t.optInt("completedSessions", 0).coerceAtLeast(0)
            saveFocusTimerState(
                FocusTimerState(
                    isRunning = false,
                    durationSeconds = dur,
                    remainingSeconds = dur,
                    endEpochMs = 0L,
                    completedSessions = sessions
                )
            )
        }
        true
    }.getOrDefault(false)
}
