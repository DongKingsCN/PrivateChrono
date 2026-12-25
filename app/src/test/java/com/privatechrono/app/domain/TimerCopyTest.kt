package com.privatechrono.app.domain

import com.privatechrono.app.data.Profile
import com.privatechrono.app.data.RecordMode
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerCopyTest {

    @Test
    fun maleCaptainUsesTakeoffCopy() {
        val copy = timerCopyFor(Profile("男"), RecordMode.A)
        assertEquals("起飞！", copy.start)
        assertEquals("降落", copy.stop)
        assertEquals("紧急迫降，不足一秒！", copy.tooShort)
    }

    @Test
    fun femaleMinerUsesMineCopy() {
        val copy = timerCopyFor(Profile("女"), RecordMode.B)
        assertEquals("下矿！", copy.start)
        assertEquals("返回地面", copy.stop)
        assertEquals("紧急停工，不足一秒！", copy.tooShort)
    }

    @Test
    fun durationOnlyAlwaysUsesGenericCopy() {
        listOf(Profile("男"), Profile("女"), Profile("非二元")).forEach { profile ->
            val copy = timerCopyFor(profile, RecordMode.DURATION_ONLY)
            assertEquals("开始计时", copy.start)
            assertEquals("停止并保存", copy.stop)
            assertEquals("不足 1 秒，本次没有保存", copy.tooShort)
        }
    }

    @Test
    fun otherGendersKeepGenericCopyInEveryMode() {
        listOf("非二元", "跨男", "跨女", "性别流动", "其他").forEach { gender ->
            RecordMode.entries.forEach { mode ->
                val copy = timerCopyFor(Profile(gender, if (gender == "其他") "自定义" else ""), mode)
                assertEquals("开始计时", copy.start)
                assertEquals("停止并保存", copy.stop)
                assertEquals("不足 1 秒，本次没有保存", copy.tooShort)
            }
        }
    }
}
