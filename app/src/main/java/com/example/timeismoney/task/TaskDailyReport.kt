package com.example.timeismoney.task

import com.example.timeismoney.data.Task
import com.example.timeismoney.ui.viewmodel.startOfDayMillis
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TaskDailyReport(
    val label: String,
    val completedYesterday: List<Task>,
    val unfinishedYesterday: List<Task>,
    val dueYesterdayCount: Int,
    val onTimeCount: Int
) {
    val punctualityRate: Float
        get() = if (dueYesterdayCount == 0) 1f else onTimeCount.toFloat() / dueYesterdayCount
}

internal fun buildTaskDailyReport(
    tasks: List<Task>,
    now: Long = System.currentTimeMillis()
): TaskDailyReport {
    val todayStart = startOfDayMillis(now)
    val yesterdayStart = todayStart - ONE_DAY_MILLIS
    val yesterdayEnd = todayStart - 1L
    val dateLabel = SimpleDateFormat("MM-dd", Locale.getDefault()).format(Date(yesterdayStart))

    val completedYesterday = tasks
        .filter { task ->
            val completedAt = task.completedAt ?: return@filter false
            completedAt in yesterdayStart..yesterdayEnd
        }
        .sortedBy { it.completedAt ?: Long.MAX_VALUE }

    val unfinishedYesterday = tasks
        .filter { task ->
            val deadline = task.deadline ?: return@filter false
            deadline in yesterdayStart..yesterdayEnd &&
                ((task.completedAt ?: Long.MAX_VALUE) > yesterdayEnd)
        }
        .sortedBy { it.deadline ?: Long.MAX_VALUE }

    val dueYesterdayTasks = tasks.filter { task ->
        val deadline = task.deadline ?: return@filter false
        deadline in yesterdayStart..yesterdayEnd
    }
    val onTimeCount = dueYesterdayTasks.count { task ->
        val deadline = task.deadline ?: return@count false
        val completedAt = task.completedAt ?: return@count false
        completedAt <= deadline
    }

    return TaskDailyReport(
        label = dateLabel,
        completedYesterday = completedYesterday,
        unfinishedYesterday = unfinishedYesterday,
        dueYesterdayCount = dueYesterdayTasks.size,
        onTimeCount = onTimeCount
    )
}

private const val ONE_DAY_MILLIS = 24 * 60 * 60 * 1000L
