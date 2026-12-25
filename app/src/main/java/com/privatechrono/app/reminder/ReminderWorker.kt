package com.privatechrono.app.reminder

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.privatechrono.app.data.LocalSessionStore
import com.privatechrono.app.domain.CommitmentLogic
import com.privatechrono.app.domain.DateUtils

class ReminderWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : Worker(appContext, workerParameters) {

    override fun doWork(): Result {
        val store = LocalSessionStore.get(applicationContext)
        val commitment = store.readCommitment()
        val todayKey = DateUtils.todayKey()
        val status = CommitmentLogic.evaluate(commitment, todayKey, store.readCheckins())
        if (!status.isActive || status.todayChecked) return Result.success()
        NotificationHelper.showReminder(applicationContext)
        return Result.success()
    }
}
