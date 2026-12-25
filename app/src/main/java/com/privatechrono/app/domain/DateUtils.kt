package com.privatechrono.app.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CalendarDay(
    val dayOfMonth: Int,
    val dateKey: String,
)

/**
 * All calendar calculations use [Calendar] and [SimpleDateFormat] on the device's
 * local time zone. Date keys are ISO-like `yyyy-MM-dd` strings, which sort correctly.
 */
object DateUtils {
    private const val KEY_PATTERN = "yyyy-MM-dd"

    val weekdayLabels: List<String> = listOf("一", "二", "三", "四", "五", "六", "日")

    private fun formatter(pattern: String, locale: Locale = Locale.CHINA): SimpleDateFormat =
        SimpleDateFormat(pattern, locale).apply {
            timeZone = TimeZone.getDefault()
            isLenient = false
        }

    fun dateKey(timestamp: Long): String = formatter(KEY_PATTERN, Locale.US).format(Date(timestamp))

    fun todayKey(now: Long = System.currentTimeMillis()): String = dateKey(now)

    fun parseDateKey(key: String): Date =
        requireNotNull(formatter(KEY_PATTERN, Locale.US).parse(key)) { "Invalid date key: $key" }

    fun addDays(key: String, days: Int): String {
        val calendar = noonCalendar(key)
        calendar.add(Calendar.DAY_OF_YEAR, days)
        return dateKey(calendar.timeInMillis)
    }

    fun daysBetween(startKey: String, endKey: String): Int {
        val (firstKey, secondKey) = if (startKey <= endKey) startKey to endKey else endKey to startKey
        val cursor = noonCalendar(firstKey)
        val end = noonCalendar(secondKey)
        var days = 0
        while (cursor.before(end)) {
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            days++
        }
        return if (startKey <= endKey) days else -days
    }

    fun monthGrid(year: Int, month: Int): List<CalendarDay?> {
        require(month in 0..11) { "Month must be 0..11" }
        val first = Calendar.getInstance().apply {
            clear()
            set(year, month, 1, 12, 0, 0)
        }
        val mondayBasedOffset = (first.get(Calendar.DAY_OF_WEEK) + 5) % 7
        val daysInMonth = first.getActualMaximum(Calendar.DAY_OF_MONTH)

        return List(42) { index ->
            val day = index - mondayBasedOffset + 1
            if (day in 1..daysInMonth) {
                val calendar = first.clone() as Calendar
                calendar.set(Calendar.DAY_OF_MONTH, day)
                CalendarDay(day, dateKey(calendar.timeInMillis))
            } else {
                null
            }
        }
    }

    fun monthTitle(year: Int, month: Int): String = "${year}年${month + 1}月"

    fun formatTime(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour, minute)

    fun formatShortDate(timestamp: Long): String =
        formatter("M/d", Locale.US).format(Date(timestamp))

    fun formatClock(timestamp: Long): String =
        formatter("HH:mm", Locale.US).format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String =
        formatter("M月d日 HH:mm", Locale.CHINA).format(Date(timestamp))

    fun formatDateTitle(dateKey: String): String =
        formatter("M月d日 EEEE", Locale.CHINA).format(parseDateKey(dateKey))

    fun millisUntilNextDay(now: Long = System.currentTimeMillis()): Long {
        val next = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return (next.timeInMillis - now).coerceAtLeast(1_000L)
    }

    private fun noonCalendar(key: String): Calendar = Calendar.getInstance().apply {
        time = parseDateKey(key)
        set(Calendar.HOUR_OF_DAY, 12)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
