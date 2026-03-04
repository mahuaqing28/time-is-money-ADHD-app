package com.example.timeismoney.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "energy_records")
data class EnergyRecord(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val level: Int, // 1-5 级：1级(极低，想刷手机)，5级(战神模式)
    val note: String? = null, // 可选：记录原因，如“刚喝完咖啡”或“开完会”
    val dateStr: String
)
