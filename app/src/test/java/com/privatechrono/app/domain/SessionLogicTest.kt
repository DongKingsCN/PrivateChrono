package com.privatechrono.app.domain

import com.privatechrono.app.data.ActiveStart
import com.privatechrono.app.data.Commitment
import com.privatechrono.app.data.RecordMode
import com.privatechrono.app.data.Session
import com.privatechrono.app.data.StopResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.TimeZone

class SessionLogicTest {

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
    fun aSessionShorterThanOneSecondIsNotSaved() {
        val active = ActiveStart(mode = RecordMode.A, startedAt = 10_000L)

        assertNull(SessionLogic.createSession("id", active, endedAt = 10_999L))
        assertNull(SessionLogic.createSession("id", active, endedAt = 10_000L))

        val saved = SessionLogic.createSession("id", active, endedAt = 11_000L)
        assertNotNull(saved)
        assertEquals(1_000L, saved!!.durationMillis)
        assertEquals(RecordMode.A, saved.mode)
        assertEquals(10_000L, saved.startedAt)
    }

    @Test
    fun stopResultCoversNoTimerShortTimerAndSavedTimer() {
        val active = ActiveStart(mode = RecordMode.B, startedAt = 1_000L)

        assertEquals(StopResult.NotRunning, SessionLogic.stopResult(null, 2_000L, "id"))
        assertEquals(StopResult.TooShort, SessionLogic.stopResult(active, 1_500L, "id"))

        val saved = SessionLogic.stopResult(active, 2_500L, "id")
        assertTrue(saved is StopResult.Saved)
        assertEquals(1_500L, (saved as StopResult.Saved).session.durationMillis)
    }

    @Test
    fun statisticsAreFilteredByMode() {
        val sessions = listOf(
            Session("1", RecordMode.A, 1_000L, 60_000L),
            Session("2", RecordMode.B, 2_000L, 120_000L),
            Session("3", RecordMode.A, 3_000L, 180_000L),
        )

        val all = SessionLogic.calculateStats(sessions)
        assertEquals(3, all.count)
        assertEquals(360_000L, all.totalMillis)
        assertEquals(120_000L, all.averageMillis)

        val onlyA = SessionLogic.calculateStats(sessions, RecordMode.A)
        assertEquals(2, onlyA.count)
        assertEquals(240_000L, onlyA.totalMillis)
        assertEquals(120_000L, onlyA.averageMillis)

        val durationOnly = SessionLogic.calculateStats(sessions, RecordMode.DURATION_ONLY)
        assertEquals(DurationStats(0, 0L, 0L), durationOnly)
    }

    @Test
    fun averageIsIntegerMilliseconds() {
        val sessions = listOf(
            Session("1", RecordMode.A, 1_000L, 1_000L),
            Session("2", RecordMode.A, 2_000L, 2_000L),
            Session("3", RecordMode.A, 3_000L, 4_000L),
        )
        assertEquals(2_333L, SessionLogic.calculateStats(sessions).averageMillis)
    }

    @Test
    fun supplementFieldsDoNotChangeStatistics() {
        val plain = Session("1", RecordMode.A, 1_000L, 90_000L)
        val detailed = plain.copy(partner = "某人", place = "某地", note = "一句备注")

        assertEquals(
            SessionLogic.calculateStats(listOf(plain)),
            SessionLogic.calculateStats(listOf(detailed)),
        )
        assertFalse(SessionLogic.hasSupplement(plain))
        assertTrue(SessionLogic.hasSupplement(detailed))
    }

    @Test
    fun lastSevenAreNewestSevenInChronologicalOrder() {
        val sessions = (1..9).map { index ->
            Session(index.toString(), RecordMode.A, index * 1_000L, 60_000L)
        }
        val chart = SessionLogic.lastSevenChronological(sessions)
        assertEquals(listOf("3", "4", "5", "6", "7", "8", "9"), chart.map { it.id })
    }

    @Test
    fun lastSevenHonoursModeFilter() {
        val sessions = (1..9).map { index ->
            val mode = if (index % 2 == 0) RecordMode.A else RecordMode.B
            Session(index.toString(), mode, index * 1_000L, 60_000L)
        }
        val chart = SessionLogic.lastSevenChronological(sessions, RecordMode.A)
        assertEquals(listOf("2", "4", "6", "8"), chart.map { it.id })
    }

    @Test
    fun everyModeTriggersTheSameBreachCheckDuringAnActivePeriod() {
        val endedAt = DateUtils.parseDateKey("2026-12-27").time + 12L * 60L * 60L * 1_000L
        val commitment = Commitment(
            startDate = "2026-12-25",
            durationDays = 7,
            reminderHour = 21,
            reminderMinute = 0,
            createdAt = 1L,
        )

        RecordMode.entries.forEach { mode ->
            val active = ActiveStart(mode = mode, startedAt = endedAt - 60_000L)
            val finished = SessionLogic.finishSession(
                active = active,
                endedAt = endedAt,
                id = "session-$mode",
                commitment = commitment,
                checkins = setOf("2026-12-26"),
            )

            assertNotNull(finished.session)
            assertEquals(mode, finished.session!!.mode)
            assertNotNull("Mode $mode must not bypass the breach check", finished.breachedCommitment)
        }
    }

    @Test
    fun savedRecordOutsideTheActivePeriodDoesNotEndCommitment() {
        val endedAt = DateUtils.parseDateKey("2027-01-01").time + 12L * 60L * 60L * 1_000L
        val commitment = Commitment(
            startDate = "2026-12-25",
            durationDays = 7,
            reminderHour = 21,
            reminderMinute = 0,
            createdAt = 1L,
        )
        val finished = SessionLogic.finishSession(
            active = ActiveStart(RecordMode.A, endedAt - 60_000L),
            endedAt = endedAt,
            id = "outside",
            commitment = commitment,
            checkins = emptySet(),
        )
        assertNotNull(finished.session)
        assertNull(finished.breachedCommitment)
    }

    @Test
    fun tooShortSessionDoesNotBreachThePeriod() {
        val endedAt = DateUtils.parseDateKey("2026-12-27").time + 12L * 60L * 60L * 1_000L
        val commitment = Commitment(
            startDate = "2026-12-25",
            durationDays = 7,
            reminderHour = 21,
            reminderMinute = 0,
            createdAt = 1L,
        )
        val finished = SessionLogic.finishSession(
            active = ActiveStart(RecordMode.A, endedAt - 500L),
            endedAt = endedAt,
            id = "short",
            commitment = commitment,
            checkins = emptySet(),
        )
        assertNull(finished.session)
        assertNull(finished.breachedCommitment)
    }

    @Test
    fun historyKeepsNewestTwoHundredRecords() {
        val sessions = (1..205).map { index ->
            Session(
                id = index.toString(),
                mode = RecordMode.A,
                startedAt = index * 1_000L,
                durationMillis = 2_000L,
            )
        }
        val trimmed = SessionLogic.sortAndTrim(sessions)
        assertEquals(200, trimmed.size)
        assertEquals("205", trimmed.first().id)
        assertEquals("6", trimmed.last().id)
        assertEquals(trimmed.sortedByDescending { it.startedAt }, trimmed)
    }
}
