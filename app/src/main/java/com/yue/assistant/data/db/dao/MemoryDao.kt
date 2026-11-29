package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memories WHERE agentId = :agentId AND isArchived = 0 ORDER BY importance DESC, createdAt DESC")
    fun observeByAgent(agentId: String): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE agentId = :agentId AND type = :type AND isArchived = 0 ORDER BY createdAt DESC")
    fun observeByType(agentId: String, type: String): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE agentId = :agentId AND isArchived = 0 ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecent(agentId: String, limit: Int = 50): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE agentId = :agentId AND type = :type AND isArchived = 0 ORDER BY importance DESC, lastAccessedAt DESC LIMIT :limit")
    suspend fun getByType(agentId: String, type: String, limit: Int = 50): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE id = :id")
    suspend fun getById(id: Long): MemoryEntity?

    @Query("SELECT * FROM memories WHERE agentId = :agentId AND (content LIKE '%' || :q || '%' OR summary LIKE '%' || :q || '%') ORDER BY importance DESC")
    suspend fun search(agentId: String, q: String): List<MemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memory: MemoryEntity): Long

    @Update
    suspend fun update(memory: MemoryEntity)

    @Delete
    suspend fun delete(memory: MemoryEntity)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM memories WHERE agentId = :agentId")
    suspend fun clearByAgent(agentId: String)

    @Query("DELETE FROM memories")
    suspend fun clearAll()

    @Query("UPDATE memories SET accessCount = accessCount + 1, lastAccessedAt = :now WHERE id = :id")
    suspend fun touch(id: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE memories SET isArchived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("SELECT COUNT(*) FROM memories WHERE agentId = :agentId")
    suspend fun count(agentId: String): Int

    @Query("SELECT * FROM memories WHERE expiresAt IS NOT NULL AND expiresAt < :now")
    suspend fun getExpired(now: Long = System.currentTimeMillis()): List<MemoryEntity>

    // 变量记忆
    @Query("SELECT * FROM variable_memories WHERE agentId = :agentId ORDER BY updatedAt DESC")
    fun observeVariables(agentId: String): Flow<List<VariableMemoryEntity>>

    @Query("SELECT * FROM variable_memories WHERE agentId = :agentId")
    suspend fun getVariables(agentId: String): List<VariableMemoryEntity>

    @Query("SELECT * FROM variable_memories WHERE agentId = :agentId AND `key` = :key")
    suspend fun getVariable(agentId: String, key: String): VariableMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVariable(variable: VariableMemoryEntity)

    @Query("DELETE FROM variable_memories WHERE agentId = :agentId AND `key` = :key")
    suspend fun deleteVariable(agentId: String, key: String)

    @Query("DELETE FROM variable_memories WHERE agentId = :agentId")
    suspend fun clearVariables(agentId: String)

    // ===== 凝聚同步全量查询 =====
    @Query("SELECT * FROM memories")
    suspend fun getAllMemories(): List<MemoryEntity>

    @Query("SELECT * FROM variable_memories")
    suspend fun getAllVariables(): List<VariableMemoryEntity>
}
