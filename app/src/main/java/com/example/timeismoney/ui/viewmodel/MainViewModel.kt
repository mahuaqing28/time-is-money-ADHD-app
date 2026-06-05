package com.example.timeismoney.ui.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.data.EnergyRecord
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.TaskDao
import com.example.timeismoney.data.Schedule
import com.example.timeismoney.data.ScheduleType
import com.example.timeismoney.data.ScheduleWithTask
import com.example.timeismoney.reminder.canScheduleExactTaskAlarms
import com.example.timeismoney.spica.requestSpicaScheduleSync
import com.example.timeismoney.task.TaskDailyReport
import com.example.timeismoney.task.buildTaskDailyReport
import com.example.timeismoney.task.performDailyScheduleMaintenance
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
import kotlinx.coroutines.flow.flatMapLatest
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
    private val scheduleDao = AppDatabase.getInstance(app).scheduleDao()

    val todayEnergyRecords: StateFlow<List<EnergyRecord>> =
        taskDao.getEnergyRecordsByDate(
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _currentEnergy = MutableStateFlow(3)
    val currentEnergy = _currentEnergy.asStateFlow()
    var selectedRecordForNote by mutableStateOf<EnergyRecord?>(null)
        private set

    init {
        refreshProtocolsInternal()
        restoreTaskReminders()
        viewModelScope.launch {
            todayEnergyRecords.collect { records ->
                val lastLevel = records.lastOrNull()?.level ?: 3
                if (recordingJob == null || !recordingJob!!.isActive) {
                    _currentEnergy.value = lastLevel
                }
            }
        }
    }

    private val endOfTodayTimestamp: Long
        get() = endOfTodayMillis()

    val allUnfinishedTasks: StateFlow<List<Task>> = taskDao.getAllUnfinishedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val completedTasks: StateFlow<List<Task>> = taskDao.getCompletedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todaySchedules: StateFlow<List<ScheduleWithTask>> = scheduleDao.getSchedulesWithTaskByDate(
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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

    fun addTask(
        title: String,
        description: String? = null,
        deadline: Long? = null,
        parentId: Int? = null,
        priority: Int = 3
    ) {
        viewModelScope.launch {
            val task = Task(
                title = title,
                description = description,
                deadline = deadline,
                parentId = parentId,
                priority = priority
            )
            taskDao.insertTask(task)
            requestSpicaScheduleSync(app, reason = "task_added")
        }
    }

    fun addSchedule(
        taskId: Int,
        type: ScheduleType,
        startTime: Long? = null,
        endTime: Long? = null,
        reminderEnabled: Boolean = false,
        reminderMinutesBefore: Int = 10
    ) {
        viewModelScope.launch {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val todayStr = dateFormat.format(Date())
            val schedule = Schedule(
                taskId = taskId,
                dateStr = todayStr,
                type = type.name,
                startTime = startTime,
                endTime = endTime,
                reminderEnabled = reminderEnabled,
                reminderMinutesBefore = reminderMinutesBefore
            )
            val scheduleId = scheduleDao.insert(schedule).toInt()
            val insertedSchedule = schedule.copy(id = scheduleId)
            
            // Re-fetch with task for reminders
            val task = taskDao.getTaskById(taskId).stateIn(this).value
            if (task != null) {
                val scheduleWithTask = ScheduleWithTask(insertedSchedule, task)
                com.example.timeismoney.ui.viewmodel.scheduleTaskReminder(app, scheduleWithTask)
                notifyReminderPermissionIfNeeded(scheduleWithTask)
            }
            requestSpicaScheduleSync(app, reason = "schedule_added")
        }
    }

    fun deleteSchedule(schedule: Schedule) {
        viewModelScope.launch {
            com.example.timeismoney.ui.viewmodel.cancelTaskReminder(app, schedule.id)
            scheduleDao.delete(schedule)
            requestSpicaScheduleSync(app, reason = "schedule_deleted")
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
                    // cancelTaskReminder(app, child.id) // TODO: 需要查询 schedules 并取消
                }
                taskDao.deleteSubTasks(task.id)
            }
            // cancelTaskReminder(app, task.id) // TODO: 同上
            taskDao.deleteTask(task)
            requestSpicaScheduleSync(app, reason = "task_deleted")
        }
    }

    private var recordingJob: Job? = null
    private val _uiEvent = MutableSharedFlow<String>()
    val uiEvent = _uiEvent.asSharedFlow()

    fun recordEnergy(level: Int) {
        if (level <= 0) {
            recordingJob?.cancel()
            return
        }
        val now = System.currentTimeMillis()
        val lastRecord = todayEnergyRecords.value.lastOrNull()
        val lastTime = lastRecord?.timestamp ?: 0L

        if (now - lastTime < 5 * 60 * 1000) {
            viewModelScope.launch {
                _uiEvent.emit("感知已记录，请不要频繁提交哦～")
            }
            return
        }
        recordingJob?.cancel()

        recordingJob = viewModelScope.launch {
            try {
                delay(3000)
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(System.currentTimeMillis()))
                taskDao.insertEnergy(EnergyRecord(level = level, dateStr = dateStr, timestamp = System.currentTimeMillis()))
            } catch (e: CancellationException) {}
        }
    }

    fun selectRecord(record: EnergyRecord?) {
        selectedRecordForNote = record
    }

    fun updateNote(id: Int, note: String) {
        viewModelScope.launch {
            taskDao.updateEnergyNote(id, note)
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
        taskDao.updateTask(task)
        // TODO: 如果 task 更新了截止时间，可能需要联动更新 schedule 的提醒。这里暂时简化，由 Schedule 编辑页面单独处理 Schedule。
        requestSpicaScheduleSync(app, reason = "task_updated")
    }

    private fun restoreTaskReminders() {
        viewModelScope.launch {
            val reminderSchedules = scheduleDao.getReminderEnabledSchedules()
            com.example.timeismoney.ui.viewmodel.rescheduleTaskReminders(app, reminderSchedules)
        }
    }

    private fun refreshProtocolsInternal() {
        viewModelScope.launch {
            performDailyScheduleMaintenance(app)
        }
    }

    private fun notifyReminderPermissionIfNeeded(scheduleWithTask: com.example.timeismoney.data.ScheduleWithTask) {
        if (!scheduleWithTask.schedule.reminderEnabled || scheduleWithTask.task.deadline == null) return
        if (canScheduleExactTaskAlarms(app)) return

        viewModelScope.launch {
            _uiEvent.emit("系统未开启精确闹钟权限，这条 DDL 提醒暂时不会准时触发。")
        }
    }
}
