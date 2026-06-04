package com.example.timeismoney.data

// AI 分析后的结果结构
data class MutteringAnalysisResult(
    val id: Long,
    val category: String, // 对应 Enum 的 name
    val relatedTaskId: Long? = null,
    val priorityScore: Int = 0,
    val summary: String? = null // AI 对这条碎碎念的精简总结
)
