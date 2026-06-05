package com.example.timeismoney.data

import androidx.room.TypeConverter

class Converters {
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