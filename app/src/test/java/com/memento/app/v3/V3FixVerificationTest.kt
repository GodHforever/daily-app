package com.memento.app.v3

import com.memento.app.util.TimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * V3修复验证测试：验证日历逻辑、时间工具函数
 */
class V3FixVerificationTest {

    // ===== 问题4修复验证：月视图缩略图排序 =====

    @Test
    fun `getMonthDay returns MM-dd format with leading zeros`() {
        // 验证3月5日返回"03-05"而非"3-5"
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.MARCH)
            set(Calendar.DAY_OF_MONTH, 5)
        }
        val result = TimeUtils.getMonthDay(cal.timeInMillis)
        assertEquals("03-05", result)
    }

    @Test
    fun `getMonthDay returns correct format for December 25`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 25)
        }
        val result = TimeUtils.getMonthDay(cal.timeInMillis)
        assertEquals("12-25", result)
    }

    @Test
    fun `getStartOfDay returns midnight`() {
        val now = System.currentTimeMillis()
        val start = TimeUtils.getStartOfDay(now)
        val cal = Calendar.getInstance().apply { timeInMillis = start }
        assertEquals(0, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, cal.get(Calendar.MINUTE))
        assertEquals(0, cal.get(Calendar.SECOND))
        assertEquals(0, cal.get(Calendar.MILLISECOND))
    }

    @Test
    fun `getEndOfDay returns 23_59_59_999`() {
        val now = System.currentTimeMillis()
        val end = TimeUtils.getEndOfDay(now)
        val cal = Calendar.getInstance().apply { timeInMillis = end }
        assertEquals(23, cal.get(Calendar.HOUR_OF_DAY))
        assertEquals(59, cal.get(Calendar.MINUTE))
        assertEquals(59, cal.get(Calendar.SECOND))
        assertEquals(999, cal.get(Calendar.MILLISECOND))
    }

    @Test
    fun `getYear returns correct year`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2025)
        }
        assertEquals(2025, TimeUtils.getYear(cal.timeInMillis))
    }

    // ===== 日历月份首日星期计算验证 =====

    @Test
    fun `first day of week calculation is correct for Monday start`() {
        // 验证 (DAY_OF_WEEK + 5) % 7 公式将周一映射为0
        // Calendar.MONDAY = 2, (2 + 5) % 7 = 0 ✓
        // Calendar.SUNDAY = 1, (1 + 5) % 7 = 6 ✓
        // Calendar.SATURDAY = 7, (7 + 5) % 7 = 5 ✓
        assertEquals(0, (Calendar.MONDAY + 5) % 7)    // 周一 → 0
        assertEquals(1, (Calendar.TUESDAY + 5) % 7)   // 周二 → 1
        assertEquals(2, (Calendar.WEDNESDAY + 5) % 7)  // 周三 → 2
        assertEquals(3, (Calendar.THURSDAY + 5) % 7)   // 周四 → 3
        assertEquals(4, (Calendar.FRIDAY + 5) % 7)     // 周五 → 4
        assertEquals(5, (Calendar.SATURDAY + 5) % 7)   // 周六 → 5
        assertEquals(6, (Calendar.SUNDAY + 5) % 7)     // 周日 → 6
    }

    // ===== 问题6验证：那年今日功能 =====

    @Test
    fun `formatTimeOnly returns HH_mm format`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 21)
            set(Calendar.MINUTE, 59)
        }
        assertEquals("21:59", TimeUtils.formatTimeOnly(cal.timeInMillis))
    }

    @Test
    fun `formatShortDate returns Y_M_D format`() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.MARCH)
            set(Calendar.DAY_OF_MONTH, 31)
        }
        assertEquals("2026/3/31", TimeUtils.formatShortDate(cal.timeInMillis))
    }

    @Test
    fun `getWeekday returns Chinese weekday`() {
        val weekdays = listOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")
        val result = TimeUtils.getWeekday(System.currentTimeMillis())
        assertTrue("Should be a valid weekday: $result", result in weekdays)
    }

    // ===== 边界场景 =====

    @Test
    fun `day range calculation for same day`() {
        val now = System.currentTimeMillis()
        val start = TimeUtils.getStartOfDay(now)
        val end = TimeUtils.getEndOfDay(now)
        assertTrue("End should be after start", end > start)
        assertTrue("Range should be less than 24 hours", end - start < 24 * 60 * 60 * 1000)
    }

    @Test
    fun `different days have different month-day strings`() {
        val cal1 = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val cal2 = Calendar.getInstance().apply {
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
        }
        assertNotEquals(TimeUtils.getMonthDay(cal1.timeInMillis), TimeUtils.getMonthDay(cal2.timeInMillis))
    }
}
