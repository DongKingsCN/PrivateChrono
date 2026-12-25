package com.privatechrono.app.domain

import com.privatechrono.app.data.GenderGroup
import com.privatechrono.app.data.GenderOption
import com.privatechrono.app.data.Profile
import com.privatechrono.app.data.RecordMode

/**
 * Gender is required in v1.2 and controls which modes are selectable.
 *
 * The v1.0 profile only had a free-form `gender` value. These helpers map that
 * legacy data to the v1.2 options without discarding the user's old description.
 */
object GenderLogic {
    const val MAX_CUSTOM_GENDER_LENGTH = 30

    fun normalize(rawGender: String?, rawCustomGender: String? = null): Profile {
        val gender = rawGender?.trim().orEmpty()
        val custom = rawCustomGender?.trim().orEmpty()
        return when (gender) {
            "" -> Profile()
            "男", "男性" -> Profile("男")
            "女", "女性" -> Profile("女")
            "非二元", "跨男", "跨女", "性别流动" -> Profile(gender)
            "其他" -> Profile(
                gender = "其他",
                customGender = (custom.ifBlank { "其他" }).take(MAX_CUSTOM_GENDER_LENGTH),
            )
            else -> Profile(
                gender = "其他",
                customGender = gender.take(MAX_CUSTOM_GENDER_LENGTH),
            )
        }
    }

    fun fromSelection(optionLabel: String?, customText: String): Profile? {
        val option = GenderOption.fromLabel(optionLabel) ?: return null
        val custom = customText.trim()
        if (option.requiresCustomText && custom.isEmpty()) return null
        return Profile(
            gender = option.label,
            customGender = if (option.requiresCustomText) {
                custom.take(MAX_CUSTOM_GENDER_LENGTH)
            } else {
                ""
            },
        )
    }

    fun isSelectionValid(optionLabel: String?, customText: String): Boolean =
        fromSelection(optionLabel, customText) != null

    fun availableModes(group: GenderGroup): List<RecordMode> = when (group) {
        GenderGroup.MALE -> listOf(RecordMode.A, RecordMode.DURATION_ONLY)
        GenderGroup.FEMALE -> listOf(RecordMode.B, RecordMode.DURATION_ONLY)
        GenderGroup.OTHER -> listOf(RecordMode.A, RecordMode.B, RecordMode.DURATION_ONLY)
        GenderGroup.UNSPECIFIED -> listOf(RecordMode.DURATION_ONLY)
    }

    fun defaultModeFor(group: GenderGroup): RecordMode = when (group) {
        GenderGroup.FEMALE -> RecordMode.B
        GenderGroup.MALE -> RecordMode.A
        GenderGroup.OTHER -> RecordMode.A
        GenderGroup.UNSPECIFIED -> RecordMode.DURATION_ONLY
    }

    /** Mode selected automatically when a gender change makes the current mode invalid. */
    fun validModeFor(group: GenderGroup, currentMode: RecordMode): RecordMode =
        if (currentMode in availableModes(group)) currentMode else RecordMode.DURATION_ONLY
}
