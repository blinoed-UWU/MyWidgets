package com.mywidgets.app

import com.mywidgets.app.data.remote.GitHubUpdater
import com.mywidgets.app.data.remote.ScheduleSyncClient
import com.mywidgets.app.data.remote.WeatherCodeMapper
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.usecase.AsciiShapeRenderer
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.domain.usecase.MonthMatrixFormatter
import com.mywidgets.app.domain.usecase.RunCustomWidgetScriptUseCase
import com.mywidgets.app.domain.usecase.ScriptContext
import com.mywidgets.app.widgets.CountdownWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class DomainAndParsersTest {

    // 1. DateParser & Countdown formatting
    @Test
    fun dateParser_parsesAllSupportedFormats_andRejectsInvalid() {
        val expected = LocalDate.of(2028, 6, 1)
        assertEquals(expected, DateParser.parseFlexibleDate("2028-06-01"))
        assertEquals(expected, DateParser.parseFlexibleDate("2028-6-1"))
        assertEquals(expected, DateParser.parseFlexibleDate("01.06.2028"))
        assertEquals(expected, DateParser.parseFlexibleDate("1.6.2028"))
        assertEquals(expected, DateParser.parseFlexibleDate("01/06/2028"))
        assertEquals(expected, DateParser.parseFlexibleDate("1/6/2028"))
        assertEquals(expected, DateParser.parseFlexibleDate("2028.06.01"))
        assertEquals(expected, DateParser.parseFlexibleDate("01-06-2028"))
        assertNull(DateParser.parseFlexibleDate(""))
        assertNull(DateParser.parseFlexibleDate("not-a-date"))
    }

    @Test
    fun dateParser_normalizesTime_andComputesSignedDayDelta() {
        assertEquals("08:30", DateParser.normalizeTimeOrNull("8:30"))
        assertEquals("09:05", DateParser.normalizeTimeOrNull("9.05"))
        assertEquals("23:59", DateParser.normalizeTimeOrNull("23:59"))
        assertNull(DateParser.normalizeTimeOrNull("25:00"))
        assertNull(DateParser.normalizeTimeOrNull("12:60"))
        assertNull(DateParser.normalizeTimeOrNull("bad"))

        val today = LocalDate.of(2026, 12, 16)
        assertEquals(0L, DateParser.computeDaysFrom(today, LocalDate.of(2026, 12, 16)))
        assertEquals(1L, DateParser.computeDaysFrom(today, LocalDate.of(2026, 12, 17)))
        assertEquals(-5L, DateParser.computeDaysFrom(today, LocalDate.of(2026, 12, 11)))
        assertEquals("Сегодня!", CountdownWidgetProvider.formatDaysLabel(0L))
        assertEquals("Завтра!", CountdownWidgetProvider.formatDaysLabel(1L))
        assertEquals("14 дн.", CountdownWidgetProvider.formatDaysLabel(14L))
        assertEquals("Прошло 5 дн.", CountdownWidgetProvider.formatDaysLabel(-5L))
    }

    // 2. GetNextLessonUseCase + DaySchedule rollover
    @Test
    fun getNextLesson_handlesActiveBreakRolloverAndEmpty() {
        val useCase = GetNextLessonUseCase()
        val lessons = listOf(
            Lesson("1", 1, "Алгебра", "08:30", "09:15", "204"),
            Lesson("2", 1, "Физика", "09:25", "10:10", "305"),
            Lesson("3", 2, "Химия", "08:30", "09:15", "101")
        )

        // Monday 08:45 -> active Алгебра, 30 min left, 1 lesson remaining, following Физика
        val active = useCase(lessons, LocalDateTime.of(2026, 12, 14, 8, 45))
        assertTrue(active.isCurrent)
        assertEquals("Алгебра", active.currentOrNext?.subject)
        assertEquals("Физика", active.followingLesson?.subject)
        assertEquals(1, active.remainingCount)
        assertEquals("До конца: 30 мин", active.statusText)

        // Monday 09:20 -> break before Физика (5 min), 1 remaining
        val duringBreak = useCase(lessons, LocalDateTime.of(2026, 12, 14, 9, 20))
        assertFalse(duringBreak.isCurrent)
        assertEquals("Физика", duringBreak.currentOrNext?.subject)
        assertEquals("До начала: 5 мин", duringBreak.statusText)
        assertEquals(1, duringBreak.remainingCount)

        // Monday 15:00 -> rolls over to Tuesday ("Завтра")
        val afterSchool = useCase(lessons, LocalDateTime.of(2026, 12, 14, 15, 0))
        assertEquals("Химия", afterSchool.currentOrNext?.subject)
        assertEquals("Завтра", afterSchool.dayLabel)

        val daySched = useCase.getDaySchedule(lessons, LocalDateTime.of(2026, 12, 14, 15, 0))
        assertTrue(daySched.dayLabel.startsWith("Завтра"))
        assertEquals(1, daySched.lessons.size)
        assertEquals("3", daySched.activeLessonId)

        // Empty schedule
        val empty = useCase(emptyList(), LocalDateTime.of(2026, 12, 14, 10, 0))
        assertNull(empty.currentOrNext)
        assertEquals("Расписание пусто", empty.statusText)
    }

    // 3. RunCustomWidgetScriptUseCase (Python DSL)
    @Test
    fun pythonDsl_supportsElifAndOrLeftAssocMathBuiltinsAndWeather() {
        val runner = RunCustomWidgetScriptUseCase()
        val ctx = ScriptContext(
            batteryPercent = 78,
            nextLesson = "Физика",
            lessonsLeft = 2,
            temperature = "+14°",
            weatherCondition = "Ясно",
            city = "Казань",
            nowOverride = LocalDateTime.of(2026, 12, 16, 15, 30)
        )
        val code = """
            a = 10 - 3 - 2
            b = (2 + 3) * 4
            c = 17 // 5
            d = 17 % 5
            half = 5 / 2
            chain = half + 1.5
            if hour < 12:
                title = "Утро"
            elif hour >= 12 and hour < 18:
                title = f"{city} {temp}"
            else:
                title = "Вечер"
            body = f"a={a} b={b} c={c} d={d} ch={chain}"
            badge = f"{max(a, c)}/{min(b, d)}"
            footer = f"{next_lesson} ({len(next_lesson)}) {int(3.9)}"
            print("ok")
        """.trimIndent()

        val res = runner(code, ctx)
        assertNull(res.error)
        assertEquals("Казань +14°", res.title)
        assertEquals("a=5 b=20 c=3 d=2 ch=4", res.body)
        assertEquals("5/2", res.badge)
        assertEquals("Физика (6) 3", res.footer)
        assertEquals("ok", res.consoleOutput)
    }

    // 4. AsciiShapeRenderer (7 shapes + dice face-on 1..6)
    @Test
    fun asciiRenderer_rendersAllSevenShapesAndDistinctDiceFaces() {
        for (shape in AsciiShape.entries) {
            val frame = AsciiShapeRenderer.render(shape, 0.7f, 6)
            val lines = frame.split('\n')
            assertEquals("Shape ${shape.name} must have 9 lines", 9, lines.size)
            assertTrue("Shape ${shape.name} must have non-space content", frame.any { it != ' ' && it != '\n' })
        }

        val faceOutputs = (1..6).map { face ->
            val rendered = AsciiShapeRenderer.renderDiceFaceOn(face)
            assertEquals(9, rendered.split('\n').size)
            assertTrue("Dice face $face should include pips", rendered.contains('●'))
            rendered
        }
        assertNotEquals(faceOutputs[0], faceOutputs[5])
    }

    // 5. GitHubUpdater Semver Comparison
    @Test
    fun semverComparison_handlesPrefixesSuffixesAndEquality() {
        assertTrue(GitHubUpdater.isVersionNewer("2.0.0", "1.3.1"))
        assertTrue(GitHubUpdater.isVersionNewer("v2.0", "1.9.9"))
        assertTrue(GitHubUpdater.isVersionNewer("1.3.2-rc1", "1.3.1"))
        assertFalse(GitHubUpdater.isVersionNewer("1.3.1", "1.3.1"))
        assertFalse(GitHubUpdater.isVersionNewer("1.2.9", "1.3.0"))
    }

    // 6. ScheduleSyncClient smart text & folded ICS with room extraction
    @Test
    fun scheduleSync_extractsRoomsFromTextAndUnfoldedIcs() {
        val client = ScheduleSyncClient()
        val text = """
            Понедельник
            1. Алгебра 8:30-9:15 каб. 204
            2. Физика 09:25–10:10 (305)
            Вторник
            1. Химия 10:30-11:15
        """.trimIndent()

        val fromText = client.parseSmartText(text)
        assertEquals(3, fromText.size)
        assertEquals(1, fromText[0].dayOfWeek)
        assertEquals("Алгебра", fromText[0].subject)
        assertEquals("08:30", fromText[0].startTime)
        assertEquals("204", fromText[0].room)
        assertEquals("305", fromText[1].room)
        assertEquals(2, fromText[2].dayOfWeek)

        val ics = "BEGIN:VCALENDAR\r\n" +
            "BEGIN:VEVENT\r\n" +
            "SUMMARY;LANGUAGE=ru:Инфор\r\n" +
            " матика\r\n" +
            "LOCATION:каб. 402\r\n" +
            "DTSTART:20261214T103000\r\n" +
            "DTEND:20261214T111500\r\n" +
            "END:VEVENT\r\n" +
            "END:VCALENDAR"

        val fromIcs = client.parseIcs(ics)
        assertEquals(1, fromIcs.size)
        assertEquals("Информатика", fromIcs[0].subject)
        assertEquals("402", fromIcs[0].room)
        assertEquals("10:30", fromIcs[0].startTime)
        assertEquals("11:15", fromIcs[0].endTime)
    }

    // 7. WeatherCodeMapper, MonthMatrixFormatter, FocusTimerState
    @Test
    fun weatherMapper_monthMatrix_andFocusTimerRemainingWorkAccurately() {
        assertEquals("☀" to "Ясно", WeatherCodeMapper.describe(0))
        assertEquals("🌧" to "Дождь", WeatherCodeMapper.describe(61))
        assertEquals("❄" to "Снег", WeatherCodeMapper.describe(73))
        assertEquals("+5°", WeatherCodeMapper.formatTemperature(5.2))
        assertEquals("-3°", WeatherCodeMapper.formatTemperature(-3.1))

        val leapFeb = MonthMatrixFormatter.build(LocalDate.of(2028, 2, 15))
        assertEquals(29, leapFeb.daysTotal)
        assertEquals(15, leapFeb.daysPassed)
        assertEquals(14, leapFeb.daysLeft)
        assertTrue(leapFeb.fullGrid.contains("◉"))

        val dec = MonthMatrixFormatter.build(LocalDate.of(2026, 12, 31))
        assertEquals(31, dec.daysTotal)
        assertEquals(0, dec.daysLeft)

        val running = FocusTimerState(
            isRunning = true,
            durationSeconds = 1500,
            remainingSeconds = 1500,
            endEpochMs = 1_060_000L
        )
        assertEquals(60, running.computeRemainingSeconds(1_000_000L))
        assertEquals(0, running.computeRemainingSeconds(1_100_000L))
    }
}
