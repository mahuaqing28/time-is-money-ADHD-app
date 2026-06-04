package com.example.timeismoney.task

import android.app.Application
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.TaskProtocol
import com.example.timeismoney.ui.viewmodel.scheduleTaskReminder
import com.example.timeismoney.ui.viewmodel.startOfDayMillis
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ProtocolRefreshResult(
    val refreshedInvestCount: Int
)

internal suspend fun refreshTaskProtocols(
    application: Application,
    now: Long = System.currentTimeMillis()
): ProtocolRefreshResult = withContext(Dispatchers.IO) {
    val taskDao = AppDatabase.getInstance(application).taskDao()
    val todayStart = startOfDayMillis(now)
    val allTasks = taskDao.getAllTasksSnapshot()
    var refreshedCount = 0

    allTasks.forEach { task ->
        if (task.protocol != TaskProtocol.INVEST) return@forEach

        val lastReset = task.lastResetAt ?: 0L
        if (lastReset >= todayStart) return@forEach

        val refreshedTask = task.copy(
            isCompleted = false,
            lastResetAt = todayStart
        )
        taskDao.updateTask(refreshedTask)
        scheduleTaskReminder(application, refreshedTask)
        refreshedCount++
    }

    ProtocolRefreshResult(refreshedInvestCount = refreshedCount)
}

internal fun updateCompletionState(task: Task, completed: Boolean, now: Long = System.currentTimeMillis()): Task {
    return task.copy(
        isCompleted = completed,
        completedAt = if (completed) now else null
    )
}
