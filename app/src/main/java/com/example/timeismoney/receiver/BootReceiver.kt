package com.example.timeismoney.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.timeismoney.reminder.canScheduleExactTaskAlarms
import com.example.timeismoney.reminder.reschedulePersistedTaskReminders
import com.example.timeismoney.reminder.scheduleTaskReminderRecovery
import com.example.timeismoney.spica.scheduleSpicaPeriodicSync
import com.example.timeismoney.task.scheduleTaskProtocolRefresh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        if (
                            intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED &&
                            !canScheduleExactTaskAlarms(context)
                        ) {
                            return@launch
                        }

                        val reminderCount = reschedulePersistedTaskReminders(context)
                        scheduleTaskReminderRecovery(context)
                        scheduleTaskProtocolRefresh(context)
                        scheduleSpicaPeriodicSync(context)
                        Log.d(
                            BOOT_RECEIVER_LOG_TAG,
                            "Rescheduled $reminderCount reminders after system event=${intent.action}"
                        )
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private companion object {
        const val BOOT_RECEIVER_LOG_TAG = "BootReceiver"
    }
}
