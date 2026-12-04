package com.mywidgets.app.data.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

/**
 * Listens to notifications from "Моя Школа" (and compatible school diary apps)
 * to automatically capture schedule updates and refresh the Next Lesson widget.
 */
class MoyaShkolaNotificationListener : NotificationListenerService() {

    private val knownPackages = setOf(
        "ru.mos.school",
        "ru.gosuslugi.myschool",
        "ru.edu.myschool",
        "ru.dnevnik.mos",
        "ru.school.mos"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName?.lowercase() ?: return
        val isSchoolApp = pkg in knownPackages ||
            pkg.contains("myschool") ||
            pkg.contains("school") ||
            pkg.contains("shkola")

        if (!isSchoolApp) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val combined = listOf(title, bigText.ifBlank { text }).filter { it.isNotBlank() }.joinToString(" — ")
        if (combined.isBlank()) return

        val store = WidgetStore(applicationContext)
        val timeNow = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))
        store.setLastMoyaShkolaSync("$timeNow: $combined")

        parseAndSaveIfSchedule(store, combined)
        NextLessonWidgetProvider.updateAll(applicationContext)
    }

    private fun parseAndSaveIfSchedule(store: WidgetStore, text: String) {
        // Match patterns like "Алгебра 09:25-10:10" or "09:25–10:10 Физика"
        val timeRangeRegex = Regex("(\\d{1,2}:\\d{2})\\s*[-–—]\\s*(\\d{1,2}:\\d{2})")
        val match = timeRangeRegex.find(text) ?: return
        val start = normalizeTime(match.groupValues[1])
        val end = normalizeTime(match.groupValues[2])
        val subject = text.replace(match.value, "")
            .replace("Следующий урок", "", ignoreCase = true)
            .replace("Моя Школа", "", ignoreCase = true)
            .trim(' ', ':', '-', '—', '·')
            .ifBlank { "Урок" }

        val todayDow = LocalDate.now().dayOfWeek.value
        val current = store.getLessons().toMutableList()
        val existingIdx = current.indexOfFirst { it.dayOfWeek == todayDow && it.startTime == start }
        val lesson = Lesson(
            id = if (existingIdx >= 0) current[existingIdx].id else UUID.randomUUID().toString(),
            dayOfWeek = todayDow,
            subject = subject,
            startTime = start,
            endTime = end
        )
        if (existingIdx >= 0) {
            current[existingIdx] = lesson
        } else {
            current.add(lesson)
        }
        store.saveLessons(current)
    }

    private fun normalizeTime(raw: String): String {
        val parts = raw.split(":")
        val h = parts.getOrNull(0)?.padStart(2, '0') ?: "08"
        val m = parts.getOrNull(1)?.padStart(2, '0') ?: "30"
        return "$h:$m"
    }
}
