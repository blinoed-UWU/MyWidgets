package com.mywidgets.app.domain.usecase

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object DateParser {
    private val formatters = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("yyyy-M-d"),
        DateTimeFormatter.ofPattern("dd.MM.yyyy"),
        DateTimeFormatter.ofPattern("d.M.yyyy"),
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("yyyy.MM.dd"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy")
    )

    fun parseFlexibleDate(raw: String): LocalDate? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        for (fmt in formatters) {
            val parsed = runCatching { LocalDate.parse(cleaned, fmt) }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    /**
     * Validates and normalizes time strings like "8:30" or "09:05" into strict "HH:mm".
     * Returns null for invalid hours/minutes or malformed input.
     */
    fun normalizeTimeOrNull(raw: String): String? {
        val cleaned = raw.trim().replace('.', ':')
        val parts = cleaned.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
    }

    /**
     * Signed day delta between [today] and [target].
     * Negative means [target] is in the past; 0 means today; positive means future.
     */
    fun computeDaysFrom(today: LocalDate, target: LocalDate): Long =
        ChronoUnit.DAYS.between(today, target)
}
