package com.example.timeismoney.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MutteringDao {

    // 1. 物理断点保护：快速写入碎碎念
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMuttering(muttering: Muttering)

    @Delete
    suspend fun deleteMuttering(muttering: Muttering)

    // 2. 24:00 Agent 专用：获取所有未处理的原始数据
    @Query("SELECT * FROM mutterings WHERE status = 0 ORDER BY timestamp ASC")
    suspend fun getUnprocessedMutterings(): List<Muttering>

    // 3. 晨间简报专用：获取昨日整理后的精华信息
    @Query("SELECT * FROM mutterings WHERE status = 1 AND category != 'NOISE' ORDER BY priorityScore DESC")
    fun getProcessedHighlights(): Flow<List<Muttering>>

    // 4. 断点恢复专用：根据关联的任务 ID 找回当时的碎碎念
    @Query("SELECT * FROM mutterings WHERE relatedTaskId = :taskId AND category = 'BREAKPOINT'")
    suspend fun getBreakpointsForTask(taskId: Long): List<Muttering>

    // 5. 状态更新：AI 处理完后，更新类别、评分和状态
    @Update
    suspend fun updateMuttering(muttering: Muttering)

    // 6. 垃圾回收：删除过期的琐事（NOISE）
    @Query("DELETE FROM mutterings WHERE category = 'NOISE' AND timestamp < :threshold")
    suspend fun deleteOldNoise(threshold: Long)

    @Query("""
    UPDATE mutterings
    SET category = :category,
        relatedTaskId = :relatedTaskId,
        priorityScore = :priorityScore,
        status = :status
    WHERE id = :id
""")
    suspend fun updateMutteringStatus(
        id: Long,
        category: MutteringCategory,
        relatedTaskId: Long?,
        priorityScore: Int,
        status: Int
    )

    @Query("SELECT * FROM mutterings ORDER BY timestamp DESC")
    fun getAllMutteringsFlow(): Flow<List<Muttering>>
}
