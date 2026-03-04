package com.example.timeismoney

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.repository.AIRepository
import com.example.timeismoney.ui.EnergyStatsScreen
import com.example.timeismoney.ui.MainScreen
import com.example.timeismoney.ui.theme.TimeIsMoneyTheme
import com.example.timeismoney.ui.viewmodel.MainViewModel
import com.example.timeismoney.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = AppDatabase.getInstance(this)
        val taskDao = database.taskDao()
        val aiRepository = AIRepository()
        val viewModelFactory = MainViewModelFactory(application, taskDao, aiRepository) // 传入 application

        val viewModel: MainViewModel by viewModels { viewModelFactory }

        setContent {
            TimeIsMoneyTheme {
                val navController = rememberNavController()

                // 2. 定义导航主机 (NavHost)
                NavHost(
                    navController = navController,
                    startDestination = "home" // 默认进入主页
                ) {
                    // 路由 A: 包含 3 个 Tab 的主页面
                    composable("home") {
                        MainScreen(
                            viewModel = viewModel,
                            // 🔥 关键：把跳转逻辑传给 MainScreen
                            onNavigateToStats = {
                                navController.navigate("energy_stats")
                            }
                        )
                    }

                    // 路由 B: 能量统计详情页
                    composable("energy_stats") {
                        EnergyStatsScreen(
                            viewModel = viewModel,
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}