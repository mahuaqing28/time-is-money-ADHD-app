package com.example.timeismoney

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.repository.AIRepository
import com.example.timeismoney.ui.EnergyStatsScreen
import com.example.timeismoney.ui.MainScreen
import com.example.timeismoney.ui.theme.TimeIsMoneyTheme
import com.example.timeismoney.ui.viewmodel.MainViewModel
import com.example.timeismoney.ui.viewmodel.MainViewModelFactory
import com.example.timeismoney.worker.EnergyReminderWorker
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        checkNotificationPermission()
        scheduleHourlyReminder(this)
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
    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {

                // 弹出系统权限申请对话框
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }
    }
}
fun scheduleHourlyReminder(context: Context) {
    val constraints = Constraints.Builder()
        .setRequiresBatteryNotLow(false) // 即使电量低也尝试运行（ADHD提醒不能断）
        .build()

    // 注意：WorkManager 的 PeriodicWork 最小间隔是 15 分钟
    // 我们设置为 1 小时
    val reminderRequest = PeriodicWorkRequestBuilder<EnergyReminderWorker>(1, TimeUnit.HOURS)
        .setConstraints(constraints)
        .addTag("energy_reminder")
        .build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "HourlyEnergyCheck",
        ExistingPeriodicWorkPolicy.KEEP, // 如果任务已存在，则保持现状，不重复创建
        reminderRequest
    )
}