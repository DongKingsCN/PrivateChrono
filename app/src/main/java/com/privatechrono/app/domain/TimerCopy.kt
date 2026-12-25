package com.privatechrono.app.domain

import com.privatechrono.app.data.GenderGroup
import com.privatechrono.app.data.Profile
import com.privatechrono.app.data.RecordMode

data class TimerCopy(
    val start: String,
    val stop: String,
    val tooShort: String,
)

/**
 * Mode-specific copy. Other genders, and the duration-only mode for everyone,
 * always keep the generic wording.
 */
fun timerCopyFor(profile: Profile, mode: RecordMode): TimerCopy = when {
    profile.genderGroup == GenderGroup.MALE && mode == RecordMode.A -> TimerCopy(
        start = "起飞！",
        stop = "降落",
        tooShort = "紧急迫降，不足一秒！",
    )

    profile.genderGroup == GenderGroup.FEMALE && mode == RecordMode.B -> TimerCopy(
        start = "下矿！",
        stop = "返回地面",
        tooShort = "紧急停工，不足一秒！",
    )

    else -> TimerCopy(
        start = "开始计时",
        stop = "停止并保存",
        tooShort = "不足 1 秒，本次没有保存",
    )
}
