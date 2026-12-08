package com.workbuddy.weatherclock.data

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

object StepStore {

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    /**
     * TYPE_STEP_COUNTER returns steps since the last boot. A baseline is stored per day so the
     * widget can display "today's steps". Reboots and day rollovers reset the baseline.
     */
    fun onTotal(ctx: Context, total: Float) {
        val p = Prefs.prefs(ctx)
        val lastTotal = p.getFloat("steps_last_total", -1f)
        var baseline = p.getFloat("steps_baseline", -1f)
        var baselineDate = p.getString("steps_baseline_date", "") ?: ""

        if (baseline < 0f || baselineDate != today() || total < lastTotal) {
            baseline = total
            baselineDate = today()
        }

        val steps = max(0f, total - baseline).roundToInt()
        p.edit()
            .putFloat("steps_baseline", baseline)
            .putString("steps_baseline_date", baselineDate)
            .putFloat("steps_last_total", total)
            .putInt("steps_today", steps)
            .apply()
    }

    fun steps(ctx: Context): Int = Prefs.prefs(ctx).getInt("steps_today", 0)
}
