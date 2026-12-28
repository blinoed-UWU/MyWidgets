package com.mywidgets.app.presentation.state

import android.app.ActivityManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.compose.runtime.Immutable
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.BreatheState
import com.mywidgets.app.domain.model.CountdownEvent
import com.mywidgets.app.domain.model.CustomWidgetScript
import com.mywidgets.app.domain.model.DayScheduleSummary
import com.mywidgets.app.domain.model.FocusTask
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.GoalSavingsState
import com.mywidgets.app.domain.model.HabitItem
import com.mywidgets.app.domain.model.MoodLevel
import com.mywidgets.app.domain.model.NextLessonSummary
import com.mywidgets.app.domain.model.OwnerProfile
import com.mywidgets.app.domain.model.QuickLaunchShortcut
import com.mywidgets.app.domain.model.QuickNote
import com.mywidgets.app.domain.model.TodoItem
import com.mywidgets.app.domain.model.WaterTrackerState
import com.mywidgets.app.domain.model.WeatherSnapshot
import com.mywidgets.app.domain.model.WidgetCornerStyle
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.domain.model.WorldClockCity
import com.mywidgets.app.domain.usecase.AsciiShapeRenderer
import com.mywidgets.app.domain.usecase.DateParser
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.domain.usecase.MonthMatrixFormatter
import com.mywidgets.app.widgets.AsciiShapeWidgetProvider
import com.mywidgets.app.widgets.BreatheWidgetProvider
import com.mywidgets.app.widgets.ClockWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.CustomScriptWidgetProvider
import com.mywidgets.app.widgets.DailyScheduleWidgetProvider
import com.mywidgets.app.widgets.DayProgressWidgetProvider
import com.mywidgets.app.widgets.DeviceStatsWidgetProvider
import com.mywidgets.app.widgets.FocusTaskWidgetProvider
import com.mywidgets.app.widgets.FocusTimerWidgetProvider
import com.mywidgets.app.widgets.GoalSavingsWidgetProvider
import com.mywidgets.app.widgets.HabitTrackerWidgetProvider
import com.mywidgets.app.widgets.MonthDotMatrixWidgetProvider
import com.mywidgets.app.widgets.MoodCheckInWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import com.mywidgets.app.widgets.OwnerCardWidgetProvider
import com.mywidgets.app.widgets.QuickCounterWidgetProvider
import com.mywidgets.app.widgets.QuickLaunchWidgetProvider
import com.mywidgets.app.widgets.QuickNoteWidgetProvider
import com.mywidgets.app.widgets.QuoteCalmWidgetProvider
import com.mywidgets.app.widgets.SmartBriefWidgetProvider
import com.mywidgets.app.widgets.TodoChecklistWidgetProvider
import com.mywidgets.app.widgets.WaterTrackerWidgetProvider
import com.mywidgets.app.widgets.WeatherWidgetProvider
import com.mywidgets.app.widgets.WeekStripWidgetProvider
import com.mywidgets.app.widgets.WorldClockWidgetProvider
import com.mywidgets.app.widgets.YearProgressWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class DashboardSnapshot(
    val themes: Map<WidgetKind, WidgetTheme>,
    val presetCounts: Map<WidgetKind, Int>,
    val activeCounts: Map<WidgetKind, Int>,
    val totalPinnedWidgets: Int,
    val nextLesson: NextLessonSummary,
    val activeLessonProgress: Float,
    val daySchedule: DayScheduleSummary,
    val weather: WeatherSnapshot,
    val briefDateFull: String,
    val briefDateShort: String,
    val openTodosCount: Int,
    val monthTitle: String,
    val monthShortTitle: String,
    val monthMatrix: String,
    val monthCompactMatrix: String,
    val monthNarrowMatrix: String,
    val monthMicroMatrix: String,
    val monthDaysLeft: Int,
    val quickLaunchShortcuts: List<QuickLaunchShortcut>,
    val focusTask: FocusTask,
    val asciiShape: AsciiShape,
    val previewAscii: String,
    val clockTime: String,
    val clockDate: String,
    val dayProgressPct: Float,
    val yearLabel: String,
    val yearProgressPct: Float,
    val monthProgressPct: Int,
    val weekTitle: String,
    val weekStrip: String,
    val weekStripVertical: String,
    val batteryPct: Int,
    val freeRamGb: String,
    val freeDiskGb: String,
    val todos: List<TodoItem>,
    val counterLabel: String,
    val counterValue: Int,
    val quote: Pair<String, String>,
    val habit: HabitItem,
    val habitDoneToday: Boolean,
    val countdown: CountdownEvent,
    val countdownDeltaDays: Long,
    val timerState: FocusTimerState,
    val quickNote: QuickNote,
    val activeScript: CustomWidgetScript,
    val bgEngineEnabled: Boolean,
    val useFahrenheit: Boolean = false,
    val use12HourClock: Boolean = false,
    val compactPadding: Boolean = false,
    val cornerStyle: WidgetCornerStyle = WidgetCornerStyle.STANDARD,
    val ownerProfile: OwnerProfile = OwnerProfile(),
    val waterState: WaterTrackerState = WaterTrackerState(),
    val worldClockCities: List<WorldClockCity> = emptyList(),
    val breatheState: BreatheState = BreatheState(),
    val todayMood: MoodLevel? = null,
    val moodWeekStrip: String = "·  ·  ·  ·  ·  ·  ·",
    val goalSavings: GoalSavingsState = GoalSavingsState()
)

private val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
private val timeFmt12 = DateTimeFormatter.ofPattern("hh:mm a", Locale.US)
private val dateFmt = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale("ru"))
private val briefDateFullFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale("ru"))
private val briefDateShortFmt = DateTimeFormatter.ofPattern("d MMM", Locale("ru"))
private val monthYearFmt = DateTimeFormatter.ofPattern("LLLL yyyy", Locale("ru"))
private val weekDaysRu = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

suspend fun loadSnapshotAsync(context: Context, store: WidgetStore): DashboardSnapshot =
    withContext(Dispatchers.Default) {
        val allPresets = store.getAllPresets()
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val asciiShape = store.getAsciiShape()

        val activeCounts = WidgetKind.entries.associateWith { kind ->
            getActiveWidgetIds(context, kind).size
        }

        val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val lvl = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
        val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else 100

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val freeRam = String.format(Locale.US, "%.1f", mi.availMem / (1024.0 * 1024.0 * 1024.0))
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeDisk = String.format(Locale.US, "%.0f", stat.availableBytes / (1024.0 * 1024.0 * 1024.0))

        val countdown = store.getCountdown()
        val target = DateParser.parseFlexibleDate(countdown.targetDateIso) ?: today.plusDays(7)
        val countdownDeltaDays = DateParser.computeDaysFrom(today, target)

        val sundayFirst = store.isWeekStartsSunday()
        val orderedWeekDays = if (sundayFirst) listOf("Вс", "Пн", "Вт", "Ср", "Чт", "Пт", "Сб") else weekDaysRu
        val dow = if (sundayFirst) (today.dayOfWeek.value % 7) + 1 else today.dayOfWeek.value
        val weekEntries = orderedWeekDays.mapIndexed { idx, label ->
            if (idx + 1 == dow) "[$label ${today.dayOfMonth}]" else label
        }
        val strip = weekEntries.joinToString(" ")
        val stripVertical = weekEntries.joinToString("\n")

        val lessons = store.getLessons()
        val lessonUseCase = GetNextLessonUseCase()
        val nextLesson = lessonUseCase(lessons, now)
        val monthMatrix = MonthMatrixFormatter.build(today, weekStartsSunday = sundayFirst)
        val habit = store.getCurrentHabit()
        val allTodos = store.getTodos()
        val moodMap = store.getMoodHistory().associateBy { it.dateIso }
        val moodStrip = (6 downTo 0).joinToString("  ") { offset ->
            moodMap[today.minusDays(offset.toLong()).toString()]?.mood?.symbol ?: "·"
        }

        val use12h = store.isUse12HourClock()
        DashboardSnapshot(
            themes = WidgetKind.entries.associateWith { store.getWidgetTheme(it) },
            presetCounts = WidgetKind.entries.associateWith { k -> allPresets.count { it.kind == k } },
            activeCounts = activeCounts,
            totalPinnedWidgets = activeCounts.values.sum(),
            nextLesson = nextLesson,
            activeLessonProgress = (nextLesson.progressPercent / 100f).coerceIn(0f, 1f),
            daySchedule = lessonUseCase.getDaySchedule(lessons, now),
            weather = store.getWeather(),
            briefDateFull = now.format(briefDateFullFmt).replaceFirstChar { it.uppercase() },
            briefDateShort = now.format(briefDateShortFmt).trimEnd('.'),
            openTodosCount = allTodos.count { !it.done },
            monthTitle = monthMatrix.monthTitle,
            monthShortTitle = monthMatrix.shortMonthTitle,
            monthMatrix = monthMatrix.fullGrid,
            monthCompactMatrix = monthMatrix.compactGrid,
            monthNarrowMatrix = monthMatrix.narrowGrid,
            monthMicroMatrix = monthMatrix.microGrid,
            monthDaysLeft = monthMatrix.daysLeft,
            quickLaunchShortcuts = store.getQuickLaunchShortcuts(),
            focusTask = store.getFocusTask(),
            asciiShape = asciiShape,
            previewAscii = AsciiShapeRenderer.render(asciiShape, 0.45f, 6),
            clockTime = now.format(if (use12h) timeFmt12 else timeFmt),
            clockDate = now.format(dateFmt),
            dayProgressPct = ((now.hour * 60 + now.minute) / 1440f).coerceIn(0f, 1f),
            yearLabel = today.year.toString(),
            yearProgressPct = (today.dayOfYear.toFloat() / today.lengthOfYear()).coerceIn(0f, 1f),
            monthProgressPct = ((today.dayOfMonth * 100.0) / today.lengthOfMonth()).toInt().coerceIn(0, 100),
            weekTitle = today.format(monthYearFmt).replaceFirstChar { it.uppercase() },
            weekStrip = strip,
            weekStripVertical = stripVertical,
            batteryPct = batteryPct,
            freeRamGb = freeRam,
            freeDiskGb = freeDisk,
            todos = allTodos.take(5),
            counterLabel = store.getQuickCounterLabel(),
            counterValue = store.getQuickCounterValue(),
            quote = store.getCurrentQuote(),
            habit = habit,
            habitDoneToday = store.isHabitDoneToday(habit, today),
            countdown = countdown,
            countdownDeltaDays = countdownDeltaDays,
            timerState = store.getFocusTimerState(),
            quickNote = store.getCurrentQuickNote(),
            activeScript = store.getActiveScript(),
            bgEngineEnabled = store.isBackgroundEngineEnabled(),
            useFahrenheit = store.isUseFahrenheit(),
            use12HourClock = use12h,
            compactPadding = store.isCompactWidgetPadding(),
            cornerStyle = store.getWidgetCornerStyle(),
            ownerProfile = store.getOwnerProfile(),
            waterState = store.getWaterState(today),
            worldClockCities = store.getWorldClockCities(),
            breatheState = store.getBreatheState(today),
            todayMood = moodMap[today.toString()]?.mood,
            moodWeekStrip = moodStrip,
            goalSavings = store.getGoalSavings()
        )
    }

fun providerClassFor(kind: WidgetKind): Class<out AppWidgetProvider> = when (kind) {
    WidgetKind.SMART_BRIEF -> SmartBriefWidgetProvider::class.java
    WidgetKind.NEXT_LESSON -> NextLessonWidgetProvider::class.java
    WidgetKind.DAILY_SCHEDULE -> DailyScheduleWidgetProvider::class.java
    WidgetKind.WEATHER_MINIMAL -> WeatherWidgetProvider::class.java
    WidgetKind.MONTH_DOT_MATRIX -> MonthDotMatrixWidgetProvider::class.java
    WidgetKind.QUICK_LAUNCH -> QuickLaunchWidgetProvider::class.java
    WidgetKind.FOCUS_TASK -> FocusTaskWidgetProvider::class.java
    WidgetKind.ASCII_SHAPE -> AsciiShapeWidgetProvider::class.java
    WidgetKind.CLOCK -> ClockWidgetProvider::class.java
    WidgetKind.WEEK_STRIP -> WeekStripWidgetProvider::class.java
    WidgetKind.YEAR_PROGRESS -> YearProgressWidgetProvider::class.java
    WidgetKind.DEVICE_STATS -> DeviceStatsWidgetProvider::class.java
    WidgetKind.TODO_CHECKLIST -> TodoChecklistWidgetProvider::class.java
    WidgetKind.QUICK_COUNTER -> QuickCounterWidgetProvider::class.java
    WidgetKind.QUOTE_CALM -> QuoteCalmWidgetProvider::class.java
    WidgetKind.DAY_PROGRESS -> DayProgressWidgetProvider::class.java
    WidgetKind.HABIT_TRACKER -> HabitTrackerWidgetProvider::class.java
    WidgetKind.COUNTDOWN -> CountdownWidgetProvider::class.java
    WidgetKind.FOCUS_TIMER -> FocusTimerWidgetProvider::class.java
    WidgetKind.QUICK_NOTE -> QuickNoteWidgetProvider::class.java
    WidgetKind.CUSTOM_PYTHON -> CustomScriptWidgetProvider::class.java
    WidgetKind.WATER_TRACKER -> WaterTrackerWidgetProvider::class.java
    WidgetKind.WORLD_CLOCK -> WorldClockWidgetProvider::class.java
    WidgetKind.BREATHE_BOX -> BreatheWidgetProvider::class.java
    WidgetKind.MOOD_CHECKIN -> MoodCheckInWidgetProvider::class.java
    WidgetKind.GOAL_SAVINGS -> GoalSavingsWidgetProvider::class.java
    WidgetKind.OWNER_CARD -> OwnerCardWidgetProvider::class.java
}

fun kindForProviderClassName(className: String?): WidgetKind? {
    if (className.isNullOrBlank()) return null
    return WidgetKind.entries.find { providerClassFor(it).name == className }
}

fun getActiveWidgetIds(context: Context, kind: WidgetKind): IntArray = runCatching {
    AppWidgetManager.getInstance(context)
        .getAppWidgetIds(ComponentName(context, providerClassFor(kind)))
}.getOrDefault(intArrayOf())

fun refreshWidget(context: Context, kind: WidgetKind) {
    runCatching {
        when (kind) {
            WidgetKind.SMART_BRIEF -> SmartBriefWidgetProvider.updateAll(context)
            WidgetKind.NEXT_LESSON -> NextLessonWidgetProvider.updateAll(context)
            WidgetKind.DAILY_SCHEDULE -> DailyScheduleWidgetProvider.updateAll(context)
            WidgetKind.WEATHER_MINIMAL -> WeatherWidgetProvider.updateAll(context)
            WidgetKind.MONTH_DOT_MATRIX -> MonthDotMatrixWidgetProvider.updateAll(context)
            WidgetKind.QUICK_LAUNCH -> QuickLaunchWidgetProvider.updateAll(context)
            WidgetKind.FOCUS_TASK -> FocusTaskWidgetProvider.updateAll(context)
            WidgetKind.ASCII_SHAPE -> AsciiShapeWidgetProvider.updateAll(context)
            WidgetKind.CLOCK -> ClockWidgetProvider.updateAll(context)
            WidgetKind.WEEK_STRIP -> WeekStripWidgetProvider.updateAll(context)
            WidgetKind.YEAR_PROGRESS -> YearProgressWidgetProvider.updateAll(context)
            WidgetKind.DEVICE_STATS -> DeviceStatsWidgetProvider.updateAll(context)
            WidgetKind.TODO_CHECKLIST -> TodoChecklistWidgetProvider.updateAll(context)
            WidgetKind.QUICK_COUNTER -> QuickCounterWidgetProvider.updateAll(context)
            WidgetKind.QUOTE_CALM -> QuoteCalmWidgetProvider.updateAll(context)
            WidgetKind.DAY_PROGRESS -> DayProgressWidgetProvider.updateAll(context)
            WidgetKind.HABIT_TRACKER -> HabitTrackerWidgetProvider.updateAll(context)
            WidgetKind.COUNTDOWN -> CountdownWidgetProvider.updateAll(context)
            WidgetKind.FOCUS_TIMER -> FocusTimerWidgetProvider.updateAll(context)
            WidgetKind.QUICK_NOTE -> QuickNoteWidgetProvider.updateAll(context)
            WidgetKind.CUSTOM_PYTHON -> CustomScriptWidgetProvider.updateAll(context)
            WidgetKind.WATER_TRACKER -> WaterTrackerWidgetProvider.updateAll(context)
            WidgetKind.WORLD_CLOCK -> WorldClockWidgetProvider.updateAll(context)
            WidgetKind.BREATHE_BOX -> BreatheWidgetProvider.updateAll(context)
            WidgetKind.MOOD_CHECKIN -> MoodCheckInWidgetProvider.updateAll(context)
            WidgetKind.GOAL_SAVINGS -> GoalSavingsWidgetProvider.updateAll(context)
            WidgetKind.OWNER_CARD -> OwnerCardWidgetProvider.updateAll(context)
        }
    }
}

fun refreshAllWidgets(context: Context) {
    WidgetKind.entries.forEach { refreshWidget(context, it) }
}

fun pinWidget(context: Context, store: WidgetStore, kind: WidgetKind, presetId: String?) {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) {
        Toast.makeText(
            context,
            "Откройте меню виджетов на рабочем столе и выберите MyWidgets",
            Toast.LENGTH_LONG
        ).show()
        return
    }
    store.setPendingPresetForPin(kind, presetId)
    val ok = runCatching {
        manager.requestPinAppWidget(ComponentName(context, providerClassFor(kind)), null, null)
    }.getOrDefault(false)
    if (!ok) {
        Toast.makeText(
            context,
            "Лаунчер не поддерживает авто-добавление — добавьте через рабочий стол",
            Toast.LENGTH_LONG
        ).show()
    }
}
