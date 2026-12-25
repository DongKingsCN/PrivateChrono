package com.privatechrono.app.domain

import com.privatechrono.app.data.Commitment
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class CommitmentLogicTest {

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

    private fun commitment(
        startDate: String = "2026-12-25",
        days: Int = 7,
        releasedAt: Long? = null,
        breachedAt: Long? = null,
    ) = Commitment(
        startDate = startDate,
        durationDays = days,
        reminderHour = 21,
        reminderMinute = 0,
        createdAt = 1L,
        releasedAt = releasedAt,
        breachedAt = breachedAt,
    )

    private fun midday(dateKey: String): Long =
        DateUtils.parseDateKey(dateKey).time + 12L * 60L * 60L * 1_000L

    @Test
    fun noCommitmentIsNoneButTodayCheckinIsStillKnown() {
        val status = CommitmentLogic.evaluate(
            commitment = null,
            todayKey = "2026-12-25",
            checkins = setOf("2026-12-25"),
        )
        assertEquals(CommitmentPhase.NONE, status.phase)
        assertNull(status.commitment)
        assertEquals(0, status.totalDays)
        assertEquals(0, status.currentDay)
        assertEquals(0, status.checkedDays)
        assertTrue(status.todayChecked)
        assertFalse(status.isActive)
    }

    @Test
    fun activeCommitmentCountsDaysAndCheckins() {
        val commitment = commitment(startDate = "2026-12-25", days = 7)
        assertEquals("2026-12-31", commitment.endDate)

        val firstDay = CommitmentLogic.evaluate(
            commitment = commitment,
            todayKey = "2026-12-25",
            checkins = emptySet(),
        )
        assertEquals(CommitmentPhase.ACTIVE, firstDay.phase)
        assertTrue(firstDay.isActive)
        assertEquals(1, firstDay.currentDay)
        assertEquals(7, firstDay.totalDays)
        assertEquals(0, firstDay.checkedDays)
        assertEquals(1f / 7f, firstDay.progress, 0.0001f)

        val thirdDay = CommitmentLogic.evaluate(
            commitment = commitment,
            todayKey = "2026-12-27",
            checkins = setOf("2026-12-25", "2026-12-27", "2026-12-01"),
        )
        assertEquals(CommitmentPhase.ACTIVE, thirdDay.phase)
        assertEquals(3, thirdDay.currentDay)
        assertEquals(2, thirdDay.checkedDays)
        assertTrue(thirdDay.todayChecked)
        assertEquals(3f / 7f, thirdDay.progress, 0.0001f)
    }

    @Test
    fun lastDayIsStillActive() {
        val status = CommitmentLogic.evaluate(
            commitment = commitment(),
            todayKey = "2026-12-31",
            checkins = emptySet(),
        )
        assertEquals(CommitmentPhase.ACTIVE, status.phase)
        assertEquals(7, status.currentDay)
        assertEquals(1f, status.progress, 0.0001f)
    }

    @Test
    fun dayAfterEndIsCompleted() {
        val status = CommitmentLogic.evaluate(
            commitment = commitment(),
            todayKey = "2027-01-01",
            checkins = setOf("2026-12-25", "2026-12-31", "2026-12-01"),
        )
        assertEquals(CommitmentPhase.COMPLETED, status.phase)
        assertFalse(status.isActive)
        assertEquals(7, status.currentDay)
        assertEquals(2, status.checkedDays)
        assertFalse(status.todayChecked)
        assertEquals(1f, status.progress, 0.0001f)
    }

    @Test
    fun releasedCommitmentStaysReleasedEvenBeforeEndDate() {
        val status = CommitmentLogic.evaluate(
            commitment = commitment(releasedAt = 123L),
            todayKey = "2026-12-27",
            checkins = setOf("2026-12-25"),
        )
        assertEquals(CommitmentPhase.RELEASED, status.phase)
        assertFalse(status.isActive)
        assertEquals(3, status.currentDay)
        assertEquals(1, status.checkedDays)
    }

    @Test
    fun fourteenAndThirtyDayContractsHaveCorrectEndDates() {
        assertEquals("2027-01-07", commitment(startDate = "2026-12-25", days = 14).endDate)
        assertEquals("2027-01-23", commitment(startDate = "2026-12-25", days = 30).endDate)
    }

    @Test
    fun savedRecordDuringActivePeriodEndsCommitmentByBreach() {
        val active = commitment()
        val endedAt = midday("2026-12-27")

        val ended = CommitmentLogic.breachedCommitment(
            commitment = active,
            endedAt = endedAt,
            checkins = setOf("2026-12-25", "2026-12-26"),
        )

        assertNotNull(ended)
        assertEquals(endedAt, ended!!.releasedAt)
        assertEquals(endedAt, ended.breachedAt)

        val status = CommitmentLogic.evaluate(
            commitment = ended,
            todayKey = "2026-12-27",
            checkins = setOf("2026-12-25", "2026-12-26"),
        )
        assertEquals(CommitmentPhase.BREACHED, status.phase)
        assertFalse(status.isActive)
        assertEquals(2, status.checkedDays)
    }

    @Test
    fun breachOnlyHappensInsideAnActivePeriod() {
        val active = commitment()
        assertNull(CommitmentLogic.breachedCommitment(null, midday("2026-12-27"), emptySet()))
        assertNull(
            CommitmentLogic.breachedCommitment(
                active,
                midday("2027-01-01"),
                emptySet(),
            ),
        )
        assertNull(
            CommitmentLogic.breachedCommitment(
                commitment(releasedAt = 123L),
                midday("2026-12-27"),
                emptySet(),
            ),
        )
        assertNull(
            CommitmentLogic.breachedCommitment(
                commitment(breachedAt = 456L, releasedAt = 456L),
                midday("2026-12-27"),
                emptySet(),
            ),
        )
    }

    @Test
    fun reminderIsActiveOnlyInsideTheContractAndNotAfterBreachOrRelease() {
        val active = commitment()
        assertTrue(CommitmentLogic.isReminderActive(active, "2026-12-25"))
        assertTrue(CommitmentLogic.isReminderActive(active, "2026-12-31"))
        assertFalse(CommitmentLogic.isReminderActive(active, "2026-12-24"))
        assertFalse(CommitmentLogic.isReminderActive(active, "2027-01-01"))
        assertFalse(CommitmentLogic.isReminderActive(null, "2026-12-27"))
        assertFalse(
            CommitmentLogic.isReminderActive(
                commitment(releasedAt = 123L),
                "2026-12-27",
            ),
        )
        assertFalse(
            CommitmentLogic.isReminderActive(
                commitment(breachedAt = 123L, releasedAt = 123L),
                "2026-12-27",
            ),
        )
    }
}
