package com.yue.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yue.assistant.core.Constants
import com.yue.assistant.data.db.YueDatabase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 闹钟/提醒触发接收器：即使应用进程被清除仍由系统唤起 */
@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var database: YueDatabase

    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "YUE助理提醒"
        val description = intent.getStringExtra("description") ?: ""
        val taskId = intent.getLongExtra("task_id", -1L)
        val agentId = intent.getStringExtra("agent_id") ?: ""

        notificationHelper.show(Constants.CHANNEL_REMINDER, taskId.toInt(), title, description)

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (taskId > 0) {
                    database.taskDao().complete(taskId)
                    // 重复任务：计算下一次触发时间并重新安排
                    val task = database.taskDao().getById(taskId)
                    if (task?.repeatRule != null) {
                        val next = computeNext(task.triggerAt ?: 0L, task.repeatRule!!)
                        val updated = task.copy(triggerAt = next, status = "pending", completedAt = null)
                        database.taskDao().insert(updated)
                        AlarmScheduler(context).schedule(updated)
                    }
                }
            } finally { pending.finish() }
        }
    }

    /** 解析简单重复规则：daily / weekly / hourly / every_N_min */
    private fun computeNext(current: Long, rule: String): Long {
        val minute = 60_000L
        return when {
            rule == "daily" -> current + 24 * 60 * minute
            rule == "weekly" -> current + 7 * 24 * 60 * minute
            rule == "hourly" -> current + 60 * minute
            rule.startsWith("every_") && rule.endsWith("_min") -> {
                val n = rule.removePrefix("every_").removeSuffix("_min").toLongOrNull() ?: 60
                current + n * minute
            }
            else -> current + 24 * 60 * minute
        }
    }
}
