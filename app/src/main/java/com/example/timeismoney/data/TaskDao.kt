package com.example.timeismoney.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {

    @Insert
    suspend fun insertTask(task: Task): Long

    // Gets all tasks (parents and subtasks) that are completed
    @Query("SELECT * FROM tasks WHERE isCompleted = 1 ORDER BY deadline DESC")
    fun getCompletedTasks(): Flow<List<Task>>

    // 仅获取“未完成”且“有日期”的任务（这是你当下的压力源）
    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND deadline IS NOT NULL ORDER BY deadline ASC")
    fun getActiveScheduledTasks(): Flow<List<Task>>

    // 仅获取“未完成”且“无日期”的任务（这是你的待办池）
    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND deadline IS NULL ORDER BY createdAt ASC")
    fun getInboxTasks(): Flow<List<Task>>

    // Gets all subtasks for a given parent
    @Query("SELECT * FROM tasks WHERE parentId = :parentId ORDER BY createdAt ASC")
    fun getSubTasks(parentId: Int): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE parentId = :parentId ORDER BY createdAt ASC")
    suspend fun getSubTasksSnapshot(parentId: Int): List<Task>

    // Gets all tasks due before a certain time (for the 'Today' screen)
    @Query("SELECT * FROM tasks WHERE deadline IS NOT NULL AND deadline < :timestamp AND isCompleted = 0 ORDER BY deadline ASC")
    fun getTasksDueBefore(timestamp: Long): Flow<List<Task>>
    
    // Get a single task by its ID
    @Query("SELECT * FROM tasks WHERE id = :taskId")
    fun getTaskById(taskId: Int): Flow<Task?>

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)
    
    @Query("DELETE FROM tasks WHERE parentId = :parentId")
    suspend fun deleteSubTasks(parentId: Int)

    @Query("SELECT * FROM tasks WHERE isCompleted = 0")
    fun getAllUnfinishedTasks(): Flow<List<Task>> // 必须有

    @Query("SELECT * FROM tasks")
    fun getAllTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks")
    suspend fun getAllTasksSnapshot(): List<Task>

    @Query("SELECT * FROM tasks WHERE isCompleted = 0") // 假设你有一个标记是否完成的字段
    suspend fun getAllActiveTasksSnapshot(): List<Task>

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND deadline IS NOT NULL AND reminderEnabled = 1")
    suspend fun getReminderEnabledTasksSnapshot(): List<Task>

    @Insert
    suspend fun insertEnergy(record: EnergyRecord)

    @Query("SELECT * FROM energy_records WHERE dateStr = :date ORDER BY timestamp ASC")
    fun getEnergyRecordsByDate(date: String): Flow<List<EnergyRecord>>

    @Query("SELECT * FROM tasks WHERE protocol = :protocol AND isCompleted = 0 LIMIT 1")
    fun getActiveTriggerSnapshot(protocol: TaskProtocol = TaskProtocol.ANCHOR): Task?

    @Query("SELECT * FROM energy_records WHERE dateStr = :date ORDER BY timestamp ASC")
    suspend fun getEnergyRecordsByDateSync(date: String): List<EnergyRecord>

    @Query("UPDATE energy_records SET note = :newNote WHERE id = :id")
    suspend fun updateEnergyNote(id: Int, newNote: String)
}
