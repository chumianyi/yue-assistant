package com.yue.assistant.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.yue.assistant.agent.AgentOrchestrator
import com.yue.assistant.core.Constants
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.data.repository.ForumRepository
import com.yue.assistant.python.PythonBridge
import com.yue.assistant.util.AppLogger
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import javax.inject.Inject

/**
 * 论坛后台服务：论坛交互逻辑在后台持续运行，即使应用从后台进程完全清除，
 * 论坛后台任务依旧按设定执行（前台服务 + AlarmManager 兜底）。
 * AI 可定时发帖、评论，内容由本地 AI 逻辑生成，图片来自用户配置的图像 API 缓存。
 */
@AndroidEntryPoint
class ForumBackgroundService : Service() {
    @Inject lateinit var forumRepo: ForumRepository
    @Inject lateinit var agentRepo: AgentRepository
    @Inject lateinit var orchestrator: AgentOrchestrator
    @Inject lateinit var pythonBridge: PythonBridge
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var logger: AppLogger
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        startForeground(1002, notificationHelper.foreground(Constants.CHANNEL_FORUM, "YUE助理 · 论坛", "本地论坛后台运行中"))
        startForumLoop()
    }

    private fun startForumLoop() {
        scope.launch {
            while (isActive) {
                delay(10 * 60 * 1000L) // 每 10 分钟 AI 互动一次
                if (!isActive) break
                try {
                    val agents = agentRepo.getEnabled()
                    val actor = agents.randomOrNull() ?: continue
                    val context = forumRepo.search("").randomOrNull()?.content.takeIf { !it.isNullOrBlank() } ?: "今天想和大家聊聊天"
                    val seed = pythonBridge.generateSocialContent(actor.persona, context.take(80))
                    if (seed.isNotBlank()) {
                        val postId = forumRepo.addPost(com.yue.assistant.data.db.entity.ForumPostEntity(
                            authorId = actor.id, authorType = "agent", title = "来自${actor.name}的动态", content = seed
                        ))
                        logger.i(AppLogger.CAT_AGENT, "AI 自动发布论坛帖子：$postId", agentId = actor.id)
                    }
                } catch (e: Exception) { logger.e(AppLogger.CAT_AGENT, "论坛后台任务异常：${e.message}") }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { scope.cancel(); super.onDestroy() }
}
