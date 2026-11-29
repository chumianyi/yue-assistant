package com.yue.assistant.ai

import com.yue.assistant.core.Result
import com.yue.assistant.data.db.entity.ApiConfigEntity

/**
 * AI 对话能力抽象接口，由 LlmClient / LocalModelManager 实现。
 * Kotlin 核心通过此接口调用，不关心底层是 API 还是本地 GGUF 模型。
 */
interface AIChatProvider {
    /** 一次性对话补全 */
    suspend fun complete(
        systemPrompt: String,
        history: List<ChatTurn>,
        config: ApiConfigEntity?,
        onChunk: ((String) -> Unit)? = null
    ): Result<String>

    /** 测试配置连通性 */
    suspend fun testConnection(config: ApiConfigEntity): Result<String>

    /** 取消当前正在进行的请求（打断机制） */
    fun cancelCurrent()

    data class ChatTurn(val role: String, val content: String)
}
