package com.workbuddy.weatherclock.widget

import android.content.Context
import com.workbuddy.weatherclock.data.Prefs
import com.workbuddy.weatherclock.data.WeatherRepository

object RefreshManager {

    private const val WEATHER_TTL_MS = 15 * 60 * 1000L
    private var fetching = false

    fun refresh(ctx: Context, forceWeather: Boolean = false) {
        updateWidgetOnly(ctx)
        val stale = System.currentTimeMillis() - Prefs.getWeatherFetchMs(ctx) > WEATHER_TTL_MS
        if (forceWeather || stale) fetchWeather(ctx)
    }

    fun updateWidgetOnly(ctx: Context) {
        WidgetUpdater.updateAll(ctx)
    }

    @Synchronized
    private fun fetchWeather(ctx: Context) {
        if (fetching) return
        fetching = true
        val app = ctx.applicationContext
        WeatherRepository.fetchWeather(Prefs.getLat(app), Prefs.getLon(app)) { data ->
            if (data != null) {
                Prefs.saveWeather(
                    app,
                    data.condition,
                    data.iconKey,
                    data.tempText,
                    data.airText
                )
                WidgetUpdater.updateAll(app)
            }
            fetching = false
        }
    }
}
