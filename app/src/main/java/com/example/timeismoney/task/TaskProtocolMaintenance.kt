package com.example.timeismoney.task

import android.app.Application
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.data.Task
import com.example.timeismoney.ui.viewmodel.startOfDayMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal suspend fun performDailyScheduleMaintenance(
    application: Application,
    now: Long = System.currentTimeMillis()
) = withContext(Dispatchers.IO) {
    val scheduleDao = AppDatabase.getInstance(application).scheduleDao()
    val todayStart = startOfDayMillis(now)
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val todayStr = dateFormat.format(Date(todayStart))
    
    // 清除所有早于今天的过期浮动日程
    scheduleDao.clearExpiredFloatingSchedules(todayStr)
    
    // TODO: 未来在这里可以读取“定投配置(Recurring Rules)”，自动在今天生成定投的 Schedule
}

internal fun updateCompletionState(task: Task, completed: Boolean, now: Long = System.currentTimeMillis()): Task {
    return task.copy(
        isCompleted = completed,
        completedAt = if (completed) now else null
    )
}
