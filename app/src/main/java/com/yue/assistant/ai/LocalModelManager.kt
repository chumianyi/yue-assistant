package com.yue.assistant.ai

import com.yue.assistant.core.Result
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本地模型加载入口（可选功能，非默认方案）：
 * 用户可手动导入 GGUF 等格式权重文件，自行开启本地语言模型 / 图片模型运行模式。
 * 默认走 API；本地模式仅作为附加选项。推理通过 Python 核心（llama.cpp 绑定）执行。
 */
@Singleton
class LocalModelManager @Inject constructor(
    private val fileManager: LocalFileManager,
    private val prefs: SettingsDataStore,
    private val pythonBridge: com.yue.assistant.python.PythonBridge,
    private val logger: AppLogger
) {
    suspend fun isLocalLlmEnabled(): Boolean = prefs.getOnce(SettingsDataStore.Keys.LOCAL_LLM_ENABLED, false)
    suspend fun localLlmPath(): String = prefs.getOnce(SettingsDataStore.Keys.LOCAL_LLM_PATH, "")

    /** 导入本地 GGUF 模型文件（仅复制到本机私有目录） */
    suspend fun importModel(source: android.net.Uri, displayName: String): Result<File> = withContext(Dispatchers.IO) {
        val file = fileManager.importFromUri(source, fileManager.modelsDir, displayName)
        if (file != null) Result.Success(file) else Result.Failure(IllegalStateException("模型文件导入失败"))
    }

    /** 列出已导入的本地模型 */
    fun listModels(): List<File> = fileManager.listFiles(fileManager.modelsDir).filter { it.extension in listOf("gguf", "bin", "onnx", "tflite") }

    suspend fun enableLocalLlm(enable: Boolean, path: String = "") {
        prefs.setBoolean(SettingsDataStore.Keys.LOCAL_LLM_ENABLED, enable)
        if (path.isNotBlank()) prefs.setString(SettingsDataStore.Keys.LOCAL_LLM_PATH, path)
    }

    /** 本地语言模型推理（委托 Python 核心，含低内存保护） */
    suspend fun complete(systemPrompt: String, history: List<AIChatProvider.ChatTurn>, onChunk: ((String) -> Unit)?): Result<String> = withContext(Dispatchers.IO) {
        val path = localLlmPath()
        if (path.isBlank() || !File(path).exists()) {
            return@withContext Result.Failure(IllegalStateException("本地模型文件不存在，请先导入 GGUF 权重"))
        }
        try {
            val prompt = buildString {
                appendLine(systemPrompt)
                history.forEach { appendLine("${it.role}: ${it.content}") }
                append("assistant: ")
            }
            val result = pythonBridge.runLocalLlm(path, prompt, 512)
            logger.i(AppLogger.CAT_API, "本地 GGUF 推理完成")
            onChunk?.invoke(result)
            Result.Success(result)
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_API, "本地模型推理失败：${e.message}")
            Result.Failure(e)
        }
    }
}
