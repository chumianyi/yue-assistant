package com.yue.assistant.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 通用记忆实体。type 区分：
 * short_term(短期会话记忆) / long_term(长期用户档案记忆) /
 * event(事件任务记忆) / interaction(智能体交互记忆)
 */
@Entity(tableName = "memories", indices = [Index("agentId"), Index("type"), Index("createdAt")])
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: String,
    val type: String = "short_term",
    val content: String,
    val summary: String? = null,
    val tags: String? = null,
    val importance: Float = 0.5f,
    val sourceSessionId: String? = null,
    val relatedAgentId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val accessCount: Int = 0,
    val expiresAt: Long? = null,
    val isArchived: Boolean = false
)

/**
 * 变量记忆：用户偏好、习惯、忌口、作息、爱好等碎片化信息，自动归档到用户档案。
 */
@Entity(tableName = "variable_memories", indices = [Index("agentId")],
    primaryKeys = ["agentId", "key"])
data class VariableMemoryEntity(
    val agentId: String,
    val key: String,
    val value: String,
    val category: String = "general",
    val confidence: Float = 1f,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * 会话消息：短期会话记忆的载体，同时支持一条回复拆成多条独立消息。
 */
@Entity(tableName = "chat_messages", indices = [Index("sessionId"), Index("agentId"), Index("createdAt")])
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val agentId: String,
    val role: String = "user",
    val content: String,
    val batchId: String? = null,
    val batchIndex: Int = 0,
    val quoteId: Long? = null,
    val attachments: String? = null,
    val status: String = "sent",
    val createdAt: Long = System.currentTimeMillis(),
    val isTtsPlayed: Boolean = false
)

/**
 * 会话分组元数据。
 */
@Entity(tableName = "chat_sessions", indices = [Index("agentId")])
data class ChatSessionEntity(
    @PrimaryKey val id: String,
    val agentId: String,
    val title: String = "新对话",
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
