package com.privatechrono.app.domain

import com.privatechrono.app.data.GenderGroup
import com.privatechrono.app.data.GenderOption
import com.privatechrono.app.data.Profile
import com.privatechrono.app.data.RecordMode
import com.privatechrono.app.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GenderLogicTest {

    @Test
    fun sevenRequiredOptionsExistAndNoSkipOptionExists() {
        assertEquals(7, GenderOption.entries.size)
        assertEquals(
            listOf("男", "女", "非二元", "跨男", "跨女", "性别流动", "其他"),
            GenderOption.entries.map { it.label },
        )
        assertTrue(GenderOption.entries.none { it.label == "暂不透露" || it.label == "暂不填写" })
    }

    @Test
    fun legacyProfileValuesAreMigratedWithoutLosingCustomDescription() {
        assertEquals(Profile("男"), GenderLogic.normalize("男性"))
        assertEquals(Profile("女"), GenderLogic.normalize("女性"))
        assertEquals(Profile("非二元"), GenderLogic.normalize("非二元"))
        assertEquals(Profile("跨男"), GenderLogic.normalize("跨男"))
        assertEquals(Profile("跨女"), GenderLogic.normalize("跨女"))
        assertEquals(Profile("性别流动"), GenderLogic.normalize("性别流动"))

        val legacyCustom = GenderLogic.normalize("酷儿")
        assertEquals("其他", legacyCustom.gender)
        assertEquals("酷儿", legacyCustom.customGender)
        assertTrue(legacyCustom.hasGender)

        assertEquals(Profile("其他", "我的描述"), GenderLogic.normalize("其他", "我的描述"))
        assertEquals(Profile(), GenderLogic.normalize(""))
    }

    @Test
    fun customOtherDescriptionIsRequiredAndLimitedToThirtyCharacters() {
        assertNull(GenderLogic.fromSelection("其他", ""))
        assertNull(GenderLogic.fromSelection("其他", "   "))
        assertFalse(GenderLogic.isSelectionValid("其他", ""))
        assertNull(GenderLogic.fromSelection("未知选项", "随便"))

        val valid = GenderLogic.fromSelection("其他", "长".repeat(40))
        assertEquals(30, valid?.customGender?.length)
        assertTrue(valid?.hasGender == true)
        assertEquals("其他", valid?.gender)
    }

    @Test
    fun modesFollowTheSelectedGenderGroup() {
        assertEquals(
            listOf(RecordMode.A, RecordMode.DURATION_ONLY),
            GenderLogic.availableModes(GenderGroup.MALE),
        )
        assertEquals(
            listOf(RecordMode.B, RecordMode.DURATION_ONLY),
            GenderLogic.availableModes(GenderGroup.FEMALE),
        )
        assertEquals(
            listOf(RecordMode.A, RecordMode.B, RecordMode.DURATION_ONLY),
            GenderLogic.availableModes(GenderGroup.OTHER),
        )
        assertEquals(
            listOf(RecordMode.DURATION_ONLY),
            GenderLogic.availableModes(GenderGroup.UNSPECIFIED),
        )
    }

    @Test
    fun changingGenderFallsBackToDurationOnlyWhenTheCurrentModeIsInvalid() {
        assertEquals(RecordMode.DURATION_ONLY, GenderLogic.validModeFor(GenderGroup.MALE, RecordMode.B))
        assertEquals(RecordMode.A, GenderLogic.validModeFor(GenderGroup.MALE, RecordMode.A))
        assertEquals(RecordMode.DURATION_ONLY, GenderLogic.validModeFor(GenderGroup.FEMALE, RecordMode.A))
        assertEquals(RecordMode.B, GenderLogic.validModeFor(GenderGroup.FEMALE, RecordMode.B))
        assertEquals(RecordMode.DURATION_ONLY, GenderLogic.validModeFor(GenderGroup.MALE, RecordMode.B))
        assertEquals(RecordMode.A, GenderLogic.validModeFor(GenderGroup.OTHER, RecordMode.A))
        assertEquals(RecordMode.B, GenderLogic.validModeFor(GenderGroup.OTHER, RecordMode.B))
        assertEquals(RecordMode.DURATION_ONLY, GenderLogic.validModeFor(GenderGroup.OTHER, RecordMode.DURATION_ONLY))
    }

    @Test
    fun firstTimeDefaultModeMatchesGender() {
        assertEquals(RecordMode.A, GenderLogic.defaultModeFor(GenderGroup.MALE))
        assertEquals(RecordMode.B, GenderLogic.defaultModeFor(GenderGroup.FEMALE))
        assertEquals(RecordMode.A, GenderLogic.defaultModeFor(GenderGroup.OTHER))
        assertEquals(RecordMode.DURATION_ONLY, GenderLogic.defaultModeFor(GenderGroup.UNSPECIFIED))
    }

    @Test
    fun themeModeStorageRoundTripsAndDefaultsToLight() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("unknown"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("LIGHT"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("DARK"))
        assertEquals("DARK", ThemeMode.DARK.storageValue)
    }
}
