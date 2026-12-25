package com.privatechrono.app.domain

import com.privatechrono.app.data.Commitment

enum class CommitmentPhase {
    NONE,
    ACTIVE,
    COMPLETED,
    BREACHED,
    RELEASED,
}

data class CommitmentStatus(
    val phase: CommitmentPhase,
    val commitment: Commitment?,
    val currentDay: Int,
    val totalDays: Int,
    val checkedDays: Int,
    val todayChecked: Boolean,
    val progress: Float,
) {
    val isActive: Boolean get() = phase == CommitmentPhase.ACTIVE
}

object CommitmentLogic {
    fun evaluate(
        commitment: Commitment?,
        todayKey: String,
        checkins: Set<String>,
    ): CommitmentStatus {
        if (commitment == null) {
            return CommitmentStatus(
                phase = CommitmentPhase.NONE,
                commitment = null,
                currentDay = 0,
                totalDays = 0,
                checkedDays = 0,
                todayChecked = todayKey in checkins,
                progress = 0f,
            )
        }

        val endDate = commitment.endDate
        val phase = when {
            commitment.breachedAt != null -> CommitmentPhase.BREACHED
            commitment.releasedAt != null -> CommitmentPhase.RELEASED
            todayKey > endDate -> CommitmentPhase.COMPLETED
            else -> CommitmentPhase.ACTIVE
        }

        val currentDay = when {
            todayKey < commitment.startDate -> 0
            todayKey > endDate -> commitment.durationDays
            else -> DateUtils.daysBetween(commitment.startDate, todayKey) + 1
        }.coerceIn(0, commitment.durationDays)

        val checkedDays = checkins.count { it >= commitment.startDate && it <= endDate }

        return CommitmentStatus(
            phase = phase,
            commitment = commitment,
            currentDay = currentDay,
            totalDays = commitment.durationDays,
            checkedDays = checkedDays,
            todayChecked = todayKey in checkins,
            progress = currentDay.toFloat() / commitment.durationDays.toFloat(),
        )
    }

    /** True only while reminders should be scheduled for an active period. */
    fun isReminderActive(
        commitment: Commitment?,
        todayKey: String,
    ): Boolean = commitment != null &&
        commitment.releasedAt == null &&
        commitment.breachedAt == null &&
        todayKey >= commitment.startDate &&
        todayKey <= commitment.endDate

    /**
     * Returns the commitment with both end markers set when a saved record is produced
     * during an active self-discipline period. Mode is deliberately not a parameter:
     * every saved session passes through the same check.
     */
    fun breachedCommitment(
        commitment: Commitment?,
        endedAt: Long,
        checkins: Set<String>,
    ): Commitment? {
        if (commitment == null) return null
        val status = evaluate(commitment, DateUtils.todayKey(endedAt), checkins)
        if (!status.isActive) return null
        return commitment.copy(
            releasedAt = endedAt,
            breachedAt = endedAt,
        )
    }
}
