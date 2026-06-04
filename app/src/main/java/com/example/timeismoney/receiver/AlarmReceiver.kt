package com.example.timeismoney.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.timeismoney.MainActivity
import com.example.timeismoney.ui.viewmodel.ALARM_KIND_FOCUS
import com.example.timeismoney.ui.viewmodel.ALARM_KIND_TASK_REMINDER
import com.example.timeismoney.ui.viewmodel.EXTRA_ALARM_KIND
import com.example.timeismoney.ui.viewmodel.EXTRA_OPEN_TASK_ID
import com.example.timeismoney.ui.viewmodel.EXTRA_REMINDER_MINUTES_BEFORE
import com.example.timeismoney.ui.viewmodel.EXTRA_TASK_DEADLINE
import com.example.timeismoney.ui.viewmodel.EXTRA_TASK_ID
import com.example.timeismoney.ui.viewmodel.EXTRA_TASK_TITLE
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "专注任务"
        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
        val alarmKind = intent.getStringExtra(EXTRA_ALARM_KIND) ?: ALARM_KIND_FOCUS
        val deadline = intent.getLongExtra(EXTRA_TASK_DEADLINE, 0L)
        val minutesBefore = intent.getIntExtra(EXTRA_REMINDER_MINUTES_BEFORE, 0)

        when (alarmKind) {
            ALARM_KIND_TASK_REMINDER -> showTaskReminderNotification(
                context = context,
                title = taskTitle,
                taskId = taskId,
                deadline = deadline,
                minutesBefore = minutesBefore
            )
            else -> showFocusNotification(context, taskTitle, taskId)
        }
    }

    private fun showFocusNotification(context: Context, title: String, taskId: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "focus_alarm_channel"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "专注提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "任务时间结束提醒"
                enableVibration(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("⏰ 时间到了！")
            .setContentText("任务“$title”完成了吗？点击确认进度。")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        notificationManager.notify(taskId, notification)
    }

    private fun showTaskReminderNotification(
        context: Context,
        title: String,
        taskId: Int,
        deadline: Long,
        minutesBefore: Int
    ) {
        createReminderChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TASK_ID, taskId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            taskId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val deadlineText = if (deadline > 0L) {
            SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(deadline))
        } else {
            "即将到期"
        }
        val leadText = if (minutesBefore > 0) "还有 $minutesBefore 分钟到期" else "现在就到期"

        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("重要事项提醒")
            .setContentText("“$title”$leadText，DDL：$deadlineText")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("“$title”$leadText。点击后直接打开任务详情，避免临门一脚被打断。")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        NotificationManagerCompat.from(context).notify(taskId + 30_000, notification)
    }

    private fun createReminderChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            REMINDER_CHANNEL_ID,
            "DDL 提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "待办事项到期前提醒"
            enableLights(true)
            enableVibration(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        notificationManager.createNotificationChannel(channel)
    }

    private companion object {
        const val REMINDER_CHANNEL_ID = "task_deadline_reminder_channel"
    }
}
