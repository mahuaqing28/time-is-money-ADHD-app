package com.example.timeismoney.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.timeismoney.MainActivity
import com.example.timeismoney.R // 确保导入你的 R 文件

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle = intent.getStringExtra("TASK_TITLE") ?: "专注任务"
        val taskId = intent.getIntExtra("TASK_ID", -1)

        // 触发通知
        showNotification(context, taskTitle, taskId)
    }

    private fun showNotification(context: Context, title: String, taskId: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "do_it_now_channel"

        // Android 8.0+ 需要创建通知渠道
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "专注提醒", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "任务时间结束提醒"
            }
            notificationManager.createNotificationChannel(channel)
        }

        // 点击通知打开 App
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // 这里可以用你自己的图标 R.drawable.ic_...
            .setContentTitle("⏰ 时间到了！")
            .setContentText("任务“$title”完成了吗？点击确认进度。")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(taskId, notification)
    }
}