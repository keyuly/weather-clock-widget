package com.workbuddy.weatherclock

import com.workbuddy.weatherclock.util.LunarUtil
import com.workbuddy.weatherclock.util.WeatherCode
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class LogicTest {

    @Before
    fun setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"))
    }

    @Test
    fun lunarGanZhiLineMatchesReferenceAlgorithm() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 28, 12, 0, 0)
        }
        assertEquals("丙午马年 庚子月 丙子日 冬月二十", LunarUtil.ganZhiLine(cal.time))
    }

    @Test
    fun dateAndTimeLines() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 28, 23, 58, 0)
        }
        assertEquals("2026年12月28日 周一", LunarUtil.dateLine(cal.time))
        assertEquals("23:58", LunarUtil.timeLine(cal.time))
    }

    @Test
    fun weatherCodeMapping() {
        assertEquals("晴", WeatherCode.describe(0, true).label)
        assertEquals("clear_night", WeatherCode.describe(0, false).iconKey)
        assertEquals("多云", WeatherCode.describe(2, true).label)
        assertEquals("雷阵雨", WeatherCode.describe(95, true).label)
        assertEquals("中雪", WeatherCode.describe(73, false).label)
    }

    @Test
    fun aqiLabels() {
        assertEquals("空气优", WeatherCode.aqiLabel(35))
        assertEquals("空气良", WeatherCode.aqiLabel(80))
        assertEquals("轻度污染", WeatherCode.aqiLabel(120))
        assertEquals("空气未知", WeatherCode.aqiLabel(null))
    }
}
