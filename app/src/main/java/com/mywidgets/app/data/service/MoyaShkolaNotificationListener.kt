package com.mywidgets.app.data.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.widgets.DailyScheduleWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import com.mywidgets.app.widgets.SmartBriefWidgetProvider
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Listens to notifications from "Моя Школа" and compatible Russian school diary apps
 * to capture schedule updates and refresh Next Lesson + Daily Schedule widgets.
 */
class MoyaShkolaNotificationListener : NotificationListenerService() {

    private val knownPackages = setOf(
        "ru.mos.school",
        "ru.gosuslugi.myschool",
        "ru.edu.myschool",
        "ru.dnevnik.mos",
        "ru.dnevnik.app",
        "com.eljur.client",
        "ru.sberbank.school",
        "ru.school.mos"
    )

    @Volatile
    private var lastCombinedText: String = ""

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        runCatching {
            sbn ?: return
            val pkg = sbn.packageName?.lowercase() ?: return
            val isSchoolApp = pkg in knownPackages ||
                pkg.contains("myschool") ||
                pkg.contains("school") ||
                pkg.contains("shkola") ||
                pkg.contains("dnevnik") ||
                pkg.contains("eljur")

            if (!isSchoolApp) return

            val extras = sbn.notification?.extras ?: return
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
            val combined = listOf(title, bigText.ifBlank { text }).filter { it.isNotBlank() }.joinToString(" — ")
            if (combined.isBlank() || combined == lastCombinedText) return
            lastCombinedText = combined

            val store = WidgetStore(applicationContext)
            val timeNow = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
            store.setLastMoyaShkolaSync("$timeNow: $combined")

            if (parseAndSaveIfSchedule(store, combined)) {
                NextLessonWidgetProvider.updateAll(applicationContext)
                DailyScheduleWidgetProvider.updateAll(applicationContext)
                SmartBriefWidgetProvider.updateAll(applicationContext)
            }
        }
    }

    private fun parseAndSaveIfSchedule(store: WidgetStore, text: String): Boolean {
        val timeRangeRegex = Regex("(\\d{1,2}[:.]\\d{2})\\s*[-–—]\\s*(\\d{1,2}[:.]\\d{2})")
        val roomRegex = Regex(
            "(?:^|[\\s,(])(?:кабинет|каб\\.?|ауд\\.?|к\\.)\\s*([0-9А-Яа-яA-Za-z\\-]+)",
            RegexOption.IGNORE_CASE
        )
        val match = timeRangeRegex.find(text) ?: return false
        val start = DateParser.normalizeTimeOrNull(match.groupValues[1]) ?: return false
        val end = DateParser.normalizeTimeOrNull(match.groupValues[2]) ?: return false

        var rest = text.replace(match.value, "")
        var room = ""
        roomRegex.find(rest)?.let { rm ->
            room = rm.groupValues[1].trim()
            rest = rest.replace(rm.value, "")
        }

        val subject = rest
            .replace("Следующий урок", "", ignoreCase = true)
            .replace("Моя Школа", "", ignoreCase = true)
            .replace(Regex("\\s{2,}"), " ")
            .trim(' ', ':', '-', '—', '·', ',')
            .ifBlank { "Урок" }

        val todayDow = LocalDate.now().dayOfWeek.value
        val current = store.getLessons().toMutableList()
        val existingIdx = current.indexOfFirst { it.dayOfWeek == todayDow && it.startTime == start }
        val lesson = Lesson(
            id = if (existingIdx >= 0) current[existingIdx].id else UUID.randomUUID().toString(),
            dayOfWeek = todayDow,
            subject = subject,
            startTime = start,
            endTime = end,
            room = room.ifBlank { if (existingIdx >= 0) current[existingIdx].room else "" }
        )
        if (existingIdx >= 0) {
            current[existingIdx] = lesson
        } else {
            current.add(lesson)
        }
        store.saveLessons(current)
        return true
    }
}
