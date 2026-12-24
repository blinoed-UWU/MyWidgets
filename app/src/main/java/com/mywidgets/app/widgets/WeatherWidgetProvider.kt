package com.mywidgets.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.mywidgets.app.R
import com.mywidgets.app.data.local.WidgetStore
import com.mywidgets.app.data.remote.WeatherClient
import com.mywidgets.app.data.remote.WeatherCodeMapper
import com.mywidgets.app.domain.model.WidgetKind
import com.mywidgets.app.domain.model.WidgetLayoutTier
import com.mywidgets.app.presentation.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class WeatherWidgetProvider : BaseWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH_WEATHER) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    fetchAndRefresh(context.applicationContext)
                } finally {
                    pending.finish()
                }
            }
            return
        }
        super.onReceive(context, intent)
    }

    override fun renderInstance(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        updateWidget(context, appWidgetManager, appWidgetId)
    }

    companion object {
        private const val ACTION_REFRESH_WEATHER = "com.mywidgets.app.WEATHER_REFRESH"

        fun hasActiveWidgets(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            return manager.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java)).isNotEmpty()
        }

        suspend fun fetchAndRefresh(context: Context): Boolean {
            val store = WidgetStore(context)
            val current = store.getWeather()
            val res = WeatherClient().fetchCurrentWeather(current.city, current.latitude, current.longitude)
            return res.fold(
                onSuccess = { fresh ->
                    store.saveWeather(fresh)
                    updateAll(context)
                    SmartBriefWidgetProvider.updateAll(context)
                    CustomScriptWidgetProvider.updateAll(context)
                    true
                },
                onFailure = {
                    updateAll(context)
                    false
                }
            )
        }

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WeatherWidgetProvider::class.java))
            ids.forEach { runCatching { updateWidget(context, manager, it) } }
        }

        private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
            val store = WidgetStore(context)
            val preset = store.getPresetForInstance(id, WidgetKind.WEATHER_MINIMAL)
            val weather = store.getWeather()
            val size = WidgetThemeHelper.sizeModeFor(context, manager, id)
            val (symbol, condition) = WeatherCodeMapper.describe(weather.weatherCode)

            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val hasData = weather.updatedAtEpochMs > 0L
            val useF = store.isUseFahrenheit()
            val tempText = if (hasData) {
                "${WeatherCodeMapper.formatTemperature(weather.temperatureC, useF)} $symbol"
            } else {
                "—° $symbol"
            }
            val feels = WeatherCodeMapper.formatTemperature(weather.feelsLikeC, useF)
            val wind = weather.windSpeedMs.roundToInt()
            val fullDetails = if (hasData) "$condition · Ощущ. $feels · $wind м/с" else "Нажмите ↻ для загрузки"
            val shortDetails = if (hasData) "$condition · $wind м/с" else "Нажмите ↻"
            val stackedDetails = if (hasData) "$condition\nОщущ. $feels\n$wind м/с" else "Нажмите ↻"

            views.setTextViewText(R.id.tv_weather_city, weather.city)
            views.setTextViewText(R.id.tv_weather_temp, tempText)
            views.setTextViewText(R.id.tv_weather_temp_inline, tempText)

            when (size.tier) {
                WidgetLayoutTier.TINY_SQUARE -> {
                    views.setViewVisibility(R.id.tv_weather_city, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_temp_inline, View.GONE)
                    views.setViewVisibility(R.id.btn_weather_refresh, View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_details, View.VISIBLE)
                    views.setTextViewText(R.id.tv_weather_details, if (hasData) condition else "Нажми")
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_city, 9.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_temp, 16f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_details, 9.5f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_weather_details, 1)
                }

                WidgetLayoutTier.WIDE_STRIP -> {
                    views.setViewVisibility(R.id.tv_weather_city, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_temp_inline, View.VISIBLE)
                    views.setViewVisibility(R.id.btn_weather_refresh, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_temp, View.GONE)
                    views.setViewVisibility(R.id.tv_weather_details, View.VISIBLE)
                    views.setTextViewText(R.id.tv_weather_details, if (size.isWide) fullDetails else shortDetails)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_city, if (size.isWide) 12.5f else 11f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_temp_inline, if (size.isWide) 18.5f else 15.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_details, if (size.isWide) 11f else 10f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_weather_details, 1)
                }

                WidgetLayoutTier.TALL_COLUMN -> {
                    views.setViewVisibility(R.id.tv_weather_city, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_temp_inline, View.GONE)
                    views.setViewVisibility(R.id.btn_weather_refresh, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_temp, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_details, View.VISIBLE)
                    views.setTextViewText(R.id.tv_weather_details, stackedDetails)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_city, 10.5f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_temp, 19f)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_details, 10f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_weather_details, 3)
                }

                WidgetLayoutTier.COMPACT_CARD,
                WidgetLayoutTier.STANDARD_CARD,
                WidgetLayoutTier.LARGE_CARD -> {
                    views.setViewVisibility(R.id.tv_weather_city, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_temp_inline, View.GONE)
                    views.setViewVisibility(R.id.btn_weather_refresh, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_temp, View.VISIBLE)
                    views.setViewVisibility(R.id.tv_weather_details, View.VISIBLE)
                    views.setTextViewText(R.id.tv_weather_details, if (size.isCompactCard) shortDetails else fullDetails)
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_city, 11.5f)
                    WidgetThemeHelper.setTextSizeSp(
                        views,
                        R.id.tv_weather_temp,
                        when (size.tier) {
                            WidgetLayoutTier.LARGE_CARD -> 32f
                            WidgetLayoutTier.STANDARD_CARD -> 28f
                            else -> 23f
                        }
                    )
                    WidgetThemeHelper.setTextSizeSp(views, R.id.tv_weather_details, 11.5f)
                    WidgetThemeHelper.setMaxLines(views, R.id.tv_weather_details, if (size.isLargeCard) 2 else 1)
                }
            }

            views.setTextColor(R.id.tv_weather_city, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_weather_refresh, palette.accentTextColor)
            WidgetThemeHelper.applyPillTint(views, R.id.btn_weather_refresh, palette.accentTextColor)
            views.setTextColor(R.id.tv_weather_temp, palette.primaryTextColor)
            views.setTextColor(R.id.tv_weather_temp_inline, palette.primaryTextColor)
            views.setTextColor(R.id.tv_weather_details, palette.secondaryTextColor)

            val refreshPi = PendingIntent.getBroadcast(
                context, 1701,
                Intent(context, WeatherWidgetProvider::class.java).apply { action = ACTION_REFRESH_WEATHER },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val openPi = PendingIntent.getActivity(
                context, 1702,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_weather_refresh, refreshPi)
            views.setOnClickPendingIntent(R.id.widget_root, if (size.isTinySquare) refreshPi else openPi)

            manager.updateAppWidget(id, views)
        }
    }
}
