package com.yue.assistant.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.yue.assistant.agent.AgentEngine
import com.yue.assistant.core.Constants
import com.yue.assistant.util.MemoryGuard
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Agent 前台服务：承载任务队列执行、后台自省，保证进程优先级。
 * 与 AlarmManager / WorkManager 配合，进程被清除后任务仍按时触发。
 */
@AndroidEntryPoint
class AgentForegroundService : Service() {
    @Inject lateinit var agentEngine: AgentEngine
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var memoryGuard: MemoryGuard
    private val scope = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        startForeground(1001, notificationHelper.foreground(Constants.CHANNEL_AGENT, "YUE助理 · 智能体", "陪伴服务运行中"))
        scope.launch {
            agentEngine.initialize()
            // 启动低内存监控
            memoryGuard.startMonitoring()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { memoryGuard.stopMonitoring(); super.onDestroy() }
}
