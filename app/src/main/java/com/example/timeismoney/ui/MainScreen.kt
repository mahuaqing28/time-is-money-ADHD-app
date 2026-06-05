package com.example.timeismoney.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.timeismoney.data.Task
import com.example.timeismoney.reminder.canScheduleExactTaskAlarms
import com.example.timeismoney.reminder.openExactAlarmSettings
import com.example.timeismoney.ui.viewmodel.ActionViewModel
import com.example.timeismoney.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    actionViewModel: ActionViewModel,
    onNavigateToStats: () -> Unit,
    initialOpenTaskId: Int? = null
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val allTasks by viewModel.allUnfinishedTasks.collectAsState()
    val hasReminderTasks = remember(allTasks) {
        // TODO: Update this to check Schedule database for reminderEnabled == true
        false
    }
    var hasExactAlarmAccess by remember { mutableStateOf(canScheduleExactTaskAlarms(context)) }
    var pendingOpenTaskId by remember(initialOpenTaskId) { mutableStateOf(initialOpenTaskId) }

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddScheduleDialog by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<Task?>(null) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasExactAlarmAccess = canScheduleExactTaskAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == 1) {
            actionViewModel.refreshLatestDigest()
            actionViewModel.runAutoProcess()
        }
    }

    LaunchedEffect(pendingOpenTaskId, allTasks) {
        val targetId = pendingOpenTaskId ?: return@LaunchedEffect
        val matchedTask = allTasks.firstOrNull { it.id == targetId } ?: return@LaunchedEffect
        coroutineScope.launch {
            pagerState.animateScrollToPage(2)
        }
        taskToEdit = matchedTask
        pendingOpenTaskId = null
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = pagerState.currentPage == 0,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(0) } },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = null) },
                    label = { Text("今日") }
                )
                NavigationBarItem(
                    selected = pagerState.currentPage == 1,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(1) } },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    label = { Text("缓冲区") }
                )
                NavigationBarItem(
                    selected = pagerState.currentPage == 2,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(2) } },
                    icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                    label = { Text("任务库") }
                )
            }
        },
        floatingActionButton = {
            if (pagerState.currentPage == 0) {
                FloatingActionButton(onClick = { showAddScheduleDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Schedule")
                }
            } else if (pagerState.currentPage == 2) {
                FloatingActionButton(onClick = { showAddTaskDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (hasReminderTasks && !hasExactAlarmAccess) {
                ExactAlarmWarningCard(
                    onOpenSettings = { openExactAlarmSettings(context) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { it }
            ) { page ->
                when (page) {
                    0 -> TodayScreen(
                        viewModel = viewModel,
                        onTaskClick = { taskToEdit = it }
                    )
                    1 -> ActionScreen(
                        viewModel = actionViewModel,
                        onNavigateToDetail = { _ -> }
                    )
                    2 -> AllTasksScreen(
                        viewModel = viewModel,
                        onTaskClick = { taskToEdit = it },
                        onShowStats = onNavigateToStats
                    )
                }
            }
        }
    }

    if (showAddTaskDialog) {
        AddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, description, deadline ->
                viewModel.addTask(
                    title = title,
                    description = description,
                    deadline = deadline
                )
                showAddTaskDialog = false
            }
        )
    }

    if (showAddScheduleDialog) {
        AddScheduleDialog(
            viewModel = viewModel,
            onDismiss = { showAddScheduleDialog = false }
        )
    }

    taskToEdit?.let {
        TaskDetailsSheet(
            task = it,
            viewModel = viewModel,
            onDismiss = { taskToEdit = null }
        )
    }
}

@Composable
private fun ExactAlarmWarningCard(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF4E5))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = Color(0xFFB45309)
            )
            Text(
                text = "提醒需要开启系统的精确闹钟权限",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "如果系统还没给精确闹钟权限，到期前提醒可能会延后或直接不触发。建议开启后再依赖 DDL 提醒。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.height(40.dp)
            ) {
                Text("去开启")
            }
        }
    }
}
