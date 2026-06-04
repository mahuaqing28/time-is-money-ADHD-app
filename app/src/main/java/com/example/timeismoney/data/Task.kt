package com.example.timeismoney.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TaskProtocol(val label: String, val color: Long) {
    ANCHOR("锚点", 0xFFFF5252), // 红色
    INVEST("定投", 0xFF2196F3), // 蓝色
    DUTY("使命", 0xFFFF9800),   // 橙色
    DESSERT("甜点", 0xFF9C27B0) // 紫色
}

object TaskPriority {
    const val LOWEST = 1
    const val LOW = 2
    const val MEDIUM = 3
    const val HIGH = 4
    const val HIGHEST = 5
}

@Entity(tableName = "tasks")
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val description: String?,
    val protocol: TaskProtocol = TaskProtocol.DUTY, // 协议即核心

    val deadline: Long? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val parentId: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),

    val startedAt: Long? = null, //3.31 新增属性
    @ColumnInfo(defaultValue = "3")
    val priority: Int = 3,
    @ColumnInfo(defaultValue = "0")
    val reminderEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "10")
    val reminderMinutesBefore: Int = 10,

    // 协议扩展数据
    val wakeUpCall: String? = null,    // 仅锚点使用
    val lastResetAt: Long? = null,     // 仅定投使用
    val minMinutes: Int? = null,       // Agent 预估
    val maxMinutes: Int? = null        // Agent 预估
)
