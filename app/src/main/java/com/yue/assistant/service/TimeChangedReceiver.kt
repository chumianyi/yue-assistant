package com.yue.assistant.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.yue.assistant.data.db.YueDatabase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 系统时间/时区变化时重排所有闹钟，避免触发时间错乱 */
@AndroidEntryPoint
class TimeChangedReceiver : BroadcastReceiver() {
    @Inject lateinit var database: YueDatabase
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val scheduler = AlarmScheduler(context)
                database.taskDao().getPending().filter { it.triggerAt != null }.forEach { scheduler.schedule(it) }
            } finally { pending.finish() }
        }
    }
}
