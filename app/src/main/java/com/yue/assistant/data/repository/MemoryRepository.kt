package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.MemoryEntity
import com.yue.assistant.data.db.entity.VariableMemoryEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MemoryRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.memoryDao()

    fun observe(agentId: String): Flow<List<MemoryEntity>> = dao.observeByAgent(agentId)
    fun observeByType(agentId: String, type: String): Flow<List<MemoryEntity>> = dao.observeByType(agentId, type)
    suspend fun recent(agentId: String, limit: Int = 50) = dao.getRecent(agentId, limit)
    suspend fun byType(agentId: String, type: String, limit: Int = 50) = dao.getByType(agentId, type, limit)
    suspend fun get(id: Long) = dao.getById(id)
    suspend fun search(agentId: String, q: String) = dao.search(agentId, q)
    suspend fun add(memory: MemoryEntity): Long = dao.insert(memory)
    suspend fun update(memory: MemoryEntity) = dao.update(memory)
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun clear(agentId: String) = dao.clearByAgent(agentId)
    suspend fun clearAll() = dao.clearAll()
    suspend fun touch(id: Long) = dao.touch(id)
    suspend fun archive(id: Long) = dao.archive(id)
    suspend fun count(agentId: String) = dao.count(agentId)
    suspend fun expired() = dao.getExpired()

    suspend fun remember(agentId: String, content: String, type: String, importance: Float = 0.5f, tags: String? = null, summary: String? = null): Long =
        dao.insert(MemoryEntity(agentId = agentId, type = type, content = content, importance = importance, tags = tags, summary = summary))

    fun observeVariables(agentId: String): Flow<List<VariableMemoryEntity>> = dao.observeVariables(agentId)
    suspend fun variables(agentId: String) = dao.getVariables(agentId)
    suspend fun variable(agentId: String, key: String) = dao.getVariable(agentId, key)
    suspend fun setVariable(agentId: String, key: String, value: String, category: String = "general", confidence: Float = 1f) =
        dao.upsertVariable(VariableMemoryEntity(agentId, key, value, category, confidence))
    suspend fun deleteVariable(agentId: String, key: String) = dao.deleteVariable(agentId, key)
    suspend fun clearVariables(agentId: String) = dao.clearVariables(agentId)
}
