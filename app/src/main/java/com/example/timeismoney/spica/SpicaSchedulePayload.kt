package com.example.timeismoney.spica

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.timeismoney.data.Schedule
import com.example.timeismoney.data.ScheduleWithTask
import com.example.timeismoney.data.Task
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal fun buildSpicaScheduleSnapshot(
    context: Context,
    tasks: List<Task>,
    schedules: List<ScheduleWithTask>,
    publicStatus: SpicaPublicStatusSettings = SpicaPublicStatusSettings(),
    now: Long = System.currentTimeMillis()
): JSONObject {
    val todayStart = startOfDayMillis(now)
    val todayEnd = endOfDayMillis(now)
    val taskIdsInSchedules = schedules.map { it.task.id }.toSet()
    val todayTasks = tasks
        .filter { task ->
            val deadline = task.deadline
            val completedAt = task.completedAt
            when {
                task.id in taskIdsInSchedules -> true
                deadline != null && deadline <= todayEnd && !task.isCompleted -> true
                deadline != null && deadline in todayStart..todayEnd -> true
                completedAt != null && completedAt in todayStart..todayEnd -> true
                else -> false
            }
        }
        .sortedWith(compareBy<Task> { it.deadline ?: Long.MAX_VALUE }.thenByDescending { it.priority })

    val completedCount = todayTasks.count { it.isCompleted }
    val progress = if (todayTasks.isEmpty()) 0 else completedCount * 100 / todayTasks.size

    return JSONObject()
        .put("device_id", deviceId(context))
        .put("sent_at_ms", now)
        .put("timezone", TimeZone.getDefault().id)
        .put("today", dateString(now))
        .put("source", "time-is-money-app")
        .put("summary", JSONObject()
            .put("total", todayTasks.size)
            .put("completed", completedCount)
            .put("progress", progress)
        )
        .put("state_share", buildStateShareJson(publicStatus))
        .put("tasks", JSONArray().also { array ->
            todayTasks.forEach { array.put(taskToJson(it)) }
        })
        .put("schedules", JSONArray().also { array ->
            schedules.forEach { array.put(scheduleToJson(it.schedule)) }
        })
}

private fun buildStateShareJson(status: SpicaPublicStatusSettings): JSONObject {
    return JSONObject()
        .put("tagline", status.tagline.trim().take(120))
        .put("funny_status", status.funnyStatus.trim().take(120))
        .put("today_bgm", status.todayBgm.trim().take(120))
}

private fun taskToJson(task: Task): JSONObject {
    return JSONObject()
        .put("id", task.id)
        .put("title", task.title)
        .put("description", task.description ?: "")
        .put("deadline_ms", task.deadline ?: JSONObject.NULL)
        .put("is_completed", task.isCompleted)
        .put("completed_at_ms", task.completedAt ?: JSONObject.NULL)
        .put("parent_id", task.parentId ?: JSONObject.NULL)
        .put("created_at_ms", task.createdAt)
        .put("priority", task.priority)
}

private fun scheduleToJson(schedule: Schedule): JSONObject {
    return JSONObject()
        .put("id", schedule.id)
        .put("task_id", schedule.taskId)
        .put("date", schedule.dateStr)
        .put("type", schedule.type)
        .put("start_time_ms", schedule.startTime ?: JSONObject.NULL)
        .put("end_time_ms", schedule.endTime ?: JSONObject.NULL)
        .put("reminder_enabled", schedule.reminderEnabled)
        .put("reminder_minutes_before", schedule.reminderMinutesBefore)
}

private fun deviceId(context: Context): String {
    return Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        ?: Build.MODEL
}

private fun dateString(timestamp: Long): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(timestamp))
}

private fun startOfDayMillis(timestamp: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun endOfDayMillis(timestamp: Long): Long {
    return Calendar.getInstance().apply {
        timeInMillis = timestamp
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}
