package com.yue.assistant.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.yue.assistant.core.Constants
import com.yue.assistant.data.db.entity.TaskEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 系统闹钟与提醒调度：
 * 闹钟直接调用系统原生 AlarmManager，保证应用进程被清理后仍按时触发；
 * 提醒任务到点通过系统通知推送。
 */
@Singleton
class AlarmScheduler(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** 安排一个精确闹钟/提醒 */
    fun schedule(task: TaskEntity) {
        val triggerAt = task.triggerAt ?: return
        val requestCode = task.alarmId ?: task.id.toInt()
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("task_id", task.id)
            putExtra("title", task.title)
            putExtra("description", task.description)
            putExtra("agent_id", task.agentId)
            putExtra("request_code", requestCode)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_UPDATE_CURRENT
        val pi = PendingIntent.getBroadcast(context, requestCode, intent, flags)

        // Android 12+ 精确闹钟需权限，无权限时用非精确闹钟兜底
        try {
            if (canScheduleExact()) alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            else alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    /** 取消闹钟 */
    fun cancel(task: TaskEntity) {
        val requestCode = task.alarmId ?: task.id.toInt()
        val intent = Intent(context, AlarmReceiver::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_UPDATE_CURRENT
        val pi = PendingIntent.getBroadcast(context, requestCode, intent, flags)
        alarmManager.cancel(pi)
    }

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
}
