package com.workbuddy.weatherclock.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.AlarmClock
import com.workbuddy.weatherclock.util.LaunchPlan

/**
 * Invisible trampoline for widget taps. RemoteViews / PendingIntent cannot decide
 * which system apps exist, so every tap lands here and the real destination is
 * resolved at tap time. Falls back to the built-in panels on ROMs that ship none
 * of the candidate system apps, so a tap always produces visible feedback.
 */
class LaunchRouterActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val target = LaunchPlan.parse(intent.getStringExtra(LaunchPlan.EXTRA_TARGET))
        if (!openSystemApp(target)) openBuiltInPanel(target)
        finish()
    }

    private fun openSystemApp(target: LaunchPlan.Target): Boolean {
        val pm = packageManager
        val candidates = ArrayList<Intent>()

        // 1) The ROM's own app first: that is exactly the screen the stock widget opens.
        for (pkg in LaunchPlan.packagesFor(target)) {
            val launch = pm.getLaunchIntentForPackage(pkg) ?: continue
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            candidates.add(launch)
        }

        // 2) Standard Android contracts, for ROMs with unexpected package names.
        when (target) {
            LaunchPlan.Target.CLOCK -> candidates.add(
                Intent(AlarmClock.ACTION_SHOW_ALARMS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            LaunchPlan.Target.CALENDAR -> candidates.add(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("content://com.android.calendar/time/${System.currentTimeMillis()}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            LaunchPlan.Target.WEATHER -> Unit
        }

        for (candidate in candidates) {
            try {
                val resolved = candidate.resolveActivity(pm) ?: continue
                if (resolved.packageName == packageName) continue
                startActivity(candidate)
                return true
            } catch (_: Exception) {
                // A disabled or non-exported component must not leave the user
                // staring at a widget that does nothing. Try the next candidate.
            }
        }
        return false
    }

    private fun openBuiltInPanel(target: LaunchPlan.Target) {
        val cls = when (target) {
            LaunchPlan.Target.WEATHER -> WeatherDetailActivity::class.java
            LaunchPlan.Target.CLOCK -> ClockActivity::class.java
            LaunchPlan.Target.CALENDAR -> CalendarActivity::class.java
        }
        try {
            startActivity(Intent(this, cls).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            // Nothing sensible left; the widget itself stays untouched.
        }
    }
}
