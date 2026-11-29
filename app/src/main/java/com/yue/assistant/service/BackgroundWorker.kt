package com.yue.assistant.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.yue.assistant.agent.AgentEngine
import com.yue.assistant.data.repository.TaskRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * 周期性后台任务（WorkManager）：即使进程被清除，系统仍会按约束唤起重排，
 * 执行到期任务、后台自省。与 AlarmManager 形成双重兜底。
 */
@HiltWorker
class BackgroundWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val taskRepo: TaskRepository,
    private val agentEngine: AgentEngine
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            taskRepo.due().forEach { task ->
                taskRepo.setStatus(task.id, "running")
                taskRepo.complete(task.id)
            }
            agentEngine.runIntrospectionIfEnabled()
            Result.success()
        } catch (e: Exception) { Result.retry() }
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<BackgroundWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.NOT_REQUIRED).build())
                .setBackoffCriteria(BackoffPolicy.LINEAR, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("yue_background", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
