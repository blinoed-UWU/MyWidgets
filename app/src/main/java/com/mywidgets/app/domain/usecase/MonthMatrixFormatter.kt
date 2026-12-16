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
    val compactGrid: String
)

object MonthMatrixFormatter {

    private val monthTitleFmt = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))

    fun build(today: LocalDate = LocalDate.now()): MonthMatrixResult {
        val totalDays = today.lengthOfMonth()
        val passed = today.dayOfMonth
        val left = (totalDays - passed).coerceAtLeast(0)
        val firstDowOffset = today.withDayOfMonth(1).dayOfWeek.value - 1 // 0=Mon..6=Sun

        val cells = mutableListOf<String>()
        repeat(firstDowOffset) { cells.add(" ") }
        for (day in 1..totalDays) {
            val ch = when {
                day < passed -> "●"
                day == passed -> "◉"
                else -> "○"
            }
            cells.add(ch)
        }

        val fullGrid = cells.chunked(7).joinToString("\n") { row ->
            row.joinToString(" ")
        }

        // Compact 10-dot progress strip for tiny/1-row widgets
        val filledTen = ((passed * 10.0) / totalDays).toInt().coerceIn(0, 10)
        val compactGrid = buildString {
            for (i in 1..10) {
                append(
                    when {
                        i < filledTen -> "●"
                        i == filledTen && filledTen > 0 -> "◉"
                        else -> "○"
                    }
                )
                if (i < 10) append(' ')
            }
        }

        val title = today.format(monthTitleFmt).replaceFirstChar { it.uppercase() }
        return MonthMatrixResult(
            monthTitle = title,
            daysPassed = passed,
            daysTotal = totalDays,
            daysLeft = left,
            fullGrid = fullGrid,
            compactGrid = compactGrid
        )
    }
}
