package com.yue.assistant.python

import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.yue.assistant.core.Result
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Kotlin 与 Python 智能体核心的桥接层（Chaquopy）。
 * 核心业务逻辑由 Python 实现，仅在本地进程内通信，无网络、无服务器。
 */
@Singleton
class PythonBridge @Inject constructor(private val logger: AppLogger) {

    private val python: Python? by lazy {
        try {
            if (!Python.isStarted()) {
                val app = com.yue.assistant.YueApplication.getInstance()
                Python.start(AndroidPlatform(app))
            }
            Python.getInstance()
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_SYSTEM, "Python 运行时初始化失败：${e.message}")
            null
        }
    }

    private fun module(name: String) = python?.getModule(name)

    /** 调用 Python 对话预处理：意图识别、Prompt 增强 */
    suspend fun preprocess(persona: String = "", userText: String): String = withContext(Dispatchers.IO) {
        try {
            module("yue_agent.dialogue")?.callAttr("preprocess", persona, userText)?.toString() ?: userText
        } catch (e: Exception) { userText }
    }

    /** 调用 Python 任务规划：拆解用户复杂需求 */
    suspend fun planSteps(goal: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val json = module("yue_agent.planner")?.callAttr("plan_steps", goal)?.toString().orEmpty()
            parseStringList(json)
        } catch (e: Exception) { emptyList() }
    }

    /** 调用 Python 情绪计算 */
    suspend fun computeEmotion(currentMood: String, valence: Float, userText: String): String = withContext(Dispatchers.IO) {
        try {
            module("yue_agent.emotion")?.callAttr("compute", currentMood, valence, userText)?.toString() ?: "calm"
        } catch (e: Exception) { "calm" }
    }

    /** 调用 Python 变量抽取，返回 JSON 数组 */
    suspend fun extractVariables(text: String): String = withContext(Dispatchers.IO) {
        try { module("yue_agent.variables")?.callAttr("extract", text)?.toString().orEmpty() }
        catch (e: Exception) { "[]" }
    }

    /** 本地 GGUF 模型推理（可选功能） */
    suspend fun runLocalLlm(modelPath: String, prompt: String, maxTokens: Int): String = withContext(Dispatchers.IO) {
        try { module("yue_agent.local_model")?.callAttr("generate", modelPath, prompt, maxTokens)?.toString().orEmpty() }
        catch (e: Exception) { throw e }
    }

    /** 本地 TTS 推理（可选功能） */
    suspend fun runLocalTts(modelPath: String, text: String) = withContext(Dispatchers.IO) {
        try { module("yue_agent.local_model")?.callAttr("synthesize", modelPath, text) } catch (e: Exception) {}
    }

    /** 本地 ASR 推理（可选功能） */
    suspend fun runLocalAsr(modelPath: String, audioPath: String): String = withContext(Dispatchers.IO) {
        try { module("yue_agent.local_model")?.callAttr("transcribe", modelPath, audioPath)?.toString().orEmpty() }
        catch (e: Exception) { "" }
    }

    /** 生成论坛/群聊 AI 内容 */
    suspend fun generateSocialContent(persona: String, context: String): String = withContext(Dispatchers.IO) {
        try { module("yue_agent.social")?.callAttr("generate", persona, context)?.toString().orEmpty() }
        catch (e: Exception) { "" }
    }

    /** 在本地 Python 运行时执行用户编写的 Skill 脚本（无远端解析） */
    suspend fun executeSkillScript(script: String, entryPoint: String, params: String): String = withContext(Dispatchers.IO) {
        try {
            module("yue_agent.skill_runtime")?.callAttr("run_script", script, entryPoint, params)?.toString().orEmpty()
                ?: "技能脚本执行环境不可用"
        } catch (e: Exception) { "技能执行失败：${e.message}" }
    }

    private fun parseStringList(json: String): List<String> = try {
        val arr = org.json.JSONArray(json)
        (0 until arr.length()).map { arr.getString(it) }
    } catch (e: Exception) { emptyList() }
}
