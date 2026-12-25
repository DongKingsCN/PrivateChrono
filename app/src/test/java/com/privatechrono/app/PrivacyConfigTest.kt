package com.privatechrono.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guards privacy, migration, timer-service, and APK-size promises that are easy to
 * regress while editing the project. These checks read checked-in source and build
 * files; they do not need an Android device or emulator.
 */
class PrivacyConfigTest {

    @Test
    fun manifestHasNoNetworkButDeclaresReminderAndTimerServices() {
        val manifest = source("AndroidManifest.xml")

        assertTrue(manifest.contains("android:allowBackup=\"false\""))
        assertTrue(manifest.contains("android:fullBackupContent=\"false\""))
        assertTrue(manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
        assertTrue(manifest.contains("android.permission.POST_NOTIFICATIONS"))
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE"))
        assertTrue(manifest.contains("android.permission.FOREGROUND_SERVICE_SPECIAL_USE"))
        assertTrue(manifest.contains("android:name=\".timer.TimerService\""))
        assertTrue(manifest.contains("android:foregroundServiceType=\"specialUse\""))
        assertTrue(manifest.contains("android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE"))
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
            "KEY_THEME_MODE = \"themeMode\"",
        ).forEach { expected ->
            assertTrue("Missing persisted state: $expected", store.contains(expected))
        }
        assertTrue(store.contains("GenderLogic.normalize"))
        assertTrue(store.contains("customGender"))
        assertTrue(store.contains("breachedAt"))
        assertTrue(store.contains("saveThemeMode"))
        assertTrue(store.contains("SessionLogic.finishSession"))

        val sessionLogic = source("java/com/privatechrono/app/domain/SessionLogic.kt")
        assertTrue(sessionLogic.contains("breachedCommitment"))
    }

    @Test
    fun onboardingAndRequiredGenderGatesExistBeforeTheMainScreens() {
        val app = source("java/com/privatechrono/app/ui/PrivateChronoApp.kt")
        assertTrue(app.contains("state.onboardingDone"))
        assertTrue(app.contains("state.profile.hasGender"))
        assertTrue(app.contains("OnboardingScreen"))
        assertTrue(app.contains("RequiredGenderScreen"))
        assertTrue(app.contains("GlassBackdrop"))
    }

    @Test
    fun timerUsesACountdownStyleForegroundNotificationThatSurvivesProcessDeath() {
        val service = source("java/com/privatechrono/app/timer/TimerService.kt")
        assertTrue(service.contains("START_STICKY"))
        assertTrue(service.contains("startForeground"))
        assertTrue(service.contains("FOREGROUND_SERVICE_TYPE_SPECIAL_USE"))
        assertTrue(service.contains("readActiveStart"))

        val helper = source("java/com/privatechrono/app/reminder/NotificationHelper.kt")
        assertTrue(helper.contains("buildTimerNotification"))
        assertTrue(helper.contains("setUsesChronometer(true)"))
        assertTrue(helper.contains("setOngoing(true)"))
    }

    @Test
    fun lowEndDevicesUseTheFrostedTierAndApi24UsesTheComposeFallback() {
        val mainActivity = source("java/com/privatechrono/app/MainActivity.kt")
        assertTrue(mainActivity.contains("isLowRamDevice"))
        assertTrue(mainActivity.contains("PrismalGlassPipeline.Legacy"))

        val glass = source("java/com/privatechrono/app/ui/components/Glass.kt")
        assertTrue(glass.contains("Build.VERSION_CODES.N_MR1"))
        assertTrue(glass.contains("AmbientWallpaper"))
    }

    @Test
    fun releaseBuildIsShrunkAndDoesNotCarryTheLargeIconLibrary() {
        val build = projectFile("app/build.gradle.kts")
        assertTrue(build.contains("versionCode = 2"))
        assertTrue(build.contains("versionName = \"1.2\""))
        assertTrue(build.contains("isMinifyEnabled = true"))
        assertTrue(build.contains("isShrinkResources = true"))
        assertFalse(build.contains("implementation(\"androidx.compose.material:material-icons-extended\")"))
        assertFalse(build.contains("implementation(\"androidx.compose.ui:ui-tooling-preview\")"))
        assertFalse(build.contains("debugImplementation(\"androidx.compose.ui:ui-tooling\")"))
        assertFalse(build.contains("debugImplementation(\"androidx.compose.ui:ui-test-manifest\")"))
    }

    @Test
    fun appNameIsShiXia() {
        val strings = projectFile("app/src/main/res/values/strings.xml")
        assertTrue(strings.contains("时隙"))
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

    private fun projectFile(relative: String): String {
        listOf(File(relative), File("../$relative")).firstOrNull { it.isFile }?.let { return it.readText() }
        var cursor: File? = File("").absoluteFile
        while (cursor != null) {
            val candidate = File(cursor, relative)
            if (candidate.isFile) return candidate.readText()
            cursor = cursor.parentFile
        }
        error("Unable to locate project file: $relative from ${File("").absolutePath}")
    }
}
