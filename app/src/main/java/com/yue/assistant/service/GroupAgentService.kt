package com.yue.assistant.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.yue.assistant.agent.AgentOrchestrator
import com.yue.assistant.core.Constants
import com.yue.assistant.data.repository.GroupRepository
import com.yue.assistant.python.PythonBridge
import com.yue.assistant.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

/**
 * AI 聊群后台服务：群内 AI 在无人说话时自主发起闲聊，支持艾特、引用、点赞。
 * 全部消息本地持久化，进程被清理后后台 Agent 仍按设定时间触发群聊。
 */
@AndroidEntryPoint
class GroupAgentService : Service() {
    @Inject lateinit var groupRepo: GroupRepository
    @Inject lateinit var orchestrator: AgentOrchestrator
    @Inject lateinit var pythonBridge: PythonBridge
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var logger: AppLogger
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        startForeground(1004, notificationHelper.foreground(Constants.CHANNEL_GROUP, "YUE助理 · AI聊群", "群聊后台运行中"))
        startGroupLoop()
    }

    private fun startGroupLoop() {
        scope.launch {
            while (isActive) {
                delay(5 * 60 * 1000L) // 每 5 分钟检查一次
                if (!isActive) break
                try {
                    val groups = groupRepo.autoChatGroups()
                    for (group in groups) {
                        val now = System.currentTimeMillis()
                        val interval = group.autoChatIntervalMin * 60_000L
                        if (now - group.lastAutoChatAt < interval) continue
                        val members = groupRepo.members(group.id).filter { it.memberType == "agent" }
                        val speaker = members.randomOrNull() ?: continue
                        val recent = groupRepo.recentMessages(group.id, 3)
                        val context = recent.firstOrNull()?.content ?: ""
                        val seed = pythonBridge.generateSocialContent(speaker.memberId, context)
                        if (seed.isNotBlank()) {
                            groupRepo.addMessage(com.yue.assistant.data.db.entity.GroupMessageEntity(
                                groupId = group.id, senderId = speaker.memberId, senderType = "agent", content = seed
                            ))
                            groupRepo.touchAutoChat(group.id, now)
                            logger.i(AppLogger.CAT_AGENT, "群 ${group.name} AI 自主发言", agentId = speaker.memberId)
                        }
                    }
                } catch (e: Exception) { logger.e(AppLogger.CAT_AGENT, "群聊后台任务异常：${e.message}") }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
