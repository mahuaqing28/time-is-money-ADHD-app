package com.example.timeismoney.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.timeismoney.MainActivity
import com.example.timeismoney.R // 确保能引用到你的资源文件

class EnergyReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        return try {
            Log.d("TimeIsMoneyWork", "EnergyReminderWorker started")
            val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // 创建通知渠道 (Android 8.0+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel("energy_remind", "能量记录提醒", NotificationManager.IMPORTANCE_HIGH)
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(applicationContext, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(applicationContext, 0, intent, PendingIntent.FLAG_IMMUTABLE)

            val notification = NotificationCompat.Builder(applicationContext, "energy_remind")
                .setContentTitle("🔔 滴！整点能量打卡")
                .setContentText("现在感觉如何？花 3 秒滑动记录一下吧。")
                .setSmallIcon(R.drawable.ic_energy) // 确保你有这个图标
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            notificationManager.notify(System.currentTimeMillis().toInt(), notification)
            Log.d("TimeIsMoneyWork", "EnergyReminderWorker posted notification")
            Result.success()
        } catch (e: Exception) {
            Log.e("TimeIsMoneyWork", "EnergyReminderWorker failed", e)
            Result.retry()
        }
    }
}
