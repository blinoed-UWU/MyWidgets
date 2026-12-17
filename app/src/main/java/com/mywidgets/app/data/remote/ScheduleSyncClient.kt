package com.mywidgets.app.data.remote

import com.mywidgets.app.BuildConfig
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.usecase.DateParser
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
        val rawUrl = urlString.trim()
        if (rawUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Укажите ссылку на расписание"))
        }
        val normalizedUrl = if (rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true)) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        runCatching {
            val conn = (URL(normalizedUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "MyWidgets/${BuildConfig.VERSION_NAME}")
            }
            try {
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
            } finally {
                conn.disconnect()
            }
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
        val timeRegex = Regex("(\\d{1,2}[:.]\\d{2})\\s*[-–—]\\s*(\\d{1,2}[:.]\\d{2})")
        val roomRegex = Regex(
            "(?:^|[\\s,(])(?:кабинет|каб\\.?|ауд\\.?|к\\.)\\s*([0-9А-Яа-яA-Za-z\\-]+)|\\(\\s*(\\d{1,4}[А-Яа-яA-Za-z]?)\\s*\\)",
            RegexOption.IGNORE_CASE
        )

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
            val start = DateParser.normalizeTimeOrNull(match.groupValues[1]) ?: return@forEach
            val end = DateParser.normalizeTimeOrNull(match.groupValues[2]) ?: return@forEach

            var rest = clean.replace(match.value, "")
            var room = ""
            val roomMatch = roomRegex.find(rest)
            if (roomMatch != null) {
                room = (roomMatch.groupValues[1].ifBlank { roomMatch.groupValues[2] }).trim()
                rest = rest.replace(roomMatch.value, "")
            }

            val subject = rest
                .replace(Regex("^\\d+[.)\\s]+"), "")
                .replace(Regex("\\s{2,}"), " ")
                .trim(' ', '-', '—', '·', ':', ',', '(', ')')
                .ifBlank { "Урок" }

            lessons.add(
                Lesson(
                    id = UUID.randomUUID().toString(),
                    dayOfWeek = currentDay,
                    subject = subject,
                    startTime = start,
                    endTime = end,
                    room = room
                )
            )
        }
        return lessons
    }

    fun parseIcs(icsText: String): List<Lesson> {
        val unfolded = icsText
            .replace("\r\n ", "")
            .replace("\r\n\t", "")
            .replace("\n ", "")
            .replace("\n\t", "")

        val lessons = mutableListOf<Lesson>()
        val events = unfolded.split("BEGIN:VEVENT")
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
        for (block in events.drop(1)) {
            val endIdx = block.indexOf("END:VEVENT")
            val content = if (endIdx > 0) block.substring(0, endIdx) else block
            var summary = ""
            var location = ""
            var dtStart = ""
            var dtEnd = ""
            content.lines().forEach { raw ->
                val line = raw.trim()
                when {
                    line.startsWith("SUMMARY:", ignoreCase = true) ||
                        line.startsWith("SUMMARY;", ignoreCase = true) -> {
                        summary = line.substringAfter(':').replace("\\,", ",").trim()
                    }
                    line.startsWith("LOCATION:", ignoreCase = true) ||
                        line.startsWith("LOCATION;", ignoreCase = true) -> {
                        location = line.substringAfter(':')
                            .replace("каб.", "", ignoreCase = true)
                            .replace("кабинет", "", ignoreCase = true)
                            .trim()
                    }
                    line.startsWith("DTSTART", ignoreCase = true) -> {
                        dtStart = line.substringAfter(':').trim()
                    }
                    line.startsWith("DTEND", ignoreCase = true) -> {
                        dtEnd = line.substringAfter(':').trim()
                    }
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
                    endTime = endDt.format(timeFmt),
                    room = location
                )
            )
        }
        return lessons.distinctBy { Triple(it.dayOfWeek, it.subject, it.startTime) }
    }

    private fun parseJson(jsonText: String): List<Lesson> {
        val arr = JSONArray(jsonText)
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val subject = obj.optString("subject").ifBlank { obj.optString("name") }
            if (subject.isBlank()) return@mapNotNull null
            val start = DateParser.normalizeTimeOrNull(obj.optString("startTime", obj.optString("start", "08:30"))) ?: "08:30"
            val end = DateParser.normalizeTimeOrNull(obj.optString("endTime", obj.optString("end", "09:15"))) ?: "09:15"
            Lesson(
                id = obj.optString("id", UUID.randomUUID().toString()),
                dayOfWeek = obj.optInt("dayOfWeek", obj.optInt("day", 1)).coerceIn(1, 7),
                subject = subject,
                startTime = start,
                endTime = end,
                room = obj.optString("room", "")
            )
        }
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
}
