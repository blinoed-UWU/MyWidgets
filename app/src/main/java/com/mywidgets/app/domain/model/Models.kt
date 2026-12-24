package com.mywidgets.app.domain.model

enum class AppThemeMode(val id: String, val label: String) {
    AUTO("auto", "Авто"),
    LIGHT("light", "Светлая"),
    DARK("dark", "Тёмная");

    companion object {
        fun fromId(id: String?): AppThemeMode = entries.find { it.id == id } ?: AUTO
    }
}

enum class WidgetTheme(val id: String, val label: String) {
    AUTO("auto", "Авто"),
    LIGHT("light", "Светлая"),
    DARK("dark", "Тёмная"),
    OLED("oled", "Чёрный"),
    BLUR("blur", "Матовое стекло"),
    LIQUID_GLASS("liquid_glass", "Liquid Glass");

    companion object {
        fun fromId(id: String?): WidgetTheme = entries.find { it.id == id } ?: AUTO
    }
}

enum class WidgetKind(val id: String, val title: String, val subtitle: String) {
    SMART_BRIEF("smart_brief", "Сводка дня", "Дата, урок, погода, задачи и заряд в одном живом виджете"),
    NEXT_LESSON("next_lesson", "Следующий урок", "Урок, кабинет, время, прогресс урока и остаток"),
    DAILY_SCHEDULE("daily_schedule", "Расписание на день", "Все уроки дня со временем, кабинетами и текущим уроком"),
    WEATHER_MINIMAL("weather_minimal", "Погода без шума", "Температура, ощущения, ветер и город без лишней графики"),
    MONTH_DOT_MATRIX("month_dot_matrix", "Матрица месяца", "Точечная сетка дней месяца в стиле минимализма"),
    QUICK_LAUNCH("quick_launch", "Текстовый док", "Быстрый запуск до 4 выбранных приложений без ярких иконок"),
    FOCUS_TASK("focus_task", "Главная задача дня", "Одна главная цель без лишнего шума с отметкой в тап"),
    ASCII_SHAPE("ascii_shape", "3D ASCII Фигура", "Анимированная 3D-фигура из символов + интерактивная кость"),
    CLOCK("clock", "Минималистичные часы", "Крупное время и дата без лишнего шума"),
    WEEK_STRIP("week_strip", "Недельная полоса", "Компактная полоса дней недели с текущим днём"),
    YEAR_PROGRESS("year_progress", "Прогресс года", "Сколько процентов года и месяца уже прошло"),
    DEVICE_STATS("device_stats", "Состояние устройства", "Заряд батареи, свободная ОЗУ и память"),
    TODO_CHECKLIST("todo_checklist", "Чеклист дня", "До 5 задач с отметкой прямо на рабочем столе"),
    QUICK_COUNTER("quick_counter", "Быстрый счётчик", "Счётчик воды, подходов или страниц (+ / - / сброс)"),
    QUOTE_CALM("quote_calm", "Фокус и вдохновение", "Короткие мысли и напоминание о дыхании"),
    DAY_PROGRESS("day_progress", "Прогресс дня", "Сколько процентов дня прошло, дата и заряд батареи"),
    HABIT_TRACKER("habit_tracker", "Трекер привычек", "Счётчик серий и отметка дня в одно нажатие"),
    COUNTDOWN("countdown", "Обратный отсчёт", "Дни до важного события: каникул, экзамена или поездки"),
    FOCUS_TIMER("focus_timer", "Фокус-таймер", "Живой помодоро-таймер с обратным отсчётом по секундам"),
    QUICK_NOTE("quick_note", "Быстрая заметка", "Шпаргалка, формула или задача с переключением"),
    CUSTOM_PYTHON("custom_python", "Python-виджет", "Ваш собственный живой виджет на Python-скрипте")
}

enum class AsciiShape(val id: String, val label: String) {
    CIRCLE("circle", "Круг"),
    TRAPEZOID("trapezoid", "Трапеция"),
    RHOMBUS("rhombus", "Ромб"),
    TRIANGLE("triangle", "Треугольник"),
    DICE("dice", "Игральная кость"),
    CUBE("cube", "Куб"),
    CHOCOLATE("chocolate", "Долька шоколада");

    companion object {
        fun fromId(id: String?): AsciiShape = entries.find { it.id == id } ?: CUBE
    }
}

enum class DicePhase {
    IDLE,
    ROLLING,
    RESULT_HOLD
}

data class DiceRollState(
    val phase: DicePhase = DicePhase.IDLE,
    val targetValue: Int = 6,
    val phaseStartedAtMs: Long = 0L
)

data class WidgetPreset(
    val id: String,
    val kind: WidgetKind,
    val name: String,
    val baseTheme: WidgetTheme = WidgetTheme.AUTO,
    val bgColorHex: String? = null,
    val primaryTextColorHex: String? = null,
    val secondaryTextColorHex: String? = null,
    val accentColorHex: String? = null,
    val customText: String = "",
    val imagePath: String? = null
)

data class FocusTask(
    val title: String = "Закончить главное дело дня",
    val done: Boolean = false
)

data class Lesson(
    val id: String,
    val dayOfWeek: Int,
    val subject: String,
    val startTime: String,
    val endTime: String,
    val room: String = ""
)

data class NextLessonSummary(
    val currentOrNext: Lesson?,
    val followingLesson: Lesson? = null,
    val isCurrent: Boolean,
    val statusText: String,
    val remainingCount: Int,
    val dayLabel: String,
    val shortStatusText: String = statusText,
    val progressPercent: Int = 0
)

data class DayScheduleSummary(
    val dayLabel: String,
    val lessons: List<Lesson>,
    val activeLessonId: String?
)

data class TodoItem(
    val id: String,
    val text: String,
    val done: Boolean = false
)

data class HabitItem(
    val id: String,
    val name: String,
    val streak: Int,
    val lastCompletedDate: String = ""
)

data class CountdownEvent(
    val id: String,
    val title: String,
    val targetDateIso: String
)

data class CustomWidgetScript(
    val id: String,
    val name: String,
    val code: String,
    val lastTitle: String,
    val lastBody: String,
    val lastBadge: String,
    val lastFooter: String = ""
)

data class QuickNote(
    val id: String,
    val title: String,
    val body: String
)

data class FocusTimerState(
    val isRunning: Boolean = false,
    val durationSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val endEpochMs: Long = 0L,
    val completedSessions: Int = 0
) {
    fun computeRemainingSeconds(nowEpochMs: Long = System.currentTimeMillis()): Int =
        if (isRunning && endEpochMs > 0L) {
            ((endEpochMs - nowEpochMs + 999L) / 1000L).toInt().coerceAtLeast(0)
        } else {
            remainingSeconds.coerceAtLeast(0)
        }

    fun progressPercent(nowEpochMs: Long = System.currentTimeMillis()): Int {
        val total = durationSeconds.coerceAtLeast(1)
        val rem = computeRemainingSeconds(nowEpochMs).coerceIn(0, total)
        val elapsed = (total - rem).coerceAtLeast(0)
        return ((elapsed * 100.0) / total).toInt().coerceIn(0, 100)
    }
}

data class WeatherSnapshot(
    val city: String = "Москва",
    val latitude: Double = 55.7558,
    val longitude: Double = 37.6173,
    val temperatureC: Double = 0.0,
    val feelsLikeC: Double = 0.0,
    val windSpeedMs: Double = 0.0,
    val weatherCode: Int = 0,
    val updatedAtEpochMs: Long = 0L
)

data class QuickLaunchShortcut(
    val label: String,
    val packageName: String
)
