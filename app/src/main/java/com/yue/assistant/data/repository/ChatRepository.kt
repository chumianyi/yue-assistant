package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.ChatMessageEntity
import com.yue.assistant.data.db.entity.ChatSessionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.chatDao()
    fun observeSessions(): Flow<List<ChatSessionEntity>> = dao.observeSessions()
    fun observeSessionsByAgent(agentId: String) = dao.observeSessionsByAgent(agentId)
    suspend fun getSession(id: String) = dao.getSession(id)
    suspend fun ensureSession(id: String, agentId: String): ChatSessionEntity {
        return dao.getSession(id) ?: ChatSessionEntity(id, agentId).also { dao.insertSession(it) }
    }
    suspend fun saveSession(s: ChatSessionEntity) = dao.insertSession(s)
    suspend fun touchSession(id: String) = dao.touchSession(id)
    suspend fun deleteSession(id: String) { dao.clearSessionMessages(id); dao.deleteSession(id) }

    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>> = dao.observeMessages(sessionId)
    suspend fun recent(sessionId: String, limit: Int = 40) = dao.getRecentMessages(sessionId, limit)
    suspend fun getMessage(id: Long) = dao.getMessage(id)
    suspend fun add(m: ChatMessageEntity): Long = dao.insertMessage(m)
    suspend fun addAll(messages: List<ChatMessageEntity>) = dao.insertMessages(messages)
    suspend fun update(m: ChatMessageEntity) = dao.updateMessage(m)
    suspend fun deleteMessage(id: Long) = dao.deleteMessage(id)
    suspend fun clearSession(sessionId: String) = dao.clearSessionMessages(sessionId)
    suspend fun interrupt(sessionId: String) = dao.interruptStreaming(sessionId)
    suspend fun search(q: String, limit: Int = 100) = dao.searchMessages(q, limit)
}
