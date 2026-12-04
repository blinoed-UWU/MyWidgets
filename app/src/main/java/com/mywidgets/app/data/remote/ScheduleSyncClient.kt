package com.mywidgets.app.data.remote

import com.mywidgets.app.domain.model.Lesson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class ScheduleSyncClient {

    suspend fun fetchFromUrl(urlString: String): Result<List<Lesson>> = withContext(Dispatchers.IO) {
        if (urlString.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Укажите ссылку на расписание"))
        }
        runCatching {
            val conn = (URL(urlString.trim()).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", "MyWidgets/2.0")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Сервер вернул код $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val parsed = when {
                body.contains("BEGIN:VCALENDAR", ignoreCase = true) -> parseIcs(body)
                body.trimStart().startsWith("[") -> parseJson(body)
                else -> parseSmartText(body)
            }
            if (parsed.isEmpty()) {
                throw IllegalStateException("Не удалось распознать уроки по ссылке")
            }
            parsed
        }
    }

    fun parseSmartText(rawText: String): List<Lesson> {
        val lessons = mutableListOf<Lesson>()
        var currentDay = 1
        val dayMap = mapOf(
            "понедельник" to 1, "пн" to 1,
            "вторник" to 2, "вт" to 2,
            "среда" to 3, "ср" to 3,
            "четверг" to 4, "чт" to 4,
            "пятница" to 5, "пт" to 5,
            "суббота" to 6, "сб" to 6,
            "воскресенье" to 7, "вс" to 7
        )
        val timeRegex = Regex("(\\d{1,2}:\\d{2})\\s*[-–—]\\s*(\\d{1,2}:\\d{2})")

        rawText.lines().forEach { line ->
            val clean = line.trim()
            if (clean.isBlank()) return@forEach

            val lower = clean.lowercase().trimEnd(':')
            dayMap[lower]?.let {
                currentDay = it
                return@forEach
            }
            dayMap.entries.firstOrNull { lower.startsWith(it.key) && lower.length <= it.key.length + 3 }?.let {
                currentDay = it.value
                return@forEach
            }

            val match = timeRegex.find(clean) ?: return@forEach
            val start = padTime(match.groupValues[1])
            val end = padTime(match.groupValues[2])
            val subject = clean.replace(match.value, "")
                .replace(Regex("^\\d+[.)\\s]+"), "")
                .trim(' ', '-', '—', '·', ':')
                .ifBlank { "Урок" }

            lessons.add(
                Lesson(
                    id = UUID.randomUUID().toString(),
                    dayOfWeek = currentDay,
                    subject = subject,
                    startTime = start,
                    endTime = end
                )
            )
        }
        return lessons
    }

    private fun parseJson(jsonText: String): List<Lesson> {
        val arr = JSONArray(jsonText)
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val subject = obj.optString("subject").ifBlank { obj.optString("name") }
            if (subject.isBlank()) return@mapNotNull null
            Lesson(
                id = obj.optString("id", UUID.randomUUID().toString()),
                dayOfWeek = obj.optInt("dayOfWeek", obj.optInt("day", 1)).coerceIn(1, 7),
                subject = subject,
                startTime = padTime(obj.optString("startTime", obj.optString("start", "08:30"))),
                endTime = padTime(obj.optString("endTime", obj.optString("end", "09:15"))),
                room = obj.optString("room", "")
            )
        }
    }

    private fun parseIcs(icsText: String): List<Lesson> {
        val lessons = mutableListOf<Lesson>()
        val events = icsText.split("BEGIN:VEVENT")
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        for (block in events.drop(1)) {
            val endIdx = block.indexOf("END:VEVENT")
            val content = if (endIdx > 0) block.substring(0, endIdx) else block
            var summary = ""
            var dtStart = ""
            var dtEnd = ""
            content.lines().forEach { raw ->
                val line = raw.trim()
                when {
                    line.startsWith("SUMMARY:") -> summary = line.removePrefix("SUMMARY:").trim()
                    line.startsWith("DTSTART") -> dtStart = line.substringAfter(':').trim()
                    line.startsWith("DTEND") -> dtEnd = line.substringAfter(':').trim()
                }
            }
            if (summary.isBlank() || dtStart.length < 13) continue
            val startDt = parseIcsDateTime(dtStart) ?: continue
            val endDt = parseIcsDateTime(dtEnd) ?: startDt.plusMinutes(45)
            lessons.add(
                Lesson(
                    id = UUID.randomUUID().toString(),
                    dayOfWeek = startDt.dayOfWeek.value,
                    subject = summary,
                    startTime = startDt.format(timeFmt),
                    endTime = endDt.format(timeFmt)
                )
            )
        }
        return lessons.distinctBy { Triple(it.dayOfWeek, it.subject, it.startTime) }
    }

    private fun parseIcsDateTime(raw: String): LocalDateTime? {
        return runCatching {
            val clean = raw.trim()
            if (clean.endsWith("Z")) {
                val base = LocalDateTime.parse(clean.removeSuffix("Z"), DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"))
                ZonedDateTime.of(base, ZoneId.of("UTC"))
                    .withZoneSameInstant(ZoneId.systemDefault())
                    .toLocalDateTime()
            } else {
                LocalDateTime.parse(clean.take(15), DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss"))
            }
        }.getOrNull()
    }

    private fun padTime(raw: String): String {
        val parts = raw.trim().split(":")
        val h = parts.getOrNull(0)?.padStart(2, '0') ?: "08"
        val m = parts.getOrNull(1)?.padStart(2, '0') ?: "30"
        return "$h:$m"
    }
}
