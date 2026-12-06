package com.mywidgets.app.data.local

import android.content.Context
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
import com.mywidgets.app.domain.model.QuickNote
import com.mywidgets.app.domain.model.TodoItem
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetPreset
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.domain.usecase.DateParser
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

class WidgetStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("my_widgets_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LESSONS = "lessons_json"
        private const val KEY_SCHEDULE_SYNC_URL = "schedule_sync_url"
        private const val KEY_LAST_MOYA_SHKOLA_SYNC = "moya_shkola_sync"
        private const val KEY_CUSTOM_SCRIPTS = "custom_scripts_json"
        private const val KEY_ACTIVE_SCRIPT_ID = "active_script_id"
        private const val KEY_QUICK_NOTES = "quick_notes_json"
        private const val KEY_ACTIVE_NOTE_INDEX = "active_note_index"
        private const val KEY_TIMER_RUNNING = "timer_running"
        private const val KEY_TIMER_REMAINING = "timer_remaining"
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
    }

    // --- App Theme ---
    fun getAppThemeMode(): AppThemeMode =
        AppThemeMode.fromId(prefs.getString(KEY_APP_THEME_MODE, AppThemeMode.AUTO.id))

    fun setAppThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_APP_THEME_MODE, mode.id).apply()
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
    }

    fun deletePreset(id: String) {
        saveAllPresets(getAllPresets().filterNot { it.id == id })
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

    fun consumePendingPresetForPin(kind: WidgetKind): String? {
        val key = "pending_pin_${kind.id}"
        val valStr = prefs.getString(key, null)
        if (!valStr.isNullOrBlank()) {
            prefs.edit().remove(key).apply()
            return valStr
        }
        return null
    }

    fun bindWidgetInstance(appWidgetId: Int, presetId: String) {
        prefs.edit().putString("widget_bind_$appWidgetId", presetId).apply()
    }

    fun getPresetForInstance(appWidgetId: Int, kind: WidgetKind): WidgetPreset {
        var boundId = prefs.getString("widget_bind_$appWidgetId", null)
        if (boundId == null) {
            val pending = consumePendingPresetForPin(kind)
            if (pending != null) {
                bindWidgetInstance(appWidgetId, pending)
                boundId = pending
            }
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
                    dayOfWeek = obj.optInt("dayOfWeek", 1),
                    subject = obj.optString("subject", "Урок"),
                    startTime = obj.optString("startTime", "08:30"),
                    endTime = obj.optString("endTime", "09:15"),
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
                    put("dayOfWeek", lesson.dayOfWeek)
                    put("subject", lesson.subject)
                    put("startTime", lesson.startTime)
                    put("endTime", lesson.endTime)
                    put("room", lesson.room)
                }
            )
        }
        prefs.edit().putString(KEY_LESSONS, arr.toString()).apply()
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
                    streak = obj.optInt("streak", 0),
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
                    put("streak", h.streak)
                    put("lastCompletedDate", h.lastCompletedDate)
                }
            )
        }
        prefs.edit().putString(KEY_HABITS, arr.toString()).apply()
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

    fun incrementCurrentHabit() {
        val list = getHabits().toMutableList()
        if (list.isEmpty()) return
        val idx = prefs.getInt(KEY_ACTIVE_HABIT_INDEX, 0).coerceIn(0, list.lastIndex)
        val cur = list[idx]
        list[idx] = cur.copy(
            streak = cur.streak + 1,
            lastCompletedDate = LocalDate.now().toString()
        )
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
    fun getCustomScripts(): List<CustomWidgetScript> {
        val raw = prefs.getString(KEY_CUSTOM_SCRIPTS, null)
        if (raw.isNullOrBlank()) {
            val defaults = listOf(
                CustomWidgetScript(
                    id = "default_py",
                    name = "Смарт-статус",
                    code = """
                        # Виджет на Python для MyWidgets
                        # Доступно: time, date, hour, minute, weekday, battery,
                        #           next_lesson, lessons_left, day_progress
                        if hour < 12:
                            title = "Доброе утро"
                        else:
                            title = f"Урок: {next_lesson}"
                        body = f"День {day_progress}% · Заряд {battery}%"
                        badge = f"{lessons_left} ур."
                        footer = f"{weekday}, {time}"
                    """.trimIndent(),
                    lastTitle = "Смарт-статус",
                    lastBody = "День и заряд батареи",
                    lastBadge = "PY",
                    lastFooter = "MyWidgets"
                )
            )
            saveCustomScripts(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                CustomWidgetScript(
                    id = obj.optString("id", "default_py"),
                    name = obj.optString("name", "Скрипт"),
                    code = obj.optString("code", ""),
                    lastTitle = obj.optString("lastTitle", "Python-виджет"),
                    lastBody = obj.optString("lastBody", ""),
                    lastBadge = obj.optString("lastBadge", "PY"),
                    lastFooter = obj.optString("lastFooter", "")
                )
            }
        }.getOrElse { emptyList() }
    }

    fun saveCustomScripts(scripts: List<CustomWidgetScript>) {
        val arr = JSONArray()
        scripts.forEach { script ->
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
            remainingSeconds = prefs.getInt(KEY_TIMER_REMAINING, 25 * 60),
            completedSessions = prefs.getInt(KEY_TIMER_COMPLETED, 0)
        )
    }

    fun saveFocusTimerState(state: FocusTimerState) {
        prefs.edit()
            .putBoolean(KEY_TIMER_RUNNING, state.isRunning)
            .putInt(KEY_TIMER_REMAINING, state.remainingSeconds)
            .putInt(KEY_TIMER_COMPLETED, state.completedSessions)
            .apply()
    }
}
