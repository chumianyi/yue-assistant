package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.TaskEntity
import com.yue.assistant.data.db.entity.TaskStepEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.taskDao()
    fun observeAll(): Flow<List<TaskEntity>> = dao.observeAll()
    fun observeByAgent(agentId: String) = dao.observeByAgent(agentId)
    suspend fun due() = dao.getDue()
    suspend fun pending() = dao.getPending()
    suspend fun get(id: Long) = dao.getById(id)
    suspend fun add(t: TaskEntity): Long = dao.insert(t)
    suspend fun update(t: TaskEntity) = dao.update(t)
    suspend fun delete(t: TaskEntity) = dao.delete(t)
    suspend fun setStatus(id: Long, status: String) = dao.updateStatus(id, status)
    suspend fun complete(id: Long) = dao.complete(id)
    suspend fun cleanCompleted(before: Long) = dao.cleanCompleted(before)
    suspend fun saveSteps(steps: List<TaskStepEntity>) = dao.insertSteps(steps)
    suspend fun steps(taskId: Long) = dao.getSteps(taskId)
    suspend fun updateStep(id: Long, status: String, result: String? = null) = dao.updateStep(id, status, result)
}
