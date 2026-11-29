package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {
    @Query("SELECT * FROM agents ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<AgentEntity>>

    @Query("SELECT * FROM agents ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<AgentEntity>

    @Query("SELECT * FROM agents WHERE id = :id")
    suspend fun getById(id: String): AgentEntity?

    @Query("SELECT * FROM agents WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefault(): AgentEntity?

    @Query("SELECT * FROM agents WHERE enabled = 1")
    suspend fun getEnabled(): List<AgentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(agent: AgentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(agents: List<AgentEntity>)

    @Update
    suspend fun update(agent: AgentEntity)

    @Delete
    suspend fun delete(agent: AgentEntity)

    @Query("DELETE FROM agents WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE agents SET isDefault = 0")
    suspend fun clearDefault()

    @Query("UPDATE agents SET isDefault = 1, updatedAt = :now WHERE id = :id")
    suspend fun setDefault(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE agents SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE agents SET updatedAt = :now WHERE id = :id")
    suspend fun touch(id: String, now: Long = System.currentTimeMillis())

    // 情绪
    @Query("SELECT * FROM agent_emotion WHERE agentId = :agentId")
    fun observeEmotion(agentId: String): Flow<EmotionEntity?>

    @Query("SELECT * FROM agent_emotion WHERE agentId = :agentId")
    suspend fun getEmotion(agentId: String): EmotionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmotion(emotion: EmotionEntity)

    // 智能体交互
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInteraction(interaction: AgentInteractionEntity)

    @Query("SELECT * FROM agent_interactions WHERE fromAgentId = :id OR toAgentId = :id ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getInteractions(id: String, limit: Int = 100): List<AgentInteractionEntity>

    @Query("UPDATE agent_interactions SET read = 1 WHERE id = :id")
    suspend fun markInteractionRead(id: Long)

    @Query("DELETE FROM agent_interactions WHERE createdAt < :before")
    suspend fun cleanOldInteractions(before: Long)

    // ===== 凝聚同步全量查询 =====
    @Query("SELECT * FROM agent_emotion")
    suspend fun getAllEmotions(): List<EmotionEntity>

    @Query("SELECT * FROM agent_interactions")
    suspend fun getAllInteractions(): List<AgentInteractionEntity>
}
