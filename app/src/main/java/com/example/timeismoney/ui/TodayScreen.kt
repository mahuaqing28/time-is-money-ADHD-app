package com.example.timeismoney.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.timeismoney.data.Task
import com.example.timeismoney.task.TaskDailyReport
import com.example.timeismoney.ui.components.FireworksCheckbox
import com.example.timeismoney.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    viewModel: MainViewModel,
    onTaskClick: (Task) -> Unit
) {
    val tasks by viewModel.tasksDueToday.collectAsState()
    val allTasks by viewModel.allUnfinishedTasks.collectAsState()
    val dailyReport by viewModel.dailyReport.collectAsState()
    val taskMap = remember(allTasks) { allTasks.associateBy { it.id } }
    val spotlightTask = remember(tasks) {
        tasks
            .filterNot { it.isCompleted }
            .minWithOrNull(
                compareBy<Task> { it.deadline ?: Long.MAX_VALUE }
                    .thenByDescending { it.priority }
            )
    }
    val overdueCount = remember(tasks) {
        tasks.count { !it.isCompleted && (it.deadline?.let { deadline -> deadline < System.currentTimeMillis() } == true) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF4F8FF), Color(0xFFF9FBF7))
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            item {
                YesterdayReviewCard(dailyReport)
                Spacer(modifier = Modifier.height(16.dp))
                TodayOverviewCard(
                    totalCount = tasks.size,
                    overdueCount = overdueCount
                )
                if (spotlightTask != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    TodaySpotlightCard(
                        task = spotlightTask,
                        onTaskClick = { onTaskClick(spotlightTask) }
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "今日推进",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "先完成最该动的那几件事。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${tasks.size} 项",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (tasks.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("今天没有紧急任务，享受生活吧！", color = Color.Gray)
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = tasks,
                    key = { _, task -> task.id }
                ) { index, task ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        val parentTitle = task.parentId?.let { taskMap[it]?.title }

                        MinimalTaskItem(
                            task = task,
                            parentTaskTitle = parentTitle,
                            onTaskClick = { onTaskClick(task) },
                            onToggleComplete = { viewModel.toggleCompletion(task) }
                        )
                    }

                    if (index < tasks.lastIndex) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TodaySpotlightCard(
    task: Task,
    onTaskClick: () -> Unit
) {
    val isOverdue = task.deadline?.let { it < System.currentTimeMillis() } == true
    val timeText = remember(task.deadline) {
        task.deadline?.let {
            val format = if (android.text.format.DateUtils.isToday(it)) {
                SimpleDateFormat("HH:mm", Locale.getDefault())
            } else {
                SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
            }
            format.format(Date(it))
        } ?: "未排期"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTaskClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D4ED8)),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = onTaskClick,
                    label = { Text("现在最该动", color = Color(0xFF1D4ED8)) }
                )
                if (task.reminderEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "提前${task.reminderMinutesBefore}分提醒",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = task.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (!task.description.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (isOverdue) "已经超过截止时间" else "截止时间",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.74f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Button(onClick = onTaskClick) {
                    Text("打开任务")
                }
            }
        }
    }
}

@Composable
private fun YesterdayReviewCard(
    report: TaskDailyReport
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.96f)
        ),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "${report.label} 复盘",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.weight(1f))
                AssistChip(
                    onClick = {},
                    label = { Text("昨日", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.height(24.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "把昨天的完成、拖延和定投执行情况快速看清楚。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ReviewMetricCard(
                    label = "完成",
                    value = report.completedYesterday.size.toString(),
                    icon = Icons.Default.CheckCircle,
                    tint = Color(0xFF15803D),
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricCard(
                    label = "未完成",
                    value = report.unfinishedYesterday.size.toString(),
                    icon = Icons.Default.Schedule,
                    tint = Color(0xFFB91C1C),
                    modifier = Modifier.weight(1f)
                )
                ReviewMetricCard(
                    label = "准时度",
                    value = formatPercent(report.punctualityRate),
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    tint = Color(0xFF1D4ED8),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (report.investTotalCount > 0) {
                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "定投执行",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "昨日完成 ${report.investCompletedCount}/${report.investTotalCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatPercent(report.investCompletionRate),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1D4ED8)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            ReviewTaskPreview(
                completedTitles = report.completedYesterday.map { it.title },
                unfinishedTitles = report.unfinishedYesterday.map { it.title }
            )
        }
    }
}

@Composable
private fun ReviewMetricCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.08f),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReviewTaskPreview(
    completedTitles: List<String>,
    unfinishedTitles: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = if (completedTitles.isEmpty()) {
                "昨天还没有记录到完成项。"
            } else {
                "已完成：${completedTitles.take(3).joinToString("、")}"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (unfinishedTitles.isEmpty()) {
                "昨日到期任务都已处理完。"
            } else {
                "待补位：${unfinishedTitles.take(2).joinToString("、")}"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TodayOverviewCard(
    totalCount: Int,
    overdueCount: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.94f)),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OverviewStat(
                label = "今日任务",
                value = totalCount.toString(),
                tint = Color(0xFF2563EB),
                modifier = Modifier.weight(1f)
            )
            OverviewStat(
                label = "超期任务",
                value = overdueCount.toString(),
                tint = Color(0xFFDC2626),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun OverviewStat(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = tint.copy(alpha = 0.08f),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MinimalTaskItem(
    task: Task,
    onTaskClick: () -> Unit,
    onToggleComplete: () -> Unit,
    parentTaskTitle: String? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val scope = rememberCoroutineScope()

    var localCompleted by remember(task.id) { mutableStateOf(task.isCompleted) }
    val isCheckedDisplay = localCompleted || task.isCompleted
    val isOverdue = !task.isCompleted && (task.deadline?.let { it < System.currentTimeMillis() } == true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTaskClick() }
            .padding(vertical = 4.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FireworksCheckbox(
            checked = isCheckedDisplay,
            onCheckedChange = {
                val newStatus = !localCompleted
                localCompleted = newStatus

                if (newStatus) {
                    scope.launch {
                        delay(800)
                        onToggleComplete()
                    }
                } else {
                    onToggleComplete()
                }
            },
            modifier = Modifier.padding(end = 12.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                textDecoration = if (isCheckedDisplay) TextDecoration.LineThrough else null,
                color = if (isCheckedDisplay) Color.Gray else Color.Black
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isOverdue && !isCheckedDisplay) {
                    Text(
                        text = "已超期 ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (parentTaskTitle != null) {
                    Text(
                        text = "• $parentTaskTitle",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }
                if (task.reminderEnabled && task.deadline != null) {
                    Text(
                        text = if (parentTaskTitle != null) " • 提前${task.reminderMinutesBefore}分提醒" else "提前${task.reminderMinutesBefore}分提醒",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (!isCheckedDisplay && task.deadline != null) {
            val isToday = android.text.format.DateUtils.isToday(task.deadline)
            Text(
                text = if (isToday) timeFormat.format(Date(task.deadline)) else dateFormat.format(Date(task.deadline)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isOverdue) MaterialTheme.colorScheme.error else Color.Gray,
                fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Normal
            )
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailingContent()
        }
    }
}

private fun formatPercent(value: Float): String {
    return "${(value * 100).toInt()}%"
}
