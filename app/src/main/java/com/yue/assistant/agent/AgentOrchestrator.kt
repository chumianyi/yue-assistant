package com.yue.assistant.agent

import com.yue.assistant.ai.AIChatProvider
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.data.repository.*
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.*
import kotlinx.coroutines.currentCoroutineContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 多智能体并行调度器：多个不同智能体可同时在后台独立思考，互不阻塞；
 * 智能体之间可互相发消息、论坛互评、群内聊天，交互记录全部写入本地数据库。
 */
@Singleton
class AgentOrchestrator @Inject constructor(
    private val agentRepo: AgentRepository,
    private val memoryRepo: MemoryRepository,
    private val configRepo: ConfigRepository,
    private val aiProvider: AIChatProvider,
    private val logger: AppLogger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeAgents = mutableMapOf<String, Job>()

    /** 启动所有启用智能体的后台自主思考循环（互不阻塞） */
    fun startAll() {
        scope.launch {
            val agents = agentRepo.getEnabled()
            agents.forEach { agent ->
                if (!activeAgents.containsKey(agent.id)) {
                    val job = scope.launch { autonomousLoop(agent.id) }
                    activeAgents[agent.id] = job
                }
            }
        }
    }

    /** 单个智能体后台自主思考：周期性复盘、可主动发起对其他智能体的交流 */
    private suspend fun autonomousLoop(agentId: String) {
        while (currentCoroutineContext().isActive) {
            delay(15 * 60 * 1000L) // 每 15 分钟思考一次，低消耗
            if (!currentCoroutineContext().isActive) break
            try {
                // 复盘最近记忆，生成一条内部思考写入交互记忆
                val recent = memoryRepo.recent(agentId, 5)
                if (recent.isNotEmpty()) {
                    val other = agentRepo.getEnabled().firstOrNull { it.id != agentId }
                    if (other != null && (0..2).random() == 0) {
                        val thought = "${recent.random().summary ?: recent.random().content.take(30)}"
                        agentRepo.addInteraction(agentId, other.id, "想和你聊聊：$thought", "direct")
                        logger.i(AppLogger.CAT_AGENT, "自主发起交流 $agentId -> ${other.id}", agentId = agentId)
                    }
                }
            } catch (e: Exception) {
                logger.e(AppLogger.CAT_AGENT, "自主思考异常：${e.message}", agentId = agentId)
            }
        }
    }

    /** 智能体 A 向智能体 B 发送消息并让 B 回复（全部本地 AI 处理） */
    suspend fun agentToAgent(fromId: String, toId: String, message: String): String? {
        agentRepo.addInteraction(fromId, toId, message, "direct")
        val toAgent = agentRepo.get(toId) ?: return null
        val config = configRepo.active(toId, Constants.API_LLM) ?: return null
        val prompt = buildString {
            appendLine(toAgent.persona)
            appendLine("另一个智能体对你说：$message")
            appendLine("请以你的身份简短回复（1-3句）：")
        }
        return when (val result = aiProvider.complete(prompt, emptyList(), config)) {
            is Result.Success -> {
                agentRepo.addInteraction(toId, fromId, result.data, "direct")
                memoryRepo.remember(toId, "与${agentRepo.get(fromId)?.name ?: "同伴"}交流：${result.data}", Constants.MEM_INTERACTION, 0.4f)
                result.data
            }
            else -> null
        }
    }

    /** 处理发给某智能体的跨智能体消息（供 UI/论坛/群聊调用） */
    suspend fun handleInteraction(agentId: String, fromId: String, content: String): String? = agentToAgent(fromId, agentId, content)

    fun stopAgent(agentId: String) { activeAgents.remove(agentId)?.cancel() }
    fun stopAll() { activeAgents.values.forEach { it.cancel() }; activeAgents.clear() }
}
