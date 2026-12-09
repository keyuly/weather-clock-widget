package com.workbuddy.weatherclock.util

import com.workbuddy.weatherclock.R

object WeatherCode {

    data class Desc(val label: String, val iconKey: String)

    /** WMO weather codes used by Open-Meteo. */
    fun describe(code: Int, isDay: Boolean): Desc = when (code) {
        0 -> Desc(if (isDay) "晴" else "晴夜", if (isDay) "clear_day" else "clear_night")
        1 -> Desc("大部晴朗", if (isDay) "clear_day" else "clear_night")
        2 -> Desc("局部多云", if (isDay) "partly_day" else "partly_night")
        3 -> Desc("阴", "cloudy")
        45, 48 -> Desc("雾", "fog")
        51, 53, 55 -> Desc("毛毛雨", "rain")
        56, 57 -> Desc("冻毛毛雨", "rain")
        61 -> Desc("小雨", "rain")
        63 -> Desc("中雨", "rain")
        65 -> Desc("大雨", "rain")
        66, 67 -> Desc("冻雨", "rain")
        71 -> Desc("小雪", "snow")
        73 -> Desc("中雪", "snow")
        75 -> Desc("大雪", "snow")
        77 -> Desc("米雪", "snow")
        80, 81, 82 -> Desc("阵雨", "rain")
        85, 86 -> Desc("阵雪", "snow")
        95 -> Desc("雷阵雨", "thunder")
        96, 99 -> Desc("雷暴伴冰雹", "thunder")
        else -> Desc("未知天气", if (isDay) "partly_day" else "partly_night")
    }

    /** US AQI band labels, phrased in the style used by Chinese weather apps. */
    fun aqiLabel(aqi: Int?): String {
        if (aqi == null) return "空气未知"
        return when {
            aqi <= 50 -> "空气优"
            aqi <= 100 -> "空气良"
            aqi <= 150 -> "轻度污染"
            aqi <= 200 -> "中度污染"
            aqi <= 300 -> "重度污染"
            else -> "严重污染"
        }
    }

    fun iconRes(key: String): Int = when (key) {
        "clear_day" -> R.drawable.w_clear_day
        "clear_night" -> R.drawable.w_clear_night
        "partly_day" -> R.drawable.w_partly_day
        "partly_night" -> R.drawable.w_partly_night
        "cloudy" -> R.drawable.w_cloudy
        "fog" -> R.drawable.w_fog
        "rain" -> R.drawable.w_rain
        "snow" -> R.drawable.w_snow
        "thunder" -> R.drawable.w_thunder
        else -> R.drawable.w_partly_day
    }
}
