package com.yue.assistant.ai

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.yue.assistant.core.Result
import com.yue.assistant.data.db.entity.ApiConfigEntity
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 语言模型 API 客户端：支持用户为每套配置自定义请求头、请求体、超时、上下文窗口、
 * 采样参数。默认走用户配置的 API；也可切换为本地 GGUF 模型（LocalModelManager）。
 * 注意：只调用用户主动配置的接口，绝不上传隐私数据到任何自建服务器。
 */
@Singleton
class LlmClient @Inject constructor(
    private val logger: AppLogger,
    private val localModel: LocalModelManager
) : AIChatProvider {

    private val gson = Gson()
    private var currentCall: Call? = null

    override fun cancelCurrent() {
        currentCall?.cancel()
        currentCall = null
    }

    override suspend fun complete(
        systemPrompt: String,
        history: List<AIChatProvider.ChatTurn>,
        config: ApiConfigEntity?,
        onChunk: ((String) -> Unit)?
    ): Result<String> = withContext(Dispatchers.IO) {
        // 若用户开启了本地模型，优先走本地推理
        if (localModel.isLocalLlmEnabled()) {
            return@withContext localModel.complete(systemPrompt, history, onChunk)
        }
        if (config == null || config.baseUrl.isBlank()) {
            return@withContext Result.Failure(IllegalArgumentException("未配置语言模型 API，请先到 API 配置页设置"))
        }
        try {
            val messages = com.google.gson.JsonArray().apply {
                add(JsonObject().apply { addProperty("role", "system"); addProperty("content", systemPrompt) })
                history.forEach {
                    add(JsonObject().apply { addProperty("role", it.role); addProperty("content", it.content) })
                }
            }
            val bodyObj = JsonObject().apply {
                add("messages", messages)
                addProperty("model", config.model.ifBlank { "default" })
                addProperty("temperature", config.temperature.toDouble())
                addProperty("top_p", config.topP.toDouble())
                addProperty("max_tokens", config.maxTokens)
                addProperty("stream", onChunk != null)
            }
            // 合并用户自定义请求体参数
            config.customBody?.let { custom ->
                try {
                    val extra = gson.fromJson(custom, JsonObject::class.java)
                    extra.entrySet().forEach { (k, v) -> bodyObj.add(k, v) }
                } catch (e: Exception) { logger.w(AppLogger.CAT_API, "自定义请求体解析失败：${e.message}") }
            }
            val body = gson.toJson(bodyObj).toRequestBody("application/json".toMediaType())

            val url = normalizeUrl(config.baseUrl)
            val requestBuilder = Request.Builder().url(url).post(body)
            config.apiKey.takeIf { it.isNotBlank() }?.let { requestBuilder.header("Authorization", "Bearer $it") }
            requestBuilder.header("Content-Type", "application/json")
            // 自定义请求头
            config.customHeaders?.let { custom ->
                try {
                    val headers = gson.fromJson(custom, JsonObject::class.java)
                    headers.entrySet().forEach { (k, v) -> requestBuilder.header(k, v.asString) }
                } catch (e: Exception) { logger.w(AppLogger.CAT_API, "自定义请求头解析失败：${e.message}") }
            }

            val client = OkHttpClient.Builder()
                .connectTimeout(config.timeoutMs.toLong(), TimeUnit.MILLISECONDS)
                .readTimeout(config.timeoutMs.toLong(), TimeUnit.MILLISECONDS)
                .writeTimeout(config.timeoutMs.toLong(), TimeUnit.MILLISECONDS)
                .build()
            val call = client.newCall(requestBuilder.build())
            currentCall = call
            val response = call.execute()
            if (!response.isSuccessful) {
                logger.e(AppLogger.CAT_API, "LLM API 返回 ${response.code}")
                return@withContext Result.Failure(IOException("API 错误：HTTP ${response.code}"))
            }
            val text = if (onChunk != null && response.body?.contentType()?.toString()?.contains("event-stream") == true) {
                parseSse(response.body!!, onChunk)
            } else {
                parseJsonResponse(response.body?.string().orEmpty())
            }
            logger.i(AppLogger.CAT_API, "LLM 请求成功，返回 ${text.length} 字")
            Result.Success(text)
        } catch (e: CancellationException) {
            Result.Failure(e)
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_API, "LLM 请求失败：${e.message}")
            Result.Failure(e)
        }
    }

    override suspend fun testConnection(config: ApiConfigEntity): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bodyObj = JsonObject().apply {
                add("messages", com.google.gson.JsonArray().apply {
                    add(JsonObject().apply { addProperty("role", "user"); addProperty("content", "请只回复：OK") })
                })
                addProperty("model", config.model.ifBlank { "default" })
                addProperty("max_tokens", 16)
                addProperty("stream", false)
            }
            val body = gson.toJson(bodyObj).toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(normalizeUrl(config.baseUrl)).post(body).apply {
                config.apiKey.takeIf { it.isNotBlank() }?.let { header("Authorization", "Bearer $it") }
                config.customHeaders?.let { custom ->
                    try {
                        val h = gson.fromJson(custom, JsonObject::class.java)
                        h.entrySet().forEach { (k, v) -> header(k, v.asString) }
                    } catch (_: Exception) {}
                }
            }.build()
            val client = OkHttpClient.Builder().connectTimeout(config.timeoutMs.toLong(), TimeUnit.MILLISECONDS).build()
            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) Result.Success("连接成功（HTTP ${resp.code}）：${parseJsonResponse(resp.body?.string().orEmpty()).take(60)}")
            else Result.Failure(IOException("HTTP ${resp.code}"))
        } catch (e: Exception) { Result.Failure(e) }
    }

    private fun parseJsonResponse(raw: String): String = try {
        val obj = gson.fromJson(raw, JsonObject::class.java)
        obj?.getAsJsonArray("choices")?.get(0)?.asJsonObject
            ?.getAsJsonObject("message")?.get("content")?.asString
            ?: obj?.get("response")?.asString
            ?: raw
    } catch (e: Exception) { raw }

    private fun parseSse(body: ResponseBody, onChunk: (String) -> Unit): String {
        val sb = StringBuilder()
        body.byteStream().bufferedReader().useLines { lines ->
            lines.forEach { line ->
                if (line.startsWith("data:") && line != "data: [DONE]") {
                    val data = line.removePrefix("data:").trim()
                    val chunk = try {
                        val obj = gson.fromJson(data, JsonObject::class.java)
                        val delta = obj?.getAsJsonArray("choices")?.get(0)?.asJsonObject?.getAsJsonObject("delta")
                        delta?.get("content")?.asString.orEmpty()
                    } catch (e: Exception) { "" }
                    if (chunk.isNotEmpty()) { sb.append(chunk); onChunk(sb.toString()) }
                }
            }
        }
        return sb.toString()
    }

    private fun normalizeUrl(url: String): String =
        if (url.endsWith("/chat/completions") || url.endsWith("/v1/chat/completions")) url
        else url.trimEnd('/') + "/v1/chat/completions"
}
