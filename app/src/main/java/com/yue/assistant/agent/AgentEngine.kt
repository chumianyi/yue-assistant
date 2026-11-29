package com.yue.assistant.agent

import com.yue.assistant.core.Constants
import com.yue.assistant.data.repository.*
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Agent 总引擎：统一协调对话、记忆、任务规划、情绪、自省、多智能体调度。
 * 所有业务逻辑在本地执行，绝无自建后端服务器参与。
 */
@Singleton
class AgentEngine @Inject constructor(
    val conversation: ConversationManager,
    val memory: MemoryRepository,
    val agentRepo: AgentRepository,
    val taskRepo: TaskRepository,
    val emotion: EmotionEngine,
    val planner: TaskPlanner,
    val curator: MemoryCurator,
    val orchestrator: AgentOrchestrator,
    val permissionGuard: PermissionGuard,
    private val prefs: com.yue.assistant.data.prefs.SettingsDataStore,
    private val logger: AppLogger
) {
    private val scope = CoroutineScope(Dispatchers.IO)

    /** 应用启动后初始化默认智能体并按需启动后台调度 */
    fun initialize() {
        scope.launch {
            agentRepo.ensureDefaultAgent()
            orchestrator.startAll()
            logger.i(AppLogger.CAT_SYSTEM, "Agent 引擎初始化完成，本地智能体已就绪")
        }
    }

    /** 用户发起对话（委托给对话管理器，内含打断合并机制） */
    fun chat(sessionId: String, agentId: String, text: String) = conversation.sendMessage(sessionId, agentId, text)

    /** 让 AI 创建任务/提醒（解析标题自动拆解子任务） */
    suspend fun createTask(agentId: String, title: String, triggerAt: Long? = null, description: String = ""): Long {
        val id = planner.createPlan(agentId, title, description, triggerAt)
        logger.i(AppLogger.CAT_AGENT, "创建任务：$title", agentId = agentId)
        return id
    }

    /** 后台自省（受开关控制） */
    suspend fun runIntrospectionIfEnabled() {
        if (!prefs.getOnce(com.yue.assistant.data.prefs.SettingsDataStore.Keys.AUTO_INTROSPECTION, true)) return
        agentRepo.getEnabled().forEach { curator.introspect(it.id) }
    }

    /** 清空全部记忆（用户主动操作） */
    suspend fun clearAllMemories() { memory.clearAll(); logger.w(AppLogger.CAT_AGENT, "用户清空全部记忆库") }
}
