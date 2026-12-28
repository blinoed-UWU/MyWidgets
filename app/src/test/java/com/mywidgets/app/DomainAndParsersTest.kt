package com.mywidgets.app

import com.mywidgets.app.data.remote.GitHubUpdater
import com.mywidgets.app.data.remote.ScheduleSyncClient
import com.mywidgets.app.data.remote.WeatherCodeMapper
import com.mywidgets.app.domain.model.AppThemeMode
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.EngineRefreshMode
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.GoalSavingsState
import com.mywidgets.app.domain.model.Lesson
import com.mywidgets.app.domain.model.MoodLevel
import com.mywidgets.app.domain.model.OwnerProfile
import com.mywidgets.app.domain.model.WaterTrackerState
import com.mywidgets.app.domain.model.WidgetCornerStyle
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetLayoutTier
import com.mywidgets.app.domain.model.WidgetSizeClassifier
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.domain.usecase.AsciiShapeRenderer
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.domain.usecase.MonthMatrixFormatter
import com.mywidgets.app.domain.usecase.RunCustomWidgetScriptUseCase
import com.mywidgets.app.domain.usecase.ScriptContext
import com.mywidgets.app.widgets.BreatheWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.FocusTimerWidgetProvider
import com.mywidgets.app.widgets.GoalSavingsWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    // 2. GetNextLessonUseCase + active lesson progress % + shortStatusText + DaySchedule rollover
    @Test
    fun getNextLesson_handlesActiveProgressBreakRolloverAndEmpty() {
        val useCase = GetNextLessonUseCase()
        val lessons = listOf(
            Lesson("1", 1, "Алгебра", "08:30", "09:15", "204"),
            Lesson("2", 1, "Физика", "09:25", "10:10", "305"),
            Lesson("3", 2, "Химия", "08:30", "09:15", "101")
        )

        // Monday 08:45 -> active Алгебра, 15/45 min = 33%, 30 min left, 1 lesson remaining, following Физика
        val active = useCase(lessons, LocalDateTime.of(2026, 12, 14, 8, 45))
        assertTrue(active.isCurrent)
        assertEquals("Алгебра", active.currentOrNext?.subject)
        assertEquals("Физика", active.followingLesson?.subject)
        assertEquals(1, active.remainingCount)
        assertEquals("До конца: 30 мин", active.statusText)
        assertEquals("30м", active.shortStatusText)
        assertEquals(33, active.progressPercent)

        // Monday 09:14 -> near end of Алгебра (44/45 min = 97%)
        val nearEnd = useCase(lessons, LocalDateTime.of(2026, 12, 14, 9, 14))
        assertTrue(nearEnd.isCurrent)
        assertEquals(97, nearEnd.progressPercent)
        assertEquals("1м", nearEnd.shortStatusText)

        // Monday 08:30 -> exact start of Алгебра (clamped to >= 1%)
        val exactStart = useCase(lessons, LocalDateTime.of(2026, 12, 14, 8, 30))
        assertTrue(exactStart.isCurrent)
        assertEquals(1, exactStart.progressPercent)

        // Monday 09:20 -> break before Физика (5 min), 1 remaining, 0% active progress
        val duringBreak = useCase(lessons, LocalDateTime.of(2026, 12, 14, 9, 20))
        assertFalse(duringBreak.isCurrent)
        assertEquals("Физика", duringBreak.currentOrNext?.subject)
        assertEquals("До начала: 5 мин", duringBreak.statusText)
        assertEquals("через 5м", duringBreak.shortStatusText)
        assertEquals(0, duringBreak.progressPercent)
        assertEquals(1, duringBreak.remainingCount)

        // Monday 15:00 -> rolls over to Tuesday ("Завтра")
        val afterSchool = useCase(lessons, LocalDateTime.of(2026, 12, 14, 15, 0))
        assertEquals("Химия", afterSchool.currentOrNext?.subject)
        assertEquals("Завтра", afterSchool.dayLabel)
        assertEquals("Завтра", afterSchool.shortStatusText)
        assertEquals(0, afterSchool.progressPercent)

        val daySched = useCase.getDaySchedule(lessons, LocalDateTime.of(2026, 12, 14, 15, 0))
        assertTrue(daySched.dayLabel.startsWith("Завтра"))
        assertEquals(1, daySched.lessons.size)
        assertEquals("3", daySched.activeLessonId)

        // Empty schedule
        val empty = useCase(emptyList(), LocalDateTime.of(2026, 12, 14, 10, 0))
        assertNull(empty.currentOrNext)
        assertEquals("Расписание пусто", empty.statusText)
        assertEquals("Пусто", empty.shortStatusText)
        assertEquals(0, empty.progressPercent)
    }

    // 3. 2D WidgetSizeClassifier: 1x1, 2x1, 3x1, 4x1, 1x2, 1x4, 2x2, 4x2, 4x3 + OEM portrait/landscape resolution
    @Test
    fun widgetSizeClassifier_classifiesAll2DGridShapesWithoutCollapsingStripsOrColumns() {
        // 1x1 true tiny square
        val s1x1 = WidgetSizeClassifier.classify(64, 64)
        assertEquals(WidgetLayoutTier.TINY_SQUARE, s1x1.tier)
        assertTrue(s1x1.isTinySquare)
        assertTrue(s1x1.isNarrow)
        assertTrue(s1x1.isShort)
        assertFalse(s1x1.isWideStrip)
        assertFalse(s1x1.isTallColumn)

        // 2x1 medium wide strip
        val s2x1 = WidgetSizeClassifier.classify(130, 64)
        assertEquals(WidgetLayoutTier.WIDE_STRIP, s2x1.tier)
        assertTrue(s2x1.isWideStrip)
        assertTrue(s2x1.isMediumWidth)
        assertFalse(s2x1.isWide)
        assertFalse(s2x1.isTinySquare)

        // 3x1 wide strip
        val s3x1 = WidgetSizeClassifier.classify(210, 64)
        assertEquals(WidgetLayoutTier.WIDE_STRIP, s3x1.tier)
        assertTrue(s3x1.isWideStrip)
        assertTrue(s3x1.isWide)
        assertFalse(s3x1.isTinySquare)

        // 4x1 wide strip (the user-reported bug case — must NEVER be TINY_SQUARE!)
        val s4x1 = WidgetSizeClassifier.classify(290, 64)
        assertEquals(WidgetLayoutTier.WIDE_STRIP, s4x1.tier)
        assertTrue(s4x1.isWideStrip)
        assertTrue(s4x1.isWide)
        assertTrue(s4x1.isExtraWide)
        assertTrue(s4x1.isShort)
        assertFalse(s4x1.isTinySquare)
        assertFalse(s4x1.isNarrow)

        // 1x2 tall narrow column (also previously collapsed to isTiny!)
        val s1x2 = WidgetSizeClassifier.classify(70, 140)
        assertEquals(WidgetLayoutTier.TALL_COLUMN, s1x2.tier)
        assertTrue(s1x2.isTallColumn)
        assertTrue(s1x2.isNarrow)
        assertFalse(s1x2.isShort)
        assertFalse(s1x2.isExpandedHeight)
        assertFalse(s1x2.isTinySquare)

        // 1x4 extra-tall narrow column
        val s1x4 = WidgetSizeClassifier.classify(70, 280)
        assertEquals(WidgetLayoutTier.TALL_COLUMN, s1x4.tier)
        assertTrue(s1x4.isTallColumn)
        assertTrue(s1x4.isExpandedHeight)
        assertTrue(s1x4.isVeryTall)
        assertFalse(s1x4.isTinySquare)

        // 2x2 compact card
        val s2x2 = WidgetSizeClassifier.classify(145, 145)
        assertEquals(WidgetLayoutTier.COMPACT_CARD, s2x2.tier)
        assertTrue(s2x2.isCompactCard)
        assertTrue(s2x2.isMediumWidth)
        assertFalse(s2x2.isShort)
        assertFalse(s2x2.isExpandedHeight)

        // 4x2 standard card
        val s4x2 = WidgetSizeClassifier.classify(290, 150)
        assertEquals(WidgetLayoutTier.STANDARD_CARD, s4x2.tier)
        assertTrue(s4x2.isStandardCard)
        assertTrue(s4x2.isWide)
        assertFalse(s4x2.isShort)
        assertFalse(s4x2.isExpandedHeight)

        // 4x3 large card
        val s4x3 = WidgetSizeClassifier.classify(290, 220)
        assertEquals(WidgetLayoutTier.LARGE_CARD, s4x3.tier)
        assertTrue(s4x3.isLargeCard)
        assertTrue(s4x3.isWide)
        assertTrue(s4x3.isExpandedHeight)
    }

    @Test
    fun widgetSizeClassifier_resolvesPortraitLandscapeAndOemBundlesSafely() {
        // Classic Pixel / One UI / HyperOS portrait bundle for 4x2:
        // minH = 62 (landscape height!), maxH = 150 (portrait height!)
        val portrait4x2 = WidgetSizeClassifier.resolveAndClassify(
            minW = 290,
            maxW = 340,
            minH = 62,
            maxH = 150,
            isLandscape = false
        )
        assertEquals(290, portrait4x2.widthDp)
        assertEquals(150, portrait4x2.heightDp)
        assertEquals(WidgetLayoutTier.STANDARD_CARD, portrait4x2.tier)

        // Same widget in landscape uses (maxW=340, minH=62) -> WIDE_STRIP
        val landscape4x2 = WidgetSizeClassifier.resolveAndClassify(
            minW = 290,
            maxW = 340,
            minH = 62,
            maxH = 150,
            isLandscape = true
        )
        assertEquals(340, landscape4x2.widthDp)
        assertEquals(62, landscape4x2.heightDp)
        assertEquals(WidgetLayoutTier.WIDE_STRIP, landscape4x2.tier)

        // Android 12+ OPTION_APPWIDGET_SIZES picks portrait vs landscape accurately
        val sizes = listOf(290 to 68, 340 to 48)
        val fromSizesPortrait = WidgetSizeClassifier.resolveAndClassify(
            minW = 0, maxW = 0, minH = 0, maxH = 0,
            isLandscape = false,
            reportedSizes = sizes
        )
        assertEquals(290, fromSizesPortrait.widthDp)
        assertEquals(68, fromSizesPortrait.heightDp)
        assertEquals(WidgetLayoutTier.WIDE_STRIP, fromSizesPortrait.tier)

        val fromSizesLandscape = WidgetSizeClassifier.resolveAndClassify(
            minW = 0, maxW = 0, minH = 0, maxH = 0,
            isLandscape = true,
            reportedSizes = sizes
        )
        assertEquals(340, fromSizesLandscape.widthDp)
        assertEquals(48, fromSizesLandscape.heightDp)

        // Missing / zero OEM options fall back safely to default 180x110 (COMPACT_CARD, never TINY_SQUARE)
        val fallback = WidgetSizeClassifier.resolveAndClassify(
            minW = 0, maxW = 0, minH = 0, maxH = 0, isLandscape = false
        )
        assertEquals(WidgetSizeClassifier.DEFAULT_WIDTH_DP, fallback.widthDp)
        assertEquals(WidgetSizeClassifier.DEFAULT_HEIGHT_DP, fallback.heightDp)
        assertEquals(WidgetLayoutTier.COMPACT_CARD, fallback.tier)
    }

    // 4. RunCustomWidgetScriptUseCase (Python DSL)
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

    // 5. AsciiShapeRenderer (7 shapes + dice face-on 1..6)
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

    // 6. GitHubUpdater Semver Comparison
    @Test
    fun semverComparison_handlesPrefixesSuffixesAndEquality() {
        assertTrue(GitHubUpdater.isVersionNewer("2.1.0", "2.0.0"))
        assertTrue(GitHubUpdater.isVersionNewer("2.4.0", "2.3.0"))
        assertTrue(GitHubUpdater.isVersionNewer("10.0.0", "2.9.9"))
        assertTrue(GitHubUpdater.isVersionNewer("v2.1", "2.0.9"))
        assertTrue(GitHubUpdater.isVersionNewer("1.3.2-rc1", "1.3.1"))
        assertFalse(GitHubUpdater.isVersionNewer("v2.4.0", "2.4.0"))
        assertFalse(GitHubUpdater.isVersionNewer("2.1.0", "2.1.0"))
        assertFalse(GitHubUpdater.isVersionNewer("1.2.9", "1.3.0"))
    }

    // 7. ScheduleSyncClient smart text & folded ICS with room extraction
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

    // 8. WeatherCodeMapper, MonthMatrixFormatter (full/compact/narrow/micro), FocusTimerState & Catalog count
    @Test
    fun weatherMapper_monthMatrix_focusTimerAndWidgetCatalogWorkAccurately() {
        assertEquals(27, WidgetKind.entries.size)
        assertTrue(WidgetKind.entries.contains(WidgetKind.SMART_BRIEF))
        assertTrue(WidgetKind.entries.contains(WidgetKind.WATER_TRACKER))
        assertTrue(WidgetKind.entries.contains(WidgetKind.WORLD_CLOCK))
        assertTrue(WidgetKind.entries.contains(WidgetKind.BREATHE_BOX))
        assertTrue(WidgetKind.entries.contains(WidgetKind.MOOD_CHECKIN))
        assertTrue(WidgetKind.entries.contains(WidgetKind.GOAL_SAVINGS))
        assertTrue(WidgetKind.entries.contains(WidgetKind.OWNER_CARD))

        assertEquals("☀" to "Ясно", WeatherCodeMapper.describe(0))
        assertEquals("🌧" to "Дождь", WeatherCodeMapper.describe(61))
        assertEquals("❄" to "Снег", WeatherCodeMapper.describe(73))
        assertEquals("+5°", WeatherCodeMapper.formatTemperature(5.2))
        assertEquals("-3°", WeatherCodeMapper.formatTemperature(-3.1))
        assertEquals("32°F", WeatherCodeMapper.formatTemperature(0.0, useFahrenheit = true))
        assertEquals("68°F", WeatherCodeMapper.formatTemperature(20.0, useFahrenheit = true))

        val leapFeb = MonthMatrixFormatter.build(LocalDate.of(2028, 2, 15))
        assertEquals(29, leapFeb.daysTotal)
        assertEquals(15, leapFeb.daysPassed)
        assertEquals(14, leapFeb.daysLeft)
        assertTrue(leapFeb.fullGrid.contains("◉"))
        assertTrue(leapFeb.narrowGrid.contains("◉"))
        assertEquals(8, leapFeb.narrowGrid.split('\n').size) // 29 days / 4 per row = 8 rows
        assertEquals(2, leapFeb.microGrid.split('\n').size) // 2x5 micro grid

        val dec = MonthMatrixFormatter.build(LocalDate.of(2026, 12, 31))
        assertEquals(31, dec.daysTotal)
        assertEquals(0, dec.daysLeft)

        val running = FocusTimerState(
            isRunning = true,
            durationSeconds = 1500,
            remainingSeconds = 1500,
            endEpochMs = 1_750_000L
        )
        assertEquals(750, running.computeRemainingSeconds(1_000_000L))
        assertEquals(50, running.progressPercent(1_000_000L))
        assertEquals(0, running.computeRemainingSeconds(1_800_000L))
        assertEquals(100, running.progressPercent(1_800_000L))

        val idle = FocusTimerState(isRunning = false, durationSeconds = 1500, remainingSeconds = 1500)
        assertEquals(0, idle.progressPercent(1_000_000L))

        // FocusTimer preset duration cycle includes 60 min
        assertEquals(15, FocusTimerWidgetProvider.nextDurationMinutes(5))
        assertEquals(25, FocusTimerWidgetProvider.nextDurationMinutes(15))
        assertEquals(45, FocusTimerWidgetProvider.nextDurationMinutes(25))
        assertEquals(60, FocusTimerWidgetProvider.nextDurationMinutes(45))
        assertEquals(5, FocusTimerWidgetProvider.nextDurationMinutes(60))
    }

    // 9. WidgetTheme (10 themes), AppThemeMode (incl. OLED) & v2.3.0 settings/model helpers
    @Test
    fun widgetThemes_includeAllTenThemesWithBackwardCompatAndSettingsModels() {
        val ids = WidgetTheme.entries.map { it.id }
        assertEquals(
            listOf("auto", "light", "dark", "oled", "mono_ink", "paper", "nord", "emerald", "blur", "liquid_glass"),
            ids
        )
        assertEquals(WidgetTheme.OLED, WidgetTheme.fromId("oled"))
        assertEquals(WidgetTheme.MONO_INK, WidgetTheme.fromId("mono_ink"))
        assertEquals(WidgetTheme.PAPER, WidgetTheme.fromId("paper"))
        assertEquals(WidgetTheme.NORD, WidgetTheme.fromId("nord"))
        assertEquals(WidgetTheme.EMERALD, WidgetTheme.fromId("emerald"))
        assertEquals(WidgetTheme.BLUR, WidgetTheme.fromId("blur"))
        assertEquals(WidgetTheme.LIQUID_GLASS, WidgetTheme.fromId("liquid_glass"))
        assertEquals(WidgetTheme.AUTO, WidgetTheme.fromId("unknown_theme"))
        assertEquals(WidgetTheme.AUTO, WidgetTheme.fromId(null))
        assertEquals("Чёрный", WidgetTheme.OLED.label)
        assertEquals("Матовое стекло", WidgetTheme.BLUR.label)
        assertEquals("Liquid Glass", WidgetTheme.LIQUID_GLASS.label)

        assertEquals(AppThemeMode.OLED, AppThemeMode.fromId("oled"))
        assertEquals(listOf("auto", "light", "dark", "oled"), AppThemeMode.entries.map { it.id })
        assertEquals(WidgetCornerStyle.SHARP, WidgetCornerStyle.fromId("sharp"))
        assertEquals(WidgetCornerStyle.STANDARD, WidgetCornerStyle.fromId("bad"))
        assertEquals(EngineRefreshMode.LIVE, EngineRefreshMode.fromId("live"))
        assertEquals(EngineRefreshMode.BALANCED, EngineRefreshMode.fromId(null))
        assertEquals(MoodLevel.FLOW, MoodLevel.fromId("flow"))
        assertNull(MoodLevel.fromId("unknown"))

        // MonthMatrix Sunday-first offset differs from Monday-first for 2026-12-01 (Tuesday)
        val monGrid = MonthMatrixFormatter.build(LocalDate.of(2026, 12, 1), weekStartsSunday = false).fullGrid
        val sunGrid = MonthMatrixFormatter.build(LocalDate.of(2026, 12, 1), weekStartsSunday = true).fullGrid
        assertNotEquals(monGrid, sunGrid)

        // Python DSL exposes owner, owner_bio, water_ml
        val res = RunCustomWidgetScriptUseCase()(
            code = """
                title = f"{owner}"
                body = f"{owner_bio} · {water_ml} мл"
            """.trimIndent(),
            ctx = ScriptContext(ownerName = "Mark", ownerBio = "Dev", waterMl = 1250)
        )
        assertNull(res.error)
        assertEquals("Mark", res.title)
        assertEquals("Dev · 1250 мл", res.body)
    }

    // 10. v2.4.0 lifestyle helpers & default state invariants
    @Test
    fun lifestyleHelpers_formatAmountsClampBreatheAndPreserveDefaults() {
        assertEquals("0", GoalSavingsWidgetProvider.formatAmount(0L))
        assertEquals("500", GoalSavingsWidgetProvider.formatAmount(500L))
        assertEquals("12 500", GoalSavingsWidgetProvider.formatAmount(12500L))
        assertEquals("1 000 000", GoalSavingsWidgetProvider.formatAmount(1_000_000L))

        assertEquals("Вдох · 4с", BreatheWidgetProvider.phaseLabel(0))
        assertEquals("Пауза · 4с", BreatheWidgetProvider.phaseLabel(1))
        assertEquals("Выдох · 4с", BreatheWidgetProvider.phaseLabel(2))
        assertEquals("Пауза · 4с", BreatheWidgetProvider.phaseLabel(3))
        assertEquals("Вдох · 4с", BreatheWidgetProvider.phaseLabel(-5))
        assertEquals("Пауза · 4с", BreatheWidgetProvider.phaseLabel(99))
        assertEquals("◉ ○ ○ ○", BreatheWidgetProvider.phaseDots(0))
        assertEquals("● ◉ ○ ○", BreatheWidgetProvider.phaseDots(1))
        assertEquals("● ● ● ◉", BreatheWidgetProvider.phaseDots(3))

        val owner = OwnerProfile()
        assertTrue(owner.name.isNotBlank())
        assertTrue(owner.handle.startsWith("@"))
        val water = WaterTrackerState()
        assertTrue(water.goalMl >= 500 && water.stepMl >= 50)
        val goal = GoalSavingsState()
        assertTrue(goal.targetAmount > 0L && goal.stepAmount > 0L && goal.currency.isNotBlank())
    }
}
