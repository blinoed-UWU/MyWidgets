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
import com.mywidgets.app.domain.usecase.RunCustomWidgetScriptUseCase
import com.mywidgets.app.domain.usecase.ScriptContext
import com.mywidgets.app.presentation.MainActivity

class CustomScriptWidgetProvider : BaseWidgetProvider() {

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, CustomScriptWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(appWidgetId, WidgetKind.CUSTOM_PYTHON)
            val script = store.getActiveScript()
            val size = WidgetThemeHelper.sizeModeFor(context, appWidgetManager, appWidgetId)

            // Execute Python DSL live on every widget refresh so time/battery/lessons/weather stay up to date
            val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val batteryPct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else 100
            val lessonSummary = GetNextLessonUseCase()(store.getLessons())
            val weather = store.getWeather()
            val (_, condLabel) = WeatherCodeMapper.describe(weather.weatherCode)
            val tempStr = if (weather.updatedAtEpochMs > 0L) {
                WeatherCodeMapper.formatTemperature(weather.temperatureC, store.isUseFahrenheit())
            } else {
                "--°"
            }
            val owner = store.getOwnerProfile()
            val water = store.getWaterState()

            val result = RunCustomWidgetScriptUseCase()(
                code = script.code,
                ctx = ScriptContext(
                    batteryPercent = batteryPct,
                    nextLesson = lessonSummary.currentOrNext?.subject ?: "Нет уроков",
                    lessonsLeft = lessonSummary.remainingCount,
                    temperature = tempStr,
                    weatherCondition = condLabel,
                    city = weather.city,
                    ownerName = owner.name,
                    ownerBio = owner.bio,
                    waterMl = water.currentMl
                )
            )

            val views = RemoteViews(context.packageName, R.layout.widget_custom_script)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_custom_title, result.title)
            views.setTextViewText(R.id.tv_custom_body, result.body)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    val shortBadge = result.badge.take(4)
                    views.setTextViewText(R.id.tv_custom_badge, shortBadge)
                    views.setViewVisibility(R.id.tv_custom_badge, if (shortBadge.isNotBlank()) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_custom_footer, View.GONE)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_custom_body, 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_title, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_badge, 8.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_body, 9.5f)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setTextViewText(R.id.tv_custom_badge, result.badge)
                    views.setViewVisibility(R.id.tv_custom_badge, if (result.badge.isNotBlank()) View.VISIBLE else View.GONE)
                    val showFooter = size.isWide && result.footer.isNotBlank() && size.heightDp >= 64
                    views.setViewVisibility(R.id.tv_custom_footer, if (showFooter) View.VISIBLE else View.GONE)
                    if (showFooter) views.setTextViewText(R.id.tv_custom_footer, result.footer)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_custom_body, if (showFooter) 1 else 2)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_title, if (size.isWide) 13f else 11.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_badge, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_body, if (size.isWide) 11f else 10f)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setTextViewText(R.id.tv_custom_badge, result.badge.take(6))
                    views.setViewVisibility(R.id.tv_custom_badge, if (result.badge.isNotBlank()) View.VISIBLE else View.GONE)
                    val showFooter = result.footer.isNotBlank()
                    views.setViewVisibility(R.id.tv_custom_footer, if (showFooter) View.VISIBLE else View.GONE)
                    if (showFooter) views.setTextViewText(R.id.tv_custom_footer, result.footer)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_custom_body, if (size.isExpandedHeight) 6 else 4)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_title, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_badge, 9f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_body, 10.5f)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setTextViewText(R.id.tv_custom_badge, result.badge)
                    views.setViewVisibility(R.id.tv_custom_badge, if (result.badge.isNotBlank()) View.VISIBLE else View.GONE)
                    val showFooter = result.footer.isNotBlank()
                    views.setViewVisibility(R.id.tv_custom_footer, if (showFooter) View.VISIBLE else View.GONE)
                    if (showFooter) views.setTextViewText(R.id.tv_custom_footer, result.footer)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_custom_body, if (size.isLargeCard) 6 else 3)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_title, if (size.isCompactCard) 13f else 14.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_badge, 10f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_custom_body, if (size.isCompactCard) 11.5f else 12.5f)
                }
            }

            views.setTextColor(R.id.tv_custom_title, palette.primaryTextColor)
            views.setTextColor(R.id.tv_custom_body, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_custom_badge, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.tv_custom_badge, palette.accentTextColor)
            views.setTextColor(R.id.tv_custom_footer, palette.accentTextColor)

            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 401,
                    Intent(context, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_OPEN_TAB, 2)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
