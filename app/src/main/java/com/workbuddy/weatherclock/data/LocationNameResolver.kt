package com.workbuddy.weatherclock.data

import android.content.Context
import android.location.Geocoder
import java.util.Locale

object LocationNameResolver {

    fun displayCity(ctx: Context): String {
        val raw = Prefs.getCity(ctx)
        if (!raw.startsWith("当前位置")) return raw
        val coords = parseCoordinates(raw)
        return coords?.let { formatCoordinate(it.first, it.second) } ?: "定位"
    }

    fun needsResolve(ctx: Context): Boolean {
        val raw = Prefs.getCity(ctx)
        return raw.startsWith("当前位置") && parseCoordinates(raw) != null
    }

    fun resolve(ctx: Context, lat: Double, lon: Double, callback: (String) -> Unit) {
        Thread {
            var name: String? = null
            try {
                val geocoder = Geocoder(ctx.applicationContext, Locale.CHINA)
                val results = geocoder.getFromLocation(lat, lon, 1)
                val address = results?.firstOrNull()
                name = listOf(
                    address?.locality,
                    address?.subAdminArea,
                    address?.adminArea,
                    address?.subLocality
                ).firstOrNull { !it.isNullOrBlank() }
            } catch (_: Exception) {
                name = null
            }
            if (name.isNullOrBlank()) name = formatCoordinate(lat, lon)
            callback(name!!)
        }.start()
    }

    fun parseCoordinates(text: String): Pair<Double, Double>? {
        val match = Regex("(-?\\d+(?:\\.\\d+)?)\\s*[,，]\\s*(-?\\d+(?:\\.\\d+)?)\\s*$").find(text)
            ?: return null
        val lat = match.groupValues[1].toDoubleOrNull() ?: return null
        val lon = match.groupValues[2].toDoubleOrNull() ?: return null
        return lat to lon
    }

    fun formatCoordinate(lat: Double, lon: Double): String =
        String.format(Locale.US, "%.3f,%.3f", lat, lon)
}
