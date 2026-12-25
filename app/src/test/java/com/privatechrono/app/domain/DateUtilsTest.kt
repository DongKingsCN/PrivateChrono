package com.privatechrono.app.domain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DateUtilsTest {

    private lateinit var originalTimeZone: TimeZone

    @Before
    fun setUp() {
        originalTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
    }

    @Test
    fun addDaysCrossesMonthAndYearBoundaries() {
        assertEquals("2026-12-31", DateUtils.addDays("2026-12-30", 1))
        assertEquals("2027-01-01", DateUtils.addDays("2026-12-31", 1))
        assertEquals("2026-03-01", DateUtils.addDays("2026-02-28", 1))
        assertEquals("2026-02-28", DateUtils.addDays("2026-03-01", -1))
    }

    @Test
    fun daysBetweenUsesCalendarDays() {
        assertEquals(0, DateUtils.daysBetween("2026-12-25", "2026-12-25"))
        assertEquals(6, DateUtils.daysBetween("2026-12-25", "2026-12-31"))
        assertEquals(-6, DateUtils.daysBetween("2026-12-31", "2026-12-25"))
        assertEquals(1, DateUtils.daysBetween("2026-12-31", "2027-01-01"))
    }

    @Test
    fun december2026GridStartsOnTuesday() {
        val grid = DateUtils.monthGrid(2026, Calendar.DECEMBER)

        assertEquals(42, grid.size)
        assertNull(grid[0])
        assertEquals("2026-12-01", grid[1]?.dateKey)
        assertEquals(1, grid[1]?.dayOfMonth)
        assertEquals("2026-12-31", grid[31]?.dateKey)
        assertNull(grid[32])
        assertEquals(31, grid.filterNotNull().size)
    }

    @Test
    fun monthGridIsAlwaysSixWeeks() {
        listOf(
            2026 to Calendar.JANUARY,
            2026 to Calendar.FEBRUARY,
            2026 to Calendar.NOVEMBER,
            2027 to Calendar.JANUARY,
            2028 to Calendar.FEBRUARY,
        ).forEach { (year, month) ->
            val grid = DateUtils.monthGrid(year, month)
            assertEquals(42, grid.size)
            assertNotNull(grid.firstNotNullOfOrNull { it })
        }
    }

    @Test
    fun labelsAndTimeFormatting() {
        assertEquals(7, DateUtils.weekdayLabels.size)
        assertEquals("2026年12月", DateUtils.monthTitle(2026, Calendar.DECEMBER))
        assertEquals("07:05", DateUtils.formatTime(7, 5))
        assertEquals("21:00", DateUtils.formatTime(21, 0))
    }

    @Test
    fun millisUntilNextDayTargetsLocalMidnight() {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(2026, Calendar.DECEMBER, 25, 23, 59, 30)
            set(Calendar.MILLISECOND, 0)
        }
        assertEquals(30_000L, DateUtils.millisUntilNextDay(calendar.timeInMillis))
    }
}
