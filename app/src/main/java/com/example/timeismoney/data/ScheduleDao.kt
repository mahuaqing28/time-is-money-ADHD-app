package com.example.timeismoney.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: Schedule): Long

    @Update
    suspend fun update(schedule: Schedule)

    @Delete
    suspend fun delete(schedule: Schedule)

    // 基础查询
    @Query("SELECT * FROM schedules WHERE dateStr = :date ORDER BY startTime ASC, id ASC")
    fun getSchedulesByDate(date: String): Flow<List<Schedule>>

    // 联合查询：获取某天的所有排程及其关联的任务详情（展示到今日面板）
    @Transaction
    @Query("SELECT * FROM schedules WHERE dateStr = :date ORDER BY startTime ASC, id ASC")
    fun getSchedulesWithTaskByDate(date: String): Flow<List<ScheduleWithTask>>

    @Transaction
    @Query("SELECT * FROM schedules WHERE dateStr = :date ORDER BY startTime ASC, id ASC")
    suspend fun getSchedulesWithTaskByDateSnapshot(date: String): List<ScheduleWithTask>

    @Query("SELECT * FROM schedules WHERE taskId = :taskId")
    suspend fun getSchedulesByTaskId(taskId: Int): List<Schedule>

    // 每日清理逻辑：清除所有过期的“浮动”排程
    @Query("DELETE FROM schedules WHERE dateStr < :date AND type = 'FLOATING'")
    suspend fun clearExpiredFloatingSchedules(date: String)
    // 获取所有需要提醒的日程及其关联任务
    @Transaction
    @Query("SELECT * FROM schedules WHERE reminderEnabled = 1")
    suspend fun getReminderEnabledSchedules(): List<ScheduleWithTask>
}
