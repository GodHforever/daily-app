package com.memento.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 时间格式化工具
 */
object TimeUtils {

    private val WEEKDAYS = arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")

    /** 完整日期时间：2026/3/30 周一 21:59 */
    fun formatFullDateTime(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val weekday = WEEKDAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
        return "$year/$month/$day $weekday $time"
    }

    /** 仅时间：21:59 */
    fun formatTimeOnly(timestamp: Long): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))
    }

    /** 详情页日期：2026年3月30日 周一 */
    fun formatDetailDate(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val weekday = WEEKDAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]
        return "${year}年${month}月${day}日 $weekday"
    }

    /** 日期标题：2026/3/30 周一 */
    fun formatDateHeader(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val weekday = WEEKDAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]
        return "$year/$month/$day $weekday"
    }

    /** 媒体网格日期：2026/3/30 */
    fun formatShortDate(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return "$year/$month/$day"
    }

    /** 获取某天的开始时间戳（00:00:00.000） */
    fun getStartOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /** 获取某天的结束时间戳（23:59:59.999） */
    fun getEndOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    /** 获取 MM-DD 格式（用于那年今日查询） */
    fun getMonthDay(timestamp: Long): String {
        return SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date(timestamp))
    }

    /** 获取年份 */
    fun getYear(timestamp: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return cal.get(Calendar.YEAR)
    }

    /** 获取星期几中文 */
    fun getWeekday(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        return WEEKDAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]
    }
}
