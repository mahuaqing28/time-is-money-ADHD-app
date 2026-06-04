package com.example.timeismoney.data

import androidx.room.TypeConverter

class Converters {
    // --- 协议枚举转换 ---
    @TypeConverter
    fun fromProtocol(protocol: TaskProtocol): String {
        return protocol.name
    }

    @TypeConverter
    fun toProtocol(value: String): TaskProtocol {
        return try {
            TaskProtocol.valueOf(value)
        } catch (e: Exception) {
            TaskProtocol.DUTY // 万一出错，默认返回“责任”
        }
    }
    @TypeConverter
    fun fromCategory(category: MutteringCategory): String {
        return category.name
    }

    // 从数据库读取 String 并转回 Enum
    @TypeConverter
    fun toCategory(value: String): MutteringCategory {
        return try {
            MutteringCategory.valueOf(value)
        } catch (e: Exception) {
            MutteringCategory.UNDEFINED
        }
    }
}