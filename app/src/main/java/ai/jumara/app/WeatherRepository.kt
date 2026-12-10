package ai.jumara.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class HourForecast(
    val time: String,
    val temperature: Double,
    val precipitationProbability: Int,
    val precipitationMm: Double,
    val windKmh: Double
)

data class DayForecast(
    val date: String,
    val weatherCode: Int,
    val minTemperature: Double,
    val maxTemperature: Double,
    val precipitationMm: Double,
    val precipitationProbability: Int,
    val maxWindKmh: Double
)

data class WeatherSnapshot(
    val latitude: Double,
    val longitude: Double,
    val time: String,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val pressure: Double,
    val windKmh: Double,
    val windDirection: Int,
    val gustKmh: Double,
    val precipitationMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val hourly: List<HourForecast>,
    val daily: List<DayForecast>,
    val et0: Double?,
    val soilTemperature: Double?,
    val soilMoisture: Double?
)

data class SavedWeatherPlace(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

object WeatherRepository {
    private const val PREFS = "jumara_weather_places"
    private const val PLACES_KEY = "saved_places_v1"

    suspend fun load(latitude: Double, longitude: Double): WeatherSnapshot =
        withContext(Dispatchers.IO) {
            val hourlyFields = listOf(
                "temperature_2m", "precipitation_probability", "precipitation",
                "wind_speed_10m", "soil_temperature_0cm", "soil_moisture_0_to_1cm"
            ).joinToString(",")
            val currentFields = listOf(
                "temperature_2m", "relative_humidity_2m", "apparent_temperature",
                "is_day", "precipitation", "weather_code", "pressure_msl",
                "wind_speed_10m", "wind_direction_10m", "wind_gusts_10m"
            ).joinToString(",")
            val dailyFields = listOf(
                "weather_code", "temperature_2m_max", "temperature_2m_min",
                "precipitation_sum", "precipitation_probability_max", "wind_speed_10m_max",
                "et0_fao_evapotranspiration"
            ).joinToString(",")
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latitude&longitude=$longitude" +
                "&current=$currentFields&hourly=$hourlyFields&daily=$dailyFields" +
                "&forecast_days=16&timezone=auto"
            val connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 12000
                readTimeout = 15000
                setRequestProperty("User-Agent", "JUMARA.ai Android")
            }
            try {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                parse(JSONObject(body), latitude, longitude)
            } finally {
                connection.disconnect()
            }
        }

    private fun parse(root: JSONObject, latitude: Double, longitude: Double): WeatherSnapshot {
        val current = root.getJSONObject("current")
        val hourly = root.getJSONObject("hourly")
        val daily = root.getJSONObject("daily")
        val hourTimes = hourly.getJSONArray("time")
        val hours = mutableListOf<HourForecast>()
        val now = current.optString("time")
        var currentHourIndex = 0
        for (i in 0 until hourTimes.length()) {
            val time = hourTimes.optString(i)
            if (time >= now && hours.size < 24) {
                if (hours.isEmpty()) currentHourIndex = i
                hours += HourForecast(
                    time = time,
                    temperature = hourly.numberAt("temperature_2m", i),
                    precipitationProbability = hourly.intAt("precipitation_probability", i),
                    precipitationMm = hourly.numberAt("precipitation", i),
                    windKmh = hourly.numberAt("wind_speed_10m", i)
                )
            }
        }
        val days = mutableListOf<DayForecast>()
        val dayTimes = daily.getJSONArray("time")
        for (i in 0 until dayTimes.length()) {
            days += DayForecast(
                date = dayTimes.optString(i),
                weatherCode = daily.intAt("weather_code", i),
                minTemperature = daily.numberAt("temperature_2m_min", i),
                maxTemperature = daily.numberAt("temperature_2m_max", i),
                precipitationMm = daily.numberAt("precipitation_sum", i),
                precipitationProbability = daily.intAt("precipitation_probability_max", i),
                maxWindKmh = daily.numberAt("wind_speed_10m_max", i)
            )
        }
        val soilTemp = hourly.optJSONArray("soil_temperature_0cm")?.optDouble(currentHourIndex)?.takeUnless { it.isNaN() }
        val soilMoisture = hourly.optJSONArray("soil_moisture_0_to_1cm")?.optDouble(currentHourIndex)?.takeUnless { it.isNaN() }
        val et0 = daily.optJSONArray("et0_fao_evapotranspiration")?.optDouble(0)?.takeUnless { it.isNaN() }
        return WeatherSnapshot(
            latitude = latitude,
            longitude = longitude,
            time = now,
            temperature = current.optDouble("temperature_2m"),
            feelsLike = current.optDouble("apparent_temperature"),
            humidity = current.optInt("relative_humidity_2m"),
            pressure = current.optDouble("pressure_msl"),
            windKmh = current.optDouble("wind_speed_10m"),
            windDirection = current.optInt("wind_direction_10m"),
            gustKmh = current.optDouble("wind_gusts_10m"),
            precipitationMm = current.optDouble("precipitation"),
            weatherCode = current.optInt("weather_code"),
            isDay = current.optInt("is_day") == 1,
            hourly = hours,
            daily = days,
            et0 = et0,
            soilTemperature = soilTemp,
            soilMoisture = soilMoisture
        )
    }

    private fun JSONObject.numberAt(key: String, index: Int): Double =
        optJSONArray(key)?.optDouble(index)?.takeUnless { it.isNaN() } ?: 0.0

    private fun JSONObject.intAt(key: String, index: Int): Int =
        optJSONArray(key)?.optInt(index) ?: 0

    fun loadPlaces(context: Context): List<SavedWeatherPlace> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(PLACES_KEY, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                SavedWeatherPlace(
                    item.optString("name"),
                    item.optDouble("latitude"),
                    item.optDouble("longitude")
                ).takeIf { it.name.isNotBlank() && it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0 }
            }
        }.getOrDefault(emptyList())
    }

    fun savePlace(context: Context, place: SavedWeatherPlace) {
        val places = (loadPlaces(context).filterNot { it.name.equals(place.name, ignoreCase = true) } + place)
        val array = JSONArray()
        places.forEach {
            array.put(JSONObject().put("name", it.name).put("latitude", it.latitude).put("longitude", it.longitude))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(PLACES_KEY, array.toString()).apply()
    }

    fun removePlace(context: Context, place: SavedWeatherPlace) {
        val array = JSONArray()
        loadPlaces(context).filterNot { it == place }.forEach {
            array.put(JSONObject().put("name", it.name).put("latitude", it.latitude).put("longitude", it.longitude))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(PLACES_KEY, array.toString()).apply()
    }
}
