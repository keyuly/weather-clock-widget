package com.workbuddy.weatherclock.util

/**
 * Candidate system apps opened when the user taps the weather / time / date block
 * of the widget. Order matters: the first installed package wins, so the stock
 * ROM app is always preferred over a generic or Google alternative.
 *
 * Android 11 (API 30) hides other apps unless they are declared in <queries>,
 * therefore EVERY package name below is mirrored in AndroidManifest.xml.
 * Forgetting that declaration makes resolveActivity() silently return null.
 */
object LaunchPlan {

    enum class Target { WEATHER, CLOCK, CALENDAR }

    const val EXTRA_TARGET = "com.workbuddy.weatherclock.extra.LAUNCH_TARGET"

    val WEATHER_PACKAGES: List<String> = listOf(
        "com.miui.weather2",                    // Xiaomi / HyperOS / MIUI
        "com.miui.weather",                     // older MIUI
        "com.huawei.android.totemweather",      // Huawei / HarmonyOS
        "com.huawei.android.totemweatherapp",
        "com.coloros.weather",                  // OPPO / OnePlus ColorOS
        "com.oppo.weather",
        "com.vivo.weather",                     // vivo OriginOS
        "com.sec.android.daemonapp",            // Samsung
        "com.samsung.android.weather.provider",
        "com.android.weather"                   // generic builds
    )

    val CLOCK_PACKAGES: List<String> = listOf(
        "com.android.deskclock",                // AOSP / Xiaomi / most ROMs
        "com.google.android.deskclock",         // Google Clock
        "com.sec.android.app.clockpackage",     // Samsung
        "com.huawei.deskclock",
        "com.coloros.deskclock"
    )

    val CALENDAR_PACKAGES: List<String> = listOf(
        "com.android.calendar",                 // AOSP / Xiaomi / most ROMs
        "com.google.android.calendar",          // Google Calendar
        "com.huawei.calendar",
        "com.samsung.android.calendar",
        "com.coloros.calendar"
    )

    fun packagesFor(target: Target): List<String> = when (target) {
        Target.WEATHER -> WEATHER_PACKAGES
        Target.CLOCK -> CLOCK_PACKAGES
        Target.CALENDAR -> CALENDAR_PACKAGES
    }

    fun parse(raw: String?): Target = when (raw) {
        "clock" -> Target.CLOCK
        "calendar" -> Target.CALENDAR
        "weather" -> Target.WEATHER
        else -> Target.WEATHER
    }

    fun key(target: Target): String = when (target) {
        Target.WEATHER -> "weather"
        Target.CLOCK -> "clock"
        Target.CALENDAR -> "calendar"
    }
}
