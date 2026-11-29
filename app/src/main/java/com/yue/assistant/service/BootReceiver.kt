package com.yue.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.prefs.SettingsDataStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 开机自启：恢复后台服务、重排所有待执行任务 */
@AndroidEntryPoint
class BootReceiver : BroadcastReceiver() {
    @Inject lateinit var database: YueDatabase
    @Inject lateinit var prefs: SettingsDataStore

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in listOf(Intent.ACTION_BOOT_COMPLETED, "android.intent.action.LOCKED_BOOT_COMPLETED", Intent.ACTION_MY_PACKAGE_REPLACED)) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 重排所有待执行闹钟任务
                val tasks = database.taskDao().getPending().filter { it.triggerAt != null }
                val scheduler = AlarmScheduler(context)
                tasks.forEach { scheduler.schedule(it) }
                // 恢复后台服务
                if (prefs.getBoolean(SettingsDataStore.Keys.FORUM_BG_RUN, true).first()) {
                    context.startForegroundService(Intent(context, ForumBackgroundService::class.java))
                }
                if (prefs.getBoolean(SettingsDataStore.Keys.GROUP_BG_RUN, true).first()) {
                    context.startForegroundService(Intent(context, GroupAgentService::class.java))
                }
                context.startForegroundService(Intent(context, AgentForegroundService::class.java))
            } finally { pending.finish() }
        }
    }
}
