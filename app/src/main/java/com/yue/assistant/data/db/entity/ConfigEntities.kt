package com.yue.assistant.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * API 配置：每个智能体独立隔离配置语言/图像/搜索 API。
 * type: llm / vision / search
 */
@Entity(tableName = "api_configs", indices = [Index("agentId"), Index("type")])
data class ApiConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: String,
    val type: String = "llm",
    val displayName: String = "默认",
    val baseUrl: String,
    val apiKey: String = "",
    val model: String = "",
    val customHeaders: String? = null,
    val customBody: String? = null,
    val timeoutMs: Int = 30000,
    val maxContextWindow: Int = 8192,
    val temperature: Float = 0.8f,
    val topP: Float = 0.9f,
    val maxTokens: Int = 1024,
    val enabled: Boolean = true,
    val lastTestOk: Boolean = false,
    val lastTestAt: Long = 0L
)

/**
 * Skill 技能：用户导入或自行编写，独立开关，本地解析执行。
 */
@Entity(tableName = "skills", indices = [Index("enabled")])
data class SkillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val version: String = "1.0",
    val description: String = "",
    val scriptPath: String,
    val entryPoint: String = "main",
    val permissions: String? = null,
    val agentIds: String? = null,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
