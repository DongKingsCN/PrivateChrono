package com.privatechrono.app.data

import android.content.Context
import android.content.SharedPreferences
import com.privatechrono.app.domain.CommitmentLogic
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.GenderLogic
import com.privatechrono.app.domain.SessionLogic
import org.json.JSONArray
import org.json.JSONObject

/**
 * Single source of truth for all persisted data.
 *
 * Everything lives in one private SharedPreferences file and is encoded with org.json.
 * There is no network access, no Room and no third-party persistence library.
 */
class LocalSessionStore internal constructor(
    private val prefs: SharedPreferences,
) {

    private constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE),
    )

    // -------------------------------------------------------------------------
    // Onboarding and current mode
    // -------------------------------------------------------------------------

    fun isOnboardingDone(): Boolean = prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    @Synchronized
    fun completeOnboarding(profile: Profile) {
        prefs.edit()
            .putString(KEY_PROFILE, profile.sanitized().toJson().toString())
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .apply()
    }

    fun readCurrentMode(): RecordMode =
        RecordMode.fromStorage(prefs.getString(KEY_CURRENT_MODE, RecordMode.A.storageValue))

    @Synchronized
    fun setCurrentMode(mode: RecordMode) {
        val editor = prefs.edit().putString(KEY_CURRENT_MODE, mode.storageValue)
        val active = readActiveStart()
        if (active != null) {
            editor.putString(KEY_ACTIVE_START, active.copy(mode = mode).toJson().toString())
        }
        editor.apply()
    }

    fun readThemeMode(): ThemeMode =
        ThemeMode.fromStorage(prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.storageValue))

    @Synchronized
    fun saveThemeMode(themeMode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, themeMode.storageValue).apply()
    }

    // -------------------------------------------------------------------------
    // Profile (gender is required in v1.2 and selects the available modes)
    // -------------------------------------------------------------------------

    /**
     * v1.0 stored any text under `gender` (including "男性", "女性" or a custom
     * description), and some users skipped it entirely. Normalize old values here
     * and persist the upgraded form so the rest of the app sees one shape without
     * losing the user's original description or any unrelated data.
     */
    @Synchronized
    fun readProfile(): Profile {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return Profile()
        return try {
            val item = JSONObject(raw)
            val normalized = GenderLogic.normalize(
                rawGender = item.optString("gender", ""),
                rawCustomGender = item.optString("customGender", ""),
            )
            val encoded = normalized.toJson().toString()
            if (encoded != raw && normalized.hasGender) {
                prefs.edit().putString(KEY_PROFILE, encoded).apply()
            }
            normalized
        } catch (_: Exception) {
            Profile()
        }
    }

    @Synchronized
    fun saveProfile(profile: Profile) {
        prefs.edit()
            .putString(KEY_PROFILE, profile.sanitized().toJson().toString())
            .apply()
    }

    @Synchronized
    fun clearGender() {
        saveProfile(Profile())
    }

    // -------------------------------------------------------------------------
    // Sessions
    // -------------------------------------------------------------------------

    fun readSessions(): List<Session> {
        val raw = prefs.getString(KEY_SESSIONS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val session = item.toSessionOrNull() ?: continue
                    add(session)
                }
            }.let(SessionLogic::sortAndTrim)
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun updateSessionDetails(
        sessionId: String,
        partner: String,
        place: String,
        note: String,
    ): Boolean {
        var changed = false
        val updated = readSessions().map { session ->
            if (session.id == sessionId) {
                changed = true
                session.copy(
                    partner = partner.trim(),
                    place = place.trim(),
                    note = note.trim(),
                )
            } else {
                session
            }
        }
        if (changed) writeSessions(updated)
        return changed
    }

    @Synchronized
    fun deleteSession(sessionId: String): Boolean {
        val current = readSessions()
        val remaining = current.filterNot { it.id == sessionId }
        if (remaining.size == current.size) return false
        writeSessions(remaining)
        return true
    }

    @Synchronized
    fun clearSessions() {
        prefs.edit().putString(KEY_SESSIONS, "[]").apply()
    }

    /**
     * Removes optional fields from every record while keeping durations, modes,
     * timestamps, check-ins and the rank untouched.
     */
    @Synchronized
    fun clearSupplementFields(): Int {
        var changed = 0
        val updated = readSessions().map { session ->
            if (SessionLogic.hasSupplement(session)) {
                changed++
                session.copy(partner = "", place = "", note = "")
            } else {
                session
            }
        }
        if (changed > 0) writeSessions(updated)
        return changed
    }

    // -------------------------------------------------------------------------
    // Active timer (persisted so it can be restored after process death)
    // -------------------------------------------------------------------------

    fun readActiveStart(): ActiveStart? {
        val raw = prefs.getString(KEY_ACTIVE_START, null) ?: return null
        return try {
            val item = JSONObject(raw)
            val startedAt = item.optLong("startedAt", 0L)
            if (startedAt <= 0L) return null
            ActiveStart(
                mode = RecordMode.fromStorage(item.optString("mode", RecordMode.A.storageValue)),
                startedAt = startedAt,
            )
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun startActive(mode: RecordMode, startedAt: Long): Boolean {
        if (startedAt <= 0L || readActiveStart() != null) return false
        val active = ActiveStart(mode = mode, startedAt = startedAt)
        return prefs.edit()
            .putString(KEY_ACTIVE_START, active.toJson().toString())
            .putString(KEY_CURRENT_MODE, mode.storageValue)
            .commit()
    }

    @Synchronized
    fun finishActive(endedAt: Long): StopResult {
        val active = readActiveStart() ?: return StopResult.NotRunning
        val finished = SessionLogic.finishSession(
            active = active,
            endedAt = endedAt,
            id = java.util.UUID.randomUUID().toString(),
            commitment = readCommitment(),
            checkins = readCheckins(),
        )
        val session = finished.session

        if (session == null) {
            val removed = prefs.edit().remove(KEY_ACTIVE_START).commit()
            return if (removed) StopResult.TooShort else StopResult.Failed
        }

        val sessions = SessionLogic.sortAndTrim(listOf(session) + readSessions())
        val editor = prefs.edit()
            .remove(KEY_ACTIVE_START)
            .putString(KEY_SESSIONS, encodeSessions(sessions))
        if (finished.breachedCommitment != null) {
            editor.putString(KEY_COMMITMENT, finished.breachedCommitment.toJson().toString())
        }
        val saved = editor.commit()
        return if (saved) {
            StopResult.Saved(session, breached = finished.breachedCommitment != null)
        } else {
            StopResult.Failed
        }
    }

    // -------------------------------------------------------------------------
    // Self-discipline check-ins
    // -------------------------------------------------------------------------

    fun readCheckins(): Set<String> {
        val raw = prefs.getString(KEY_CHECKINS, "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildSet {
                for (index in 0 until array.length()) {
                    val value = array.optString(index, "")
                    if (value.isNotBlank()) add(value)
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    /** Callers must pass the date key of today; there is deliberately no arbitrary-day API. */
    @Synchronized
    fun toggleCheckinForToday(todayKey: String): Boolean {
        val checkins = readCheckins().toMutableSet()
        val nowChecked: Boolean
        if (checkins.contains(todayKey)) {
            checkins.remove(todayKey)
            nowChecked = false
        } else {
            checkins.add(todayKey)
            nowChecked = true
        }
        prefs.edit().putString(KEY_CHECKINS, encodeCheckins(checkins)).apply()
        return nowChecked
    }

    // -------------------------------------------------------------------------
    // Commitment
    // -------------------------------------------------------------------------

    fun readCommitment(): Commitment? {
        val raw = prefs.getString(KEY_COMMITMENT, null) ?: return null
        return try {
            commitmentFromJson(JSONObject(raw))
        } catch (_: Exception) {
            null
        }
    }

    @Synchronized
    fun saveCommitment(commitment: Commitment) {
        prefs.edit().putString(KEY_COMMITMENT, commitment.toJson().toString()).apply()
    }

    // -------------------------------------------------------------------------
    // Snapshot
    // -------------------------------------------------------------------------

    @Synchronized
    fun readState(): AppState = AppState(
        onboardingDone = isOnboardingDone(),
        profile = readProfile(),
        currentMode = readCurrentMode(),
        sessions = readSessions(),
        activeStart = readActiveStart(),
        checkins = readCheckins(),
        commitment = readCommitment(),
        themeMode = readThemeMode(),
    )

    // -------------------------------------------------------------------------
    // Serialization helpers
    // -------------------------------------------------------------------------

    private fun writeSessions(sessions: List<Session>) {
        prefs.edit()
            .putString(KEY_SESSIONS, encodeSessions(SessionLogic.sortAndTrim(sessions)))
            .apply()
    }

    private fun encodeSessions(sessions: List<Session>): String =
        JSONArray().apply { sessions.forEach { put(it.toJson()) } }.toString()

    private fun encodeCheckins(checkins: Collection<String>): String =
        JSONArray().apply { checkins.sorted().forEach { put(it) } }.toString()

    private fun Session.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("mode", mode.storageValue)
        .put("startedAt", startedAt)
        .put("durationMillis", durationMillis)
        .put("partner", partner)
        .put("place", place)
        .put("note", note)

    private fun ActiveStart.toJson(): JSONObject = JSONObject()
        .put("mode", mode.storageValue)
        .put("startedAt", startedAt)

    private fun Profile.sanitized(): Profile = Profile(
        gender = gender.trim(),
        customGender = customGender.trim().take(GenderLogic.MAX_CUSTOM_GENDER_LENGTH),
    )

    private fun Profile.toJson(): JSONObject {
        val json = JSONObject().put("gender", gender)
        if (customGender.isNotBlank()) json.put("customGender", customGender)
        return json
    }

    private fun Commitment.toJson(): JSONObject {
        val json = JSONObject()
            .put("startDate", startDate)
            .put("durationDays", durationDays)
            .put("reminderHour", reminderHour)
            .put("reminderMinute", reminderMinute)
            .put("createdAt", createdAt)
        if (releasedAt != null) json.put("releasedAt", releasedAt)
        if (breachedAt != null) json.put("breachedAt", breachedAt)
        return json
    }

    private fun JSONObject.toSessionOrNull(): Session? {
        val id = optString("id", "")
        val startedAt = optLong("startedAt", 0L)
        val durationMillis = optLong("durationMillis", 0L)
        if (id.isBlank() || startedAt <= 0L || durationMillis < SessionLogic.MIN_DURATION_MILLIS) {
            return null
        }
        return Session(
            id = id,
            mode = RecordMode.fromStorage(optString("mode", RecordMode.A.storageValue)),
            startedAt = startedAt,
            durationMillis = durationMillis,
            partner = optString("partner", ""),
            place = optString("place", ""),
            note = optString("note", ""),
        )
    }

    private fun commitmentFromJson(item: JSONObject): Commitment? {
        val startDate = item.optString("startDate", "")
        if (startDate.isBlank()) return null
        if (runCatching { DateUtils.addDays(startDate, 0) }.isFailure) return null
        val days = item.optInt("durationDays", 0)
        if (days !in ALLOWED_COMMITMENT_DAYS) return null
        val hour = item.optInt("reminderHour", 21).coerceIn(0, 23)
        val minute = item.optInt("reminderMinute", 0).coerceIn(0, 59)
        val releasedAt = if (item.has("releasedAt") && !item.isNull("releasedAt")) {
            item.optLong("releasedAt", 0L).takeIf { it > 0L }
        } else {
            null
        }
        val breachedAt = if (item.has("breachedAt") && !item.isNull("breachedAt")) {
            item.optLong("breachedAt", 0L).takeIf { it > 0L }
        } else {
            null
        }
        return Commitment(
            startDate = startDate,
            durationDays = days,
            reminderHour = hour,
            reminderMinute = minute,
            createdAt = item.optLong("createdAt", 0L),
            releasedAt = releasedAt,
            breachedAt = breachedAt,
        )
    }

    companion object {
        const val PREFS_NAME = "private_chrono_store"
        const val KEY_ONBOARDING_DONE = "onboardingDone"
        const val KEY_PROFILE = "profile"
        const val KEY_CURRENT_MODE = "currentMode"
        const val KEY_SESSIONS = "sessions"
        const val KEY_ACTIVE_START = "activeStart"
        const val KEY_CHECKINS = "checkins"
        const val KEY_COMMITMENT = "commitment"
        const val KEY_THEME_MODE = "themeMode"

        private val ALLOWED_COMMITMENT_DAYS = setOf(7, 14, 30)

        @Volatile
        private var instance: LocalSessionStore? = null

        fun get(context: Context): LocalSessionStore =
            instance ?: synchronized(this) {
                instance ?: LocalSessionStore(context.applicationContext).also { instance = it }
            }
    }
}
