package com.yue.assistant.data.db.dao

import androidx.room.*
import com.yue.assistant.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ConfigDao {
    @Query("SELECT * FROM api_configs WHERE agentId = :agentId ORDER BY type ASC")
    fun observeConfigs(agentId: String): Flow<List<ApiConfigEntity>>

    @Query("SELECT * FROM api_configs WHERE agentId = :agentId AND type = :type AND enabled = 1 ORDER BY id DESC LIMIT 1")
    suspend fun getActive(agentId: String, type: String): ApiConfigEntity?

    @Query("SELECT * FROM api_configs WHERE agentId = :agentId AND type = :type")
    suspend fun getByType(agentId: String, type: String): List<ApiConfigEntity>

    @Query("SELECT * FROM api_configs WHERE id = :id")
    suspend fun getById(id: Long): ApiConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(config: ApiConfigEntity): Long

    @Update
    suspend fun update(config: ApiConfigEntity)

    @Delete
    suspend fun delete(config: ApiConfigEntity)

    @Query("UPDATE api_configs SET lastTestOk = :ok, lastTestAt = :now WHERE id = :id")
    suspend fun updateTestResult(id: Long, ok: Boolean, now: Long = System.currentTimeMillis())

    @Query("SELECT * FROM skills ORDER BY name ASC")
    fun observeSkills(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE enabled = 1")
    suspend fun getEnabledSkills(): List<SkillEntity>

    @Query("SELECT * FROM skills WHERE id = :id")
    suspend fun getSkill(id: String): SkillEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSkill(skill: SkillEntity)

    @Update
    suspend fun updateSkill(skill: SkillEntity)

    @Delete
    suspend fun deleteSkill(skill: SkillEntity)

    @Query("UPDATE skills SET enabled = :enabled WHERE id = :id")
    suspend fun setSkillEnabled(id: String, enabled: Boolean)

    // ===== 凝聚同步全量查询 =====
    @Query("SELECT * FROM api_configs")
    suspend fun getAllConfigs(): List<ApiConfigEntity>

    @Query("SELECT * FROM skills")
    suspend fun getAllSkills(): List<SkillEntity>
}
