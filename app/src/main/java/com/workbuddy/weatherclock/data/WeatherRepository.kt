package com.workbuddy.weatherclock.data

import com.workbuddy.weatherclock.util.WeatherCode
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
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

    data class HourPoint(
        val label: String,
        val tempC: Int,
        val code: Int,
        val isDay: Boolean,
        val pop: Int
    )

    data class DayPoint(
        val date: String,
        val label: String,
        val code: Int,
        val maxC: Int,
        val minC: Int,
        val pop: Int
    )

    data class ForecastData(
        val hourly: List<HourPoint>,
        val daily: List<DayPoint>,
        val fetchedAt: Long
    )

    /** Hourly detail for today plus a 16-day daily outlook (Open-Meteo, no API key). */
    fun fetchForecast(lat: Double, lon: Double, callback: (ForecastData?) -> Unit) {
        Thread {
            try {
                val url =
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                        "&hourly=temperature_2m,weather_code,precipitation_probability,is_day" +
                        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                        "&forecast_days=16&timezone=auto"
                val root = JSONObject(get(url))

                val hourlyObj = root.optJSONObject("hourly")
                    ?: throw IllegalStateException("missing hourly")
                val times = hourlyObj.optJSONArray("time")
                    ?: throw IllegalStateException("missing hourly time")
                val temps = hourlyObj.optJSONArray("temperature_2m")
                val codes = hourlyObj.optJSONArray("weather_code")
                val pops = hourlyObj.optJSONArray("precipitation_probability")
                val dayFlags = hourlyObj.optJSONArray("is_day")

                val today = if (times.length() > 0) times.optString(0, "").take(10) else ""
                val hours = ArrayList<HourPoint>()
                for (i in 0 until times.length()) {
                    val t = times.optString(i, "")
                    if (t.length < 13 || t.take(10) != today) continue
                    hours.add(
                        HourPoint(
                            label = t.substring(11, 13) + ":00",
                            tempC = roundedTemp(temps, i),
                            code = codes?.optInt(i, -1) ?: -1,
                            isDay = (dayFlags?.optInt(i, 1) ?: 1) == 1,
                            pop = pops?.optInt(i, 0) ?: 0
                        )
                    )
                }

                val dailyObj = root.optJSONObject("daily")
                val dates = dailyObj?.optJSONArray("time")
                val dCodes = dailyObj?.optJSONArray("weather_code")
                val dMax = dailyObj?.optJSONArray("temperature_2m_max")
                val dMin = dailyObj?.optJSONArray("temperature_2m_min")
                val dPop = dailyObj?.optJSONArray("precipitation_probability_max")
                val days = ArrayList<DayPoint>()
                if (dates != null) {
                    for (i in 0 until minOf(16, dates.length())) {
                        val date = dates.optString(i, "")
                        days.add(
                            DayPoint(
                                date = date,
                                label = dayLabel(date, i),
                                code = dCodes?.optInt(i, -1) ?: -1,
                                maxC = roundedTemp(dMax, i),
                                minC = roundedTemp(dMin, i),
                                pop = dPop?.optInt(i, 0) ?: 0
                            )
                        )
                    }
                }

                callback(ForecastData(hours, days, System.currentTimeMillis()))
            } catch (_: Exception) {
                callback(null)
            }
        }.start()
    }

    private fun roundedTemp(array: org.json.JSONArray?, i: Int): Int {
        val v = array?.optDouble(i, Double.NaN) ?: Double.NaN
        return if (v.isNaN()) 0 else v.roundToInt()
    }

    private fun dayLabel(date: String, index: Int): String {
        val parts = date.split("-")
        if (parts.size < 3) return date
        val y = parts[0].toIntOrNull() ?: return date
        val m = parts[1].toIntOrNull() ?: return date
        val d = parts[2].toIntOrNull() ?: return date
        val c = Calendar.getInstance().apply { set(y, m - 1, d) }
        val week = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")[
            (c.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)
        ]
        val prefix = when (index) {
            0 -> "今天 "
            1 -> "明天 "
            2 -> "后天 "
            else -> ""
        }
        return "$prefix${m}月${d}日 $week"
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
