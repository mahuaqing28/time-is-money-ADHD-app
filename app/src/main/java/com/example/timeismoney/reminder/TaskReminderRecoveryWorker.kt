package com.example.timeismoney.reminder

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

private const val RECOVERY_WORKER_LOG_TAG = "TaskReminderRecovery"

class TaskReminderRecoveryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val reminderCount = reschedulePersistedTaskReminders(applicationContext)
        Log.d(
            RECOVERY_WORKER_LOG_TAG,
            "Recovered $reminderCount persisted task reminders from WorkManager backup"
        )
        return Result.success()
    }
}
