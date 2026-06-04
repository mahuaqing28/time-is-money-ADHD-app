package com.example.timeismoney.worker

import android.content.ContentValues.TAG
import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.timeismoney.data.AppDatabase
import com.example.timeismoney.data.MutteringCategory
import com.example.timeismoney.data.MutteringDigestStore
import com.example.timeismoney.repository.AIRepository
import kotlinx.coroutines.coroutineScope
import com.example.timeismoney.scheduleNextMutteringWorker
class MutteringWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val database by lazy { AppDatabase.getInstance(applicationContext) }
    private val mutteringDao by lazy { database.mutteringDao() }
    private val taskDao by lazy { database.taskDao() }
    private val aiRepository by lazy { AIRepository() }

    override suspend fun doWork(): Result = coroutineScope {
        try {
            // 逻辑和 ViewModel 的 runAutoProcess 一模一样
            val rawList = mutteringDao.getUnprocessedMutterings()
            if (rawList.isNotEmpty()) {
                val taskList = taskDao.getAllActiveTasksSnapshot()
                val result = aiRepository.analyzeMutterings(rawList)
                val processResult = result.getOrElse {
                    Log.e("MutteringWorker", "AI analysis failed: ${it.message}", it)
                    return@coroutineScope Result.retry()
                }

                processResult.analysisList.forEach { analysis ->
                    mutteringDao.updateMutteringStatus(
                        id = analysis.id,
                        category = MutteringCategory.valueOf(analysis.category),
                        relatedTaskId = analysis.relatedTaskId,
                        priorityScore = analysis.priorityScore,
                        status = 1
                    )
                }
                processResult.emotionSummary
                    ?.takeIf { it.isNotBlank() }
                    ?.let { MutteringDigestStore.saveLatest(applicationContext, it) }
                Log.d("MutteringWorker", "Processed ${processResult.analysisList.size} mutterings")
            } else {
                Log.d(TAG, "No data to process, skipping analysis")
            }
            // ✅ 无论有没有数据，都调度明天的任务（统一放在这里）
            scheduleNextMutteringWorker(applicationContext)
            Log.d(TAG, "Worker completed, next run scheduled")
            Result.success()
        } catch (e: Exception) {
            Log.e("MutteringWorker", "Work failed: ${e.message}", e)
            Result.retry()
        }
    }

}
