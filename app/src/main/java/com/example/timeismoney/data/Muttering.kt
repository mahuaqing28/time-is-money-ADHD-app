package com.example.timeismoney.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mutterings")
data class Muttering(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawContent: String,        // 原始输入的碎碎念
    val timestamp: Long,           // 记录时间

    // 状态管理：解决你的“中断嵌套”
    val status: Int,               // 0: 原始(Raw), 1: 已处理(Processed), 2: 丢弃(Discarded)

    // AI 辅助字段：24:00 整理后填入
    val category: String?,         // BREAKPOINT(断点), IDEA(灵感), NOISE(琐事), EMOTION(情绪)
    val priorityScore: Int = 0,    // AI 给出的重要程度（0-100）

    // 关联性：解决你的“生活主线”意识
    val relatedTaskId: Long? = null, // 如果是某个任务的断点，直接关联到主任务 ID
    val energyLevel: Int? = null     // 记录时的能量值（从你的能量记录模块自动抓取）
)
