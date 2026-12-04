package com.mywidgets.app.presentation.state

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Immutable
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.domain.model.AsciiShape
import com.mywidgets.app.domain.model.CountdownEvent
import com.mywidgets.app.domain.model.CustomWidgetScript
import com.mywidgets.app.domain.model.FocusTimerState
import com.mywidgets.app.domain.model.HabitItem
import com.mywidgets.app.domain.model.NextLessonSummary
import com.mywidgets.app.domain.model.QuickNote
import com.mywidgets.app.domain.model.TodoItem
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetTheme
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.widgets.AsciiShapeWidgetProvider
import com.mywidgets.app.widgets.ClockWidgetProvider
import com.mywidgets.app.widgets.CountdownWidgetProvider
import com.mywidgets.app.widgets.CustomScriptWidgetProvider
import com.mywidgets.app.widgets.DayProgressWidgetProvider
import com.mywidgets.app.widgets.FocusTimerWidgetProvider
import com.mywidgets.app.widgets.HabitTrackerWidgetProvider
import com.mywidgets.app.widgets.NextLessonWidgetProvider
import com.mywidgets.app.widgets.QuickCounterWidgetProvider
import com.mywidgets.app.widgets.QuickNoteWidgetProvider
import com.mywidgets.app.widgets.QuoteCalmWidgetProvider
import com.mywidgets.app.widgets.TodoChecklistWidgetProvider

@Immutable
data class DashboardSnapshot(
    val themes: Map<WidgetKind, WidgetTheme>,
    val presetCounts: Map<WidgetKind, Int>,
    val nextLesson: NextLessonSummary,
    val asciiShape: AsciiShape,
    val todos: List<TodoItem>,
    val counterLabel: String,
    val counterValue: Int,
    val quote: Pair<String, String>,
    val habit: HabitItem,
    val countdown: CountdownEvent,
    val timerState: FocusTimerState,
    val quickNote: QuickNote,
    val activeScript: CustomWidgetScript,
    val bgEngineEnabled: Boolean
)

fun loadSnapshot(store: WidgetStore): DashboardSnapshot {
    val allPresets = store.getAllPresets()
    return DashboardSnapshot(
        themes = WidgetKind.entries.associateWith { store.getWidgetTheme(it) },
        presetCounts = WidgetKind.entries.associateWith { k -> allPresets.count { it.kind == k } },
        nextLesson = GetNextLessonUseCase()(store.getLessons()),
        asciiShape = store.getAsciiShape(),
        todos = store.getTodos().take(3),
        counterLabel = store.getQuickCounterLabel(),
        counterValue = store.getQuickCounterValue(),
        quote = store.getCurrentQuote(),
        habit = store.getCurrentHabit(),
        countdown = store.getCountdown(),
        timerState = store.getFocusTimerState(),
        quickNote = store.getCurrentQuickNote(),
        activeScript = store.getActiveScript(),
        bgEngineEnabled = store.isBackgroundEngineEnabled()
    )
}

fun refreshWidget(context: Context, kind: WidgetKind) {
    when (kind) {
        WidgetKind.NEXT_LESSON -> NextLessonWidgetProvider.updateAll(context)
        WidgetKind.ASCII_SHAPE -> AsciiShapeWidgetProvider.updateAll(context)
        WidgetKind.CLOCK -> ClockWidgetProvider.updateAll(context)
        WidgetKind.TODO_CHECKLIST -> TodoChecklistWidgetProvider.updateAll(context)
        WidgetKind.QUICK_COUNTER -> QuickCounterWidgetProvider.updateAll(context)
        WidgetKind.QUOTE_CALM -> QuoteCalmWidgetProvider.updateAll(context)
        WidgetKind.DAY_PROGRESS -> DayProgressWidgetProvider.updateAll(context)
        WidgetKind.HABIT_TRACKER -> HabitTrackerWidgetProvider.updateAll(context)
        WidgetKind.COUNTDOWN -> CountdownWidgetProvider.updateAll(context)
        WidgetKind.FOCUS_TIMER -> FocusTimerWidgetProvider.updateAll(context)
        WidgetKind.QUICK_NOTE -> QuickNoteWidgetProvider.updateAll(context)
        WidgetKind.CUSTOM_PYTHON -> CustomScriptWidgetProvider.updateAll(context)
    }
}

fun pinWidget(context: Context, store: WidgetStore, kind: WidgetKind, presetId: String?) {
    val manager = AppWidgetManager.getInstance(context)
    if (!manager.isRequestPinAppWidgetSupported) {
        Toast.makeText(context, "Добавьте виджет через меню рабочего стола", Toast.LENGTH_SHORT).show()
        return
    }
    store.setPendingPresetForPin(kind, presetId)
    val cls = when (kind) {
        WidgetKind.NEXT_LESSON -> NextLessonWidgetProvider::class.java
        WidgetKind.ASCII_SHAPE -> AsciiShapeWidgetProvider::class.java
        WidgetKind.CLOCK -> ClockWidgetProvider::class.java
        WidgetKind.TODO_CHECKLIST -> TodoChecklistWidgetProvider::class.java
        WidgetKind.QUICK_COUNTER -> QuickCounterWidgetProvider::class.java
        WidgetKind.QUOTE_CALM -> QuoteCalmWidgetProvider::class.java
        WidgetKind.DAY_PROGRESS -> DayProgressWidgetProvider::class.java
        WidgetKind.HABIT_TRACKER -> HabitTrackerWidgetProvider::class.java
        WidgetKind.COUNTDOWN -> CountdownWidgetProvider::class.java
        WidgetKind.FOCUS_TIMER -> FocusTimerWidgetProvider::class.java
        WidgetKind.QUICK_NOTE -> QuickNoteWidgetProvider::class.java
        WidgetKind.CUSTOM_PYTHON -> CustomScriptWidgetProvider::class.java
    }
    manager.requestPinAppWidget(ComponentName(context, cls), null, null)
}
