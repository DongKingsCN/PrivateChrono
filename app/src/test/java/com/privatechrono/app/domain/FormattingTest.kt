package com.privatechrono.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingTest {

    @Test
    fun timerAlwaysUsesHoursMinutesSeconds() {
        assertEquals("00:00:00", formatTimer(0L))
        assertEquals("00:00:00", formatTimer(999L))
        assertEquals("00:01:01", formatTimer(61_000L))
        assertEquals("01:01:01", formatTimer(3_661_000L))
        assertEquals("00:00:00", formatTimer(-5_000L))
    }

    @Test
    fun durationTextDropsLeadingZeroUnits() {
        assertEquals("0秒", formatDuration(0L))
        assertEquals("1秒", formatDuration(1_000L))
        assertEquals("1分1秒", formatDuration(61_000L))
        assertEquals("1小时1分1秒", formatDuration(3_661_000L))
        assertEquals("0秒", formatDuration(-1L))
    }

    @Test
    fun compactDurationIsUsedForChartLabels() {
        assertEquals("0:00", formatCompactDuration(0L))
        assertEquals("1:01", formatCompactDuration(61_000L))
        assertEquals("1:01:01", formatCompactDuration(3_661_000L))
    }
}
