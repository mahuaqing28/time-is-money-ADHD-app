package com.example.timeismoney.task

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val DAILY_MAINTENANCE_LOG_TAG = "DailyMaintenance"
internal const val DAILY_MAINTENANCE_WORK_NAME = "DailyMaintenanceWorker"

class DailyMaintenanceWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val application = applicationContext as? android.app.Application ?: return Result.failure()
        performDailyScheduleMaintenance(application)
        Log.d(
            DAILY_MAINTENANCE_LOG_TAG,
            "Performed daily schedule maintenance from periodic worker"
        )
        return Result.success()
    }
}

internal fun scheduleDailyMaintenance(context: Context, now: Long = System.currentTimeMillis()) {
    val initialDelay = calculateDelayUntilNextDayStart(now)
    val request = PeriodicWorkRequestBuilder<DailyMaintenanceWorker>(1, TimeUnit.DAYS)
        .setInitialDelay(initialDelay, TimeUnit.MILLISECONDS)
        .addTag(DAILY_MAINTENANCE_WORK_NAME)
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        DAILY_MAINTENANCE_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}

private fun calculateDelayUntilNextDayStart(now: Long): Long {
    val calendar = Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 5)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis - now
}
