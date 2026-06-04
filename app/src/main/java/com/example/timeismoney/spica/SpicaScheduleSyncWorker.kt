package com.example.timeismoney.spica

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

private const val SPICA_SYNC_LOG_TAG = "SpicaScheduleSync"
private const val SPICA_SYNC_NOW_WORK_NAME = "SpicaScheduleSyncNow"
private const val SPICA_SYNC_PERIODIC_WORK_NAME = "SpicaScheduleSyncPeriodic"

class SpicaScheduleSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val result = syncSpicaScheduleSnapshot(applicationContext)
        Log.d(SPICA_SYNC_LOG_TAG, result.message)
        return if (result.success) Result.success() else Result.retry()
    }
}

fun requestSpicaScheduleSync(context: Context, reason: String = "change") {
    val settings = SpicaBridgeSettingsStore(context).read()
    if (!settings.syncEnabled || !settings.isConfigured) return

    val request = OneTimeWorkRequestBuilder<SpicaScheduleSyncWorker>()
        .setConstraints(networkConstraints())
        .addTag("spica_schedule")
        .addTag("spica_schedule_$reason")
        .build()

    WorkManager.getInstance(context).enqueueUniqueWork(
        SPICA_SYNC_NOW_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        request
    )
}

fun scheduleSpicaPeriodicSync(context: Context) {
    val request = PeriodicWorkRequestBuilder<SpicaScheduleSyncWorker>(15, TimeUnit.MINUTES)
        .setConstraints(networkConstraints())
        .addTag("spica_schedule")
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        SPICA_SYNC_PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )
}

private fun networkConstraints(): Constraints {
    return Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
}
