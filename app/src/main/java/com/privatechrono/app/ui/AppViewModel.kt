package com.privatechrono.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.privatechrono.app.data.AppState
import com.privatechrono.app.data.Commitment
import com.privatechrono.app.data.LocalSessionStore
import com.privatechrono.app.data.Profile
import com.privatechrono.app.data.RecordMode
import com.privatechrono.app.data.StopResult
import com.privatechrono.app.domain.CommitmentLogic
import com.privatechrono.app.domain.DateUtils
import com.privatechrono.app.reminder.ReminderScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val store = LocalSessionStore.get(application)

    private val _state = MutableStateFlow(store.readState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    init {
        reconcileReminder()
    }

    fun refresh() {
        _state.value = store.readState()
    }

    // -------------------------------------------------------------------------
    // Onboarding, profile and mode
    // -------------------------------------------------------------------------

    fun completeOnboarding(gender: String) {
        store.completeOnboarding(gender)
        refresh()
    }

    fun updateGender(gender: String) {
        store.saveProfile(Profile(gender))
        refresh()
    }

    fun clearGender() {
        store.clearGender()
        refresh()
    }

    fun setMode(mode: RecordMode) {
        store.setCurrentMode(mode)
        refresh()
    }

    // -------------------------------------------------------------------------
    // Timer and history
    // -------------------------------------------------------------------------

    fun startTimer(): Boolean {
        val started = store.startActive(_state.value.currentMode, System.currentTimeMillis())
        refresh()
        return started
    }

    fun stopTimer(): StopResult {
        val result = store.finishActive(System.currentTimeMillis())
        refresh()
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
    // Daily check-ins and commitment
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

    companion object {
        private val ALLOWED_COMMITMENT_DAYS = setOf(7, 14, 30)
    }
}
