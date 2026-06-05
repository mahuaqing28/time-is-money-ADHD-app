package com.example.timeismoney.ui.viewmodel

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.ScheduleWithTask
import com.example.timeismoney.receiver.AlarmReceiver
import com.example.timeismoney.reminder.canScheduleExactTaskAlarms
import kotlin.math.max

internal const val EXTRA_ALARM_KIND = "ALARM_KIND"
internal const val EXTRA_TASK_TITLE = "TASK_TITLE"
internal const val EXTRA_TASK_ID = "TASK_ID"
internal const val EXTRA_TASK_DEADLINE = "TASK_DEADLINE"
internal const val EXTRA_REMINDER_MINUTES_BEFORE = "REMINDER_MINUTES_BEFORE"
internal const val EXTRA_OPEN_TASK_ID = "OPEN_TASK_ID"
internal const val ALARM_KIND_FOCUS = "focus"
internal const val ALARM_KIND_TASK_REMINDER = "task_reminder"

internal fun scheduleFocusAlarm(
    app: android.app.Application,
    title: String,
    taskId: Int,
    triggerTime: Long
) {
    val pendingIntent = buildAlarmPendingIntent(
        context = app,
        requestCode = focusAlarmRequestCode(taskId),
        taskId = taskId,
        title = title,
        triggerTime = triggerTime,
        minutesBefore = 0,
        kind = ALARM_KIND_FOCUS
    )
    setAlarm(app, triggerTime, pendingIntent)
}

internal fun cancelFocusAlarm(app: android.app.Application, taskId: Int? = null) {
    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    if (taskId != null) {
        alarmManager.cancel(
            buildAlarmPendingIntent(
                context = app,
                requestCode = focusAlarmRequestCode(taskId),
                taskId = taskId,
                title = "",
                triggerTime = 0L,
                minutesBefore = 0,
                kind = ALARM_KIND_FOCUS
            )
        )
        return
    }

    alarmManager.cancel(
        buildAlarmPendingIntent(
            context = app,
            requestCode = 0,
            taskId = -1,
            title = "",
            triggerTime = 0L,
            minutesBefore = 0,
            kind = ALARM_KIND_FOCUS
        )
    )
}

internal fun scheduleTaskReminder(app: android.app.Application, scheduleWithTask: ScheduleWithTask) {
    val taskId = scheduleWithTask.task.id
    if (taskId <= 0) return

    val reminderAt = scheduleWithTask.computeReminderTriggerTime() ?: run {
        cancelTaskReminder(app, taskId)
        return
    }

    if (!canUseExactTaskReminder(app)) {
        cancelTaskReminder(app, taskId)
        return
    }

    val pendingIntent = buildAlarmPendingIntent(
        context = app,
        requestCode = taskReminderRequestCode(taskId),
        taskId = taskId,
        title = scheduleWithTask.task.title,
        triggerTime = scheduleWithTask.task.deadline ?: reminderAt,
        minutesBefore = scheduleWithTask.schedule.reminderMinutesBefore,
        kind = ALARM_KIND_TASK_REMINDER
    )
    setAlarm(app, reminderAt, pendingIntent)
}

internal fun cancelTaskReminder(app: android.app.Application, taskId: Int) {
    val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    alarmManager.cancel(
        buildAlarmPendingIntent(
            context = app,
            requestCode = taskReminderRequestCode(taskId),
            taskId = taskId,
            title = "",
            triggerTime = 0L,
            minutesBefore = 0,
            kind = ALARM_KIND_TASK_REMINDER
        )
    )
}

internal fun rescheduleTaskReminders(app: android.app.Application, schedules: List<ScheduleWithTask>) {
    schedules.forEach { scheduleWithTask ->
        scheduleTaskReminder(app, scheduleWithTask)
    }
}

internal fun ScheduleWithTask.computeReminderTriggerTime(now: Long = System.currentTimeMillis()): Long? {
    val deadlineMillis = task.deadline ?: return null
    if (task.isCompleted || !schedule.reminderEnabled) return null

    val reminderAt = deadlineMillis - schedule.reminderMinutesBefore.coerceAtLeast(0) * 60_000L
    if (deadlineMillis <= now) return null
    return max(now + 1_000L, reminderAt)
}

private fun canUseExactTaskReminder(context: Context): Boolean {
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || canScheduleExactTaskAlarms(context)
}

private fun taskReminderRequestCode(taskId: Int): Int = 10_000 + taskId

private fun focusAlarmRequestCode(taskId: Int): Int = if (taskId > 0) 20_000 + taskId else 0

private fun buildAlarmPendingIntent(
    context: Context,
    requestCode: Int,
    taskId: Int,
    title: String,
    triggerTime: Long,
    minutesBefore: Int,
    kind: String
): PendingIntent {
    val intent = Intent(context, AlarmReceiver::class.java).apply {
        action = "com.example.timeismoney.$kind.$requestCode"
        putExtra(EXTRA_ALARM_KIND, kind)
        putExtra(EXTRA_TASK_TITLE, title)
        putExtra(EXTRA_TASK_ID, taskId)
        putExtra(EXTRA_TASK_DEADLINE, triggerTime)
        putExtra(EXTRA_REMINDER_MINUTES_BEFORE, minutesBefore)
    }

    return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

@SuppressLint("ScheduleExactAlarm")
private fun setAlarm(
    context: Context,
    triggerAtMillis: Long,
    pendingIntent: PendingIntent
) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms() -> {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.M -> {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
        else -> {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
