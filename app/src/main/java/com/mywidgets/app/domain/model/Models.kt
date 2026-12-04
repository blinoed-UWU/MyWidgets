package com.mywidgets.app.domain.model

enum class WidgetTheme(val id: String, val label: String) {
    LIGHT("light", "Светлая"),
    DARK("dark", "Тёмная"),
    BLUR("blur", "Блюр");

    companion object {
        fun fromId(id: String?): WidgetTheme = entries.find { it.id == id } ?: DARK
    }
}

enum class WidgetKind(val id: String, val title: String, val subtitle: String) {
    NEXT_LESSON("next_lesson", "Следующий урок", "Урок, кабинет, время, следующий урок и остаток"),
    CLOCK("clock", "Минималистичные часы", "Крупное время и дата без лишнего шума"),
    TODO_CHECKLIST("todo_checklist", "Чеклист дня", "До 3 задач с отметкой прямо на рабочем столе"),
    DAY_PROGRESS("day_progress", "Прогресс дня", "Сколько процентов дня прошло, дата и заряд батареи"),
    HABIT_TRACKER("habit_tracker", "Трекер привычек", "Счётчик серий и отметка в одно нажатие"),
    COUNTDOWN("countdown", "Обратный отсчёт", "Дни до важного события: каникул, экзамена или поездки"),
    FOCUS_TIMER("focus_timer", "Фокус-таймер", "Минималистичный помодоро-таймер 25:00"),
    QUICK_NOTE("quick_note", "Быстрая заметка", "Шпаргалка, формула или задача с переключением"),
    CUSTOM_PYTHON("custom_python", "Python-виджет", "Ваш собственный виджет на Python-скрипте")
}

data class WidgetPreset(
    val id: String,
    val kind: WidgetKind,
    val name: String,
    val baseTheme: WidgetTheme = WidgetTheme.DARK,
    val bgColorHex: String? = null,
    val primaryTextColorHex: String? = null,
    val secondaryTextColorHex: String? = null,
    val accentColorHex: String? = null,
    val customText: String = "",
    val imagePath: String? = null
)

data class Lesson(
    val id: String,
    val dayOfWeek: Int, // 1 = Monday .. 7 = Sunday
    val subject: String,
    val startTime: String, // "HH:mm"
    val endTime: String,   // "HH:mm"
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
    val targetDateIso: String // yyyy-MM-dd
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
