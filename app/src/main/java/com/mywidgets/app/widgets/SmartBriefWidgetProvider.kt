package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.WeatherCodeMapper
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetLayoutTier
import com.mywidgets.app.domain.usecase.GetNextLessonUseCase
import com.mywidgets.app.presentation.MainActivity
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class SmartBriefWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private val dateFullFmt = DateTimeFormatter.ofPattern("EEE, d MMM", Locale("ru"))
        private val dateShortFmt = DateTimeFormatter.ofPattern("d MMM", Locale("ru"))

        fun hasActiveWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return manager.getAppWidgetIds(ComponentName(context, SmartBriefWidgetProvider::class.java)).isNotEmpty()
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, SmartBriefWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.SMART_BRIEF)
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val now = LocalDateTime.now()

            val summary = GetNextLessonUseCase()(store.getLessons(), now)
            val weather = store.getWeather()
            val (symbol, _) = WeatherCodeMapper.describe(weather.weatherCode)
            val hasWeather = weather.updatedAtEpochMs > 0L
            val useF = store.isUseFahrenheit()
            val weatherPill = if (hasWeather) {
                "${WeatherCodeMapper.formatTemperature(weather.temperatureC, useF)} $symbol"
            } else {
                symbol
            }
            val weatherMicro = if (hasWeather) WeatherCodeMapper.formatTemperature(weather.temperatureC, useF) else symbol

            val openTodos = store.getTodos().count { !it.done }
            val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val batteryPct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else 100

            val dateFull = now.format(dateFullFmt).replaceFirstChar { it.uppercase() }
            val dateShort = now.format(dateShortFmt).trimEnd('.')
            val lesson = summary.currentOrNext
            val roomShort = lesson?.room?.takeIf { it.isNotBlank() }
            val roomLabel = roomShort?.let { "каб. $it" } ?: ""
            val metaText = if (openTodos > 0) "$openTodos зад. · $batteryPct%" else "✓ · $batteryPct%"

            val views = RemoteViews(context.packageName, R.layout.widget_smart_brief)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setViewVisibility(R.id.tv_brief_extra, View.GONE)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.row_brief_top, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_date, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_weather, View.VISIBLE)
                    views.setViewVisibility(R.id.pb_brief_progress, View.GONE)
                    views.setViewVisibility(R.id.row_brief_bottom, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_secondary, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_meta, View.GONE)

                    views.setTextViewText(R.id.tv_brief_date, dateShort)
                    views.setTextViewText(R.id.tv_brief_weather, weatherMicro)
                    views.setTextViewText(R.id.tv_brief_primary, lesson?.subject ?: "Свободно")
                    val bottomTiny = if (lesson != null) {
                        "${lesson.startTime} · ${summary.shortStatusText}"
                    } else {
                        metaText
                    }
                    views.setTextViewText(R.id.tv_brief_secondary, bottomTiny)

                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_date, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_weather, 9f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_primary, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_secondary, 9.5f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_primary, 1)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_secondary, 1)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.row_brief_top, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_date, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_weather, View.VISIBLE)
                    views.setViewVisibility(R.id.row_brief_bottom, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_secondary, View.VISIBLE)
                    views.setViewVisibility(
                        R.id.pb_brief_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )

                    if (size.isWide) {
                        val primaryLine = if (lesson != null) {
                            val r = if (roomShort != null) " ($roomShort)" else ""
                            "${lesson.subject}$r"
                        } else {
                            "Свободный день"
                        }
                        val secondaryLine = if (lesson != null) {
                            "${lesson.startTime}–${lesson.endTime} · ${summary.statusText}"
                        } else {
                            summary.statusText
                        }
                        views.setTextViewText(R.id.tv_brief_date, "$dateFull · $primaryLine")
                        views.setTextViewText(R.id.tv_brief_weather, weatherPill)
                        views.setViewVisibility(R.id.tv_brief_primary, View.GONE)
                        views.setTextViewText(R.id.tv_brief_secondary, secondaryLine)
                        views.setTextViewText(R.id.tv_brief_meta, metaText)
                        views.setViewVisibility(R.id.tv_brief_meta, View.VISIBLE)

                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_date, 13f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_weather, 10.5f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_secondary, 11f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_meta, 10.5f)
                        WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_secondary, 1)
                    } else {
                        // 2x1 medium strip
                        views.setViewVisibility(R.id.tv_brief_primary, View.GONE)
                        views.setViewVisibility(R.id.tv_brief_meta, View.GONE)
                        views.setTextViewText(R.id.tv_brief_date, lesson?.subject ?: dateFull)
                        views.setTextViewText(R.id.tv_brief_weather, weatherPill)
                        val sec = if (lesson != null) {
                            "${lesson.startTime} · ${summary.shortStatusText} · $batteryPct%"
                        } else {
                            metaText
                        }
                        views.setTextViewText(R.id.tv_brief_secondary, sec)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_date, 12.5f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_weather, 10f)
                        WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_secondary, 10.5f)
                        WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_secondary, 1)
                    }
                    // Highlight top line in primary color on wide strips since tv_brief_primary is collapsed
                    views.setTextColor(R.id.tv_brief_date, palette.primaryTextColor)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.row_brief_top, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_date, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_weather, View.GONE)
                    views.setViewVisibility(R.id.tv_brief_primary, View.VISIBLE)
                    views.setViewVisibility(
                        R.id.pb_brief_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(R.id.row_brief_bottom, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_secondary, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_meta, View.GONE)
                    views.setViewVisibility(R.id.tv_brief_extra, View.VISIBLE)

                    views.setTextViewText(R.id.tv_brief_date, "$dateShort · $weatherMicro")
                    views.setTextViewText(R.id.tv_brief_primary, lesson?.subject ?: "Свободно")
                    val details = if (lesson != null) {
                        buildString {
                            append("${lesson.startTime}–${lesson.endTime}\n")
                            append(summary.shortStatusText)
                            if (roomLabel.isNotBlank()) append(" · $roomLabel")
                        }
                    } else {
                        summary.statusText
                    }
                    views.setTextViewText(R.id.tv_brief_secondary, details)
                    views.setTextViewText(
                        R.id.tv_brief_extra,
                        if (size.isExpandedHeight && summary.followingLesson != null) {
                            "Далее: ${summary.followingLesson.subject}\n$metaText"
                        } else {
                            metaText
                        }
                    )

                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_date, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_primary, 12.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_secondary, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_extra, 10f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_primary, 2)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_secondary, 3)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_extra, 2)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.row_brief_top, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_date, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_weather, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_primary, View.VISIBLE)
                    views.setViewVisibility(
                        R.id.pb_brief_progress,
                        if (summary.isCurrent) View.VISIBLE else View.GONE
                    )
                    views.setViewVisibility(R.id.row_brief_bottom, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_brief_secondary, View.VISIBLE)
                    views.setViewVisibility(
                        R.id.tv_brief_meta,
                        if (size.isWide) View.VISIBLE else View.GONE
                    )

                    views.setTextViewText(R.id.tv_brief_date, dateFull)
                    views.setTextViewText(R.id.tv_brief_weather, weatherPill)
                    val primaryText = if (lesson != null) {
                        if (roomLabel.isNotBlank() && size.isWide) "${lesson.subject} · $roomLabel" else lesson.subject
                    } else {
                        "Свободный день"
                    }
                    views.setTextViewText(R.id.tv_brief_primary, primaryText)

                    val secText = if (lesson != null) {
                        if (size.isWide) {
                            "${lesson.startTime}–${lesson.endTime} · ${summary.statusText}"
                        } else {
                            "${lesson.startTime} · ${summary.shortStatusText}${if (roomShort != null) " · $roomShort" else ""}"
                        }
                    } else {
                        metaText
                    }
                    views.setTextViewText(R.id.tv_brief_secondary, secText)
                    views.setTextViewText(R.id.tv_brief_meta, metaText)

                    if (size.isLargeCard || (size.isCompactCard && lesson != null)) {
                        val extraText = when {
                            size.isLargeCard && summary.followingLesson != null ->
                                "Далее: ${summary.followingLesson.subject} (${summary.followingLesson.startTime}) · $metaText"
                            size.isCompactCard -> metaText
                            else -> ""
                        }
                        if (extraText.isNotBlank()) {
                            views.setViewVisibility(R.id.tv_brief_extra, View.VISIBLE)
                            views.setTextViewText(R.id.tv_brief_extra, extraText)
                        }
                    }

                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_date, 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_weather, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_primary, if (size.isWide) 17f else 14.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_secondary, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_meta, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_brief_extra, 10.5f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_primary, if (size.isLargeCard) 2 else 1)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_secondary, 1)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_brief_extra, 1)
                }
            }

            if (summary.isCurrent) {
                views.setProgressBar(R.id.pb_brief_progress, 100, summary.progressPercent, false)
                WidgetThemeHelper.applyProgressBarTint(views, R.id.pb_brief_progress, palette.accentTextColor)
            }

            if (size.tier != WidgetLayoutTier.WIDE_STRIP) {
                views.setTextColor(R.id.tv_brief_date, palette.secondaryTextColor)
            }
            views.setTextColor(R.id.tv_brief_weather, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_brief_weather, palette.accentTextColor)
            views.setTextColor(R.id.tv_brief_primary, palette.primaryTextColor)
            views.setTextColor(R.id.tv_brief_secondary, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_brief_meta, palette.accentTextColor)
            views.setTextColor(R.id.tv_brief_extra, palette.secondaryTextColor)

            val openPi = PendingIntent.getActivity(
                context,
                2101,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(MainActivity.EXTRA_OPEN_TAB, 0)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            manager.updateAppWidget(id, views)
        }
    }
}
