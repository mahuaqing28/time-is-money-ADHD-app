package com.example.timeismoney.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// 扩展属性，创建 DataStore 单例
private val Context.dataStore by preferencesDataStore(name = "monitoring_prefs")

class MonitoringManager(private val context: Context) {

    companion object {
        val KEY_TASK_ID = intPreferencesKey("monitoring_task_id")
        val KEY_END_TIME = longPreferencesKey("monitoring_end_time")
    }

    // 获取当前监控状态：返回 Pair(taskId, endTime)，如果没有则返回 (-1, 0)
    val monitoringState: Flow<Pair<Int, Long>> = context.dataStore.data
        .map { preferences ->
            val taskId = preferences[KEY_TASK_ID] ?: -1
            val endTime = preferences[KEY_END_TIME] ?: 0L
            Pair(taskId, endTime)
        }

    // 开始监控
    suspend fun startMonitoring(taskId: Int, endTime: Long) {
        context.dataStore.edit { preferences ->
            preferences[KEY_TASK_ID] = taskId
            preferences[KEY_END_TIME] = endTime
        }
    }

    // 清除监控 (任务完成或取消)
    suspend fun clearMonitoring() {
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_TASK_ID)
            preferences.remove(KEY_END_TIME)
        }
    }
}