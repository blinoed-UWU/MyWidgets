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
            val size = WidgetThemeHelper.sizeModeFor(appWidgetManager, appWidgetId)

            // Execute Python DSL live on every widget refresh so time/battery/lessons/weather stay up to date
            val bs = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bs?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: 100
            val scale = bs?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val batteryPct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else 100
            val lessonSummary = GetNextLessonUseCase()(store.getLessons())
            val weather = store.getWeather()
            val (_, condLabel) = WeatherCodeMapper.describe(weather.weatherCode)
            val tempStr = if (weather.updatedAtEpochMs > 0L) {
                WeatherCodeMapper.formatTemperature(weather.temperatureC)
            } else {
                "--°"
            }

            val result = RunCustomWidgetScriptUseCase()(
                code = script.code,
                ctx = ScriptContext(
                    batteryPercent = batteryPct,
                    nextLesson = lessonSummary.currentOrNext?.subject ?: "Нет уроков",
                    lessonsLeft = lessonSummary.remainingCount,
                    temperature = tempStr,
                    weatherCondition = condLabel,
                    city = weather.city
                )
            )

            val views = RemoteViews(context.packageName, R.layout.widget_custom_script)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            views.setTextViewText(R.id.tv_custom_title, result.title)
            views.setTextViewText(R.id.tv_custom_body, result.body)
            views.setTextViewText(R.id.tv_custom_badge, result.badge)
            views.setViewVisibility(R.id.tv_custom_badge, if (size.isTiny) View.GONE else View.VISIBLE)

            if (result.footer.isNotBlank() && !size.isCompactHeight && !size.isTiny) {
                views.setViewVisibility(R.id.tv_custom_footer, View.VISIBLE)
                views.setTextViewText(R.id.tv_custom_footer, result.footer)
            } else {
                views.setViewVisibility(R.id.tv_custom_footer, View.GONE)
            }

            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_custom_title, 14f, 11.5f, size.isTiny || size.isCompactHeight)
            WidgetThemeHelper.applyAdaptiveTextSize(views, R.id.tv_custom_body, 12f, 10f, size.isTiny || size.isCompactHeight)

            views.setTextColor(R.id.tv_custom_title, palette.primaryTextColor)
            views.setTextColor(R.id.tv_custom_body, palette.secondaryTextColor)
            views.setTextColor(R.id.tv_custom_badge, palette.accentTextColor)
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
