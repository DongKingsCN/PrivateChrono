package com.privatechrono.app.domain

import com.privatechrono.app.data.ActiveStart
import com.privatechrono.app.data.Commitment
import com.privatechrono.app.data.RecordMode
import com.privatechrono.app.data.Session
import com.privatechrono.app.data.StopResult

data class DurationStats(
    val count: Int,
    val totalMillis: Long,
    val averageMillis: Long,
)

data class FinishedSession(
    val session: Session?,
    val breachedCommitment: Commitment?,
)

object SessionLogic {
    const val MAX_SESSIONS = 200
    const val MIN_DURATION_MILLIS = 1_000L

    fun createSession(
        id: String,
        active: ActiveStart,
        endedAt: Long,
    ): Session? {
        val duration = endedAt - active.startedAt
        if (duration < MIN_DURATION_MILLIS) return null
        return Session(
            id = id,
            mode = active.mode,
            startedAt = active.startedAt,
            durationMillis = duration,
        )
    }

    fun stopResult(
        active: ActiveStart?,
        endedAt: Long,
        id: String,
    ): StopResult {
        if (active == null) return StopResult.NotRunning
        val session = createSession(id, active, endedAt) ?: return StopResult.TooShort
        return StopResult.Saved(session)
    }

    /**
     * Finishes the active timer and checks the breach rule in one code path. The
     * active mode is only copied onto the new session; it never gates the breach check,
     * so switching between 机长 / 矿工 / 仅记录时长 cannot bypass an active period.
     */
    fun finishSession(
        active: ActiveStart?,
        endedAt: Long,
        id: String,
        commitment: Commitment?,
        checkins: Set<String>,
    ): FinishedSession {
        if (active == null) return FinishedSession(session = null, breachedCommitment = null)
        val session = createSession(id, active, endedAt)
            ?: return FinishedSession(session = null, breachedCommitment = null)
        return FinishedSession(
            session = session,
            breachedCommitment = CommitmentLogic.breachedCommitment(
                commitment = commitment,
                endedAt = endedAt,
                checkins = checkins,
            ),
        )
    }

    fun sortAndTrim(sessions: List<Session>): List<Session> =
        sessions
            .sortedWith(compareByDescending<Session> { it.startedAt }.thenByDescending { it.id })
            .take(MAX_SESSIONS)

    fun filtered(sessions: List<Session>, mode: RecordMode?): List<Session> =
        if (mode == null) sessions else sessions.filter { it.mode == mode }

    fun calculateStats(sessions: List<Session>, mode: RecordMode? = null): DurationStats {
        val selected = filtered(sessions, mode)
        val total = selected.sumOf { it.durationMillis }
        val count = selected.size
        return DurationStats(
            count = count,
            totalMillis = total,
            averageMillis = if (count == 0) 0L else total / count,
        )
    }

    /** Last seven records, oldest first so that the mini bar chart reads left to right. */
    fun lastSevenChronological(sessions: List<Session>, mode: RecordMode? = null): List<Session> =
        filtered(sessions, mode)
            .sortedByDescending { it.startedAt }
            .take(7)
            .reversed()

    fun hasSupplement(session: Session): Boolean =
        session.partner.isNotBlank() || session.place.isNotBlank() || session.note.isNotBlank()
}
