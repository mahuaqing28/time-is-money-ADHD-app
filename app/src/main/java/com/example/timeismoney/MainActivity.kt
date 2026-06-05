package com.example.timeismoney

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.repository.AIRepository
import com.example.timeismoney.reminder.canScheduleExactTaskAlarms
import com.example.timeismoney.reminder.reschedulePersistedTaskReminders
import com.example.timeismoney.reminder.scheduleTaskReminderRecovery
import com.example.timeismoney.spica.scheduleSpicaPeriodicSync
import com.example.timeismoney.task.scheduleDailyMaintenance
import com.example.timeismoney.ui.EnergyStatsScreen
import com.example.timeismoney.ui.MainScreen
import com.example.timeismoney.ui.theme.TimeIsMoneyTheme
import com.example.timeismoney.ui.viewmodel.ActionViewModel
import com.example.timeismoney.ui.viewmodel.EXTRA_OPEN_TASK_ID
import com.example.timeismoney.ui.viewmodel.MainViewModel
import com.example.timeismoney.ui.viewmodel.MainViewModelFactory
import com.example.timeismoney.worker.MutteringWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    private var openTaskId by mutableIntStateOf(NO_TASK_TO_OPEN)
    private var hadExactAlarmAccess = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openTaskId = intent?.getIntExtra(EXTRA_OPEN_TASK_ID, NO_TASK_TO_OPEN) ?: NO_TASK_TO_OPEN
        checkNotificationPermission()
        hadExactAlarmAccess = canScheduleExactTaskAlarms(this)
        scheduleTaskReminderRecovery(this)
        scheduleDailyMaintenance(this)
        scheduleSpicaPeriodicSync(this)

        // Clean up legacy EnergyReminderWorker that might still be running due to WorkManager persistence
        WorkManager.getInstance(this).cancelAllWorkByTag("com.example.timeismoney.worker.EnergyReminderWorker")

        val database = AppDatabase.getInstance(this)
        val taskDao = database.taskDao()
        val mutteringDao = database.mutteringDao()
        val aiRepository = AIRepository()
        val viewModelFactory = MainViewModelFactory(application, taskDao, mutteringDao, aiRepository)

        val viewModel: MainViewModel by viewModels { viewModelFactory }
        val actionViewModel: ActionViewModel by viewModels { viewModelFactory }

        lifecycleScope.launch(Dispatchers.IO) {
            val dbPath = getDatabasePath("task_database")
            if (dbPath.exists()) {
                val db = SQLiteDatabase.openDatabase(dbPath.path, null, SQLiteDatabase.OPEN_READONLY)
                val cursor = db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null)
                while (cursor.moveToNext()) {
                    val tableName = cursor.getString(0)
                    val rowCountCursor = db.rawQuery("SELECT count(*) FROM $tableName", null)
                    rowCountCursor.moveToFirst()
                    val count = rowCountCursor.getInt(0)
                    Log.d("DB_CHECK", "table=$tableName rows=$count")
                    rowCountCursor.close()
                }
                cursor.close()
                db.close()
            } else {
                Log.d("DB_CHECK", "database file missing: ${dbPath.path}")
            }
        }

        ensureMutteringWorkerScheduled(this)

        setContent {
            TimeIsMoneyTheme {
                val navController = rememberNavController()
                NavHost(
                    navController = navController,
                    startDestination = "home"
                ) {
                    composable("home") {
                        MainScreen(
                            viewModel = viewModel,
                            actionViewModel = actionViewModel,
                            initialOpenTaskId = openTaskId.takeIf { it != NO_TASK_TO_OPEN },
                            onNavigateToStats = {
                                navController.navigate("energy_stats")
                            }
                        )
                    }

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

    override fun onResume() {
        super.onResume()
        val hasExactAlarmAccess = canScheduleExactTaskAlarms(this)
        if (!hadExactAlarmAccess && hasExactAlarmAccess) {
            lifecycleScope.launch {
                val reminderCount = reschedulePersistedTaskReminders(applicationContext)
                Log.d(
                    EXACT_ALARM_LOG_TAG,
                    "Exact alarm access restored; rescheduled $reminderCount reminders"
                )
            }
        }
        hadExactAlarmAccess = hasExactAlarmAccess
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openTaskId = intent.getIntExtra(EXTRA_OPEN_TASK_ID, NO_TASK_TO_OPEN)
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    101
                )
            }
        }
    }
}

private const val NO_TASK_TO_OPEN = -1
private const val EXACT_ALARM_LOG_TAG = "ExactAlarmAccess"
private const val WORK_LOG_TAG = "TimeIsMoneyWork"
private const val MUTTERING_WORK_NAME = "MutteringAIProcess"

fun ensureMutteringWorkerScheduled(context: Context) {
    enqueueMutteringWorker(
        context = context,
        policy = ExistingWorkPolicy.KEEP,
        reason = "ensure"
    )
}

fun scheduleNextMutteringWorker(context: Context) {
    enqueueMutteringWorker(
        context = context,
        policy = ExistingWorkPolicy.APPEND_OR_REPLACE,
        reason = "chain"
    )
}

private fun enqueueMutteringWorker(
    context: Context,
    policy: ExistingWorkPolicy,
    reason: String
) {
    val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    val delayMs = calculateDelayUntilNextMidnight()
    val workRequest = OneTimeWorkRequestBuilder<MutteringWorker>()
        .setConstraints(constraints)
        .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
        .addTag("muttering")
        .build()

    WorkManager.getInstance(context).enqueueUniqueWork(
        MUTTERING_WORK_NAME,
        policy,
        workRequest
    )

    val nextRunTime = System.currentTimeMillis() + delayMs
    Log.d(
        WORK_LOG_TAG,
        "Scheduled muttering work, reason=$reason, policy=$policy, next run at: ${formatTime(nextRunTime)}, delay=${delayMs}ms"
    )
}

private fun formatTime(timeMillis: Long): String {
    return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        .format(java.util.Date(timeMillis))
}

private fun calculateDelayUntilNextMidnight(): Long {
    val calendar = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, 1)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return calendar.timeInMillis - System.currentTimeMillis()
}
