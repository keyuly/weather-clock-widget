package com.workbuddy.weatherclock.util

/** Shared step-goal rule so the widget colour and the tests agree. */
object StepsUtil {
    @JvmStatic
    fun isAchieved(steps: Int, goal: Int): Boolean = goal > 0 && steps >= goal
}
