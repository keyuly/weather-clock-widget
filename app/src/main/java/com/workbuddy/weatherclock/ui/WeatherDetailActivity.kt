package com.workbuddy.weatherclock.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.workbuddy.weatherclock.R
import com.workbuddy.weatherclock.data.LocationNameResolver
import com.workbuddy.weatherclock.data.Prefs
import com.workbuddy.weatherclock.data.WeatherRepository
import com.workbuddy.weatherclock.data.WeatherRepository.DayPoint
import com.workbuddy.weatherclock.data.WeatherRepository.ForecastData
import com.workbuddy.weatherclock.data.WeatherRepository.HourPoint
import com.workbuddy.weatherclock.util.WeatherCode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Opened by tapping the weather block: today hour-by-hour + the next 15 days. */
class WeatherDetailActivity : DetailActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var tvSummary: TextView
    private lateinit var tvStatus: TextView
    private lateinit var hourly: LinearLayout
    private lateinit var daily: LinearLayout
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_weather_detail)
        bindOverlay()
        tvTitle = findViewById(R.id.tv_wd_title)
        tvSummary = findViewById(R.id.tv_wd_summary)
        tvStatus = findViewById(R.id.tv_wd_status)
        hourly = findViewById(R.id.hourly_container)
        daily = findViewById(R.id.daily_container)
        findViewById<Button>(R.id.btn_close).setOnClickListener { finish() }
        findViewById<Button>(R.id.btn_reload).setOnClickListener { load() }
        load()
    }

    private fun load() {
        if (loading) return
        loading = true
        tvStatus.text = "正在获取天气数据…"
        WeatherRepository.fetchForecast(Prefs.getLat(this), Prefs.getLon(this)) { data ->
            runOnUiThread {
                loading = false
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (data == null) {
                    tvStatus.text = "获取失败，请检查网络后点「重新加载」"
                    return@runOnUiThread
                }
                render(data)
            }
        }
    }

    private fun render(data: ForecastData) {
        tvTitle.text = "天气详情 · " + LocationNameResolver.displayCity(this)
        tvSummary.text = Prefs.getWeatherLine(this) + "   " + Prefs.getTempText(this)
        tvStatus.text = "数据来自 Open-Meteo · 更新于 " +
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(data.fetchedAt))

        hourly.removeAllViews()
        daily.removeAllViews()
        if (data.hourly.isEmpty()) {
            hourly.addView(smallText("今日逐小时数据暂不可用"))
        } else {
            data.hourly.forEach { hourly.addView(hourCard(it)) }
        }
        if (data.daily.isEmpty()) {
            daily.addView(smallText("未来预报暂不可用"))
        } else {
            data.daily.take(15).forEach { daily.addView(dayRow(it)) }
        }
    }

    private fun hourCard(h: HourPoint): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = roundedBg()
            setPadding(dp(6), dp(8), dp(6), dp(8))
            layoutParams = LinearLayout.LayoutParams(dp(66), LinearLayout.LayoutParams.MATCH_PARENT)
                .apply { marginEnd = dp(8) }
        }
        card.addView(smallText(h.label))
        val icon = ImageView(this).apply {
            setImageResource(WeatherCode.iconRes(WeatherCode.describe(h.code, h.isDay).iconKey))
            layoutParams = LinearLayout.LayoutParams(dp(30), dp(30))
        }
        card.addView(icon)
        card.addView(valueText("${h.tempC}°", 17f, true))
        card.addView(smallText("降水${h.pop}%"))
        return card
    }

    private fun dayRow(d: DayPoint): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(9), dp(4), dp(9))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val label = valueText(d.label, 14f, true).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.7f)
        }
        row.addView(label)

        val icon = ImageView(this).apply {
            setImageResource(WeatherCode.iconRes(WeatherCode.describe(d.code, true).iconKey))
            layoutParams = LinearLayout.LayoutParams(dp(26), dp(26))
        }
        row.addView(icon)

        row.addView(smallText(WeatherCode.describe(d.code, true).label).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.1f)
        })
        row.addView(smallText("降水${d.pop}%").apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
        })
        row.addView(valueText("${d.maxC}° / ${d.minC}°", 14f, true).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f)
            gravity = Gravity.END
        })
        return row
    }

    private fun smallText(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 11f
        gravity = Gravity.CENTER
        setTextColor(Color.parseColor("#FF777777"))
    }

    private fun valueText(text: String, size: Float, bold: Boolean): TextView = TextView(this).apply {
        this.text = text
        textSize = size
        setTextColor(Color.parseColor("#FF111111"))
        if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
    }

    private fun roundedBg(): GradientDrawable = GradientDrawable().apply {
        cornerRadius = dp(12).toFloat()
        setColor(Color.parseColor("#FFF6F7F9"))
        setStroke(1, Color.parseColor("#FFEAEAEA"))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
