package com.workbuddy.weatherclock.ui

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.workbuddy.weatherclock.R
import com.workbuddy.weatherclock.util.LunarUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Opened by tapping the time on the widget. */
class ClockActivity : DetailActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var tvTime: TextView
    private lateinit var tvDate: TextView

    private val ticker = object : Runnable {
        override fun run() {
            val now = Date()
            tvTime.text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now)
            tvDate.text = LunarUtil.dateLine(now) + " · " + LunarUtil.ganZhiLine(now).replace("\n", " ")
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clock)
        bindOverlay()
        tvTime = findViewById(R.id.tv_clock_time)
        tvDate = findViewById(R.id.tv_clock_date)
        findViewById<Button>(R.id.btn_close).setOnClickListener { finish() }
        findViewById<Button>(R.id.btn_alarms).setOnClickListener { openSystemClock() }
        handler.post(ticker)
    }

    private fun openSystemClock() {
        val candidates = listOf(
            Intent(AlarmClock.ACTION_SHOW_ALARMS),
            Intent(AlarmClock.ACTION_SET_ALARM)
        )
        for (intent in candidates) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
                return
            } catch (_: Exception) {
                // Try the next entry point.
            }
        }
        Toast.makeText(this, "没有找到系统时钟应用", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        super.onDestroy()
    }
}
