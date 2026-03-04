package com.example.timeismoney.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.timeismoney.data.EnergyRecord
import com.example.timeismoney.data.Task
import com.example.timeismoney.data.TaskProtocol
import com.example.timeismoney.data.TaskDao
import com.example.timeismoney.repository.AIRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


class MainViewModel(
    private val app: android.app.Application,
    private val taskDao: TaskDao,
    private val aiRepository: AIRepository
) :androidx.lifecycle.AndroidViewModel(app)  {
    private val monitoringManager = com.example.timeismoney.utils.MonitoringManager(app)
    val todayEnergyRecords: StateFlow<List<EnergyRecord>> =
        taskDao.getEnergyRecordsByDate(
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        )
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    private val _currentEnergy = MutableStateFlow(3)
    val currentEnergy = _currentEnergy.asStateFlow()
    // 1. 初始化块：ViewModel 一创建就检查“定投”是否需要复活
    init {
        refreshProtocols()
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

    /**
     * 核心逻辑：处理“协议”生命周期（如定投复活）
     */
    fun refreshProtocols() {
        viewModelScope.launch {
            // 注意：这里需要从 DAO 获取所有任务（包括已完成的），以便检查是否需要复活
            // 假设你在 TaskDao 中定义了 suspend fun getAllTasks(): List<Task>
            val allTasks = taskDao.getAllTasksSnapshot()
            val todayStart = getStartOfDay(System.currentTimeMillis())

            allTasks.forEach { task ->
                // 如果协议是 INVEST（定投），且上次复位时间早于今天
                if (task.protocol == TaskProtocol.INVEST) {
                    val lastReset = task.lastResetAt ?: 0L
                    if (lastReset < todayStart) {
                        // 复活任务：重置完成状态，并更新复位时间
                        taskDao.updateTask(task.copy(
                            isCompleted = false,
                            lastResetAt = System.currentTimeMillis()
                        ))
                    }
                }
            }
        }
    }
    // 监控状态：taskId, endTime
    // UI 可以监听这个来决定是显示“倒计时”还是“生成页面”
    val currentMonitoringState = monitoringManager.monitoringState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Pair(-1, 0L))
    private val endOfTodayTimestamp: Long
        get() {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 23)
            calendar.set(Calendar.MINUTE, 59)
            calendar.set(Calendar.SECOND, 59)
            return calendar.timeInMillis
        }

    // 核心数据源：获取所有未完成的任务
    val allUnfinishedTasks: StateFlow<List<Task>> = taskDao.getAllUnfinishedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 已完成的任务
    val completedTasks: StateFlow<List<Task>> = taskDao.getCompletedTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // 今日截止的任务
    val tasksDueToday: StateFlow<List<Task>> = taskDao.getTasksDueBefore(endOfTodayTimestamp)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // === AI 功能 1: Top 5 ===
    private val _aiTop5Tasks = MutableStateFlow<List<Task>>(emptyList())
    val aiTop5Tasks: StateFlow<List<Task>> = _aiTop5Tasks.asStateFlow()

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing.asStateFlow()

    // === AI 功能 2: Do It Now (立刻行动) ===
    // 推荐的任务
    private val _doItNowTask = MutableStateFlow<Task?>(null)
    val doItNowTask: StateFlow<Task?> = _doItNowTask.asStateFlow()

    // 推荐理由
    private val _doItNowReason = MutableStateFlow<String>("")
    val doItNowReason: StateFlow<String> = _doItNowReason.asStateFlow()

    // 加载状态
    private val _isDoItNowLoading = MutableStateFlow(false)
    val isDoItNowLoading: StateFlow<Boolean> = _isDoItNowLoading.asStateFlow()

    /**
     * 开始专注任务
     */
    fun startFocusSession(task: Task, durationStr: String) {
        viewModelScope.launch {
            // 1. 解析时间 (把 "30分钟" 转为 毫秒)
            val durationMillis = parseDuration(durationStr)
            val endTime = System.currentTimeMillis() + durationMillis

            // 2. 保存到 DataStore (持久化)
            monitoringManager.startMonitoring(task.id, endTime)

            // 3. 设置系统闹钟 (AlarmManager)
            setSystemAlarm(task.title, task.id, endTime)

            // 4. 更新 UI 状态
            // (currentMonitoringState 会自动更新)
        }
    }

    /**
     * 停止/完成监控
     */
    fun stopFocusSession() {
        viewModelScope.launch {
            monitoringManager.clearMonitoring()
            cancelSystemAlarm()
        }
    }
    /*辅助函数，获取当天零点时间戳*/
    private fun getStartOfDay(timestamp: Long): Long {
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timestamp
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
    private fun parseDuration(durationStr: String): Long {
        return when (durationStr) {
            "1小时" -> 60 * 60 * 1000L
            "2小时" -> 120 * 60 * 1000L
            else -> {
                // 使用正则表达式提取数字部分
                // \d+ 匹配一个或多个数字
                val regex = Regex("""(\d+)""")
                val matchResult = regex.find(durationStr)

                if (matchResult != null) {
                    // 提取匹配到的数字字符串并转为 Long
                    val minutes = matchResult.value.toLong()
                    minutes * 60 * 1000L
                } else {
                    // 如果完全没匹配到数字（比如空字符串或纯文字），返回默认值
                    30 * 60 * 1000L
                }
            }
        }
    }

    private fun setSystemAlarm(title: String, taskId: Int, triggerTime: Long) {
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intent = android.content.Intent(app, com.example.timeismoney.receiver.AlarmReceiver::class.java).apply {
            putExtra("TASK_TITLE", title)
            putExtra("TASK_ID", taskId)
        }

        val pendingIntent = android.app.PendingIntent.getBroadcast(
            app, 0, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        // 设置精确闹钟
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        } else {
            alarmManager.setExact(android.app.AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    private fun cancelSystemAlarm() {
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        val intent = android.content.Intent(app, com.example.timeismoney.receiver.AlarmReceiver::class.java)
        val pendingIntent = android.app.PendingIntent.getBroadcast(
            app, 0, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
    fun getTaskById(taskId: Int): Flow<Task?> {
        return taskDao.getTaskById(taskId)
    }

    // Top 5 分析逻辑
    fun analyzeTasks() {
        viewModelScope.launch {
            _isAnalyzing.value = true
            try {
                // 使用 allUnfinishedTasks 获取全量数据进行分析
                val currentTasks = allUnfinishedTasks.value
                if (currentTasks.isNotEmpty()) {
                    val result = aiRepository.getTop5ImportantTasks(currentTasks)
                    result.onSuccess { tasks -> _aiTop5Tasks.value = tasks }
                        .onFailure { _aiTop5Tasks.value = emptyList() }
                }
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    /**
     * 新增：生成“立刻行动”建议
     * @param userState 用户输入的当前状态 (如 "很累")
     * @param freeTime 用户输入的空闲时长 (如 "30分钟")
     */
    fun generateDoItNow(userState: String, freeTime: String) {
        viewModelScope.launch {
            _isDoItNowLoading.value = true
            // 清空旧结果
            _doItNowTask.value = null
            _doItNowReason.value = ""

            try {
                val currentTasks = allUnfinishedTasks.value
                if (currentTasks.isEmpty()) {
                    _doItNowReason.value = "当前没有待办任务，好好休息吧！"
                    return@launch
                }

                // 获取格式化的当前时间
                val sdf = SimpleDateFormat("EEEE HH:mm", Locale.getDefault()) // 例: Friday 20:30
                val currentTimeString = sdf.format(Date())

                val result = aiRepository.getDoItNowTask(
                    allTasks = currentTasks,
                    userState = userState,
                    freeTimeDuration = freeTime,
                    currentTimeString = currentTimeString
                )

                result.onSuccess { doItNowData ->
                    if (doItNowData != null) {
                        // 从本地列表中找到对应的 Task 对象
                        val task = currentTasks.find { it.id == doItNowData.taskId }
                        _doItNowTask.value = task
                        _doItNowReason.value = doItNowData.reason
                    } else {
                        _doItNowReason.value = "AI 没有给出具体建议。"
                    }
                }.onFailure { e ->
                    _doItNowReason.value = "分析失败: ${e.message}"
                }

            } catch (e: Exception) {
                e.printStackTrace()
                _doItNowReason.value = "发生错误，请重试。"
            } finally {
                _isDoItNowLoading.value = false
            }
        }
    }

    // 如果只需要清除 DoItNow 的状态 (比如关闭面板时)
    fun clearDoItNowState() {
        _doItNowTask.value = null
        _doItNowReason.value = ""

    }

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
        maxMinutes: Int? = null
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
                lastResetAt = if (protocol == TaskProtocol.INVEST) System.currentTimeMillis() else null,
                minMinutes = minMinutes,
                maxMinutes = maxMinutes
            )
            taskDao.insertTask(task)
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            taskDao.updateTask(task)
        }
    }

    fun toggleCompletion(task: Task) {
        viewModelScope.launch {
            taskDao.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            if (task.parentId == null) {
                taskDao.deleteSubTasks(task.id)
            }
            taskDao.deleteTask(task)
        }
    }
    private var recordingJob: Job? = null

    fun recordEnergy(level: Int) {
        // 1. 立即更新 UI 上的即时显示（让反馈立刻发生）
        _currentEnergy.value = level

        // 2. 取消之前的计时任务（如果用户连续滑动，只以后一次为准）
        recordingJob?.cancel()

        // 3. 开启 3 秒“决策窗口”
        recordingJob = viewModelScope.launch {
            delay(3000) // 延迟 3 秒写入，给用户反悔的时间

            val now = System.currentTimeMillis()
            val lastTime = todayEnergyRecords.value.lastOrNull()?.timestamp ?: 0L

            if (now - lastTime > 30 * 60 * 1000) {
                val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))
                taskDao.insertEnergy(EnergyRecord(level = level, dateStr = dateStr, timestamp = now))
                // 这里可以触发一个很轻的震动反馈：确认入库
            }
        }
    }
    // MainViewModel.kt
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
}

class MainViewModelFactory(
    private val application: android.app.Application, // 新增参数
    private val taskDao: TaskDao,
    private val aiRepository: AIRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(application, taskDao, aiRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}