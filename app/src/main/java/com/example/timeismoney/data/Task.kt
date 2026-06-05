package com.example.timeismoney.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey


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

    val deadline: Long? = null,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val parentId: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(defaultValue = "3")
    val priority: Int = 3
)
