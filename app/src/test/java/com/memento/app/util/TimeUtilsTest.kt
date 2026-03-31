package com.memento.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TimeUtilsTest {

    @Test
    fun `formatTimeOnly returns HH-mm format`() {
        // 2026-03-30 21:59
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 21, 59, 0)
        }
        val result = TimeUtils.formatTimeOnly(cal.timeInMillis)
        assertEquals("21:59", result)
    }

    @Test
    fun `formatFullDateTime contains year month day weekday time`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 21, 59, 0)
        }
        val result = TimeUtils.formatFullDateTime(cal.timeInMillis)
        assertTrue("应包含年份", result.contains("2026"))
        assertTrue("应包含月份", result.contains("3"))
        assertTrue("应包含日期", result.contains("30"))
        assertTrue("应包含时间", result.contains("21:59"))
        assertTrue("应包含周几", result.contains("周"))
    }

    @Test
    fun `formatDetailDate contains Chinese date format`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 0, 0, 0)
        }
        val result = TimeUtils.formatDetailDate(cal.timeInMillis)
        assertTrue(result.contains("2026年"))
        assertTrue(result.contains("3月"))
        assertTrue(result.contains("30日"))
        assertTrue(result.contains("周"))
    }

    @Test
    fun `formatDateHeader contains slash-separated date`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 0, 0, 0)
        }
        val result = TimeUtils.formatDateHeader(cal.timeInMillis)
        assertTrue(result.contains("2026/3/30"))
    }

    @Test
    fun `formatShortDate returns date without weekday`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 0, 0, 0)
        }
        val result = TimeUtils.formatShortDate(cal.timeInMillis)
        assertEquals("2026/3/30", result)
    }

    @Test
    fun `getStartOfDay returns midnight`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 15, 30, 45)
        }
        val startOfDay = TimeUtils.getStartOfDay(cal.timeInMillis)
        val resultCal = Calendar.getInstance().apply { timeInMillis = startOfDay }
        assertEquals(0, resultCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, resultCal.get(Calendar.MINUTE))
        assertEquals(0, resultCal.get(Calendar.SECOND))
    }

    @Test
    fun `getEndOfDay returns 23-59-59`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 15, 30, 45)
        }
        val endOfDay = TimeUtils.getEndOfDay(cal.timeInMillis)
        val resultCal = Calendar.getInstance().apply { timeInMillis = endOfDay }
        assertEquals(23, resultCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(59, resultCal.get(Calendar.MINUTE))
        assertEquals(59, resultCal.get(Calendar.SECOND))
    }

    @Test
    fun `getMonthDay returns MM-dd format`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 0, 0, 0)
        }
        val result = TimeUtils.getMonthDay(cal.timeInMillis)
        assertEquals("03-30", result)
    }

    @Test
    fun `getYear returns correct year`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 0, 0, 0)
        }
        assertEquals(2026, TimeUtils.getYear(cal.timeInMillis))
    }

    @Test
    fun `getWeekday returns Chinese weekday`() {
        val result = TimeUtils.getWeekday(System.currentTimeMillis())
        assertTrue("应为周X格式", result.startsWith("周"))
        assertTrue("长度应为2", result.length == 2)
    }

    @Test
    fun `startOfDay is before endOfDay`() {
        val now = System.currentTimeMillis()
        val start = TimeUtils.getStartOfDay(now)
        val end = TimeUtils.getEndOfDay(now)
        assertTrue("开始时间应小于结束时间", start < end)
    }
}
