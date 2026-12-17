package com.mywidgets.app.domain.usecase

import com.mywidgets.app.domain.model.DayScheduleSummary
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.model.NextLessonSummary
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class GetNextLessonUseCase {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    operator fun invoke(
        lessons: List<Lesson>,
        now: LocalDateTime = LocalDateTime.now()
    ): NextLessonSummary {
        val currentDow = now.dayOfWeek.value
        val currentTime = now.toLocalTime()

        val todayLessons = lessons
            .filter { it.dayOfWeek == currentDow }
            .sortedBy { parseTime(it.startTime) ?: LocalTime.MAX }

        if (todayLessons.isNotEmpty()) {
            val currentIdx = todayLessons.indexOfFirst { lesson ->
                val start = parseTime(lesson.startTime) ?: return@indexOfFirst false
                val end = parseTime(lesson.endTime) ?: return@indexOfFirst false
                !currentTime.isBefore(start) && currentTime.isBefore(end)
            }
            if (currentIdx >= 0) {
                val current = todayLessons[currentIdx]
                val following = todayLessons.getOrNull(currentIdx + 1)
                val start = parseTime(current.startTime)
                val end = parseTime(current.endTime)
                val minsLeft = if (end != null) {
                    Duration.between(currentTime, end).toMinutes().coerceAtLeast(1)
                } else 0L
                val progressPct = if (start != null && end != null) {
                    val totalSecs = Duration.between(start, end).seconds.coerceAtLeast(60L)
                    val elapsedSecs = Duration.between(start, currentTime).seconds.coerceIn(0L, totalSecs)
                    ((elapsedSecs * 100L) / totalSecs).toInt().coerceIn(1, 100)
                } else 0
                val remaining = (todayLessons.size - 1 - currentIdx).coerceAtLeast(0)
                return NextLessonSummary(
                    currentOrNext = current,
                    followingLesson = following,
                    isCurrent = true,
                    statusText = "До конца: ${formatDuration(minsLeft)}",
                    remainingCount = remaining,
                    dayLabel = "Сегодня",
                    shortStatusText = formatShortDuration(minsLeft),
                    progressPercent = progressPct
                )
            }

            val nextIdx = todayLessons.indexOfFirst { lesson ->
                val start = parseTime(lesson.startTime) ?: return@indexOfFirst false
                currentTime.isBefore(start)
            }
            if (nextIdx >= 0) {
                val next = todayLessons[nextIdx]
                val following = todayLessons.getOrNull(nextIdx + 1)
                val start = parseTime(next.startTime)
                val minsUntil = if (start != null) {
                    Duration.between(currentTime, start).toMinutes().coerceAtLeast(1)
                } else 0L
                val remaining = (todayLessons.size - nextIdx).coerceAtLeast(0)
                return NextLessonSummary(
                    currentOrNext = next,
                    followingLesson = following,
                    isCurrent = false,
                    statusText = "До начала: ${formatDuration(minsUntil)}",
                    remainingCount = remaining,
                    dayLabel = "Сегодня",
                    shortStatusText = "через ${formatShortDuration(minsUntil)}",
                    progressPercent = 0
                )
            }
        }

        for (offset in 1..7) {
            val nextDate = now.plusDays(offset.toLong())
            val dow = nextDate.dayOfWeek.value
            val dayLessons = lessons
                .filter { it.dayOfWeek == dow }
                .sortedBy { parseTime(it.startTime) ?: LocalTime.MAX }
            if (dayLessons.isNotEmpty()) {
                val first = dayLessons.first()
                val second = dayLessons.getOrNull(1)
                val label = if (offset == 1) "Завтра" else dayShortName(nextDate.dayOfWeek)
                val start = parseTime(first.startTime) ?: LocalTime.of(8, 30)
                val targetDateTime = nextDate.toLocalDate().atTime(start)
                val minsUntil = Duration.between(now, targetDateTime).toMinutes().coerceAtLeast(1)
                return NextLessonSummary(
                    currentOrNext = first,
                    followingLesson = second,
                    isCurrent = false,
                    statusText = "$label · через ${formatDuration(minsUntil)}",
                    remainingCount = dayLessons.size,
                    dayLabel = label,
                    shortStatusText = label,
                    progressPercent = 0
                )
            }
        }

        return NextLessonSummary(
            currentOrNext = null,
            followingLesson = null,
            isCurrent = false,
            statusText = "Расписание пусто",
            remainingCount = 0,
            dayLabel = "—",
            shortStatusText = "Пусто",
            progressPercent = 0
        )
    }

    /**
     * Returns today's remaining/full timetable while lessons are still ongoing or upcoming today;
     * once today's classes finish, automatically rolls over to the next scheduled school day.
     */
    fun getDaySchedule(
        lessons: List<Lesson>,
        now: LocalDateTime = LocalDateTime.now()
    ): DayScheduleSummary {
        val currentDow = now.dayOfWeek.value
        val currentTime = now.toLocalTime()

        val todayLessons = lessons
            .filter { it.dayOfWeek == currentDow }
            .sortedBy { parseTime(it.startTime) ?: LocalTime.MAX }

        if (todayLessons.isNotEmpty()) {
            val activeOrUpcoming = todayLessons.firstOrNull { lesson ->
                val end = parseTime(lesson.endTime) ?: parseTime(lesson.startTime) ?: return@firstOrNull false
                currentTime.isBefore(end)
            }
            if (activeOrUpcoming != null) {
                return DayScheduleSummary(
                    dayLabel = "Сегодня · ${dayShortName(now.dayOfWeek)}",
                    lessons = todayLessons,
                    activeLessonId = activeOrUpcoming.id
                )
            }
        }

        for (offset in 1..7) {
            val nextDate = now.plusDays(offset.toLong())
            val dow = nextDate.dayOfWeek.value
            val dayLessons = lessons
                .filter { it.dayOfWeek == dow }
                .sortedBy { parseTime(it.startTime) ?: LocalTime.MAX }
            if (dayLessons.isNotEmpty()) {
                val label = if (offset == 1) {
                    "Завтра · ${dayShortName(nextDate.dayOfWeek)}"
                } else {
                    dayFullName(nextDate.dayOfWeek)
                }
                return DayScheduleSummary(
                    dayLabel = label,
                    lessons = dayLessons,
                    activeLessonId = dayLessons.first().id
                )
            }
        }

        return DayScheduleSummary(
            dayLabel = "Расписание пусто",
            lessons = emptyList(),
            activeLessonId = null
        )
    }

    private fun formatDuration(totalMinutes: Long): String {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours > 0 && mins > 0 -> "$hours ч $mins мин"
            hours > 0 -> "$hours ч"
            else -> "$mins мин"
        }
    }

    private fun formatShortDuration(totalMinutes: Long): String {
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}ч ${mins}м"
            hours > 0 -> "${hours}ч"
            else -> "${mins}м"
        }
    }

    private fun parseTime(value: String): LocalTime? = runCatching {
        val norm = DateParser.normalizeTimeOrNull(value) ?: return null
        LocalTime.parse(norm, timeFormatter)
    }.getOrNull()

    private fun dayShortName(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Пн"
        DayOfWeek.TUESDAY -> "Вт"
        DayOfWeek.WEDNESDAY -> "Ср"
        DayOfWeek.THURSDAY -> "Чт"
        DayOfWeek.FRIDAY -> "Пт"
        DayOfWeek.SATURDAY -> "Сб"
        DayOfWeek.SUNDAY -> "Вс"
    }

    private fun dayFullName(dow: DayOfWeek): String = when (dow) {
        DayOfWeek.MONDAY -> "Понедельник"
        DayOfWeek.TUESDAY -> "Вторник"
        DayOfWeek.WEDNESDAY -> "Среда"
        DayOfWeek.THURSDAY -> "Четверг"
        DayOfWeek.FRIDAY -> "Пятница"
        DayOfWeek.SATURDAY -> "Суббота"
        DayOfWeek.SUNDAY -> "Воскресенье"
    }
}
