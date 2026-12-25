package com.privatechrono.app.data

import com.privatechrono.app.domain.DateUtils

enum class RecordMode(
    val storageValue: String,
    val label: String,
    val shortLabel: String,
) {
    A("A", "模式 A", "A"),
    B("B", "模式 B", "B"),
    DURATION_ONLY("DURATION_ONLY", "仅记时长", "时长"),
    ;

    companion object {
        fun fromStorage(value: String?): RecordMode =
            entries.firstOrNull { it.storageValue == value } ?: A
    }
}

data class Session(
    val id: String,
    val mode: RecordMode,
    val startedAt: Long,
    val durationMillis: Long,
    val partner: String = "",
    val place: String = "",
    val note: String = "",
) {
    val endedAt: Long get() = startedAt + durationMillis
}

data class Profile(
    val gender: String = "",
) {
    val hasGender: Boolean get() = gender.isNotBlank()
}

data class Commitment(
    val startDate: String,
    val durationDays: Int,
    val reminderHour: Int,
    val reminderMinute: Int,
    val createdAt: Long,
    val releasedAt: Long? = null,
) {
    val endDate: String get() = DateUtils.addDays(startDate, durationDays - 1)
}

data class ActiveStart(
    val mode: RecordMode,
    val startedAt: Long,
)

data class AppState(
    val onboardingDone: Boolean,
    val profile: Profile,
    val currentMode: RecordMode,
    val sessions: List<Session>,
    val activeStart: ActiveStart?,
    val checkins: Set<String>,
    val commitment: Commitment?,
)

sealed interface StopResult {
    data class Saved(val session: Session) : StopResult
    data object TooShort : StopResult
    data object NotRunning : StopResult
    data object Failed : StopResult
}
