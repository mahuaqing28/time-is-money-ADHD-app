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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.platform.LocalContext
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.Schedule
import com.example.timeismoney.data.ScheduleType
import com.example.timeismoney.data.ScheduleWithTask
import com.example.timeismoney.components.FireworksCheckbox
import com.example.timeismoney.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import java.util.Calendar
import kotlin.math.max

@Composable
fun TodayScreen(
    viewModel: MainViewModel,
    onTaskClick: (Task) -> Unit
) {
    val schedules by viewModel.todaySchedules.collectAsState()
    val allTasks by viewModel.allUnfinishedTasks.collectAsState()
    val dailyReport by viewModel.dailyReport.collectAsState()
    val taskMap = remember(allTasks) { allTasks.associateBy { it.id } }
    
    val spotlightSchedule = remember(schedules) {
        schedules
            .filterNot { it.task.isCompleted }
            .minWithOrNull(
                compareBy<ScheduleWithTask> { it.task.deadline ?: Long.MAX_VALUE }
                    .thenByDescending { it.task.priority }
            )
    }
    
    val overdueCount = remember(schedules) {
        schedules.count { !it.task.isCompleted && (it.task.deadline?.let { deadline -> deadline < System.currentTimeMillis() } == true) }
    }

    val (timeBlockSchedules, floatingSchedules) = remember(schedules) {
        schedules.partition { 
            it.schedule.type == ScheduleType.TIME_BLOCK.name && 
            it.schedule.startTime != null && 
            it.schedule.endTime != null 
        }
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
            contentPadding = PaddingValues(top = 24.dp, bottom = 80.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "今日日程",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF111827)
                        )
                        Text(
                            text = "有条不紊地度过今天",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF6B7280)
                        )
                    }
                }

                if (floatingSchedules.isNotEmpty()) {
                    FloatingScheduleRow(
                        schedules = floatingSchedules,
                        taskMap = taskMap,
                        onTaskClick = onTaskClick,
                        onToggleComplete = { viewModel.toggleCompletion(it) },
                        onDeleteSchedule = { viewModel.deleteSchedule(it) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }

                TimelineCanvas(
                    schedules = timeBlockSchedules,
                    taskMap = taskMap,
                    onTaskClick = onTaskClick,
                    onToggleComplete = { viewModel.toggleCompletion(it) },
                    onDeleteSchedule = { viewModel.deleteSchedule(it) }
                )
            }
        }
    }
}

// Rendered floating schedules row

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

@Composable
fun FloatingScheduleRow(
    schedules: List<ScheduleWithTask>,
    taskMap: Map<Int, Task>,
    onTaskClick: (Task) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onDeleteSchedule: (Schedule) -> Unit
) {
    Column {
        Text(
            "浮动任务区",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
        ) {
            items(schedules) { scheduleWithTask ->
                val task = scheduleWithTask.task
                Card(
                    modifier = Modifier.width(260.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    val parentTitle = task.parentId?.let { taskMap[it]?.title }
                    MinimalTaskItem(
                        task = task,
                        parentTaskTitle = parentTitle,
                        onTaskClick = { onTaskClick(task) },
                        onToggleComplete = { onToggleComplete(task) },
                        trailingContent = {
                            IconButton(onClick = { onDeleteSchedule(scheduleWithTask.schedule) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Schedule", tint = Color.Gray, modifier = Modifier.size(18.dp))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun TimelineCanvas(
    schedules: List<ScheduleWithTask>,
    taskMap: Map<Int, Task>,
    onTaskClick: (Task) -> Unit,
    onToggleComplete: (Task) -> Unit,
    onDeleteSchedule: (Schedule) -> Unit
) {
    val startHour = 0
    val endHour = 24
    val hourHeight = 60.dp
    val totalHeight = hourHeight * (endHour - startHour)

    Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "时间轴视图",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                "规划时间块: ${schedules.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(totalHeight)
                .drawBehind {
                    val lineColor = Color.LightGray.copy(alpha = 0.4f)
                    val strokeWidth = 1.dp.toPx()
                    val hourHeightPx = hourHeight.toPx()
                    for (i in 0..(endHour - startHour)) {
                        val y = i * hourHeightPx
                        drawLine(
                            color = lineColor,
                            start = Offset(60.dp.toPx(), y),
                            end = Offset(size.width, y),
                            strokeWidth = strokeWidth
                        )
                    }
                }
        ) {
            // Hours Column
            Column(
                modifier = Modifier
                    .width(60.dp)
                    .height(totalHeight)
            ) {
                for (i in startHour..endHour) {
                    Text(
                        text = "${i.toString().padStart(2, '0')}:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                        modifier = Modifier
                            .height(hourHeight)
                            .offset(y = (-8).dp)
                            .padding(end = 8.dp)
                            .align(Alignment.End)
                    )
                }
            }

            // Events Box - must have explicit height so offset children are not clipped
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(totalHeight)
                    .padding(start = 60.dp)
            ) {
                schedules.forEach { scheduleWithTask ->
                    val startMin = getMinutesOfDay(scheduleWithTask.schedule.startTime ?: 0)
                    val endMin   = getMinutesOfDay(scheduleWithTask.schedule.endTime   ?: 0)
                    if (endMin > startMin && endMin > startHour * 60) {
                        val boundedStart = max(startMin, startHour * 60)
                        val boundedEnd   = minOf(endMin, endHour * 60)
                        val topDp   = hourHeight * ((boundedStart - startHour * 60) / 60f)
                        val blockH  = androidx.compose.ui.unit.max(
                            hourHeight * ((boundedEnd - boundedStart) / 60f), 40.dp
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 12.dp)
                                .height(blockH)
                                .absoluteOffset(y = topDp)
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { onTaskClick(scheduleWithTask.task) },
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFF0F766E).copy(alpha = 0.95f)
                                ),
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        val timeFormat = remember {
                                            SimpleDateFormat("HH:mm", Locale.getDefault())
                                        }
                                        Text(
                                            text = scheduleWithTask.task.title,
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${timeFormat.format(Date(scheduleWithTask.schedule.startTime!!))} - ${timeFormat.format(Date(scheduleWithTask.schedule.endTime!!))}",
                                            color = Color.White.copy(alpha = 0.8f),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSchedule(scheduleWithTask.schedule) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = Color.White.copy(alpha = 0.8f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getMinutesOfDay(timeMillis: Long): Int {
    val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun formatPercent(value: Float): String {
    return "${(value * 100).toInt()}%"
}

@Composable
fun AddScheduleDialog(
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val allTasks by viewModel.allUnfinishedTasks.collectAsState()
    val taskMap = remember(allTasks) { allTasks.associateBy { it.id } }
    val schedulableTasks = remember(allTasks) {
        val parentIds = allTasks.mapNotNull { it.parentId }.toSet()
        allTasks.filter { it.id !in parentIds }
    }

    var expanded by remember { mutableStateOf(false) }
    var selectedTask by remember { mutableStateOf<Task?>(null) }
    var isTimeBlock by remember { mutableStateOf(false) }
    var startTime by remember { mutableStateOf<Long?>(null) }
    var endTime by remember { mutableStateOf<Long?>(null) }
    var reminderEnabled by remember { mutableStateOf(false) }
    var reminderMinutesBefore by remember { mutableStateOf("10") }
    val context = LocalContext.current
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    val selectedTaskDisplayText = remember(selectedTask, taskMap) {
        selectedTask?.let { task ->
            if (task.parentId != null) {
                val parentName = taskMap[task.parentId]?.title ?: "父任务"
                "$parentName > ${task.title}"
            } else {
                task.title
            }
        } ?: ""
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text("新建日程", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = Color(0xFF111827))

                // Select Task
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedTaskDisplayText,
                        onValueChange = { },
                        readOnly = true,
                        placeholder = { Text("点击选择任务", color = Color(0xFF9CA3AF)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expanded = true },
                        enabled = false,
                        shape = RoundedCornerShape(16.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            disabledTextColor = Color(0xFF111827),
                            disabledBorderColor = Color(0xFFE5E7EB),
                            disabledContainerColor = Color(0xFFF9FAFB)
                        )
                    )
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.fillMaxWidth(0.8f).heightIn(max = 300.dp).background(Color.White)
                    ) {
                        schedulableTasks.forEach { task ->
                            val displayText = if (task.parentId != null) {
                                val parentName = taskMap[task.parentId]?.title ?: "父任务"
                                "$parentName > ${task.title}"
                            } else {
                                task.title
                            }
                            DropdownMenuItem(
                                text = { Text(displayText, color = Color(0xFF374151)) },
                                onClick = {
                                    selectedTask = task
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                // Schedule Type
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F4F6)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("精确时间段 (时间块)", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = Color(0xFF1F2937))
                            Switch(checked = isTimeBlock, onCheckedChange = { isTimeBlock = it })
                        }

                        if (isTimeBlock) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { showDateTimePicker(context, startTime ?: System.currentTimeMillis()) { startTime = it } },
                                    color = Color.White,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                        Text(startTime?.let { timeFormat.format(Date(it)) } ?: "开始时间", color = Color(0xFF4B5563), fontWeight = FontWeight.Medium)
                                    }
                                }
                                Surface(
                                    modifier = Modifier.weight(1f).clickable { showDateTimePicker(context, endTime ?: System.currentTimeMillis()) { endTime = it } },
                                    color = Color.White,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Box(modifier = Modifier.padding(12.dp), contentAlignment = Alignment.Center) {
                                        Text(endTime?.let { timeFormat.format(Date(it)) } ?: "结束时间", color = Color(0xFF4B5563), fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }

                // Reminder Settings
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F4F6)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("到期前提醒", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = Color(0xFF1F2937))
                            Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                        }
                        if (reminderEnabled) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = reminderMinutesBefore,
                                onValueChange = { if (it.all(Char::isDigit)) reminderMinutesBefore = it },
                                label = { Text("提前多少分钟") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = Color(0xFFE5E7EB),
                                    focusedBorderColor = Color(0xFF0F766E),
                                    unfocusedContainerColor = Color.White,
                                    focusedContainerColor = Color.White
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("取消", color = Color(0xFF6B7280), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            selectedTask?.let { task ->
                                viewModel.addSchedule(
                                    taskId = task.id,
                                    type = if (isTimeBlock) ScheduleType.TIME_BLOCK else ScheduleType.FLOATING,
                                    startTime = startTime,
                                    endTime = endTime,
                                    reminderEnabled = reminderEnabled,
                                    reminderMinutesBefore = reminderMinutesBefore.toIntOrNull() ?: 10
                                )
                                onDismiss()
                            }
                        },
                        enabled = selectedTask != null && (!isTimeBlock || startTime != null),
                        modifier = Modifier.weight(1f),
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFF0F766E))
                    ) {
                        Text("保存排期", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
