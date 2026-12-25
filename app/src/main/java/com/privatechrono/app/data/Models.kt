package com.privatechrono.app.data

import com.privatechrono.app.domain.DateUtils

enum class RecordMode(
    val storageValue: String,
    val label: String,
    val shortLabel: String,
) {
    A("A", "机长", "机长"),
    B("B", "矿工", "矿工"),
    DURATION_ONLY("DURATION_ONLY", "仅记录时长", "时长"),
    ;

    companion object {
        fun fromStorage(value: String?): RecordMode =
            entries.firstOrNull { it.storageValue == value } ?: A
    }
}

enum class GenderGroup {
    UNSPECIFIED,
    MALE,
    FEMALE,
    OTHER,
}

/**
 * [gender] stores the selected label (for example "男", "非二元" or "其他").
 * [customGender] is only used when the selected option is "其他".
 */
enum class GenderOption(
    val label: String,
    val group: GenderGroup,
    val requiresCustomText: Boolean = false,
) {
    MALE("男", GenderGroup.MALE),
    FEMALE("女", GenderGroup.FEMALE),
    NON_BINARY("非二元", GenderGroup.OTHER),
    TRANS_MAN("跨男", GenderGroup.OTHER),
    TRANS_WOMAN("跨女", GenderGroup.OTHER),
    GENDERFLUID("性别流动", GenderGroup.OTHER),
    OTHER("其他", GenderGroup.OTHER, requiresCustomText = true),
    ;

    companion object {
        fun fromLabel(label: String?): GenderOption? =
            entries.firstOrNull { it.label == label }
    }
}

data class Profile(
    val gender: String = "",
    val customGender: String = "",
) {
    val genderGroup: GenderGroup
        get() = when (gender) {
            "" -> GenderGroup.UNSPECIFIED
            "男" -> GenderGroup.MALE
            "女" -> GenderGroup.FEMALE
            else -> GenderGroup.OTHER
        }

    val hasGender: Boolean
        get() = if (gender == "其他") customGender.isNotBlank() else gender.isNotBlank()

    val displayGender: String
        get() = if (gender == "其他") {
            customGender.ifBlank { "其他" }
        } else {
            gender
        }
}

enum class ThemeMode(val storageValue: String) {
    LIGHT("LIGHT"),
    DARK("DARK"),
    ;

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageValue == value } ?: LIGHT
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

data class Commitment(
    val startDate: String,
    val durationDays: Int,
    val reminderHour: Int,
    val reminderMinute: Int,
    val createdAt: Long,
    val releasedAt: Long? = null,
    val breachedAt: Long? = null,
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
    val themeMode: ThemeMode,
)

sealed interface StopResult {
    data class Saved(
        val session: Session,
        val breached: Boolean = false,
    ) : StopResult

    data object TooShort : StopResult
    data object NotRunning : StopResult
    data object Failed : StopResult
}
