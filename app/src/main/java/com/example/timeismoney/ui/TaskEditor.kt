package com.example.timeismoney.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.TaskProtocol
import com.example.timeismoney.ui.components.FireworksCheckbox
import com.example.timeismoney.ui.components.PrioritySlider
import com.example.timeismoney.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailsSheet(task: Task, viewModel: MainViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    val currentTaskState by viewModel.getTaskById(task.id).collectAsState(initial = task)
    val currentTask = currentTaskState ?: return

    var title by remember(currentTask.id) { mutableStateOf(currentTask.title) }
    var description by remember(currentTask.id) { mutableStateOf(currentTask.description ?: "") }
    var deadline by remember(currentTask.id) { mutableStateOf<Long?>(currentTask.deadline) }
    var reminderEnabled by remember(currentTask.id) { mutableStateOf(currentTask.reminderEnabled && currentTask.deadline != null) }
    var reminderMinutesBefore by remember(currentTask.id) { mutableIntStateOf(currentTask.reminderMinutesBefore) }
    val displayFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val displayText = deadline?.let { displayFormat.format(it) } ?: "点击排程"

    var priority by remember(currentTask.id) { mutableIntStateOf(currentTask.priority ?: 3) }
    var startedAt by remember(currentTask.id) { mutableLongStateOf(currentTask.startedAt ?: 0L) }
    val startTimeText = if (startedAt > 0) {
        "开始于: ${displayFormat.format(startedAt)}"
    } else {
        "尚未开始"
    }
    fun saveAndDismiss() {
        viewModel.updateTask(
            currentTask.copy(
                title = title,
                description = description,
                deadline = deadline,
                priority = priority,
                startedAt = startedAt,
                reminderEnabled = reminderEnabled && deadline != null,
                reminderMinutesBefore = reminderMinutesBefore
            )
        )
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = ::saveAndDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF5F5F5)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .imePadding()
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = {
                            Text(
                                "输入标题",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.LightGray
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )
                    PrioritySlider(priority = priority, onPriorityChange = { priority = it })

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        placeholder = { Text("添加详细描述...", fontSize = 14.sp, color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )

                    AssistChip(
                        onClick = {
                            showDateTimePicker(context, deadline ?: System.currentTimeMillis()) {
                                deadline = it
                            }
                        },
                        label = { Text(displayText) },
                        leadingIcon = { Icon(Icons.Default.DateRange, null) },
                        modifier = Modifier.padding(start = 12.dp)
                    )
                    Spacer(Modifier.width(8.dp))

                    // 开始时间 Chip
                    AssistChip(
                        onClick = {
                            if (startedAt == 0L) {
                                startedAt = System.currentTimeMillis() // 点击即开始
                            } else {
                                // 如果已经开始，点击可以重新调整时间
                                showDateTimePicker(context, startedAt) { startedAt = it }
                            }
                        },
                        label = { Text(startTimeText) },
                        leadingIcon = {
                            Icon(
                                if (startedAt > 0) Icons.Default.PlayArrow else Icons.Default.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (startedAt > 0) Color(0xFF4CAF50) else Color.Gray
                            )
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ReminderConfigurationSection(
                        deadline = deadline,
                        reminderEnabled = reminderEnabled,
                        reminderMinutesBefore = reminderMinutesBefore,
                        onReminderEnabledChange = { reminderEnabled = it },
                        onReminderMinutesBeforeChange = { reminderMinutesBefore = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentTask.parentId == null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("子任务", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))
                        SubTaskList(task = currentTask, viewModel = viewModel)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = {
                    viewModel.toggleCompletion(currentTask)
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                }) {
                    Text(if (currentTask.isCompleted) "标记为未完成" else "标记为完成")
                }
                IconButton(onClick = {
                    viewModel.deleteTask(currentTask)
                    coroutineScope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun SubTaskList(task: Task, viewModel: MainViewModel) {
    val allUnfinishedTasks by viewModel.allUnfinishedTasks.collectAsState()
    val subTasks = remember(allUnfinishedTasks, task.id) {
        allUnfinishedTasks
            .filter { it.parentId == task.id }
            .sortedByDescending { it.priority }
    }
    var newSubTaskTitle by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column {
        subTasks.forEach { subTask ->
            var localCompleted by remember(subTask.id) { mutableStateOf(subTask.isCompleted) }
            val isCheckedDisplay = localCompleted || subTask.isCompleted

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                FireworksCheckbox(
                    checked = isCheckedDisplay,
                    onCheckedChange = {
                        val newStatus = !localCompleted
                        localCompleted = newStatus

                        if (newStatus) {
                            scope.launch {
                                delay(800)
                                viewModel.toggleCompletion(subTask)
                            }
                        } else {
                            viewModel.toggleCompletion(subTask)
                        }
                    },
                    modifier = Modifier.padding(end = 12.dp)
                )

                Text(
                    text = subTask.title,
                    modifier = Modifier.weight(1f),
                    textDecoration = if (isCheckedDisplay) TextDecoration.LineThrough else null,
                    color = if (isCheckedDisplay) Color.Gray else Color.Black
                )

                IconButton(
                    onClick = { viewModel.deleteTask(subTask) },
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(Icons.Default.Close, null, tint = Color.LightGray)
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp)
        ) {
            Icon(
                Icons.Default.Add,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            BasicTextField(
                value = newSubTaskTitle,
                onValueChange = { newSubTaskTitle = it },
                textStyle = TextStyle(fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions.Default.copy(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (newSubTaskTitle.isNotBlank()) {
                        viewModel.addTask(newSubTaskTitle, null, task.deadline, task.id)
                        newSubTaskTitle = ""
                    }
                }),
                decorationBox = { innerTextField ->
                    if (newSubTaskTitle.isEmpty()) {
                        Text("添加子任务", color = Color.Gray, fontSize = 16.sp)
                    }
                    innerTextField()
                }
            )
        }
    }
}

@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Long?, TaskProtocol, String?, Boolean, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf<Long?>(null) }
    var selectedProtocol by remember { mutableStateOf(TaskProtocol.DUTY) }
    var wakeUpCall by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(false) }
    var reminderMinutesBefore by remember { mutableIntStateOf(10) }
    val context = LocalContext.current

    val displayFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设定新协议", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("动作标题") },
                    placeholder = { Text("例如：打开笔记本电脑") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text("执行协议", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TaskProtocol.values().forEach { protocol ->
                        FilterChip(
                            selected = selectedProtocol == protocol,
                            onClick = { selectedProtocol = protocol },
                            label = { Text(protocol.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(protocol.color).copy(alpha = 0.2f),
                                selectedLabelColor = Color(protocol.color),
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AnimatedVisibility(visible = selectedProtocol == TaskProtocol.ANCHOR) {
                    Column {
                        OutlinedTextField(
                            value = wakeUpCall,
                            onValueChange = { wakeUpCall = it },
                            label = { Text("5秒唤醒语") },
                            placeholder = { Text("例如：放下手机，别做算法的奴隶！") },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = TextStyle(fontSize = 14.sp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "提示：此任务将置顶并强制倒计时启动",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (selectedProtocol == TaskProtocol.DUTY) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        AssistChip(
                            onClick = {
                                showDateTimePicker(context, deadline ?: System.currentTimeMillis()) { deadline = it }
                            },
                            label = {
                                Text(
                                    deadline?.let { "截止: ${displayFormat.format(Date(it))}" }
                                        ?: "添加排期 (进入意向池)"
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Default.DateRange, null, Modifier.size(AssistChipDefaults.IconSize))
                            },
                            trailingIcon = if (deadline != null) {
                                {
                                    Icon(
                                        Icons.Default.Close,
                                        null,
                                        Modifier
                                            .size(AssistChipDefaults.IconSize)
                                            .clickable {
                                                deadline = null
                                                reminderEnabled = false
                                            }
                                    )
                                }
                            } else {
                                null
                            }
                        )

                        ReminderConfigurationSection(
                            deadline = deadline,
                            reminderEnabled = reminderEnabled,
                            reminderMinutesBefore = reminderMinutesBefore,
                            onReminderEnabledChange = { reminderEnabled = it },
                            onReminderMinutesBeforeChange = { reminderMinutesBefore = it }
                        )
                    }
                }

                if (selectedProtocol == TaskProtocol.INVEST) {
                    Text("💡 此任务将在每日零点自动复活，积攒复利", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(
                            title,
                            deadline,
                            selectedProtocol,
                            if (selectedProtocol == TaskProtocol.ANCHOR) wakeUpCall else null,
                            reminderEnabled && deadline != null,
                            reminderMinutesBefore
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) { Text("启动") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

fun showDateTimePicker(context: Context, initialTime: Long, onTimeSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initialTime }

    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                    calendar.set(Calendar.MINUTE, minute)
                    calendar.set(Calendar.SECOND, 0)
                    onTimeSelected(calendar.timeInMillis)
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true
            ).show()
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListSheet(
    tasks: List<Task>,
    onDismiss: () -> Unit,
    onTaskSelected: (Task) -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "手动选择一项任务",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (tasks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("暂时没有待办任务", color = Color.Gray)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxHeight(0.7f)) {
                    items(tasks) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onTaskSelected(task) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = false, onClick = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(task.title, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun CustomDurationDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var minutes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义时长") },
        text = {
            OutlinedTextField(
                value = minutes,
                onValueChange = { if (it.all { char -> char.isDigit() }) minutes = it },
                label = { Text("分钟") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        },
        confirmButton = {
            Button(onClick = {
                if (minutes.isNotBlank()) onConfirm("${minutes}分钟")
            }) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun ReminderConfigurationSection(
    deadline: Long?,
    reminderEnabled: Boolean,
    reminderMinutesBefore: Int,
    onReminderEnabledChange: (Boolean) -> Unit,
    onReminderMinutesBeforeChange: (Int) -> Unit
) {
    var showCustomReminderDialog by remember { mutableStateOf(false) }
    val presetOptions = remember { listOf(5, 10, 15) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (deadline != null) Color(0xFFF8FAFF) else Color(0xFFF4F4F4)
        ),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = if (deadline != null) MaterialTheme.colorScheme.primary else Color.Gray
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "到期前提醒",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (deadline == null) "先设置 DDL，提醒才有触发时刻。"
                        else "用系统闹钟在截止前把你拉回来。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                }
                Switch(
                    checked = reminderEnabled && deadline != null,
                    onCheckedChange = {
                        if (deadline != null) {
                            onReminderEnabledChange(it)
                        }
                    },
                    enabled = deadline != null
                )
            }

            if (deadline != null && reminderEnabled) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetOptions.forEach { option ->
                        FilterChip(
                            selected = reminderMinutesBefore == option,
                            onClick = { onReminderMinutesBeforeChange(option) },
                            label = { Text("提前 $option 分钟") }
                        )
                    }
                    FilterChip(
                        selected = reminderMinutesBefore !in presetOptions,
                        onClick = { showCustomReminderDialog = true },
                        label = {
                            Text(
                                if (reminderMinutesBefore in presetOptions) "自定义"
                                else "提前 $reminderMinutesBefore 分钟"
                            )
                        }
                    )
                }
            }
        }
    }

    if (showCustomReminderDialog) {
        ReminderMinutesDialog(
            initialMinutes = if (reminderMinutesBefore in presetOptions) 20 else reminderMinutesBefore,
            onDismiss = { showCustomReminderDialog = false },
            onConfirm = {
                onReminderMinutesBeforeChange(it)
                onReminderEnabledChange(true)
                showCustomReminderDialog = false
            }
        )
    }
}

@Composable
private fun ReminderMinutesDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var minutes by remember(initialMinutes) { mutableStateOf(initialMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自定义提醒时间") },
        text = {
            OutlinedTextField(
                value = minutes,
                onValueChange = { if (it.all(Char::isDigit)) minutes = it },
                label = { Text("提前多少分钟") },
                supportingText = { Text("适合那些需要预热、切换场景或出门准备的事项。") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(minutes.toInt()) },
                enabled = minutes.isNotBlank() && minutes.toIntOrNull()?.let { it >= 0 } == true
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
