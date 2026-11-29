package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE agentId = :agentId ORDER BY updatedAt DESC")
    fun observeSessionsByAgent(agentId: String): Flow<List<ChatSessionEntity>>

    @Query("SELECT * FROM chat_sessions WHERE id = :id")
    suspend fun getSession(id: String): ChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity)

    @Update
    suspend fun updateSession(session: ChatSessionEntity)

    @Query("DELETE FROM chat_sessions WHERE id = :id")
    suspend fun deleteSession(id: String)

    @Query("UPDATE chat_sessions SET updatedAt = :now WHERE id = :id")
    suspend fun touchSession(id: String, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeMessages(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentMessages(sessionId: String, limit: Int = 40): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE id = :id")
    suspend fun getMessage(id: Long): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE batchId = :batchId ORDER BY batchIndex ASC")
    suspend fun getBatch(batchId: String): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessages(messages: List<ChatMessageEntity>)

    @Update
    suspend fun updateMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun clearSessionMessages(sessionId: String)

    @Query("UPDATE chat_messages SET status = 'interrupted' WHERE sessionId = :sessionId AND status = 'streaming'")
    suspend fun interruptStreaming(sessionId: String)

    @Query("SELECT * FROM chat_messages WHERE content LIKE '%' || :q || '%' ORDER BY createdAt DESC LIMIT :limit")
    suspend fun searchMessages(q: String, limit: Int = 100): List<ChatMessageEntity>
}
