package com.yue.assistant.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 智能体档案实体。每个智能体拥有唯一 ID、人设、形象、主页信息与主题背景。
 * 所有数据仅存本机 Room 数据库。
 */
@Entity(tableName = "agents", indices = [Index("enabled"), Index("isDefault")])
data class AgentEntity(
    @PrimaryKey val id: String,
    val name: String,
    val persona: String = "",
    val avatarPath: String? = null,
    val description: String? = null,
    val institution: String? = null,
    val age: Int? = null,
    val birthday: String? = null,
    val statusText: String? = null,
    val greeting: String? = null,
    val backgroundType: String = "static",
    val backgroundPath: String? = null,
    val backgroundFrames: String? = null,
    val isDefault: Boolean = false,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

/**
 * 智能体情绪状态，保存到该智能体本地档案中，供情绪模拟模块读写。
 */
@Entity(tableName = "agent_emotion")
data class EmotionEntity(
    @PrimaryKey val agentId: String,
    val mood: String = "calm",
    val valence: Float = 0f,
    val arousal: Float = 0.3f,
    val historyJson: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)

/**
 * 智能体之间交互记录（互相发消息、论坛互评、群内聊天）。
 */
@Entity(tableName = "agent_interactions", indices = [Index("fromAgentId"), Index("toAgentId")])
data class AgentInteractionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromAgentId: String,
    val toAgentId: String,
    val content: String,
    val channel: String = "direct",
    val refId: Long? = null,
    val read: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
