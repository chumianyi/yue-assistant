package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY triggerAt ASC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE agentId = :agentId ORDER BY triggerAt ASC")
    fun observeByAgent(agentId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status IN ('pending','running') AND triggerAt IS NOT NULL AND triggerAt <= :now ORDER BY triggerAt ASC")
    suspend fun getDue(now: Long = System.currentTimeMillis()): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE status = 'pending'")
    suspend fun getPending(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("UPDATE tasks SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE tasks SET status = 'done', completedAt = :now WHERE id = :id")
    suspend fun complete(id: Long, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE completedAt IS NOT NULL AND completedAt < :before")
    suspend fun cleanCompleted(before: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<TaskStepEntity>)

    @Query("SELECT * FROM task_steps WHERE taskId = :taskId ORDER BY stepIndex ASC")
    suspend fun getSteps(taskId: Long): List<TaskStepEntity>

    @Query("UPDATE task_steps SET status = :status, result = :result WHERE id = :id")
    suspend fun updateStep(id: Long, status: String, result: String? = null)
}
