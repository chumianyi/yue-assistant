package com.yue.assistant.agent

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.yue.assistant.data.db.entity.TaskEntity
import com.yue.assistant.data.db.entity.TaskStepEntity
import com.yue.assistant.data.repository.TaskRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 任务规划子系统：把用户复杂需求拆解为多步子任务，依次执行；
 * 任务队列持久化在本地数据库，进程被清除后到达触发时间仍能继续。
 */
@Singleton
class TaskPlanner @Inject constructor(private val taskRepo: TaskRepository) {
    private val gson = Gson()

    /** 基于规则的任务拆解（无 API 时的本地兜底规划），LLM 可返回结构化步骤覆盖 */
    suspend fun createPlan(
        agentId: String,
        title: String,
        description: String,
        triggerAt: Long? = null,
        repeatRule: String? = null,
        steps: List<String>? = null
    ): Long {
        val taskId = taskRepo.add(TaskEntity(
            agentId = agentId, title = title, description = description,
            triggerAt = triggerAt, repeatRule = repeatRule
        ))
        val resolvedSteps = steps ?: decomposeLocally(description)
        taskRepo.saveSteps(resolvedSteps.mapIndexed { idx, desc ->
            TaskStepEntity(taskId = taskId, stepIndex = idx, description = desc)
        })
        return taskId
    }

    /** 本地规则拆解：识别「然后」「再」「接着」「第一步」等连接词 */
    private fun decomposeLocally(text: String): List<String> {
        val segments = text.split(Regex("[，,。；;]|(然后)|(接着)|(之后)|(再)|(第一步)|(第二步)"))
            .map { it.trim() }.filter { it.length > 1 && !it.matches(Regex("(然后|接着|之后|再|第一步|第二步)")) }
        return if (segments.size > 1) segments else listOf("理解需求：「$text」", "制定执行方案", "执行并反馈结果")
    }

    /** 应用 LLM 返回的结构化步骤（JSON 数组字符串） */
    suspend fun applyLlmSteps(taskId: Long, stepsJson: String): Boolean = try {
        val list: List<String> = gson.fromJson(stepsJson, object : TypeToken<List<String>>() {}.type)
        if (list.isEmpty()) false else {
            taskRepo.saveSteps(list.mapIndexed { idx, desc -> TaskStepEntity(taskId = taskId, stepIndex = idx, description = desc) })
            true
        }
    } catch (e: Exception) { false }

    suspend fun nextPendingStep(taskId: Long): TaskStepEntity? = taskRepo.steps(taskId).firstOrNull { it.status == "pending" }
    suspend fun completeStep(id: Long, result: String? = null) = taskRepo.updateStep(id, "done", result)
    suspend fun failStep(id: Long, reason: String) = taskRepo.updateStep(id, "failed", reason)
    suspend fun markRunning(taskId: Long) = taskRepo.setStatus(taskId, "running")
    suspend fun complete(taskId: Long) = taskRepo.complete(taskId)
    suspend fun steps(taskId: Long) = taskRepo.steps(taskId)
}
