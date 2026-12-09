package com.workbuddy.weatherclock;

import android.media.session.PlaybackState;

import com.workbuddy.weatherclock.util.CalendarUtil;
import com.workbuddy.weatherclock.util.LaunchPlan;
import com.workbuddy.weatherclock.util.LunarUtil;
import com.workbuddy.weatherclock.util.MediaState;
import com.workbuddy.weatherclock.util.SeekUtil;
import com.workbuddy.weatherclock.util.StepsUtil;
import com.workbuddy.weatherclock.util.WeatherCode;

import org.junit.Before;
import org.junit.Test;

import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LogicTest {

    @Before
    public void setUp() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
    }

    private static Date referenceDate(int hour, int minute) {
        Calendar cal = Calendar.getInstance();
        cal.set(2026, Calendar.DECEMBER, 28, hour, minute, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    @Test
    public void lunarGanZhiLineMatchesReferenceAlgorithm() {
        assertEquals("丙午马年 庚子月 丙子日\n冬月二十", LunarUtil.INSTANCE.ganZhiLine(referenceDate(12, 0)));
    }

    @Test
    public void dateAndTimeLines() {
        assertEquals("2026年12月28日 周一", LunarUtil.INSTANCE.dateLine(referenceDate(23, 58)));
        assertEquals("23:58", LunarUtil.INSTANCE.timeLine(referenceDate(23, 58)));
    }

    @Test
    public void weatherCodeMapping() {
        assertEquals("晴", WeatherCode.INSTANCE.describe(0, true).getLabel());
        assertEquals("clear_night", WeatherCode.INSTANCE.describe(0, false).getIconKey());
        assertEquals("局部多云", WeatherCode.INSTANCE.describe(2, true).getLabel());
        assertEquals("雷阵雨", WeatherCode.INSTANCE.describe(95, true).getLabel());
        assertEquals("中雪", WeatherCode.INSTANCE.describe(73, false).getLabel());
    }

    @Test
    public void stepsAchievement() {
        assertTrue(StepsUtil.isAchieved(12000, 12000));
        assertTrue(StepsUtil.isAchieved(15000, 12000));
        assertFalse(StepsUtil.isAchieved(11999, 12000));
        assertFalse(StepsUtil.isAchieved(100, 0));
    }

    @Test
    public void mediaPlaybackStateAndToggle() {
        assertTrue(MediaState.isPlaying(PlaybackState.STATE_PLAYING));
        assertFalse(MediaState.isPlaying(PlaybackState.STATE_PAUSED));
        assertFalse(MediaState.isPlaying(PlaybackState.STATE_STOPPED));
        assertFalse(MediaState.isPlaying(null));
        assertFalse(MediaState.toggled(true));
        assertTrue(MediaState.toggled(false));
    }

    @Test
    public void aqiLabels() {
        assertEquals("空气优", WeatherCode.INSTANCE.aqiLabel(35));
        assertEquals("空气良", WeatherCode.INSTANCE.aqiLabel(80));
        assertEquals("轻度污染", WeatherCode.INSTANCE.aqiLabel(120));
        assertEquals("空气未知", WeatherCode.INSTANCE.aqiLabel(null));
    }

    @Test
    public void relativeSeekClampsAtZeroAndAppliesElapsedTime() {
        assertEquals(85000L, SeekUtil.INSTANCE.targetPosition(100000L, -15000L, 0L));
        assertEquals(0L, SeekUtil.INSTANCE.targetPosition(10000L, -15000L, 0L));
        assertEquals(22000L, SeekUtil.INSTANCE.targetPosition(5000L, 15000L, 2000L));
        assertEquals(-1L, SeekUtil.INSTANCE.targetPosition(-1L, 15000L, 0L));
    }

    @Test
    public void calendarGridHasSixWeeksAndAllDaysOfMonth() {
        java.util.List<CalendarUtil.Cell> cells = CalendarUtil.INSTANCE.monthGrid(2026, 11);
        assertEquals(42, cells.size());
        int inMonth = 0;
        int firstInMonthDay = -1;
        for (CalendarUtil.Cell c : cells) {
            if (c.getInMonth()) {
                if (firstInMonthDay < 0) firstInMonthDay = c.getDay();
                inMonth++;
            }
        }
        assertEquals(31, inMonth);
        assertEquals(1, firstInMonthDay);
    }

    @Test
    public void launchPlanPrefersRomSystemAppsAndHasNoDuplicates() {
        assertEquals("com.miui.weather2", LaunchPlan.INSTANCE.getWEATHER_PACKAGES().get(0));
        assertEquals("com.android.deskclock", LaunchPlan.INSTANCE.getCLOCK_PACKAGES().get(0));
        assertEquals("com.android.calendar", LaunchPlan.INSTANCE.getCALENDAR_PACKAGES().get(0));
        for (LaunchPlan.Target t : LaunchPlan.Target.values()) {
            java.util.List<String> pkgs = LaunchPlan.INSTANCE.packagesFor(t);
            assertFalse(pkgs.isEmpty());
            assertEquals(pkgs.size(), new java.util.HashSet<String>(pkgs).size());
        }
    }

    @Test
    public void launchPlanTargetRoundTrip() {
        for (LaunchPlan.Target t : LaunchPlan.Target.values()) {
            assertEquals(t, LaunchPlan.INSTANCE.parse(LaunchPlan.INSTANCE.key(t)));
        }
        assertEquals(LaunchPlan.Target.WEATHER, LaunchPlan.INSTANCE.parse(null));
        assertEquals(LaunchPlan.Target.WEATHER, LaunchPlan.INSTANCE.parse("unknown"));
    }
}
