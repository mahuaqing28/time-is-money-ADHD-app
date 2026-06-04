package com.example.timeismoney.ui

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.TaskProtocol
import com.example.timeismoney.service.AnchorFloatingService
import com.example.timeismoney.spica.SpicaBridgeSettingsStore
import com.example.timeismoney.spica.requestSpicaScheduleSync
import com.example.timeismoney.spica.scheduleSpicaPeriodicSync
import com.example.timeismoney.spica.syncSpicaScheduleSnapshot
import com.example.timeismoney.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AllTasksScreen(
    viewModel: MainViewModel,
    onTaskClick: (Task) -> Unit,
    onShowStats: () -> Unit
) {
    val allUnfinished by viewModel.allUnfinishedTasks.collectAsState()
    val completedTasks by viewModel.completedTasks.collectAsState()
    val anchorTask = remember(allUnfinished) {
        allUnfinished.find { it.protocol == TaskProtocol.ANCHOR && !it.isCompleted }
    }
    val groupedTasks = remember(allUnfinished) {
        val parents = allUnfinished.filter { it.parentId == null }
        val childrenMap = allUnfinished.filter { it.parentId != null }
            .sortedWith(compareByDescending<Task> { it.priority }.thenBy { it.createdAt })
            .groupBy { it.parentId }
        val scheduled = parents.filter { it.deadline != null }.sortedBy { it.deadline }
        val unscheduled = parents.filter { it.deadline == null }
        val scheduledWithChildren = scheduled.map { it to (childrenMap[it.id] ?: emptyList()) }
        val unscheduledWithChildren = unscheduled.map { it to (childrenMap[it.id] ?: emptyList()) }
        Triple(scheduledWithChildren, unscheduledWithChildren, childrenMap)
    }
    val (scheduledTasks, inboxTasks, _) = groupedTasks
    var completedExpanded by remember { mutableStateOf(false) }
    var expandedTaskIds by remember(allUnfinished) { mutableStateOf(setOf<Int>()) }
    val dateStr = remember { SimpleDateFormat("MM月dd日 EEEE", Locale.getDefault()).format(Date()) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val settingsStore = remember(context) { SpicaBridgeSettingsStore(context) }
    var spicaSettings by remember { mutableStateOf(settingsStore.read()) }
    var bridgeUrl by remember(spicaSettings.bridgeUrl) { mutableStateOf(spicaSettings.bridgeUrl) }
    var bridgeToken by remember(spicaSettings.token) { mutableStateOf(spicaSettings.token) }
    var spicaSyncEnabled by remember(spicaSettings.syncEnabled) {
        mutableStateOf(spicaSettings.syncEnabled)
    }
    var isSpicaSyncing by remember { mutableStateOf(false) }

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
            Spacer(modifier = Modifier.height(16.dp))
            SpicaSyncSettingsCard(
                bridgeUrl = bridgeUrl,
                token = bridgeToken,
                syncEnabled = spicaSyncEnabled,
                lastSyncAt = spicaSettings.lastSyncAt,
                lastSyncMessage = spicaSettings.lastSyncMessage,
                isSyncing = isSpicaSyncing,
                onBridgeUrlChange = { bridgeUrl = it },
                onTokenChange = { bridgeToken = it },
                onSyncEnabledChange = { spicaSyncEnabled = it },
                onSave = {
                    settingsStore.save(bridgeUrl, bridgeToken, spicaSyncEnabled)
                    spicaSettings = settingsStore.read()
                    scheduleSpicaPeriodicSync(context)
                    if (spicaSyncEnabled) {
                        requestSpicaScheduleSync(context, reason = "settings_saved")
                    }
                    android.widget.Toast.makeText(context, "Spica 设置已保存", android.widget.Toast.LENGTH_SHORT).show()
                },
                onSyncNow = {
                    settingsStore.save(bridgeUrl, bridgeToken, spicaSyncEnabled)
                    spicaSettings = settingsStore.read()
                    isSpicaSyncing = true
                    coroutineScope.launch {
                        val result = syncSpicaScheduleSnapshot(context)
                        spicaSettings = settingsStore.read()
                        isSpicaSyncing = false
                        android.widget.Toast.makeText(context, result.message, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }

        if (anchorTask != null) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                ADHDAnchorLauncher(
                    anchorTask = anchorTask,
                    onFinished = {}
                )
                Button(
                    onClick = {
                        if (android.provider.Settings.canDrawOverlays(context)) {
                            val intent = Intent(context, AnchorFloatingService::class.java)
                            context.startService(intent)
                        } else {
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
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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

        if (scheduledTasks.isEmpty() && inboxTasks.isEmpty()) {
            item { EmptyStateView() }
        } else {
            if (scheduledTasks.isNotEmpty()) {
                item { SectionHeader("排期任务", Icons.Default.Event) }
                items(
                    items = scheduledTasks,
                    key = { (parent, _) -> "scheduled_${parent.id}" }
                ) { (parent, children) ->
                    TaskCardItem(
                        parent = parent,
                        children = children,
                        isExpanded = parent.id in expandedTaskIds,
                        onToggleExpand = {
                            expandedTaskIds = if (parent.id in expandedTaskIds) {
                                expandedTaskIds - parent.id
                            } else {
                                expandedTaskIds + parent.id
                            }
                        },
                        viewModel = viewModel,
                        onTaskClick = onTaskClick
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (inboxTasks.isNotEmpty()) {
                item { Spacer(modifier = Modifier.height(24.dp)) }
                item { SectionHeader("意向池", Icons.Default.Inventory2) }
                items(
                    items = inboxTasks,
                    key = { (parent, _) -> "inbox_${parent.id}" }
                ) { (parent, children) ->
                    TaskCardItem(
                        parent = parent,
                        children = children,
                        isExpanded = parent.id in expandedTaskIds,
                        onToggleExpand = {
                            expandedTaskIds = if (parent.id in expandedTaskIds) {
                                expandedTaskIds - parent.id
                            } else {
                                expandedTaskIds + parent.id
                            }
                        },
                        viewModel = viewModel,
                        onTaskClick = onTaskClick
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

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
                        text = if (completedExpanded) "收起已完成" else "已完成(${completedTasks.size})",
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
private fun SpicaSyncSettingsCard(
    bridgeUrl: String,
    token: String,
    syncEnabled: Boolean,
    lastSyncAt: Long,
    lastSyncMessage: String,
    isSyncing: Boolean,
    onBridgeUrlChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onSyncEnabledChange: (Boolean) -> Unit,
    onSave: () -> Unit,
    onSyncNow: () -> Unit
) {
    val timeText = remember(lastSyncAt) {
        if (lastSyncAt <= 0L) {
            "尚未成功同步"
        } else {
            SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(lastSyncAt))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.96f)),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Spica 云端同步",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$lastSyncMessage · $timeText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = syncEnabled,
                    onCheckedChange = onSyncEnabledChange
                )
            }

            OutlinedTextField(
                value = bridgeUrl,
                onValueChange = onBridgeUrlChange,
                label = { Text("Bridge URL") },
                placeholder = { Text("https://spica.example.com") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = token,
                onValueChange = onTokenChange,
                label = { Text("同步 token") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("保存")
                }
                Button(
                    onClick = onSyncNow,
                    enabled = !isSyncing,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isSyncing) "同步中" else "立即同步")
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

    LaunchedEffect(isRunning) {
        if (isRunning) {
            while (timerState > 0) {
                delay(1000L)
                timerState--
            }
            showWakeUpCall = true
        }
    }

    if (showWakeUpCall) {
        FullScreenWakeUp(
            message = anchorTask.wakeUpCall ?: "现在就去做，别再被屏幕拖住了。",
            onActionClicked = {
                showWakeUpCall = false
                isRunning = false
                onFinished()
            }
        )
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (!isRunning) {
                    Text("准备开启锚点：${anchorTask.title}", fontWeight = FontWeight.Bold)
                    Button(onClick = { isRunning = true }) { Text("5-4-3-2-1 启动") }
                } else {
                    Text("专注，立刻脱离屏幕", color = MaterialTheme.colorScheme.error)
                    Text(
                        "$timerState",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Black
                    )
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.95f))
            .clickable(enabled = false) { }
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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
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
fun TaskCardItem(
    parent: Task,
    children: List<Task>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    viewModel: MainViewModel,
    onTaskClick: (Task) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            val hasChildren = children.isNotEmpty()

            MinimalTaskItem(
                task = parent,
                onTaskClick = { onTaskClick(parent) },
                onToggleComplete = { viewModel.toggleCompletion(parent) },
                trailingContent = if (hasChildren) {
                    {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { onToggleExpand() }
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${children.size} 个子任务",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = if (isExpanded) {
                                    Icons.Default.KeyboardArrowUp
                                } else {
                                    Icons.Default.KeyboardArrowDown
                                },
                                contentDescription = if (isExpanded) "收起子任务" else "展开子任务",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    null
                }
            )

            AnimatedVisibility(
                visible = hasChildren && isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 28.dp, end = 12.dp, bottom = 8.dp)
                ) {
                    children.forEachIndexed { childIndex, child ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .padding(start = 6.dp)
                        ) {
                            MinimalTaskItem(
                                task = child,
                                onTaskClick = { onTaskClick(child) },
                                onToggleComplete = { viewModel.toggleCompletion(child) }
                            )
                        }
                        if (childIndex < children.lastIndex) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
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
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(48.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Default.DoneAll,
                    null,
                    tint = Color.Green.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text("暂无待办，去收集一点灵感吧", color = Color.Gray)
            }
        }
    }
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
            .alpha(0.6f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = "Completed",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(24.dp)
                .clickable { onToggle() }
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = task.title,
            style = MaterialTheme.typography.bodyMedium,
            textDecoration = TextDecoration.LineThrough,
            color = Color.Gray,
            modifier = Modifier.weight(1f)
        )
    }
}
