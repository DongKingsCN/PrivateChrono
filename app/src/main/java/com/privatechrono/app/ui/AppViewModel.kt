package com.privatechrono.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.Commitment
import com.privatechrono.app.data.LocalSessionStore
import com.privatechrono.app.data.Profile
import com.privatechrono.app.data.RecordMode
import com.privatechrono.app.data.StopResult
import com.privatechrono.app.data.ThemeMode
import com.privatechrono.app.domain.CommitmentLogic
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.domain.GenderLogic
import com.privatechrono.app.reminder.ReminderScheduler
import com.privatechrono.app.timer.TimerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val store = LocalSessionStore.get(application)

    private val _state = MutableStateFlow(store.readState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    init {
        enforceModeAtStartup()
        reconcileReminder()
        reconcileTimerService()
    }

    fun refresh() {
        _state.value = store.readState()
    }

    // -------------------------------------------------------------------------
    // Onboarding, profile, theme and mode
    // -------------------------------------------------------------------------

    /**
     * Initial onboarding: the default mode is the primary mode for the selected
     * gender, so a first-time female user starts with 矿工 rather than being sent
     * to the generic duration-only mode.
     */
    fun completeOnboarding(profile: Profile) {
        val normalized = GenderLogic.normalize(profile.gender, profile.customGender)
        if (!normalized.hasGender) return
        store.completeOnboarding(normalized)
        store.setCurrentMode(GenderLogic.defaultModeFor(normalized.genderGroup))
        refresh()
        reconcileReminder()
        reconcileTimerService()
    }

    /**
     * Existing v1.0 users who skipped gender must choose one before entering the
     * app. Their data is untouched; only an invalid current mode is coerced.
     */
    fun completeRequiredGender(profile: Profile) {
        applyGenderChange(profile)
    }

    /** Changing gender keeps a still-valid mode; otherwise the mode becomes 仅记录时长. */
    fun updateGender(profile: Profile) {
        applyGenderChange(profile)
    }

    private fun applyGenderChange(profile: Profile) {
        val normalized = GenderLogic.normalize(profile.gender, profile.customGender)
        if (!normalized.hasGender) return
        store.saveProfile(normalized)
        val currentMode = store.readCurrentMode()
        store.setCurrentMode(
            GenderLogic.validModeFor(normalized.genderGroup, currentMode),
        )
        refresh()
        reconcileTimerService()
    }

    /** Clearing gender is allowed, but the root UI immediately requires choosing it again. */
    fun clearGender() {
        store.clearGender()
        refresh()
    }

    fun setThemeMode(mode: ThemeMode) {
        store.saveThemeMode(mode)
        refresh()
    }

    fun setMode(mode: RecordMode) {
        val profile = _state.value.profile
        if (!profile.hasGender) return
        if (mode !in GenderLogic.availableModes(profile.genderGroup)) return
        store.setCurrentMode(mode)
        refresh()
    }

    private fun enforceModeAtStartup() {
        val snapshot = _state.value
        if (!snapshot.onboardingDone || !snapshot.profile.hasGender) return
        val target = GenderLogic.validModeFor(snapshot.profile.genderGroup, snapshot.currentMode)
        val activeMode = snapshot.activeStart?.mode
        if (target != snapshot.currentMode || (activeMode != null && activeMode != target)) {
            store.setCurrentMode(target)
            refresh()
        }
    }

    // -------------------------------------------------------------------------
    // Timer and history
    // -------------------------------------------------------------------------

    fun startTimer(): Boolean {
        val snapshot = _state.value
        val allowedModes = GenderLogic.availableModes(snapshot.profile.genderGroup)
        val mode = if (snapshot.currentMode in allowedModes) {
            snapshot.currentMode
        } else {
            GenderLogic.validModeFor(snapshot.profile.genderGroup, snapshot.currentMode)
        }
        if (mode != snapshot.currentMode) {
            store.setCurrentMode(mode)
        }

        val started = store.startActive(mode, System.currentTimeMillis())
        if (!started) {
            refresh()
            return false
        }
        refresh()
        TimerService.start(getApplication())
        return true
    }

    fun stopTimer(): StopResult {
        val result = store.finishActive(System.currentTimeMillis())
        refresh()
        when (result) {
            is StopResult.Saved -> {
                if (result.breached) {
                    ReminderScheduler.cancel(getApplication())
                }
                TimerService.stop(getApplication())
            }

            StopResult.TooShort,
            StopResult.NotRunning -> TimerService.stop(getApplication())

            StopResult.Failed -> {
                // If activeStart survived a failed commit, keep its foreground service alive.
                reconcileTimerService()
            }
        }
        return result
    }

    fun updateSessionDetails(
        sessionId: String,
        partner: String,
        place: String,
        note: String,
    ): Boolean {
        val saved = store.updateSessionDetails(sessionId, partner, place, note)
        refresh()
        return saved
    }

    fun deleteSession(sessionId: String) {
        store.deleteSession(sessionId)
        refresh()
    }

    fun clearSessions() {
        store.clearSessions()
        refresh()
    }

    fun clearSupplementFields(): Int {
        val cleared = store.clearSupplementFields()
        refresh()
        return cleared
    }

    // -------------------------------------------------------------------------
    // Daily check-ins and stopping-behaviour record
    // -------------------------------------------------------------------------

    fun toggleTodayCheckin(): Boolean {
        val today = DateUtils.todayKey()
        val nowChecked = store.toggleCheckinForToday(today)
        refresh()
        return nowChecked
    }

    fun signCommitment(days: Int, reminderHour: Int, reminderMinute: Int): Boolean {
        if (days !in ALLOWED_COMMITMENT_DAYS) return false
        val now = System.currentTimeMillis()
        val today = DateUtils.todayKey(now)
        val currentStatus = CommitmentLogic.evaluate(
            _state.value.commitment,
            today,
            _state.value.checkins,
        )
        if (currentStatus.isActive) return false

        val commitment = Commitment(
            startDate = today,
            durationDays = days,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            createdAt = now,
        )
        store.saveCommitment(commitment)
        refresh()
        ReminderScheduler.schedule(
            getApplication(),
            commitment.reminderHour,
            commitment.reminderMinute,
        )
        return true
    }

    fun updateReminderTime(reminderHour: Int, reminderMinute: Int) {
        val commitment = _state.value.commitment ?: return
        val today = DateUtils.todayKey()
        if (!CommitmentLogic.evaluate(commitment, today, _state.value.checkins).isActive) return
        val updated = commitment.copy(
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
        )
        store.saveCommitment(updated)
        refresh()
        ReminderScheduler.schedule(getApplication(), updated.reminderHour, updated.reminderMinute)
    }

    fun releaseCommitment() {
        val commitment = _state.value.commitment ?: return
        val today = DateUtils.todayKey()
        if (!CommitmentLogic.evaluate(commitment, today, _state.value.checkins).isActive) return
        store.saveCommitment(commitment.copy(releasedAt = System.currentTimeMillis()))
        refresh()
        ReminderScheduler.cancel(getApplication())
    }

    private fun reconcileReminder() {
        ReminderScheduler.sync(
            getApplication(),
            _state.value.commitment,
            DateUtils.todayKey(),
        )
    }

    private fun reconcileTimerService() {
        if (_state.value.activeStart != null) {
            TimerService.refresh(getApplication())
        } else {
            TimerService.stop(getApplication())
        }
    }

    companion object {
        private val ALLOWED_COMMITMENT_DAYS = setOf(7, 14, 30)
    }
}
