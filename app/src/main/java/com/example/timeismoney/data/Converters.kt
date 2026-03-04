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

    // --- 能量等级记录通常是 Int，Room 默认支持，不需要写转换器 ---
}