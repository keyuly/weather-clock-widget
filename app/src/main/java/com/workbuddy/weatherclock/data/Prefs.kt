package com.workbuddy.weatherclock.data

import android.content.Context
import android.content.SharedPreferences
import com.workbuddy.weatherclock.util.WeatherCode

object Prefs {

    private const val NAME = "weatherclock"

    fun prefs(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun getLat(ctx: Context): Double = prefs(ctx).getFloat("lat", 39.9042f).toDouble()
    fun getLon(ctx: Context): Double = prefs(ctx).getFloat("lon", 116.4074f).toDouble()
    fun getCity(ctx: Context): String = prefs(ctx).getString("city", "北京") ?: "北京"
    fun getGoal(ctx: Context): Int = prefs(ctx).getInt("goal", 12000)

    fun saveLocation(ctx: Context, lat: Double, lon: Double, city: String) {
        prefs(ctx).edit()
            .putFloat("lat", lat.toFloat())
            .putFloat("lon", lon.toFloat())
            .putString("city", city)
            .apply()
    }

    fun saveGoal(ctx: Context, goal: Int) {
        prefs(ctx).edit().putInt("goal", goal).apply()
    }

    fun getWeatherCondition(ctx: Context): String =
        prefs(ctx).getString("w_condition", "多云") ?: "多云"

    fun getWeatherIcon(ctx: Context): String =
        prefs(ctx).getString("w_icon", "partly_night") ?: "partly_night"

    fun getTempText(ctx: Context): String = prefs(ctx).getString("w_temp", "25°/29°") ?: "25°/29°"

    fun getAirText(ctx: Context): String = prefs(ctx).getString("w_air", "空气优") ?: "空气优"

    fun getWeatherFetchMs(ctx: Context): Long = prefs(ctx).getLong("w_fetch_ms", 0L)

    fun saveWeather(
        ctx: Context,
        condition: String,
        iconKey: String,
        tempText: String,
        airText: String
    ) {
        prefs(ctx).edit()
            .putString("w_condition", condition)
            .putString("w_icon", iconKey)
            .putString("w_temp", tempText)
            .putString("w_air", airText)
            .putLong("w_fetch_ms", System.currentTimeMillis())
            .apply()
    }

    fun getWeatherLine(ctx: Context): String = "${getWeatherCondition(ctx)} ${getAirText(ctx)}"

    fun setStepServiceEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean("step_service", enabled).apply()
    }

    fun isStepServiceEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean("step_service", false)

    fun setPlaying(ctx: Context, playing: Boolean) {
        prefs(ctx).edit().putBoolean("playing", playing).apply()
    }

    fun isPlaying(ctx: Context): Boolean = prefs(ctx).getBoolean("playing", false)

    fun defaultIcon(): Int = WeatherCode.iconRes("partly_night")
}
