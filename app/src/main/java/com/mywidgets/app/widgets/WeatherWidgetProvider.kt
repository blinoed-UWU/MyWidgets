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
            val size = WidgetThemeHelper.sizeModeFor(manager, id)
            val (symbol, condition) = WeatherCodeMapper.describe(weather.weatherCode)

            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            val palette = WidgetThemeHelper.applyPreset(context, views, preset, size)

            val hasData = weather.updatedAtEpochMs > 0L
            val tempText = if (hasData) {
                "${WeatherCodeMapper.formatTemperature(weather.temperatureC)} $symbol"
            } else {
                "—° $symbol"
            }
            val detailsText = if (hasData) {
                val feels = WeatherCodeMapper.formatTemperature(weather.feelsLikeC)
                val wind = weather.windSpeedMs.roundToInt()
                "$condition · Ощущ. $feels · $wind м/с"
            } else {
                "Нажмите ↻ для загрузки"
            }

            views.setTextViewText(R.id.tv_weather_city, weather.city)
            views.setTextViewText(R.id.tv_weather_temp, tempText)
            views.setTextViewText(R.id.tv_weather_details, detailsText)

            views.setViewVisibility(R.id.tv_weather_city, if (size.isTiny) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.btn_weather_refresh, if (size.isTiny) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.tv_weather_details, if (size.isTiny || size.isCompactHeight) View.GONE else View.VISIBLE)

            WidgetThemeHelper.applyAdaptiveTextSize(
                views,
                R.id.tv_weather_temp,
                if (size.isCompactWidth) 22f else 28f,
                17f,
                size.isTiny || size.isCompactHeight
            )

            views.setTextColor(R.id.tv_weather_city, palette.secondaryTextColor)
            views.setTextColor(R.id.btn_weather_refresh, palette.accentTextColor)
            views.setTextColor(R.id.tv_weather_temp, palette.primaryTextColor)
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
            views.setOnClickPendingIntent(R.id.widget_root, if (size.isTiny) refreshPi else openPi)

            manager.updateAppWidget(id, views)
        }
    }
}
