package com.example.timeismoney.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.timeismoney.ui.viewmodel.MainViewModel
import com.example.timeismoney.ui.components.EnergyComparisonChart // 确保路径正确

@OptIn(ExperimentalMaterial3Api::class) // 🔥 必须加这个
@Composable
fun EnergyStatsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    // 明确解构数据
    val comparisonData by viewModel.comparisonData.collectAsState()
    val today = comparisonData.first
    val lastWeek = comparisonData.second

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
                EnergyComparisonChart(today = today, lastWeek = lastWeek)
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
        }
    }
}