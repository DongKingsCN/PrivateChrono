package com.privatechrono.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards the privacy promises that are easy to regress while editing the project.
 * These checks intentionally read the checked-in source files; they do not need an
 * Android device or emulator.
 */
class PrivacyConfigTest {

    @Test
    fun manifestDeclaresOnlyTheNotificationPermissionNeededForReminders() {
        val manifest = source("AndroidManifest.xml")

        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertTrue(manifest.contains("android:fullBackupContent=\"false\""))
        assertTrue(manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
        assertTrue(manifest.contains("android.permission.POST_NOTIFICATIONS"))
        assertFalse(manifest.contains("android.permission.INTERNET"))
        assertFalse(manifest.contains("android.permission.ACCESS_NETWORK_STATE"))
    }

    @Test
    fun screenCaptureIsBlockedInTheSingleActivity() {
        val mainActivity = source("java/com/privatechrono/app/MainActivity.kt")
        assertTrue(mainActivity.contains("FLAG_SECURE"))
        assertTrue(mainActivity.contains("setFlags"))
    }

    @Test
    fun allStateIsPersistedThroughTheSingleLocalStore() {
        val store = source("java/com/privatechrono/app/data/LocalSessionStore.kt")
        assertTrue(store.contains("SharedPreferences"))
        assertTrue(store.contains("org.json"))
        listOf(
            "KEY_SESSIONS = \"sessions\"",
            "KEY_PROFILE = \"profile\"",
            "KEY_COMMITMENT = \"commitment\"",
            "KEY_CHECKINS = \"checkins\"",
            "KEY_ACTIVE_START = \"activeStart\"",
            "KEY_ONBOARDING_DONE = \"onboardingDone\"",
        ).forEach { expected ->
            assertTrue("Missing persisted state: $expected", store.contains(expected))
        }
    }

    @Test
    fun onboardingGateExistsBeforeTheMainApp() {
        val app = source("java/com/privatechrono/app/ui/PrivateChronoApp.kt")
        assertTrue(app.contains("state.onboardingDone"))
        assertTrue(app.contains("OnboardingScreen"))
    }

    private fun source(relativeToMain: String): String {
        val candidates = listOf(
            File("src/main/$relativeToMain"),
            File("app/src/main/$relativeToMain"),
        )
        candidates.firstOrNull { it.isFile }?.let { return it.readText() }

        var cursor: File? = File("").absoluteFile
        while (cursor != null) {
            listOf(
                File(cursor, "app/src/main/$relativeToMain"),
                File(cursor, "src/main/$relativeToMain"),
            ).firstOrNull { it.isFile }?.let { return it.readText() }
            cursor = cursor.parentFile
        }
        error("Unable to locate source file: $relativeToMain from ${File("").absolutePath}")
    }
}
