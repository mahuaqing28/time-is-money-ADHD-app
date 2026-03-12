package com.example.timeismoney.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.timeismoney.ui.viewmodel.MainViewModel
import com.example.timeismoney.ui.components.EnergyComparisonChart // 确保路径正确
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnergyStatsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    // 明确解构数据
    val comparisonData by viewModel.comparisonData.collectAsState()
    val todayRecords = comparisonData.first
    val lastWeek = comparisonData.second
    // 弹窗状态
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf("") }

    // 监听选中状态的变化
    val selectedRecord = viewModel.selectedRecordForNote
    // 进入页面时加载数据
    LaunchedEffect(Unit) {
        viewModel.loadComparisonData()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar( // 建议用居中的，更好看
                title = { Text("能量节律分析") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "今日 vs 上周同日",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 🔥 核心：双曲线对比图
            Box(modifier = Modifier.height(250.dp)) {
                EnergyComparisonChart(
                    today = todayRecords,
                    lastWeek = lastWeek,
                    onPointClick = { record ->
                        viewModel.selectRecord(record)
                        editingNote = record.note ?: ""
                        showNoteDialog = true
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // ADHD 洞察卡片
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Text(
                    text = "💡 洞察：你通常在 14:00 左右能量骤降，建议此时安排“甜点任务”或强制休息。",
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Text("今日明细 (点击可添加备注)", style = MaterialTheme.typography.labelMedium)
            LazyColumn (modifier = Modifier.weight(1f)){
                items(todayRecords) { record ->
                    ListItem(
                        headlineContent = { Text("${record.level} 级：${record.note ?: "无备注"}") },
                        supportingContent = { Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(
                            Date(record.timestamp)
                        )) },
                        trailingContent = { Icon(Icons.Default.Edit, null, Modifier.size(16.dp)) },
                        modifier = Modifier.clickable {
                            viewModel.selectRecord(record)
                            editingNote = record.note ?: ""
                            showNoteDialog = true
                        }
                    )
                }
            }
        }
        // 在 EnergyStatsScreen 底部添加弹窗逻辑
        if (showNoteDialog && selectedRecord != null) {
            AlertDialog(
                onDismissRequest = {
                    showNoteDialog = false
                    viewModel.selectRecord(null) // 记得重置选中状态
                },
                title = { Text("补充能量备注") },
                text = {
                    OutlinedTextField(
                        value = editingNote,
                        onValueChange = { editingNote = it },
                        placeholder = { Text("例如：刚才喝了咖啡，或者刚开完会...") },
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        viewModel.updateNote(selectedRecord.id, editingNote)
                        showNoteDialog = false
                        viewModel.selectRecord(null)
                    }) { Text("保存") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showNoteDialog = false
                        viewModel.selectRecord(null)
                    }) { Text("取消") }
                }
            )
        }
    }
}