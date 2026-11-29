package com.yue.assistant.agent

import com.yue.assistant.ai.AIChatProvider
import com.yue.assistant.core.AppEvent
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.data.db.entity.ApiConfigEntity
import com.yue.assistant.data.db.entity.ChatMessageEntity
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.data.repository.ChatRepository
import com.yue.assistant.data.repository.ConfigRepository
import com.yue.assistant.data.repository.MemoryRepository
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 对话管理器：
 * 1) 智能体可一次性输出多条独立消息；
 * 2) 用户可在 AI 生成中继续输入，新消息会立刻终止上一轮生成，
 *    把未完成上下文连同新输入合并重新发起请求；
 * 3) 支持连续输入多条消息（3/4/5/6+），每次提交都中断上一轮并合并全部上下文。
 */
@Singleton
class ConversationManager @Inject constructor(
    private val chatRepo: ChatRepository,
    private val agentRepo: AgentRepository,
    private val memoryRepo: MemoryRepository,
    private val configRepo: ConfigRepository,
    private val emotionEngine: EmotionEngine,
    private val variableExtractor: VariableExtractor,
    private val aiProvider: AIChatProvider,
    private val logger: AppLogger
) {
    /** 每个会话当前正在运行的生成任务 */
    private val runningJobs = mutableMapOf<String, Job>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** 流式输出状态，UI 观察此状态实时显示 */
    private val _streaming = MutableStateFlow<StreamState>(StreamState.Idle)
    val streaming: StateFlow<StreamState> = _streaming

    sealed class StreamState {
        object Idle : StreamState()
        data class Streaming(val sessionId: String, val text: String) : StreamState()
        data class Error(val sessionId: String, val message: String) : StreamState()
    }

    /**
     * 用户发送消息。若该会话上一轮仍在生成则立即中断，并把未完成的上下文合并。
     * @param text 用户输入（可连续多次调用，每次都中断上一轮）
     */
    fun sendMessage(sessionId: String, agentId: String, text: String) {
        // 1. 中断上一轮生成
        runningJobs[sessionId]?.let { job ->
            job.cancel(CancellationException("用户新输入，中断上一轮生成"))
            logger.i(AppLogger.CAT_AGENT, "中断会话 $sessionId 的上一轮生成", agentId = agentId)
        }
        aiProvider.cancelCurrent()

        // 2. 中断旧会话 + 保存用户消息（interrupt 为 suspend，需在协程内调用）
        scope.launch {
            chatRepo.interrupt(sessionId)
            chatRepo.add(ChatMessageEntity(sessionId = sessionId, agentId = agentId, role = Constants.ROLE_USER, content = text))
            chatRepo.touchSession(sessionId)

            // 3. 合并全部未完成上下文 + 新输入
            val history = chatRepo.recent(sessionId, 60).reversed()
            val mergedContext = buildContext(history)

            // 4. 情绪感知 + 变量提取（本地）
            val emotion = emotionEngine.perceiveAndUpdate(agentId, text)
            variableExtractor.extractAndStore(agentId, text)

            // 5. 构建 Prompt 并发起 AI 请求
            val agent = agentRepo.get(agentId)
            val systemPrompt = buildSystemPrompt(agentId, emotion)
            val llmConfig = configRepo.active(agentId, Constants.API_LLM)

            val job = scope.launch {
                when (val result = aiProvider.complete(systemPrompt, mergedContext, llmConfig) { chunk ->
                    _streaming.value = StreamState.Streaming(sessionId, chunk)
                }) {
                    is Result.Success -> {
                        _streaming.value = StreamState.Idle
                        // 6. 拆分为多条独立消息输出
                        val messages = splitIntoMessages(result.data)
                        val batchId = UUID.randomUUID().toString()
                        messages.forEachIndexed { idx, content ->
                            chatRepo.add(ChatMessageEntity(
                                sessionId = sessionId, agentId = agentId,
                                role = Constants.ROLE_ASSISTANT, content = content,
                                batchId = batchId, batchIndex = idx, status = "sent"
                            ))
                            AppEvent.emit(AppEvent.Event.AgentMessage(agentId, content, batchId))
                        }
                        // 7. 把本轮对话写入短期记忆
                        memoryRepo.remember(agentId, "用户：$text\n小C：${result.data}", Constants.MEM_SHORT, 0.3f)
                        logger.i(AppLogger.CAT_AGENT, "生成完成，拆分为 ${messages.size} 条消息", agentId = agentId)
                    }
                    is Result.Failure -> {
                        _streaming.value = StreamState.Error(sessionId, result.message)
                        logger.e(AppLogger.CAT_AGENT, "生成失败：${result.message}", agentId = agentId)
                    }
                    is Result.Loading -> {}
                }
            }
            runningJobs[sessionId] = job
            job.invokeOnCompletion { if (runningJobs[sessionId] === job) runningJobs.remove(sessionId) }
        }
    }

    /** 连续输入多条消息：一次性传入列表，逐条处理（每条都会中断上一条） */
    fun sendMessages(sessionId: String, agentId: String, texts: List<String>) {
        texts.forEach { sendMessage(sessionId, agentId, it) }
    }

    /** 把历史消息转换成 AI 上下文；中断残留的 streaming 消息不会作为已完成回复 */
    private fun buildContext(history: List<ChatMessageEntity>): List<AIChatProvider.ChatTurn> =
        history.filter { it.status != "interrupted" && it.content.isNotBlank() }
            .map { AIChatProvider.ChatTurn(it.role, it.content) }

    private suspend fun buildSystemPrompt(agentId: String, emotion: com.yue.assistant.data.db.entity.EmotionEntity): String {
        val agent = agentRepo.get(agentId)
        val persona = agent?.persona ?: "你是贴心助手小C"
        val emotionHint = emotionEngine.promptHint(emotion)
        val variables = variableExtractor.describeForPrompt(agentId)
        val longMemory = memoryRepo.byType(agentId, Constants.MEM_LONG, 12)
            .joinToString("\n") { "- ${it.summary ?: it.content}" }
        return buildString {
            appendLine(persona)
            appendLine(emotionHint)
            if (variables.isNotBlank()) appendLine("【你记住的关于用户的信息】\n$variables")
            if (longMemory.isNotBlank()) appendLine("【长期记忆】\n$longMemory")
            appendLine("【输出要求】你可以输出一条或多条独立消息；若要输出多条，用换行符「|||」分隔每条消息。用口语化中文回复，像日常聊天。")
        }
    }

    /** 把 AI 输出按分隔符拆成多条独立消息（若无分隔符则整段作为一条） */
    private fun splitIntoMessages(text: String): List<String> {
        val parts = text.split("|||").map { it.trim() }.filter { it.isNotBlank() }
        return if (parts.isEmpty()) listOf(text.trim()).filter { it.isNotBlank() } else parts
    }

    fun isGenerating(sessionId: String): Boolean = runningJobs[sessionId]?.isActive == true
}
