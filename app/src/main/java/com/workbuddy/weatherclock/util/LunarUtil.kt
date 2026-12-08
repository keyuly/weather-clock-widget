package com.workbuddy.weatherclock.util

import com.nlf.calendar.Solar
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object LunarUtil {

    private val weekNames = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    fun dateLine(date: Date = Date()): String {
        val c = Calendar.getInstance().apply { time = date }
        val week = weekNames[(c.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
        return "${c.get(Calendar.YEAR)}年${c.get(Calendar.MONTH) + 1}月${c.get(Calendar.DAY_OF_MONTH)}日 $week"
    }

    fun timeLine(date: Date = Date()): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)

    /**
     * Example: 丙午马年 庚子月 丙辰日 十月三十
     * Year/Month/Day Gan-Zhi come from the lunar calendar library; the year Gan-Zhi
     * uses the first lunar day as the year boundary (compatible with the reference design).
     */
    fun ganZhiLine(date: Date = Date()): String {
        val c = Calendar.getInstance().apply { time = date }
        val lunar = Solar.fromYmd(
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        ).lunar
        val rawMonth = lunar.monthInChinese
        val monthText = if (rawMonth.endsWith("月")) rawMonth else "${rawMonth}月"
        return "${lunar.yearInGanZhi}${lunar.yearShengXiao}年 " +
            "${lunar.monthInGanZhi}月 ${lunar.dayInGanZhi}日\n" +
            monthText + lunar.dayInChinese
    }
}
