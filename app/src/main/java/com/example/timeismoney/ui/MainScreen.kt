package com.example.timeismoney.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import com.example.timeismoney.ui.components.GlassCard
import com.example.timeismoney.ui.components.FireworksCheckbox
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timeismoney.data.Task
import com.example.timeismoney.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.example.timeismoney.data.TaskProtocol
import com.example.timeismoney.service.AnchorFloatingService
import com.example.timeismoney.ui.components.EnergySlider
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: MainViewModel,onNavigateToStats: () -> Unit) {
    // 页面数改为 3
    val pagerState = rememberPagerState(pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()

    // UI 状态
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<Task?>(null) }
    var showEnergyStats by remember { mutableStateOf(false) }

    Scaffold(
        bottomBar = {
            NavigationBar {
                // Tab 1: 今日焦点
                NavigationBarItem(
                    selected = pagerState.currentPage == 0,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                    label = { Text("今日") }
                )
                // Tab 2: 立刻行动 (新页面)
                NavigationBarItem(
                    selected = pagerState.currentPage == 1,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    label = { Text("立刻行动") }
                )
                // Tab 3: 所有任务
                NavigationBarItem(
                    selected = pagerState.currentPage == 2,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(2) } },
                    icon = { Icon(Icons.Default.List, contentDescription = null) },
                    label = { Text("任务库") }
                )
            }
        },
        floatingActionButton = {
            // 在“立刻行动”页面隐藏悬浮按钮，避免遮挡操作
            if (pagerState.currentPage != 1) {
                FloatingActionButton(onClick = { showAddTaskDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(padding),
            key = { it }
        ) { page ->
            when (page) {
                0 -> TodayScreen(
                    viewModel = viewModel,
                    onTaskClick = { taskToEdit = it }
                )
                // 新的独立页面
                1 -> DoItNowScreen(
                    viewModel = viewModel,
                    onTaskClick = { taskToEdit = it }
                )
                2 -> AllTasksScreen(
                    viewModel = viewModel,
                    onTaskClick = { taskToEdit = it },
                    onShowStats = onNavigateToStats
                )
            }
        }
    }

    // 1. 新建任务弹窗
    if (showAddTaskDialog) {
        AddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, deadline, protocol,wakeUpCall ->
                // 调用 viewModel 修改后的 addTask
                viewModel.addTask(
                    title = title,
                    description = "",
                    deadline = deadline,
                    protocol = protocol,
                    wakeUpCall = wakeUpCall   // 传入警告语
                )
                showAddTaskDialog = false
            }
        )
    }

    // 2. 任务详情面板 (编辑)
    taskToEdit?.let {
        TaskDetailsSheet(task = it, viewModel = viewModel, onDismiss = { taskToEdit = null })
    }
}

// ================== 新增页面：立刻行动 (Do It Now) ==================
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DoItNowScreen(viewModel: MainViewModel, onTaskClick: (Task) -> Unit) {
    // 数据源
    val monitoringState by viewModel.currentMonitoringState.collectAsState()
    val (monitorTaskId, monitorEndTime) = monitoringState

    // 实时更新当前时间，用于计算倒计时
    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }

    // 每秒刷新一次 UI
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000L)
        }
    }

    // 判断当前是否处于监控模式
    val isMonitoring = monitorTaskId != -1

    if (isMonitoring) {
        // === 状态 C: 正在监控 / 已超时 ===
        MonitoringView(
            viewModel = viewModel,
            taskId = monitorTaskId,
            endTime = monitorEndTime,
            currentTime = currentTime,
            onTaskClick = onTaskClick
        )
    } else {
        // === 状态 A & B: 输入或生成结果 (保持之前的逻辑) ===
        DoItNowInputView(viewModel, onTaskClick)
    }
}

@Composable
fun MonitoringView(
    viewModel: MainViewModel,
    taskId: Int,
    endTime: Long,
    currentTime: Long,
    onTaskClick: (Task) -> Unit
) {
    // 获取正在监控的任务详情
    val taskFlow = remember(taskId) { viewModel.getTaskById(taskId) }
    val task by taskFlow.collectAsState(initial = null)

    val timeLeft = endTime - currentTime
    val isTimeUp = timeLeft <= 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (task == null) {
            CircularProgressIndicator() // 加载中
        } else {
            // 倒计时显示
            if (isTimeUp) {
                // 超时 UI
                Icon(Icons.Default.AlarmOn, null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
                Text("时间到了！", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.error)
                Text("任务“${task!!.title}”完成了吗？", style = MaterialTheme.typography.titleMedium)
            } else {
                // 进行中 UI
                Icon(Icons.Default.Timer, null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(16.dp))
                Text("专注中...", style = MaterialTheme.typography.headlineMedium)
                Text(formatTimeLeft(timeLeft), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text("正在进行: ${task!!.title}", style = MaterialTheme.typography.bodyLarge)
            }

            Spacer(modifier = Modifier.height(48.dp))

            // 操作按钮
            Button(
                onClick = {
                    // 1. 停止监控
                    viewModel.stopFocusSession()
                    // 2. 打开任务详情 (让用户去打勾完成，或者修改进度)
                    onTaskClick(task!!)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
            ) {
                Text(if (isTimeUp) "去确认进度" else "提前结束 / 完成")
            }
        }
    }
}

// 将原来 DoItNowScreen 的逻辑封装进这个函数
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DoItNowInputView(viewModel: MainViewModel, onTaskClick: (Task) -> Unit) {
    val isLoading by viewModel.isDoItNowLoading.collectAsState()
    val resultTask by viewModel.doItNowTask.collectAsState()
    val resultReason by viewModel.doItNowReason.collectAsState()

    // 本地状态
    var showTaskSheet by remember { mutableStateOf(false) }
    var manualSelectedTask by remember { mutableStateOf<Task?>(null) } // 如果不为空，则进入手动模式
    var userState by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableStateOf("") }
    val allUnfinished by viewModel.allUnfinishedTasks.collectAsState()
    var showCustomTimeDialog by remember { mutableStateOf(false) }
    val baseTimeOptions = listOf("15分钟", "30分钟", "45分钟", "1小时", "2小时", "自定义")
    val isAiResultMode = resultTask != null && manualSelectedTask == null
    val isManualMode = manualSelectedTask != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            // === 状态 A: 加载中 ===
            CircularProgressIndicator(modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(24.dp))
            Text("AI 正在分析你的状态与任务...", style = MaterialTheme.typography.bodyLarge)
        }
        else if (isAiResultMode) {
            // === 状态 B: 展示 AI 结果 ===
            AiResultView(
                task = resultTask!!,
                reason = resultReason,
                onReset = { viewModel.clearDoItNowState() },
                onStart = { viewModel.startFocusSession(resultTask!!, selectedDuration) },
                onDetail = { onTaskClick(resultTask!!) }
            )

        }else if (isManualMode) {
            // === 场景 B: 手动选择确认页 (P0 新增) ===
            Icon(Icons.Default.TouchApp, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.tertiary)
            Spacer(modifier = Modifier.height(16.dp))
            Text("已选择任务", style = MaterialTheme.typography.titleMedium, color = Color.Gray)
            Text(manualSelectedTask!!.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

            Spacer(modifier = Modifier.height(32.dp))

            // 复用时间选择组件
            TimeSelectionSection(
                options = baseTimeOptions,
                selected = selectedDuration,
                onSelect = {
                    if (it == "自定义") showCustomTimeDialog = true
                    else selectedDuration = it
                }
            )

            Spacer(modifier = Modifier.height(32.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { manualSelectedTask = null }, // 返回
                    modifier = Modifier.weight(1f)
                ) { Text("重选") }
                Spacer(modifier = Modifier.width(16.dp))
                Button(
                    onClick = { viewModel.startFocusSession(manualSelectedTask!!, selectedDuration) },
                    modifier = Modifier.weight(1f),
                    enabled = selectedDuration.isNotBlank()
                ) { Text("开始专注") }
            }
        }
        else {
            // === 场景 C: 初始输入页 (AI / 手动入口) ===
            Icon(Icons.Default.Bolt, null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text("立刻行动", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

            Spacer(modifier = Modifier.height(32.dp))

            // AI 路径：输入状态 + 时间
            OutlinedTextField(
                value = userState,
                onValueChange = { userState = it },
                label = { Text("当前状态 (给 AI 参考)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))

            TimeSelectionSection(
                options = baseTimeOptions,
                selected = selectedDuration,
                onSelect = {
                    if (it == "自定义") showCustomTimeDialog = true
                    else selectedDuration = it
                }
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { viewModel.generateDoItNow(userState, selectedDuration) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                enabled = userState.isNotBlank() && selectedDuration.isNotBlank()
            ) {
                Text("✨ AI 帮我选")
            }

            Spacer(modifier = Modifier.height(16.dp))

            // P0: 手动选择入口
            TextButton(
                onClick = { showTaskSheet = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🤔 我自己选任务 >")
            }
        }
    }
    // === 弹窗处理 ===
    if (showTaskSheet) {
        TaskListSheet(
            tasks = allUnfinished,
            onDismiss = { showTaskSheet = false },
            onTaskSelected = {
                manualSelectedTask = it
                showTaskSheet = false
                selectedDuration = "" // 重置时间，让用户重新选
            }
        )
    }

    if (showCustomTimeDialog) {
        CustomDurationDialog(
            onDismiss = { showCustomTimeDialog = false },
            onConfirm = {
                selectedDuration = it
                showCustomTimeDialog = false
            }
        )
    }
}

// 提取出来的时间选择组件，方便复用
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TimeSelectionSection(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column {
        Text("预计时长", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { label ->
                FilterChip(
                    selected = selected == label || (label == "自定义" && selected !in options.filter { it != "自定义" } && selected.isNotBlank()),
                    onClick = { onSelect(label) },
                    label = {
                        // 如果选了自定义且有值，显示具体值
                        if (label == "自定义" && selected !in options.filter { it != "自定义" } && selected.isNotBlank()) {
                            Text(selected)
                        } else {
                            Text(label)
                        }
                    },
                    leadingIcon = if (selected == label) { { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) } } else null
                )
            }
        }
    }
}

@Composable
fun AiResultView(task: Task, reason: String, onReset: () -> Unit, onStart: () -> Unit, onDetail: () -> Unit) {
    Icon(
        imageVector = Icons.Default.EmojiObjects,
        contentDescription = null,
        modifier = Modifier.size(64.dp),
        tint = MaterialTheme.colorScheme.primary
    )
    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = "AI 推荐你立刻做这件事",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(24.dp))

    // 1. 推荐理由气泡
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            Text("💡", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = reason,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    // 2. 任务卡片 (可点击查看详情)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDetail },
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            if (!task.description.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = task.description!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(40.dp))

    // 3. 操作按钮
    Row(modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { onReset }, // 清除结果，返回输入页
            modifier = Modifier.weight(1f)
        ) {
            Text("换一个")
        }
        Spacer(modifier = Modifier.width(16.dp))
        Button(
            onClick = {
                // 🔥 核心逻辑：点击开始，触发监控
                // 这里使用了用户之前选中的 selectedDuration
                onStart()
            },
            modifier = Modifier.weight(1f)
        ) {
            Text("开始行动")
        }
    }

    Icon(Icons.Default.EmojiObjects, null, Modifier.size(64.dp), MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(16.dp))
    Text("AI 推荐你立刻做这件事", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(24.dp))
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Row(Modifier.padding(16.dp)) {
            Text("💡", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(8.dp))
            Text(reason, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
    Spacer(Modifier.height(24.dp))
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDetail() },
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(task.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
    Spacer(Modifier.height(40.dp))
    Row(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("换一个") }
        Spacer(Modifier.width(16.dp))
        Button(onClick = onStart, modifier = Modifier.weight(1f)) { Text("开始行动") }
    }
}
// 辅助函数：格式化毫秒
fun formatTimeLeft(millis: Long): String {
    if (millis <= 0) return "00:00"
    val seconds = (millis / 1000) % 60
    val minutes = (millis / (1000 * 60)) % 60
    val hours = (millis / (1000 * 60 * 60))

    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

// === 页面 1: 今日任务 ===
@Composable
fun TodayScreen(
    viewModel: MainViewModel,
    onTaskClick: (Task) -> Unit
) {
    val tasks by viewModel.tasksDueToday.collectAsState()
    val allTasks by viewModel.allUnfinishedTasks.collectAsState()
    val taskMap = remember(allTasks) { allTasks.associateBy { it.id } }

    val aiTop5Tasks by viewModel.aiTop5Tasks.collectAsState()
    val isAnalyzing by viewModel.isAnalyzing.collectAsState()

    // 1. 添加背景容器，让玻璃效果显现
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFF3E5F5), Color(0xFFF5F6FA))
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            // AI 建议
            item {
                AiSuggestions(aiTop5Tasks, isAnalyzing) { viewModel.analyzeTasks() }
                Spacer(modifier = Modifier.height(24.dp))
            }

            item {
                Text(
                    "📅 今日待办",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            if (tasks.isEmpty()) {
                item {
                    Box(modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("今天没有紧急任务，享受生活吧！", color = Color.Gray)
                    }
                }
            } else {
                items(tasks, key = { it.id }) { task ->
                    val parentTitle = task.parentId?.let { taskMap[it]?.title }

                    // 2. 使用极简版 TaskItem
                    MinimalTaskItem(
                        task = task,
                        parentTaskTitle = parentTitle,
                        onTaskClick = { onTaskClick(task) },
                        onToggleComplete = { viewModel.toggleCompletion(task) }
                    )

                    // 3. 添加分割线
                    Divider(color = Color.LightGray.copy(alpha = 0.2f), thickness = 0.5.dp)
                }
            }
        }
    }
}

// === 页面 3: 所有任务 (保持不变) ===
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AllTasksScreen(viewModel: MainViewModel, onTaskClick: (Task) -> Unit, onShowStats: () -> Unit) {
    val allUnfinished by viewModel.allUnfinishedTasks.collectAsState()
    val completedTasks by viewModel.completedTasks.collectAsState()
    val anchorTask = remember(allUnfinished) {
        allUnfinished.find { it.protocol== TaskProtocol.ANCHOR && !it.isCompleted }
    }
    val groupedTasks = remember(allUnfinished) {
        val parents = allUnfinished.filter { it.parentId == null }
        val childrenMap = allUnfinished.filter { it.parentId != null }.groupBy { it.parentId }
        val scheduled = parents.filter { it.deadline != null }.sortedBy { it.deadline }
        val unscheduled = parents.filter { it.deadline == null }
        val scheduledWithChildren = scheduled.map { it to (childrenMap[it.id] ?: emptyList()) }
        val unscheduledWithChildren = unscheduled.map { it to (childrenMap[it.id] ?: emptyList()) }
        Triple(scheduledWithChildren, unscheduledWithChildren, childrenMap)
    }
    val (scheduledTasks, inboxTasks, _) = groupedTasks
    var completedExpanded by remember { mutableStateOf(false) }
    val dateStr = remember { SimpleDateFormat("MM月dd日 EEEE", Locale.getDefault()).format(Date()) }
    val energyRecords by viewModel.todayEnergyRecords.collectAsState()
    val currentEnergy by viewModel.currentEnergy.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { message ->
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp) // 调整下间距
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        RoundedCornerShape(12.dp)
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("当前能量状态", style = MaterialTheme.typography.labelMedium)

                    // 🔥 2. 修改这里：调用回调函数而不是直接调 navController
                    IconButton(onClick = onShowStats) {
                        Icon(
                            imageVector = Icons.Default.Insights,
                            contentDescription = "查看趋势",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                val energyRecords by viewModel.todayEnergyRecords.collectAsState()
                val lastTimestamp = remember(energyRecords) {
                    energyRecords.lastOrNull()?.timestamp ?: 0L
                }
                // 3. 使用 currentUIEnergy
                EnergySlider(
                    onLevelChanged = { viewModel.recordEnergy(it) },
                    lastRecordTimestamp = lastTimestamp
                )
            }
        }
        if (anchorTask != null) {
            item {
                Spacer(modifier = Modifier.height(16.dp)) // 顶部留白
                ADHDAnchorLauncher(
                    anchorTask = anchorTask,
                    onFinished = {
                        // 当用户看完警告并点击“接受挑战”后的逻辑
                        // 可以是震动提醒，或者标记该微任务已开始
                    }
                )
                Button(
                    onClick = {
                        // 1. 检查是否有悬浮窗权限
                        if (android.provider.Settings.canDrawOverlays(context)) {
                            val intent = Intent(context, AnchorFloatingService::class.java)
                            context.startService(intent)
                        } else {
                            // 2. 没权限则引导去设置页
                            val intent = Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                android.net.Uri.parse("package:${context.packageName}")
                            )
                            context.startActivity(intent)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Icon(Icons.Default.ElectricBolt, null)
                    Spacer(Modifier.width(8.dp))
                    Text("激活后台制动球")
                }
            }
        }
        // === 1. 标题区 (调整间距) ===
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // 🔥 修改重点：减少顶部留白 (48 -> 32)，让内容更靠上但又不顶头
                    .padding(top = 32.dp, bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "任务清单",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray.copy(alpha = 0.8f)
                )
            }
        }
        // === 2. 任务展示区 ===

        // A. 如果真的一个任务都没有 (包括排期和意向)
        if (scheduledTasks.isEmpty() && inboxTasks.isEmpty()) {
            item { EmptyStateView() }
        } else {
            // B. 排期任务版块 (承诺线)
            if (scheduledTasks.isNotEmpty()) {
                item { SectionHeader("排期任务", Icons.Default.Event) }
                item {
                    TaskPanel(
                        tasks = scheduledTasks,
                        viewModel = viewModel,
                        onTaskClick = onTaskClick
                    )
                }
            }

            // C. 意向池版块 (收件箱)
            if (inboxTasks.isNotEmpty()) {
                item { Spacer(modifier = Modifier.height(24.dp)) }
                item { SectionHeader("意向池", Icons.Default.Inventory2) }
                item {
                    TaskPanel(
                        tasks = inboxTasks,
                        viewModel = viewModel,
                        onTaskClick = onTaskClick
                    )
                }
            }
        }

        // === 3. 已完成任务 ===
        if (completedTasks.isNotEmpty()) {
            item { Spacer(modifier = Modifier.height(24.dp)) }

            item(key = "completed_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { completedExpanded = !completedExpanded }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if(completedExpanded) "收起已完成" else "已完成 (${completedTasks.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (completedExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (completedExpanded) {
                items(completedTasks, key = { "completed_${it.id}" }) { task ->
                    // 已完成任务使用 CompletedTaskItem (无烟花)
                    CompletedTaskItem(
                        task = task,
                        onClick = { onTaskClick(task) },
                        onToggle = { viewModel.toggleCompletion(task) }
                    )
                }
            }
        }
    }
}

@Composable
fun ADHDAnchorLauncher(
    anchorTask: Task,
    onFinished: () -> Unit
) {
    var timerState by remember { mutableStateOf(5) }
    var isRunning by remember { mutableStateOf(false) }
    var showWakeUpCall by remember { mutableStateOf(false) }

    // 核心逻辑：5秒阻断
    LaunchedEffect(isRunning) {
        if (isRunning) {
            while (timerState > 0) {
                delay(1000L)
                timerState--
            }
            showWakeUpCall = true // 触发警告/鼓励
        }
    }

    if (showWakeUpCall) {
        // 全屏警告模式：彻底切断手机联想
        FullScreenWakeUp(
            message = anchorTask.wakeUpCall ?: "现在就去做，别再做算法的奴隶！",
            onActionClicked = {
                showWakeUpCall = false
                isRunning = false
                onFinished() // 引导去完成拆解后的第一个微动作
            }
        )
    } else {
        // 初始状态面板
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!isRunning) {
                    Text("🚀 准备开启定投：${anchorTask.title}", fontWeight = FontWeight.Bold)
                    Button(onClick = { isRunning = true}) { Text("5-4-3-2-1 启动") }
                } else {
                    Text("专注！立刻脱离屏幕", color = MaterialTheme.colorScheme.error)
                    Text("$timerState", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun FullScreenWakeUp(
    message: String,
    onActionClicked: () -> Unit
) {
    // 全屏黑色背景，消除所有杂色干扰
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .clickable(enabled = false) { } // 禁止点击穿透
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = Color.Red,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "警报：引力脱离",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.LightGray,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )
            Spacer(modifier = Modifier.height(48.dp))
            Button(
                onClick = onActionClicked,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text("我已放下手机，开始动作", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.padding(start = 8.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun TaskPanel(
    tasks: List<Pair<Task, List<Task>>>,
    viewModel: MainViewModel,
    onTaskClick: (Task) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            tasks.forEachIndexed { index, (parent, children) ->
                MinimalTaskItem(
                    task = parent,
                    onTaskClick = { onTaskClick(parent) },
                    onToggleComplete = { viewModel.toggleCompletion(parent) }
                )
                children.forEach { child ->
                    Box(modifier = Modifier.padding(start = 28.dp)) {
                        MinimalTaskItem(
                            task = child,
                            onTaskClick = { onTaskClick(child) },
                            onToggleComplete = { viewModel.toggleCompletion(child) }
                        )
                    }
                }
                if (index < tasks.size - 1) {
                    Divider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Color(0xFFF5F5F5),
                        thickness = 1.dp
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyStateView() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier.padding(48.dp).fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.DoneAll, null, tint = Color.Green.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(16.dp))
                Text("暂无待办，去收集些灵感吧", color = Color.Gray)
            }
        }
    }
}
// === 组件：AI 建议卡片 ===
@Composable
private fun AiSuggestions(
    tasks: List<Task>,
    isAnalyzing: Boolean,
    onAnalyzeClick: () -> Unit
) {
    // 1. 使用 GlassCard 替换 Card
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp) // 增加高度，使其更显眼
    ) {
        // 标题栏
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "今日 AI 简报",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.weight(1f))
            if (!isAnalyzing && tasks.isNotEmpty()) {
                // 小标签提示
                AssistChip(
                    onClick = {},
                    label = { Text("已更新", style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.height(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        AnimatedContent(targetState = isAnalyzing, label = "AiContent") { analyzing ->
            if (analyzing) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                if (tasks.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = onAnalyzeClick,
                            modifier = Modifier.fillMaxWidth(0.8f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("生成 Top 5 建议")
                        }
                    }
                } else {
                    // 内容列表 (最多展示 3 条)
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        tasks.take(3).forEachIndexed { index, task ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // 序号
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                            androidx.compose.foundation.shape.CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${index + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                // 任务标题
                                Text(
                                    task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (tasks.size > 3) {
                            Text(
                                "查看全部 ${tasks.size} 条建议...",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Gray,
                                modifier = Modifier.padding(top = 4.dp, start = 36.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MinimalTaskItem(
    task: Task,
    onTaskClick: () -> Unit,
    onToggleComplete: () -> Unit,
    parentTaskTitle: String? = null
) {
    val sdf = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    // 1. 引入协程作用域，用于执行延时操作
    val scope = rememberCoroutineScope()

    // 2. 创建本地状态，初始值与 task 保持一致
    // 使用 remember(task.id) 确保复用时状态重置
    var localCompleted by remember(task.id) { mutableStateOf(task.isCompleted) }

    // 逻辑：如果本地已完成 或 实际数据已完成，都视为完成
    // 这样在延迟期间，UI 会保持勾选状态
    val isCheckedDisplay = localCompleted || task.isCompleted

    // 判断超期 (基于实际数据)
    // 只有在：未完成、有截止日期、且截止日期小于当前时间，才判定为超期
    val isOverdue = !task.isCompleted && (task.deadline?.let { it < System.currentTimeMillis() } == true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onTaskClick() }
            .padding(vertical = 4.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 3. 修改 Checkbox 的回调逻辑
        FireworksCheckbox(
            checked = isCheckedDisplay,
            onCheckedChange = {
                // A. 立即更新本地视觉状态 -> 触发烟花
                val newStatus = !localCompleted
                localCompleted = newStatus

                // B. 处理数据提交
                if (newStatus) {
                    // 如果是“勾选完成”，延迟 800ms 再提交数据，让烟花飞一会儿
                    scope.launch {
                        kotlinx.coroutines.delay(800)
                        onToggleComplete()
                    }
                } else {
                    // 如果是“取消勾选”，立即提交，不需要等待
                    onToggleComplete()
                }
            },
            modifier = Modifier.padding(end = 12.dp)
        )

        // ... 下面的代码保持不变 ...
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                // 这里的样式也跟随本地状态变化，体验更丝滑
                textDecoration = if (isCheckedDisplay) TextDecoration.LineThrough else null,
                color = if (isCheckedDisplay) Color.Gray else Color.Black
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isOverdue && !isCheckedDisplay) { // 勾选后就不显示超期了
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
                // 如果是今天，只显示时间；如果不是今天，显示月日+时间
                text = if (isToday) timeFormat.format(Date(task.deadline)) else dateFormat.format(Date(task.deadline)),
                style = MaterialTheme.typography.bodyMedium,
                color = if (isOverdue) MaterialTheme.colorScheme.error else Color.Gray,
                fontWeight = if (isOverdue) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

// === 详情面板 ===
// ui/MainScreen.kt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailsSheet(task: Task, viewModel: MainViewModel, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()

    // ✅ 修复 1: 获取 Context
    val context = LocalContext.current

    val currentTaskState by viewModel.getTaskById(task.id).collectAsState(initial = task)
    val currentTask = currentTaskState ?: return

    var title by remember(currentTask.id) { mutableStateOf(currentTask.title) }
    var description by remember(currentTask.id) { mutableStateOf(currentTask.description ?: "") }
    var deadline by remember(currentTask.id) { mutableStateOf<Long?>(currentTask.deadline) }
    val displayFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val displayText = deadline?.let { displayFormat.format(it) } ?: "点击排程"
    fun saveAndDismiss() {
        viewModel.updateTask(currentTask.copy(title = title, description = description, deadline = deadline))
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = ::saveAndDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF5F5F5) // 浅灰背景
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .imePadding()
        ) {
            // 标题、描述、时间卡片
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // 标题输入
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        placeholder = { Text("输入标题", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.LightGray) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )

                    // 描述输入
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

                    // 日期按钮
                    AssistChip(
                        onClick = { showDateTimePicker(context, deadline ?: System.currentTimeMillis()) { deadline = it } },
                        label = { Text(displayText) },
                        leadingIcon = { Icon(Icons.Default.DateRange, null) },
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 子任务卡片
            if (currentTask.parentId == null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("子任务", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(8.dp))

                        // ✅ 修复 2: 调用新版子任务列表
                        SubTaskList(task = currentTask, viewModel = viewModel)
                    }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // 底部按钮栏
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

// === ✅ 重构后的 SubTaskList (仿 Google Tasks) ===
// ui/MainScreen.kt

// === SubTaskList ===
@Composable
fun SubTaskList(task: Task, viewModel: MainViewModel) {
    // 数据源保持不变
    val allUnfinishedTasks by viewModel.allUnfinishedTasks.collectAsState()

    val subTasks = remember(allUnfinishedTasks, task.id) {
        allUnfinishedTasks.filter { it.parentId == task.id }
    }

    var newSubTaskTitle by remember { mutableStateOf("") }
    // 1. 引入协程作用域
    val scope = rememberCoroutineScope()

    Column {
        // 1. 子任务列表
        subTasks.forEach { subTask ->
            // 2. 本地状态：用于控制 UI 上的勾选和划线，实现即时反馈
            var localCompleted by remember(subTask.id) { mutableStateOf(subTask.isCompleted) }
            val isCheckedDisplay = localCompleted || subTask.isCompleted

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                // 3. 使用烟花 Checkbox 替换原来的 Icon
                FireworksCheckbox(
                    checked = isCheckedDisplay,
                    onCheckedChange = {
                        val newStatus = !localCompleted
                        localCompleted = newStatus // 立即更新 UI

                        if (newStatus) {
                            // 如果是勾选完成，延迟 800ms 再提交给数据库
                            // 这样烟花动画可以播完，任务再消失
                            scope.launch {
                                kotlinx.coroutines.delay(800)
                                viewModel.toggleCompletion(subTask)
                            }
                        } else {
                            // 如果是取消勾选，立即执行
                            viewModel.toggleCompletion(subTask)
                        }
                    },
                    modifier = Modifier.padding(end = 12.dp) // 增加一点右边距
                )

                // 4. 文本样式跟随本地状态变化
                Text(
                    text = subTask.title,
                    modifier = Modifier.weight(1f),
                    // 如果本地状态是已完成，就显示灰色+删除线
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

        // 2. 添加子任务输入框 (保持不变)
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
                        viewModel.addTask(newSubTaskTitle, null, task.deadline?:System.currentTimeMillis(), task.id)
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

// === 弹窗与工具 ===
@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    // 回调签名完全匹配你的调用处：(标题, 截止时间, 协议, 唤醒词)
    onConfirm: (String, Long?, TaskProtocol, String?) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf<Long?>(null) }

    // 核心状态：直接选择协议
    var selectedProtocol by remember { mutableStateOf(TaskProtocol.DUTY) }
    var wakeUpCall by remember { mutableStateOf("") }
    val context = LocalContext.current
    val displayFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val displayText = deadline?.let { displayFormat.format(it) } ?: "点击排程"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设定新协议", fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // 1. 任务标题
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("动作标题") },
                    placeholder = { Text("例如：打开笔记本电脑") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 2. 协议选择（取代分类）
                Text("执行协议", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                Spacer(modifier = Modifier.height(8.dp))

                // 使用 FlowRow 自动换行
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

                // 3. 动态配置项
                AnimatedVisibility (visible = selectedProtocol == TaskProtocol.ANCHOR) {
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
                    // 只有“责任”类协议强制建议排期
                    AssistChip(
                        onClick = {
                            showDateTimePicker(context, deadline ?: System.currentTimeMillis()) { deadline = it }
                        },
                        label = { Text(deadline?.let {
                            "截止: ${displayFormat.format(Date(it))}"
                        } ?: "添加排期 (进入意向池)") },
                        leadingIcon = { Icon(Icons.Default.DateRange, null, Modifier.size(AssistChipDefaults.IconSize)) },
                        trailingIcon = if (deadline != null) { { Icon(Icons.Default.Close, null, Modifier.size(AssistChipDefaults.IconSize).clickable { deadline = null }) } } else null
                    )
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
                            if(selectedProtocol == TaskProtocol.ANCHOR) wakeUpCall else null
                        )
                    }
                },
                // 如果是锚点但没写唤醒词，可以给个默认
                enabled = title.isNotBlank()
            ) { Text("启动") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

fun showDateTimePicker(context: Context, initialTime: Long, onTimeSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = initialTime }

    // 1. 弹出日期选择器
    DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            // 用户选好日期后，更新 Calendar
            calendar.set(Calendar.YEAR, year)
            calendar.set(Calendar.MONTH, month)
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth)

            // 2. 紧接着弹出时间选择器
            TimePickerDialog(
                context,
                { _, hourOfDay, minute ->
                    // 用户选好时间后，更新 Calendar
                    calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                    calendar.set(Calendar.MINUTE, minute)
                    calendar.set(Calendar.SECOND, 0) // 秒数归零

                    // 回调最终的时间戳
                    onTimeSelected(calendar.timeInMillis)
                },
                calendar.get(Calendar.HOUR_OF_DAY),
                calendar.get(Calendar.MINUTE),
                true // 使用 24 小时制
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
                Box(modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp), contentAlignment = Alignment.Center) {
                    Text("暂时没有待办任务", color = Color.Gray)
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxHeight(0.7f)) { // 限制高度
                    items(tasks) { task ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onTaskSelected(task) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = false, onClick = null) // 仅作视觉指示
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

// ui/MainScreen.kt (新增)

@Composable
fun CustomDurationDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit // 返回格式化的字符串，如 "42分钟"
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
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (minutes.isNotBlank()) onConfirm("${minutes}分钟")
                }
            ) { Text("确定") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
@Composable
fun CompletedTaskItem(
    task: Task,
    onClick: () -> Unit,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 12.dp)
            .alpha(0.6f), // 🔥 关键：整体半透明，降低视觉干扰
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 静态图标，无动画
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = "Completed",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(24.dp)
                .clickable { onToggle() } // 点击复活
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyMedium,
            textDecoration = TextDecoration.LineThrough, // 删除线
            color = Color.Gray,
            modifier = Modifier.weight(1f)
        )
    }
}