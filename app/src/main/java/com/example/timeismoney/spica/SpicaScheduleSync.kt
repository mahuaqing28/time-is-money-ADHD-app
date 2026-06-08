package com.example.timeismoney.spica

import android.content.Context
import com.example.timeismoney.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SpicaSyncResult(
    val success: Boolean,
    val message: String
)

suspend fun syncSpicaScheduleSnapshot(context: Context): SpicaSyncResult = withContext(Dispatchers.IO) {
    val appContext = context.applicationContext
    val settingsStore = SpicaBridgeSettingsStore(appContext)
    val settings = settingsStore.read()

    if (!settings.syncEnabled) {
        return@withContext SpicaSyncResult(true, "Spica 同步未开启")
    }
    if (!settings.isConfigured) {
        val result = SpicaSyncResult(false, "请先填写 Spica bridge URL 和 token")
        settingsStore.recordSyncResult(false, result.message)
        return@withContext result
    }

    val database = AppDatabase.getInstance(appContext)
    val now = System.currentTimeMillis()
    val today = dateString(now)
    val tasks = database.taskDao().getAllTasksSnapshot()
    val schedules = database.scheduleDao().getSchedulesWithTaskByDateSnapshot(today)
    val publicStatus = SpicaPublicStatusStore(appContext).read()
    val payload = buildSpicaScheduleSnapshot(appContext, tasks, schedules, publicStatus, now)
    val result = postJson(settings.bridgeUrl, settings.token, payload.toString())
    settingsStore.recordSyncResult(result.success, result.message)
    result
}

private fun dateString(timestamp: Long): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(timestamp))
}

private fun postJson(bridgeUrl: String, token: String, body: String): SpicaSyncResult {
    val endpoint = bridgeUrl.trimEnd('/') + "/api/schedule/snapshot"
    return try {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 5000
            readTimeout = 10000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Authorization", "Bearer $token")
        }
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val status = connection.responseCode
        val raw = if (status in 200..299) {
            connection.inputStream.bufferedReader().use { it.readText() }
        } else {
            connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
        }
        connection.disconnect()

        if (status in 200..299) {
            SpicaSyncResult(true, "Spica 同步成功")
        } else {
            SpicaSyncResult(false, "Spica 同步失败：HTTP $status ${raw.take(120)}".trim())
        }
    } catch (exception: IOException) {
        SpicaSyncResult(false, "Spica 同步失败：${exception.message ?: "网络错误"}")
    } catch (exception: Exception) {
        SpicaSyncResult(false, "Spica 同步失败：${exception.message ?: "未知错误"}")
    }
}
