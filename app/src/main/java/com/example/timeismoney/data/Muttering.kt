package com.example.timeismoney.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MutteringCategory {
    BREAKPOINT, // 断点
    IDEA,       // 想法
    NOISE,      // 琐事/噪音
    EMOTION,    // 情绪
    UNDEFINED   // 初始未定义
}
@Entity(tableName = "mutterings")
data class Muttering(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawContent: String,
    val timestamp: Long,
    val status: Int = 0, // 给 status 默认值 0

    // 给这些字段设置默认值，这样初始化时就不必非要传它们
    val category: MutteringCategory = MutteringCategory.UNDEFINED,
    val priorityScore: Int = 0,
    val relatedTaskId: Long? = null,
    val energyLevel: Int? = null
)