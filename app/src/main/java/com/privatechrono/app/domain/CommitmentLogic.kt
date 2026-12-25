package com.privatechrono.app.domain

import com.privatechrono.app.data.Commitment

enum class CommitmentPhase {
    NONE,
    ACTIVE,
    COMPLETED,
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
}
