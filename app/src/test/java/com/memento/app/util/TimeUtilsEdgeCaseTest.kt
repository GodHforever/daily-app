package com.memento.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TimeUtilsEdgeCaseTest {

    @Test
    fun `formatTimeOnly midnight`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 0, 0, 0)
        }
        assertEquals("00:00", TimeUtils.formatTimeOnly(cal.timeInMillis))
    }

    @Test
    fun `formatTimeOnly end of day`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 31, 23, 59, 59)
        }
        assertEquals("23:59", TimeUtils.formatTimeOnly(cal.timeInMillis))
    }

    @Test
    fun `formatFullDateTime January first`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 1, 0, 0, 0)
        }
        val result = TimeUtils.formatFullDateTime(cal.timeInMillis)
        assertTrue(result.contains("2026/1/1"))
        assertTrue(result.contains("00:00"))
    }

    @Test
    fun `formatShortDate single digit month and day`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 5, 0, 0, 0)
        }
        assertEquals("2026/1/5", TimeUtils.formatShortDate(cal.timeInMillis))
    }

    @Test
    fun `formatShortDate double digit month and day`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 25, 0, 0, 0)
        }
        assertEquals("2026/12/25", TimeUtils.formatShortDate(cal.timeInMillis))
    }

    @Test
    fun `getStartOfDay and getEndOfDay same day`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 12, 30, 0)
        }
        val start = TimeUtils.getStartOfDay(cal.timeInMillis)
        val end = TimeUtils.getEndOfDay(cal.timeInMillis)

        val startCal = Calendar.getInstance().apply { timeInMillis = start }
        val endCal = Calendar.getInstance().apply { timeInMillis = end }

        // Same date
        assertEquals(startCal.get(Calendar.YEAR), endCal.get(Calendar.YEAR))
        assertEquals(startCal.get(Calendar.MONTH), endCal.get(Calendar.MONTH))
        assertEquals(startCal.get(Calendar.DAY_OF_MONTH), endCal.get(Calendar.DAY_OF_MONTH))

        // Correct times
        assertEquals(0, startCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, startCal.get(Calendar.MINUTE))
        assertEquals(0, startCal.get(Calendar.SECOND))
        assertEquals(0, startCal.get(Calendar.MILLISECOND))

        assertEquals(23, endCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(59, endCal.get(Calendar.MINUTE))
        assertEquals(59, endCal.get(Calendar.SECOND))
        assertEquals(999, endCal.get(Calendar.MILLISECOND))
    }

    @Test
    fun `getMonthDay single digit day is zero-padded`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.JANUARY, 5, 0, 0, 0)
        }
        assertEquals("01-05", TimeUtils.getMonthDay(cal.timeInMillis))
    }

    @Test
    fun `getMonthDay February 29 leap year`() {
        val cal = Calendar.getInstance().apply {
            set(2024, Calendar.FEBRUARY, 29, 0, 0, 0)
        }
        assertEquals("02-29", TimeUtils.getMonthDay(cal.timeInMillis))
    }

    @Test
    fun `getYear different years`() {
        listOf(2020, 2023, 2025, 2026).forEach { year ->
            val cal = Calendar.getInstance().apply {
                set(year, Calendar.JUNE, 15, 0, 0, 0)
            }
            assertEquals(year, TimeUtils.getYear(cal.timeInMillis))
        }
    }

    @Test
    fun `getWeekday all days of week`() {
        // 2026-03-30 is a Monday
        val monday = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 30, 0, 0, 0)
        }
        assertEquals("周一", TimeUtils.getWeekday(monday.timeInMillis))

        val tuesday = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 31, 0, 0, 0)
        }
        assertEquals("周二", TimeUtils.getWeekday(tuesday.timeInMillis))

        val sunday = Calendar.getInstance().apply {
            set(2026, Calendar.MARCH, 29, 0, 0, 0)
        }
        assertEquals("周日", TimeUtils.getWeekday(sunday.timeInMillis))
    }

    @Test
    fun `formatDetailDate includes all components`() {
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 25, 10, 30, 0)
        }
        val result = TimeUtils.formatDetailDate(cal.timeInMillis)
        assertTrue(result.contains("2026年"))
        assertTrue(result.contains("12月"))
        assertTrue(result.contains("25日"))
    }

    @Test
    fun `formatDateHeader different months`() {
        val jan = Calendar.getInstance().apply { set(2026, Calendar.JANUARY, 15, 0, 0, 0) }
        assertTrue(TimeUtils.formatDateHeader(jan.timeInMillis).contains("2026/1/15"))

        val dec = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 31, 0, 0, 0) }
        assertTrue(TimeUtils.formatDateHeader(dec.timeInMillis).contains("2026/12/31"))
    }

    @Test
    fun `day boundary timestamps are contiguous`() {
        // End of day 1 + 1ms = start of day 2
        val day1 = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 30, 12, 0, 0) }
        val endOfDay1 = TimeUtils.getEndOfDay(day1.timeInMillis)

        val day2 = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 31, 12, 0, 0) }
        val startOfDay2 = TimeUtils.getStartOfDay(day2.timeInMillis)

        // endOfDay1 + 1ms should equal startOfDay2
        assertEquals(startOfDay2, endOfDay1 + 1)
    }
}
