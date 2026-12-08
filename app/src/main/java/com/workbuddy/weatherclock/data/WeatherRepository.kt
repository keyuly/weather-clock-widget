package com.workbuddy.weatherclock.data

import com.workbuddy.weatherclock.util.WeatherCode
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.math.roundToInt

object WeatherRepository {

    data class WeatherData(
        val condition: String,
        val iconKey: String,
        val tempText: String,
        val airText: String,
        val aqi: Int?
    )

    data class City(val name: String, val lat: Double, val lon: Double, val region: String)

    fun fetchWeather(lat: Double, lon: Double, callback: (WeatherData?) -> Unit) {
        Thread {
            try {
                val forecastUrl =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                        "&current=temperature_2m,weather_code&daily=temperature_2m_max&timezone=auto"
                val airUrl =
                    "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon" +
                        "&current=us_aqi&timezone=auto"

                val forecast = JSONObject(get(forecastUrl))
                val current = forecast.getJSONObject("current")
                val temp = current.optDouble("temperature_2m", 0.0).roundToInt()
                val code = current.optInt("weather_code", -1)
                val maxArray = forecast.optJSONObject("daily")?.optJSONArray("temperature_2m_max")
                val max = maxArray?.optDouble(0)?.roundToInt() ?: temp

                val time = current.optString("time", "")
                val hour = if (time.length >= 13) time.substring(11, 13).toIntOrNull() ?: 12 else 12
                val isDay = hour in 6..17
                val desc = WeatherCode.describe(code, isDay)

                val air = JSONObject(get(airUrl))
                val aqiObj = air.optJSONObject("current")
                val rawAqi = aqiObj?.opt("us_aqi")
                val aqi = if (rawAqi != null && rawAqi != JSONObject.NULL) rawAqi.toString().toDoubleOrNull()?.roundToInt() else null

                callback(
                    WeatherData(
                        condition = desc.label,
                        iconKey = desc.iconKey,
                        tempText = "$temp°/$max°",
                        airText = WeatherCode.aqiLabel(aqi),
                        aqi = aqi
                    )
                )
            } catch (_: Exception) {
                callback(null)
            }
        }.start()
    }

    fun searchCity(query: String, callback: (List<City>) -> Unit) {
        Thread {
            try {
                val encoded = URLEncoder.encode(query, "UTF-8")
                val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=5&language=zh&format=json"
                val json = JSONObject(get(url))
                val results = json.optJSONArray("results")
                if (results == null) {
                    callback(emptyList())
                    return@Thread
                }
                val cities = mutableListOf<City>()
                for (i in 0 until results.length()) {
                    val item = results.getJSONObject(i)
                    val region = listOf(item.optString("admin1", ""), item.optString("country", ""))
                        .filter { it.isNotBlank() }.distinct().joinToString(" ")
                    cities.add(
                        City(
                            name = item.optString("name", ""),
                            lat = item.optDouble("latitude"),
                            lon = item.optDouble("longitude"),
                            region = region
                        )
                    )
                }
                callback(cities)
            } catch (_: Exception) {
                callback(emptyList())
            }
        }.start()
    }

    private fun get(urlString: String): String {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.connectTimeout = 12_000
        connection.readTimeout = 12_000
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IllegalStateException("HTTP ${connection.responseCode}")
            }
            return BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                val sb = StringBuilder()
                var line: String?
                while (reader.readLine().also { line = it } != null) sb.append(line)
                sb.toString()
            }
        } finally {
            connection.disconnect()
        }
    }
}
