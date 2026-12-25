package com.privatechrono.app.data

import android.content.SharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM-level persistence tests for the single local store. The fake SharedPreferences
 * keeps the same key/value contract as Android's implementation, so these tests
 * exercise the real read/write code and the real migration helpers without a device.
 */
class LocalSessionStoreTest {

    @Test
    fun themeSurvivesANewStoreInstance() {
        val preferences = InMemorySharedPreferences()
        LocalSessionStore(preferences).saveThemeMode(ThemeMode.DARK)

        val reopened = LocalSessionStore(preferences)
        assertEquals(ThemeMode.DARK, reopened.readThemeMode())
        assertEquals(ThemeMode.DARK, reopened.readState().themeMode)
        assertEquals("DARK", preferences.getString("themeMode", null))
    }

    @Test
    fun themeDefaultsToLightWhenNoValueExists() {
        val store = LocalSessionStore(InMemorySharedPreferences())
        assertEquals(ThemeMode.LIGHT, store.readThemeMode())
        assertEquals(ThemeMode.LIGHT, store.readState().themeMode)
    }

    @Test
    fun onboardingAndCurrentModeSurviveANewStoreInstance() {
        val preferences = InMemorySharedPreferences()
        val first = LocalSessionStore(preferences)
        first.completeOnboarding(Profile("女"))
        first.setCurrentMode(RecordMode.B)

        val reopened = LocalSessionStore(preferences)
        assertTrue(reopened.isOnboardingDone())
        assertEquals(Profile("女"), reopened.readProfile())
        assertEquals(RecordMode.B, reopened.readCurrentMode())
    }

    @Test
    fun legacyGenderIsMigratedAndPersistedWithoutTouchingOtherData() {
        val preferences = InMemorySharedPreferences(
            initial = mapOf(
                "profile" to """{"gender":"男性"}""",
                "sessions" to "[]",
                "checkins" to """["2026-12-25"]""",
            ),
        )
        val store = LocalSessionStore(preferences)

        assertEquals(Profile("男"), store.readProfile())
        assertEquals(Profile("男"), store.readState().profile)
        assertTrue(preferences.getString("profile", null)!!.contains("男"))
        assertTrue(preferences.getString("profile", null)!!.contains("\"gender\""))
        assertEquals("[]", preferences.getString("sessions", null))
        assertEquals("""["2026-12-25"]""", preferences.getString("checkins", null))
    }

    @Test
    fun legacyFreeFormGenderBecomesOtherWithCustomText() {
        val preferences = InMemorySharedPreferences(
            initial = mapOf("profile" to """{"gender":"酷儿"}"""),
        )
        val store = LocalSessionStore(preferences)

        val migrated = store.readProfile()
        assertEquals("其他", migrated.gender)
        assertEquals("酷儿", migrated.customGender)
        assertTrue(migrated.hasGender)
        assertTrue(preferences.getString("profile", null)!!.contains("customGender"))
    }

    @Test
    fun blankLegacyGenderRemainsBlankAndDoesNotBypassTheGate() {
        val preferences = InMemorySharedPreferences(
            initial = mapOf("profile" to """{"gender":""}"""),
        )
        val store = LocalSessionStore(preferences)

        assertFalse(store.readProfile().hasGender)
        assertFalse(store.readState().profile.hasGender)
        assertEquals("""{"gender":""}""", preferences.getString("profile", null))
    }

    @Test
    fun customOtherDescriptionIsTrimmedAndCappedWhenSaved() {
        val preferences = InMemorySharedPreferences()
        val store = LocalSessionStore(preferences)
        store.saveProfile(Profile("其他", "  " + "长".repeat(40) + "  "))

        val saved = store.readProfile()
        assertNotNull(saved)
        assertEquals("其他", saved.gender)
        assertEquals(30, saved.customGender.length)
        assertTrue(saved.hasGender)
    }
}

private class InMemorySharedPreferences(
    initial: Map<String, Any?> = emptyMap(),
) : SharedPreferences {

    private val values = initial.toMutableMap()

    override fun getAll(): MutableMap<String, *> = values.toMutableMap()

    override fun getString(key: String?, defValue: String?): String? =
        values[key] as? String ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        (values[key] as? Set<String>)?.toMutableSet() ?: defValues

    override fun getInt(key: String?, defValue: Int): Int = values[key] as? Int ?: defValue

    override fun getLong(key: String?, defValue: Long): Long = values[key] as? Long ?: defValue

    override fun getFloat(key: String?, defValue: Float): Float = values[key] as? Float ?: defValue

    override fun getBoolean(key: String?, defValue: Boolean): Boolean =
        values[key] as? Boolean ?: defValue

    override fun contains(key: String?): Boolean = values.containsKey(key)

    override fun edit(): SharedPreferences.Editor = EditorImpl()

    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit

    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener?,
    ) = Unit

    private inner class EditorImpl : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private val removals = mutableSetOf<String>()
        private var clearRequested = false

        override fun putString(key: String?, value: String?): SharedPreferences.Editor = also {
            if (key != null) pending[key] = value
        }

        override fun putStringSet(
            key: String?,
            value: MutableSet<String>?,
        ): SharedPreferences.Editor = also {
            if (key != null) pending[key] = value?.toMutableSet()
        }

        override fun putInt(key: String?, value: Int): SharedPreferences.Editor = also {
            if (key != null) pending[key] = value
        }

        override fun putLong(key: String?, value: Long): SharedPreferences.Editor = also {
            if (key != null) pending[key] = value
        }

        override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = also {
            if (key != null) pending[key] = value
        }

        override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor = also {
            if (key != null) pending[key] = value
        }

        override fun remove(key: String?): SharedPreferences.Editor = also {
            if (key != null) removals.add(key)
        }

        override fun clear(): SharedPreferences.Editor = also {
            clearRequested = true
        }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            if (clearRequested) values.clear()
            removals.forEach(values::remove)
            values.putAll(pending)
        }
    }
}
