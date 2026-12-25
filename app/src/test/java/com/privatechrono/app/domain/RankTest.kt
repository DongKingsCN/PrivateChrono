package com.privatechrono.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RankTest {

    @Test
    fun requirementThresholdsAreExact() {
        val expected = listOf(
            0L to RankTier.BRONZE,
            60L to RankTier.SILVER,
            180L to RankTier.GOLD,
            360L to RankTier.PLATINUM,
            720L to RankTier.DIAMOND,
            1_440L to RankTier.MASTER,
            2_880L to RankTier.GRANDMASTER,
        )

        expected.forEach { (minutes, tier) ->
            assertEquals(
                "At $minutes minutes",
                tier,
                calculateRankProgress(minutes * 60_000L).tier,
            )
            if (minutes > 0) {
                assertEquals(
                    "One millisecond below $minutes minutes",
                    expected[expected.indexOf(minutes to tier) - 1].second,
                    calculateRankProgress(minutes * 60_000L - 1L).tier,
                )
            }
        }
    }

    @Test
    fun secondsAreFlooredIntoMinutes() {
        assertEquals(RankTier.BRONZE, calculateRankProgress(60_000L - 1L).tier)
        assertEquals(RankTier.SILVER, calculateRankProgress(60_000L).tier)
        assertEquals(59L, calculateRankProgress(59L * 60_000L + 59_999L).totalMinutes)
    }

    @Test
    fun progressPointsAtTheNextTier() {
        val start = calculateRankProgress(0L)
        assertEquals(RankTier.SILVER, start.nextTier)
        assertEquals(60L, start.minutesToNext)
        assertEquals(0f, start.fraction, 0.0001f)

        val halfwayToGold = calculateRankProgress(120L * 60_000L)
        assertEquals(RankTier.SILVER, halfwayToGold.tier)
        assertEquals(RankTier.GOLD, halfwayToGold.nextTier)
        assertEquals(60L, halfwayToGold.minutesToNext)
        assertEquals(0.5f, halfwayToGold.fraction, 0.0001f)
    }

    @Test
    fun grandmasterIsTheFinalTier() {
        val top = calculateRankProgress(2_880L * 60_000L)
        assertEquals(RankTier.GRANDMASTER, top.tier)
        assertNull(top.nextTier)
        assertNull(top.minutesToNext)
        assertEquals(1f, top.fraction, 0.0001f)
    }
}
