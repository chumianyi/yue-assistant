package com.yue.assistant.data.repository

import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.db.entity.ApiConfigEntity
import com.yue.assistant.data.db.entity.SkillEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfigRepository @Inject constructor(private val db: YueDatabase) {
    private val dao get() = db.configDao()
    fun observeConfigs(agentId: String): Flow<List<ApiConfigEntity>> = dao.observeConfigs(agentId)
    suspend fun active(agentId: String, type: String) = dao.getActive(agentId, type)
    suspend fun byType(agentId: String, type: String) = dao.getByType(agentId, type)
    suspend fun getConfig(id: Long) = dao.getById(id)
    suspend fun saveConfig(c: ApiConfigEntity): Long = dao.insert(c)
    suspend fun updateConfig(c: ApiConfigEntity) = dao.update(c)
    suspend fun deleteConfig(c: ApiConfigEntity) = dao.delete(c)
    suspend fun markTested(id: Long, ok: Boolean) = dao.updateTestResult(id, ok)

    fun observeSkills(): Flow<List<SkillEntity>> = dao.observeSkills()
    suspend fun enabledSkills() = dao.getEnabledSkills()
    suspend fun getSkill(id: String) = dao.getSkill(id)
    suspend fun saveSkill(s: SkillEntity) = dao.insertSkill(s)
    suspend fun updateSkill(s: SkillEntity) = dao.updateSkill(s)
    suspend fun deleteSkill(s: SkillEntity) = dao.deleteSkill(s)
    suspend fun setSkillEnabled(id: String, enabled: Boolean) = dao.setSkillEnabled(id, enabled)
}
