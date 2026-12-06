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
    BLUR("blur", "Блюр");

    companion object {
        fun fromId(id: String?): WidgetTheme = entries.find { it.id == id } ?: AUTO
    }
}

enum class WidgetKind(val id: String, val title: String, val subtitle: String) {
    NEXT_LESSON("next_lesson", "Следующий урок", "Урок, кабинет, время, следующий урок и остаток"),
    FOCUS_TASK("focus_task", "Главная задача дня", "Одна главная цель без лишнего шума с отметкой в тап"),
    ASCII_SHAPE("ascii_shape", "3D ASCII Фигура", "Анимированная 3D-фигура из символов + интерактивная кость"),
    CLOCK("clock", "Минималистичные часы", "Крупное время и дата без лишнего шума"),
    WEEK_STRIP("week_strip", "Недельная полоса", "Компактная полоса дней недели с текущим днём"),
    YEAR_PROGRESS("year_progress", "Прогресс года", "Сколько процентов года и месяца уже прошло"),
    DEVICE_STATS("device_stats", "Состояние устройства", "Заряд батареи, свободная ОЗУ и память"),
    TODO_CHECKLIST("todo_checklist", "Чеклист дня", "До 3 задач с отметкой прямо на рабочем столе"),
    QUICK_COUNTER("quick_counter", "Быстрый счётчик", "Счётчик воды, подходов или страниц (+ / - / сброс)"),
    QUOTE_CALM("quote_calm", "Фокус и вдохновение", "Короткие мысли и напоминание о дыхании"),
    DAY_PROGRESS("day_progress", "Прогресс дня", "Сколько процентов дня прошло, дата и заряд батареи"),
    HABIT_TRACKER("habit_tracker", "Трекер привычек", "Счётчик серий и отметка в одно нажатие"),
    COUNTDOWN("countdown", "Обратный отсчёт", "Дни до важного события: каникул, экзамена или поездки"),
    FOCUS_TIMER("focus_timer", "Фокус-таймер", "Минималистичный помодоро-таймер 25:00"),
    QUICK_NOTE("quick_note", "Быстрая заметка", "Шпаргалка, формула или задача с переключением"),
    CUSTOM_PYTHON("custom_python", "Python-виджет", "Ваш собственный виджет на Python-скрипте")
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
    val dayLabel: String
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
    val remainingSeconds: Int = 25 * 60,
    val completedSessions: Int = 0
)
