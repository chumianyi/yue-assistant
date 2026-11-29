package com.yue.assistant.capability

import com.google.gson.Gson
import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.data.db.entity.SkillEntity
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.data.repository.ConfigRepository
import com.yue.assistant.python.PythonBridge
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 自定义 Skill 技能系统：用户可导入或自行编写技能，每个技能独立开关，
 * 脚本全部在本地解析执行（通过 Python 运行时），不需要远端服务器解析。
 */
@Singleton
class SkillEngine @Inject constructor(
    private val configRepo: ConfigRepository,
    private val fileManager: LocalFileManager,
    private val pythonBridge: PythonBridge,
    private val permissionGuard: PermissionGuard,
    private val logger: AppLogger
) {
    private val gson = Gson()

    /** 导入技能脚本（本地保存） */
    suspend fun importSkill(name: String, scriptContent: String): Result<SkillEntity> = withContext(Dispatchers.IO) {
        try {
            val id = "skill_${System.currentTimeMillis()}"
            val file = File(fileManager.skillsDir, "$id.py")
            file.writeText(scriptContent)
            val skill = SkillEntity(id = id, name = name, scriptPath = file.absolutePath)
            configRepo.saveSkill(skill)
            logger.i(AppLogger.CAT_SKILL, "导入技能：$name")
            Result.Success(skill)
        } catch (e: Exception) { Result.Failure(e) }
    }

    suspend fun setEnabled(id: String, enabled: Boolean) = configRepo.setSkillEnabled(id, enabled)
    suspend fun allSkills() = configRepo.observeSkills()

    /** 执行技能（带权限校验，本地解析执行） */
    suspend fun execute(skill: SkillEntity, params: String, agentId: String): Result<String> = withContext(Dispatchers.IO) {
        if (!permissionGuard.request(Constants.PERM_SKILL_EXEC, "允许执行技能「${skill.name}」？", agentId))
            return@withContext Result.Failure(SecurityException("用户拒绝"))
        try {
            val script = File(skill.scriptPath).readText()
            // 通过 Python 运行时在本地执行脚本的 entryPoint 函数
            val result = pythonBridge.executeSkillScript(script, skill.entryPoint, params)
            logger.i(AppLogger.CAT_SKILL, "技能执行完成：${skill.name}", agentId = agentId)
            Result.Success(result)
        } catch (e: Exception) { logger.e(AppLogger.CAT_SKILL, "技能执行失败：${e.message}"); Result.Failure(e) }
    }

    /** 删除技能（同时删除本地脚本文件） */
    suspend fun deleteSkill(skill: SkillEntity) {
        try { File(skill.scriptPath).delete() } catch (_: Exception) {}
        configRepo.deleteSkill(skill)
    }
}
