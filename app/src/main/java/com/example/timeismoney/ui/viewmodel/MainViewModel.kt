package com.example.timeismoney.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.timeismoney.data.EnergyRecord
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.TaskProtocol
import com.example.timeismoney.data.TaskDao
import com.example.timeismoney.reminder.canScheduleExactTaskAlarms
import com.example.timeismoney.spica.requestSpicaScheduleSync
import com.example.timeismoney.task.TaskDailyReport
import com.example.timeismoney.task.buildTaskDailyReport
import com.example.timeismoney.task.refreshTaskProtocols
import com.example.timeismoney.task.updateCompletionState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue


class MainViewModel(
    private val app: android.app.Application,
    private val taskDao: TaskDao
) : AndroidViewModel(app) {
    val todayEnergyRecords: StateFlow<List<EnergyRecord>> =
        taskDao.getEnergyRecordsByDate(
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _currentEnergy = MutableStateFlow(3)
    val currentEnergy = _currentEnergy.asStateFlow()
    var selectedRecordForNote by mutableStateOf<EnergyRecord?>(null)
        private set
    // 1. 初始化块：ViewModel 一创建就检查“定投”是否需要复活
    init {
        refreshProtocolsInternal()
        restoreTaskReminders()
        viewModelScope.launch {
            todayEnergyRecords.collect { records ->
                val lastLevel = records.lastOrNull()?.level ?: 3
                // 只有当用户没有在滑动时，才强制对齐数据库（防止滑动时被覆盖）
                if (recordingJob == null || !recordingJob!!.isActive) {
                    _currentEnergy.value = lastLevel
                }
            }
        }
    }

    private val endOfTodayTimestamp: Long
        get() = endOfTodayMillis()

    // 核心数据源：获取所有未完成的任务
    val allUnfinishedTasks: StateFlow<List<Task>> = taskDao.getAllUnfinishedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 已完成的任务
    val completedTasks: StateFlow<List<Task>> = taskDao.getCompletedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 今日截止的任务
    val tasksDueToday: StateFlow<List<Task>> = taskDao.getTasksDueBefore(endOfTodayTimestamp)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getTaskById(taskId: Int): Flow<Task?> {
        return taskDao.getTaskById(taskId)
    }

    val dailyReport: StateFlow<TaskDailyReport> = taskDao.getAllTasks()
        .map { tasks -> buildTaskDailyReport(tasks) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            buildTaskDailyReport(emptyList())
        )

    // CRUD 操作保持不变
    // 1. 将 deadline 的类型改为 Long?，并赋予默认值 null
    fun addTask(
        title: String,
        description: String? = null,
        deadline: Long? = null,
        parentId: Int? = null,
        protocol: TaskProtocol = TaskProtocol.DUTY,
        wakeUpCall: String? = null,
        // Agent 预估字段预留
        minMinutes: Int? = null,
        maxMinutes: Int? = null,
        priority: Int = 3,
        startedAt: Long? = null,
        reminderEnabled: Boolean = false,
        reminderMinutesBefore: Int = 10
    ) {
        viewModelScope.launch {
            val task = Task(
                title = title,
                description = description,
                deadline = deadline,
                parentId = parentId,
                // 存储协议名称
                protocol = protocol,
                // 如果是锚点，存入唤醒词
                wakeUpCall = if (protocol == TaskProtocol.ANCHOR) wakeUpCall else null,
                // 如果是定投，初始化复位时间为当前，防止刚创建就复活
                lastResetAt = if (protocol == TaskProtocol.INVEST) startOfDayMillis(System.currentTimeMillis()) else null,
                minMinutes = minMinutes,
                maxMinutes = maxMinutes,
                priority = priority,
                startedAt = startedAt,
                reminderEnabled = reminderEnabled && deadline != null,
                reminderMinutesBefore = reminderMinutesBefore.coerceAtLeast(0)
            )
            val insertedId = taskDao.insertTask(task).toInt()
            val insertedTask = task.copy(id = insertedId)
            scheduleTaskReminder(app, insertedTask)
            notifyReminderPermissionIfNeeded(insertedTask)
            requestSpicaScheduleSync(app, reason = "task_added")
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            persistTaskUpdate(task)
        }
    }

    fun toggleCompletion(task: Task) {
        viewModelScope.launch {
            persistTaskUpdate(updateCompletionState(task, completed = !task.isCompleted))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            if (task.parentId == null) {
                taskDao.getSubTasksSnapshot(task.id).forEach { child ->
                    cancelTaskReminder(app, child.id)
                }
                taskDao.deleteSubTasks(task.id)
            }
            cancelTaskReminder(app, task.id)
            taskDao.deleteTask(task)
            requestSpicaScheduleSync(app, reason = "task_deleted")
        }
    }
    private var recordingJob: Job? = null
    private val _uiEvent = MutableSharedFlow<String>()
    val uiEvent = _uiEvent.asSharedFlow()
    fun recordEnergy(level: Int) {
        // 1. 拦截起始位 (Level 0)
        if (level <= 0) {
            recordingJob?.cancel()
            return
        }
        val now = System.currentTimeMillis()
        val lastRecord = todayEnergyRecords.value.lastOrNull()
        val lastTime = lastRecord?.timestamp ?: 0L

        if (now - lastTime < 5 * 60 * 1000) {
            // 如果在5分钟内，发送拦截信号并直接返回
            viewModelScope.launch {
                _uiEvent.emit("感知已记录，请不要频繁提交哦～")
            }
            return
        }
        recordingJob?.cancel()

        // 3. 开启 3 秒“决策窗口”
        recordingJob = viewModelScope.launch {
            try {
                delay(3000)

                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis()))
                taskDao.insertEnergy(EnergyRecord(level = level, dateStr = dateStr, timestamp = System.currentTimeMillis()))

            } catch (e: CancellationException) {
                // 任务被取消说明用户又滑了，不需要处理
            }
        }
    }
    fun selectRecord(record: EnergyRecord?) {
        selectedRecordForNote = record
    }
    fun updateNote(id: Int, note: String) {
        viewModelScope.launch {
            taskDao.updateEnergyNote(id, note)
            // 重新加载数据以刷新图表和列表
            loadComparisonData()
        }
    }
    private val _comparisonData = MutableStateFlow<Pair<List<EnergyRecord>, List<EnergyRecord>>>(emptyList<EnergyRecord>() to emptyList())
    val comparisonData = _comparisonData.asStateFlow()

    fun loadComparisonData() {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val todayStr = sdf.format(Date())

            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -7)
            val lastWeekStr = sdf.format(cal.time)

            val todayRecords = taskDao.getEnergyRecordsByDateSync(todayStr)
            val lastWeekRecords = taskDao.getEnergyRecordsByDateSync(lastWeekStr)

            _comparisonData.value = todayRecords to lastWeekRecords
        }
    }

    fun refreshDailyProtocols() {
        refreshProtocolsInternal()
    }

    private suspend fun persistTaskUpdate(task: Task) {
        val normalizedTask = task.copy(
            reminderEnabled = task.reminderEnabled && task.deadline != null,
            reminderMinutesBefore = task.reminderMinutesBefore.coerceAtLeast(0)
        )
        taskDao.updateTask(normalizedTask)
        scheduleTaskReminder(app, normalizedTask)
        notifyReminderPermissionIfNeeded(normalizedTask)
        requestSpicaScheduleSync(app, reason = "task_updated")
    }

    private fun restoreTaskReminders() {
        viewModelScope.launch {
            val reminderTasks = taskDao.getReminderEnabledTasksSnapshot()
            rescheduleTaskReminders(app, reminderTasks)
        }
    }

    private fun refreshProtocolsInternal() {
        viewModelScope.launch {
            refreshTaskProtocols(app)
        }
    }

    private fun notifyReminderPermissionIfNeeded(task: Task) {
        if (!task.reminderEnabled || task.deadline == null) return
        if (canScheduleExactTaskAlarms(app)) return

        viewModelScope.launch {
            _uiEvent.emit("系统未开启精确闹钟权限，这条 DDL 提醒暂时不会准时触发。")
        }
    }
}
