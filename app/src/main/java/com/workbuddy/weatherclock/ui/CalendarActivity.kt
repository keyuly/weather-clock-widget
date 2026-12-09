package com.workbuddy.weatherclock.ui

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.nlf.calendar.Solar
import com.workbuddy.weatherclock.R
import com.workbuddy.weatherclock.util.CalendarUtil
import java.util.Calendar

/** Opened by tapping the date on the widget: month view with lunar day + today highlight. */
class CalendarActivity : DetailActivity() {

    private lateinit var tvTitle: TextView
    private lateinit var grid: LinearLayout

    private val today = Calendar.getInstance()
    private val todayY = today.get(Calendar.YEAR)
    private val todayM = today.get(Calendar.MONTH)
    private val todayD = today.get(Calendar.DAY_OF_MONTH)
    private var year = todayY
    private var month0 = todayM

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_calendar)
        bindOverlay()
        tvTitle = findViewById(R.id.tv_month_title)
        grid = findViewById(R.id.grid_container)

        findViewById<Button>(R.id.btn_prev_month).setOnClickListener { shiftMonth(-1) }
        findViewById<Button>(R.id.btn_next_month).setOnClickListener { shiftMonth(1) }
        findViewById<Button>(R.id.btn_today).setOnClickListener {
            year = todayY
            month0 = todayM
            render()
        }
        findViewById<Button>(R.id.btn_close).setOnClickListener { finish() }
        render()
    }

    private fun shiftMonth(delta: Int) {
        val c = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month0)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        c.add(Calendar.MONTH, delta)
        year = c.get(Calendar.YEAR)
        month0 = c.get(Calendar.MONTH)
        render()
    }

    private fun render() {
        tvTitle.text = "${year}年${month0 + 1}月"
        grid.removeAllViews()
        val cells = CalendarUtil.monthGrid(year, month0)

        for (rowIndex in 0 until 6) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
                )
            }
            for (col in 0 until 7) {
                val cell = cells[rowIndex * 7 + col]
                val isToday = cell.inMonth && cell.year == todayY &&
                    cell.month == todayM && cell.day == todayD
                val lunarDay = try {
                    Solar.fromYmd(cell.year, cell.month + 1, cell.day).lunar.dayInChinese
                } catch (_: Exception) {
                    ""
                }
                val tv = TextView(this).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.MATCH_PARENT, 1f
                    )
                    gravity = Gravity.CENTER
                    text = if (lunarDay.isEmpty()) cell.day.toString() else "${cell.day}\n$lunarDay"
                    textSize = if (lunarDay.isEmpty()) 15f else 12f
                    setTextColor(
                        when {
                            isToday -> Color.WHITE
                            cell.inMonth -> Color.parseColor("#FF111111")
                            else -> Color.parseColor("#FFBBBBBB")
                        }
                    )
                }
                if (isToday) {
                    tv.background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#FF00C853"))
                    }
                }
                row.addView(tv)
            }
            grid.addView(row)
        }
    }
}
