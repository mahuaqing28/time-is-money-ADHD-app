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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.example.timeismoney.spica.SpicaBridgeSettingsStore
import com.example.timeismoney.spica.SpicaPublicStatusStore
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
    val publicStatusStore = remember(context) { SpicaPublicStatusStore(context) }
    var spicaSettings by remember { mutableStateOf(settingsStore.read()) }
    var publicStatus by remember { mutableStateOf(publicStatusStore.read()) }
    var bridgeUrl by remember(spicaSettings.bridgeUrl) { mutableStateOf(spicaSettings.bridgeUrl) }
    var bridgeToken by remember(spicaSettings.token) { mutableStateOf(spicaSettings.token) }
    var spicaSyncEnabled by remember(spicaSettings.syncEnabled) {
        mutableStateOf(spicaSettings.syncEnabled)
    }
    var tagline by remember(publicStatus.tagline) { mutableStateOf(publicStatus.tagline) }
    var funnyStatus by remember(publicStatus.funnyStatus) { mutableStateOf(publicStatus.funnyStatus) }
    var todayBgm by remember(publicStatus.todayBgm) { mutableStateOf(publicStatus.todayBgm) }
    var isSpicaSyncing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.uiEvent.collect { message ->
            android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(Color(0xFFF4F8FF), Color(0xFFF9FBF7))
                )
            )
    ) {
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
                tagline = tagline,
                funnyStatus = funnyStatus,
                todayBgm = todayBgm,
                onBridgeUrlChange = { bridgeUrl = it },
                onTokenChange = { bridgeToken = it },
                onSyncEnabledChange = { spicaSyncEnabled = it },
                onTaglineChange = { tagline = it },
                onFunnyStatusChange = { funnyStatus = it },
                onTodayBgmChange = { todayBgm = it },
                onSave = {
                    settingsStore.save(bridgeUrl, bridgeToken, spicaSyncEnabled)
                    publicStatusStore.save(tagline, funnyStatus, todayBgm)
                    spicaSettings = settingsStore.read()
                    publicStatus = publicStatusStore.read()
                    scheduleSpicaPeriodicSync(context)
                    if (spicaSyncEnabled) {
                        requestSpicaScheduleSync(context, reason = "settings_saved")
                    }
                    android.widget.Toast.makeText(context, "Spica 设置已保存", android.widget.Toast.LENGTH_SHORT).show()
                },
                onSyncNow = {
                    settingsStore.save(bridgeUrl, bridgeToken, spicaSyncEnabled)
                    publicStatusStore.save(tagline, funnyStatus, todayBgm)
                    spicaSettings = settingsStore.read()
                    publicStatus = publicStatusStore.read()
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
}

@Composable
private fun SpicaSyncSettingsCard(
    bridgeUrl: String,
    token: String,
    syncEnabled: Boolean,
    lastSyncAt: Long,
    lastSyncMessage: String,
    isSyncing: Boolean,
    tagline: String,
    funnyStatus: String,
    todayBgm: String,
    onBridgeUrlChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onSyncEnabledChange: (Boolean) -> Unit,
    onTaglineChange: (String) -> Unit,
    onFunnyStatusChange: (String) -> Unit,
    onTodayBgmChange: (String) -> Unit,
    onSave: () -> Unit,
    onSyncNow: () -> Unit
) {
    val isConfigured = bridgeUrl.isNotBlank() && token.isNotBlank()
    var settingsExpanded by remember { mutableStateOf(false) }

    val timeText = remember(lastSyncAt) {
        if (lastSyncAt <= 0L) null
        else SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(lastSyncAt))
    }

    // 卡片外层：深绿渐变背景
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    colors = listOf(Color(0xFF0F766E), Color(0xFF065F46))
                ),
                shape = RoundedCornerShape(24.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // 首行：图标 + 状态信息 + 操作按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 状态指示圆
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = Color.White.copy(alpha = 0.15f),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = if (isConfigured) Icons.Default.CheckCircle else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (isConfigured) Color(0xFFBBF7D0) else Color(0xFFFDE68A),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 状态文字
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Spica 云端同步",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = when {
                            !isConfigured -> "未配置 · 点击设置"
                            isSyncing    -> "同步中..."
                            timeText != null -> "上次: $timeText"
                            else         -> lastSyncMessage.ifBlank { "未同步" }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }

                // 同步开关
                Switch(
                    checked = syncEnabled,
                    onCheckedChange = onSyncEnabledChange,
                    colors = androidx.compose.material3.SwitchDefaults.colors(
                        checkedTrackColor = Color(0xFF34D399),
                        checkedThumbColor = Color.White,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.25f),
                        uncheckedThumbColor = Color.White.copy(alpha = 0.7f)
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 操作行：立即同步 + 设置按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 立即同步按钮（主要操作）
                Button(
                    onClick = onSyncNow,
                    enabled = isConfigured && !isSyncing,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0F766E),
                        disabledContainerColor = Color.White.copy(alpha = 0.3f),
                        disabledContentColor = Color.White.copy(alpha = 0.6f)
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSyncing) "同步中" else "立即同步",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // 设置按钮（展开/收起配置）
                IconButton(
                    onClick = { settingsExpanded = !settingsExpanded },
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            color = Color.White.copy(alpha = if (settingsExpanded) 0.25f else 0.12f),
                            shape = RoundedCornerShape(14.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = if (settingsExpanded) "收起设置" else "展开设置",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 可展开的配置区域
            AnimatedVisibility(
                visible = settingsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 分隔线
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.2f))
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "连接设置",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = bridgeUrl,
                        onValueChange = onBridgeUrlChange,
                        label = { Text("Bridge URL", color = Color.White.copy(alpha = 0.7f)) },
                        placeholder = { Text("https://spica.example.com", color = Color.White.copy(alpha = 0.4f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White.copy(alpha = 0.8f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedContainerColor = Color.White.copy(alpha = 0.12f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )

                    OutlinedTextField(
                        value = token,
                        onValueChange = onTokenChange,
                        label = { Text("同步 Token", color = Color.White.copy(alpha = 0.7f)) },
                        singleLine = true,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White.copy(alpha = 0.8f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedContainerColor = Color.White.copy(alpha = 0.12f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )

                    // 分隔线
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.2f))
                    )

                    Text(
                        text = "公开状态",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.SemiBold
                    )

                    OutlinedTextField(
                        value = tagline,
                        onValueChange = { if (it.length <= 120) onTaglineChange(it) },
                        label = { Text("今日标语", color = Color.White.copy(alpha = 0.7f)) },
                        placeholder = { Text("把今天排成能真实发生的形状。", color = Color.White.copy(alpha = 0.35f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White.copy(alpha = 0.8f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedContainerColor = Color.White.copy(alpha = 0.12f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )

                    OutlinedTextField(
                        value = funnyStatus,
                        onValueChange = { if (it.length <= 120) onFunnyStatusChange(it) },
                        label = { Text("系统状态语", color = Color.White.copy(alpha = 0.7f)) },
                        placeholder = { Text("今日系统在线，准备按计划推进。", color = Color.White.copy(alpha = 0.35f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White.copy(alpha = 0.8f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedContainerColor = Color.White.copy(alpha = 0.12f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )

                    OutlinedTextField(
                        value = todayBgm,
                        onValueChange = { if (it.length <= 120) onTodayBgmChange(it) },
                        label = { Text("今日 BGM", color = Color.White.copy(alpha = 0.7f)) },
                        placeholder = { Text("Night Drive - 2049 Radio", color = Color.White.copy(alpha = 0.35f)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White.copy(alpha = 0.8f),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.35f),
                            focusedContainerColor = Color.White.copy(alpha = 0.12f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = Color.White
                        )
                    )

                    Button(
                        onClick = {
                            onSave()
                            settingsExpanded = false
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF34D399),
                            contentColor = Color(0xFF064E3B)
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)
                    ) {
                        Text("保存设置", fontWeight = FontWeight.Bold)
                    }
                }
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
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(48.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFF0FDF4),
                    modifier = Modifier.size(72.dp)
                ) {
                    Icon(
                        Icons.Default.DoneAll,
                        null,
                        tint = Color(0xFF22C55E),
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text("全部完成了！", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF111827))
                Spacer(modifier = Modifier.height(4.dp))
                Text("暂无待办，去收集一点灵感吧", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF6B7280))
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
