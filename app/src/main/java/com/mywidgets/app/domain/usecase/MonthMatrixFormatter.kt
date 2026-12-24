package com.mywidgets.app.domain.usecase

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class MonthMatrixResult(
    val monthTitle: String,
    val daysPassed: Int,
    val daysTotal: Int,
    val daysLeft: Int,
    val fullGrid: String,
    val compactGrid: String,
    val narrowGrid: String = fullGrid,
    val microGrid: String = compactGrid,
    val shortMonthTitle: String = monthTitle
)

object MonthMatrixFormatter {

    private val monthTitleFmt = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))
    private val shortMonthFmt = DateTimeFormatter.ofPattern("LLL", Locale("ru"))

    fun build(today: LocalDate = LocalDate.now(), weekStartsSunday: Boolean = false): MonthMatrixResult {
        val totalDays = today.lengthOfMonth()
        val passed = today.dayOfMonth
        val left = (totalDays - passed).coerceAtLeast(0)
        val firstDowOffset = if (weekStartsSunday) {
            today.withDayOfMonth(1).dayOfWeek.value % 7 // 0=Sun..6=Sat
        } else {
            today.withDayOfMonth(1).dayOfWeek.value - 1 // 0=Mon..6=Sun
        }

        val cells = mutableListOf<String>()
        repeat(firstDowOffset) { cells.add(" ") }
        val dayDots = (1..totalDays).map { day ->
            when {
                day < passed -> "●"
                day == passed -> "◉"
                else -> "○"
            }
        }
        cells.addAll(dayDots)

        val fullGrid = cells.chunked(7).joinToString("\n") { row ->
            row.joinToString(" ")
        }

        // Narrow 4-column dot matrix for 1x2 / 1x3 / 1x4 tall columns
        val narrowGrid = dayDots.chunked(4).joinToString("\n") { row ->
            row.joinToString(" ")
        }

        // Compact 10-dot horizontal progress strip for wide 1-row widgets
        val filledTen = ((passed * 10.0) / totalDays).toInt().coerceIn(0, 10)
        val tenDots = (1..10).map { i ->
            when {
                i < filledTen -> "●"
                i == filledTen && filledTen > 0 -> "◉"
                else -> "○"
            }
        }
        val compactGrid = tenDots.joinToString(" ")

        // Micro 2x5 dot grid for true 1x1 squares
        val microGrid = tenDots.chunked(5).joinToString("\n") { it.joinToString(" ") }

        val title = today.format(monthTitleFmt).replaceFirstChar { it.uppercase() }
        val shortTitle = today.format(shortMonthFmt).trimEnd('.').replaceFirstChar { it.uppercase() }
        return MonthMatrixResult(
            monthTitle = title,
            daysPassed = passed,
            daysTotal = totalDays,
            daysLeft = left,
            fullGrid = fullGrid,
            compactGrid = compactGrid,
            narrowGrid = narrowGrid,
            microGrid = microGrid,
            shortMonthTitle = shortTitle
        )
    }
}
