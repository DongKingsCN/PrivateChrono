package com.privatechrono.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankTest {

    @Test
    fun thresholdsMatchV12LadderAndSixHundredIsOldDriver() {
        val expected = listOf(
            0L to RankTier.BRONZE,
            10L to RankTier.NOVICE,
            60L to RankTier.PROFICIENT,
            300L to RankTier.SKILLED,
            600L to RankTier.VETERAN,
        )

        expected.forEachIndexed { index, (minutes, tier) ->
            assertEquals(
                "At $minutes minutes",
                tier,
                calculateRankProgress(minutes * 60_000L).tier,
            )
            if (index > 0) {
                assertEquals(
                    "One millisecond below $minutes minutes",
                    expected[index - 1].second,
                    calculateRankProgress(minutes * 60_000L - 1L).tier,
                )
            }
        }
    }

    @Test
    fun douzongMilestoneStaysInTheFullLadder() {
        assertTrue(RankTier.entries.contains(RankTier.DOUZONG))
        assertEquals(600L, RankTier.DOUZONG.minMinutes)
        assertEquals("斗宗强者", RankTier.DOUZONG.label)
        assertEquals("600 分钟", RankTier.DOUZONG.requirementLabel)
        assertEquals("老司机", RankTier.VETERAN.label)
        assertEquals("600 分钟以上", RankTier.VETERAN.requirementLabel)
    }

    @Test
    fun secondsAreFlooredIntoMinutes() {
        assertEquals(RankTier.BRONZE, calculateRankProgress(10L * 60_000L - 1L).tier)
        assertEquals(RankTier.NOVICE, calculateRankProgress(10L * 60_000L).tier)
        assertEquals(59L, calculateRankProgress(59L * 60_000L + 59_999L).totalMinutes)
        assertEquals(RankTier.PROFICIENT, calculateRankProgress(60L * 60_000L).tier)
    }

    @Test
    fun nextTierTracksTheNextUnreachedThreshold() {
        val start = calculateRankProgress(0L)
        assertEquals(RankTier.NOVICE, start.nextTier)
        assertEquals(10L, start.minutesToNext)
        assertEquals(0f, start.fraction, 0.0001f)

        val sixty = calculateRankProgress(60L * 60_000L)
        assertEquals(RankTier.PROFICIENT, sixty.tier)
        assertEquals(RankTier.SKILLED, sixty.nextTier)
        assertEquals(240L, sixty.minutesToNext)

        val justBeforeVeteran = calculateRankProgress(599L * 60_000L)
        assertEquals(RankTier.SKILLED, justBeforeVeteran.tier)
        assertEquals(RankTier.DOUZONG, justBeforeVeteran.nextTier)
        assertEquals(1L, justBeforeVeteran.minutesToNext)
    }

    @Test
    fun oldDriverIsTheFinalTierFromSixHundredMinutes() {
        val top = calculateRankProgress(600L * 60_000L)
        assertEquals(RankTier.VETERAN, top.tier)
        assertNull(top.nextTier)
        assertNull(top.minutesToNext)
        assertEquals(1f, top.fraction, 0.0001f)

        val beyond = calculateRankProgress(9_999L * 60_000L)
        assertEquals(RankTier.VETERAN, beyond.tier)
        assertNull(beyond.nextTier)
    }

    @Test
    fun minutesNeededForTierNeverNegative() {
        assertEquals(0L, minutesNeededForTier(600L, RankTier.VETERAN))
        assertEquals(300L, minutesNeededForTier(300L, RankTier.DOUZONG))
        assertEquals(0L, minutesNeededForTier(500L, RankTier.SKILLED))
    }
}
