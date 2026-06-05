package com.example.timeismoney.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

enum class ScheduleType {
    TIME_BLOCK, // 具体时间块
    FLOATING    // 全天/临时浮动
}

@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE // 级联删除：任务被删，相关的日程也会被删
        )
    ],
    indices = [Index("taskId"), Index("dateStr")]
)
data class Schedule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val taskId: Int,
    val dateStr: String, // 日期字符串，格式如 "2026-06-05"
    val type: String = ScheduleType.FLOATING.name, // 存储为字符串，避免类型转换器配置问题
    
    val startTime: Long? = null, // 仅用于 TIME_BLOCK，时间块起始时间
    val endTime: Long? = null,   // 仅用于 TIME_BLOCK，时间块结束时间
    
    val reminderEnabled: Boolean = false,
    val reminderMinutesBefore: Int = 10
)

/**
 * 联合查询对象：在查询 Schedule 时，自动把关联的 Task 也查出来
 */
data class ScheduleWithTask(
    @Embedded val schedule: Schedule,
    @Relation(
        parentColumn = "taskId",
        entityColumn = "id"
    )
    val task: Task
)
