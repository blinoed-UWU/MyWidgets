package com.mywidgets.app.data.remote

import com.mywidgets.app.BuildConfig
import com.mywidgets.app.domain.model.WeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class GeoCity(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double
)

object WeatherCodeMapper {
    /**
     * Maps WMO weather interpretation code (0..99) to (symbol, Russian condition text).
     */
    fun describe(code: Int): Pair<String, String> = when (code) {
        0 -> "☀" to "Ясно"
        1 -> "🌤" to "Малооблачно"
        2 -> "⛅" to "Переменно"
        3 -> "☁" to "Пасмурно"
        45, 48 -> "🌫" to "Туман"
        51, 53, 55, 56, 57 -> "🌦" to "Морось"
        61, 63, 65, 66, 67, 80, 81, 82 -> "🌧" to "Дождь"
        71, 73, 75, 77, 85, 86 -> "❄" to "Снег"
        95, 96, 99 -> "⛈" to "Гроза"
        else -> "🌤" to "Облачно"
    }

    fun formatTemperature(tempC: Double, useFahrenheit: Boolean = false): String {
        return if (useFahrenheit) {
            val f = kotlin.math.round(tempC * 9.0 / 5.0 + 32.0).toInt()
            "${f}°F"
        } else {
            val rounded = kotlin.math.round(tempC).toInt()
            if (rounded > 0) "+$rounded°" else "$rounded°"
        }
    }
}

class WeatherClient {

    companion object {
        val PRESET_CITIES = listOf(
            GeoCity("Москва", "Россия", 55.7558, 37.6173),
            GeoCity("Санкт-Петербург", "Россия", 59.9343, 30.3351),
            GeoCity("Новосибирск", "Россия", 55.0084, 82.9357),
            GeoCity("Екатеринбург", "Россия", 56.8389, 60.6057),
            GeoCity("Казань", "Россия", 55.7963, 49.1088),
            GeoCity("Нижний Новгород", "Россия", 56.2965, 43.9361),
            GeoCity("Краснодар", "Россия", 45.0355, 38.9753),
            GeoCity("Владивосток", "Россия", 43.1155, 131.8855),
            GeoCity("Минск", "Беларусь", 53.9006, 27.5590),
            GeoCity("Алматы", "Казахстан", 43.2220, 76.8512)
        )
    }

    suspend fun searchCities(query: String): Result<List<GeoCity>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(PRESET_CITIES)
        runCatching {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=ru&format=json"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "MyWidgets/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Код ответа: ${conn.responseCode}")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val results = root.optJSONArray("results") ?: return@runCatching emptyList()
                (0 until results.length()).mapNotNull { i ->
                    val obj = results.optJSONObject(i) ?: return@mapNotNull null
                    val name = obj.optString("name").ifBlank { return@mapNotNull null }
                    val admin1 = obj.optString("admin1", "")
                    val country = obj.optString("country", "")
                    val region = listOf(admin1, country).filter { it.isNotBlank() }.joinToString(", ")
                    GeoCity(
                        name = name,
                        region = region,
                        latitude = obj.optDouble("latitude", 55.7558),
                        longitude = obj.optDouble("longitude", 37.6173)
                    )
                }
            } finally {
                conn.disconnect()
            }
        }
    }

    suspend fun fetchCurrentWeather(
        city: String,
        latitude: Double,
        longitude: Double
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val latStr = String.format(Locale.US, "%.4f", latitude)
            val lonStr = String.format(Locale.US, "%.4f", longitude)
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latStr&longitude=$lonStr" +
                "&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m" +
                "&wind_speed_unit=ms&timezone=auto"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("User-Agent", "MyWidgets/${BuildConfig.VERSION_NAME}")
            }
            try {
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("Погода недоступна (${conn.responseCode})")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(body)
                val current = root.optJSONObject("current")
                    ?: throw IllegalStateException("Пустой ответ от Open-Meteo")
                WeatherSnapshot(
                    city = city.ifBlank { "Москва" },
                    latitude = latitude,
                    longitude = longitude,
                    temperatureC = current.optDouble("temperature_2m", 0.0),
                    feelsLikeC = current.optDouble("apparent_temperature", current.optDouble("temperature_2m", 0.0)),
                    windSpeedMs = current.optDouble("wind_speed_10m", 0.0),
                    weatherCode = current.optInt("weather_code", 0),
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            } finally {
                conn.disconnect()
            }
        }
    }
}
