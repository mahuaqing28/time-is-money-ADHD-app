package com.example.timeismoney.reminder

import android.app.AlarmManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.ui.viewmodel.rescheduleTaskReminders
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val RECOVERY_LOG_TAG = "TaskReminderRecovery"
internal const val TASK_REMINDER_RECOVERY_WORK_NAME = "TaskReminderRecovery"

internal fun canScheduleExactTaskAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
    return alarmManager.canScheduleExactAlarms()
}

internal fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.parse("package:${context.packageName}")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

internal suspend fun reschedulePersistedTaskReminders(context: Context): Int = withContext(Dispatchers.IO) {
    val app = context.applicationContext as? Application ?: return@withContext 0
    val reminderSchedules = AppDatabase.getInstance(app).scheduleDao().getReminderEnabledSchedules()
    rescheduleTaskReminders(app, reminderSchedules)
    reminderSchedules.size
}

internal fun scheduleTaskReminderRecovery(context: Context) {
    val request = PeriodicWorkRequestBuilder<TaskReminderRecoveryWorker>(6, TimeUnit.HOURS)
        .addTag(TASK_REMINDER_RECOVERY_WORK_NAME)
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        TASK_REMINDER_RECOVERY_WORK_NAME,
        ExistingPeriodicWorkPolicy.UPDATE,
        request
    )

    Log.d(RECOVERY_LOG_TAG, "Scheduled periodic reminder recovery work")
}
