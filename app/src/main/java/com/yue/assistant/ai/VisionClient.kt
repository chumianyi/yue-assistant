package com.yue.assistant.ai

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.yue.assistant.core.Result
import com.yue.assistant.data.db.entity.ApiConfigEntity
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 图像模型 API 客户端：图片识别与生成。
 * 用户导入的本地图片只在本机读取，打包送入用户配置的图像 API，结果文本保存在本地，
 * 原始图片不会额外上传到其他第三方平台。
 */
@Singleton
class VisionClient @Inject constructor(private val logger: AppLogger) {
    private val gson = Gson()

    /** 图片识别：把本地图片转 Base64 送入视觉 API */
    suspend fun recognize(imageFile: File, prompt: String, config: ApiConfigEntity?): Result<String> = withContext(Dispatchers.IO) {
        if (config == null || config.baseUrl.isBlank()) return@withContext Result.Failure(IllegalArgumentException("未配置图像模型 API"))
        try {
            val base64 = Base64.getEncoder().encodeToString(imageFile.readBytes())
            val mime = if (imageFile.extension.equals("png", true)) "image/png" else "image/jpeg"
            val contentArray = com.google.gson.JsonArray().apply {
                add(JsonObject().apply { addProperty("type", "text"); addProperty("text", prompt.ifBlank { "请描述这张图片的内容" }) })
                add(JsonObject().apply {
                    addProperty("type", "image_url")
                    add("image_url", JsonObject().apply { addProperty("url", "data:$mime;base64,$base64") })
                })
            }
            val bodyObj = JsonObject().apply {
                add("messages", com.google.gson.JsonArray().apply {
                    add(JsonObject().apply { addProperty("role", "user"); add("content", contentArray) })
                })
                addProperty("model", config.model.ifBlank { "default" })
                addProperty("max_tokens", config.maxTokens)
            }
            val body = gson.toJson(bodyObj).toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(normalizeUrl(config.baseUrl)).post(body).apply {
                config.apiKey.takeIf { it.isNotBlank() }?.let { header("Authorization", "Bearer $it") }
                header("Content-Type", "application/json")
            }.build()
            val client = OkHttpClient.Builder().connectTimeout(config.timeoutMs.toLong(), TimeUnit.MILLISECONDS).readTimeout(config.timeoutMs.toLong(), TimeUnit.MILLISECONDS).build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.Failure(java.io.IOException("视觉 API 错误：HTTP ${resp.code}"))
            val raw = resp.body?.string().orEmpty()
            val obj = gson.fromJson(raw, JsonObject::class.java)
            val text = obj?.getAsJsonArray("choices")?.get(0)?.asJsonObject?.getAsJsonObject("message")?.get("content")?.asString ?: raw
            logger.i(AppLogger.CAT_API, "图片识别成功：${text.take(50)}")
            Result.Success(text)
        } catch (e: Exception) { logger.e(AppLogger.CAT_API, "图片识别失败：${e.message}"); Result.Failure(e) }
    }

    /** 图片生成：调用文生图 API，返回图片 URL 或 Base64（缓存到本地由调用方处理） */
    suspend fun generate(prompt: String, config: ApiConfigEntity?): Result<String> = withContext(Dispatchers.IO) {
        if (config == null || config.baseUrl.isBlank()) return@withContext Result.Failure(IllegalArgumentException("未配置图像生成 API"))
        try {
            val bodyObj = JsonObject().apply {
                addProperty("prompt", prompt)
                addProperty("model", config.model.ifBlank { "default" })
                addProperty("response_format", "b64_json")
            }
            config.customBody?.let { custom ->
                try {
                    val extra = gson.fromJson(custom, JsonObject::class.java)
                    extra.entrySet().forEach { (k, v) -> bodyObj.add(k, v) }
                } catch (_: Exception) {}
            }
            val body = gson.toJson(bodyObj).toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url(normalizeUrl(config.baseUrl)).post(body).apply {
                config.apiKey.takeIf { it.isNotBlank() }?.let { header("Authorization", "Bearer $it") }
                header("Content-Type", "application/json")
            }.build()
            val client = OkHttpClient.Builder().connectTimeout(config.timeoutMs.toLong(), TimeUnit.MILLISECONDS).readTimeout(120, TimeUnit.SECONDS).build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.Failure(java.io.IOException("图像 API 错误：HTTP ${resp.code}"))
            val raw = resp.body?.string().orEmpty()
            val obj = gson.fromJson(raw, JsonObject::class.java)
            val b64 = obj?.getAsJsonArray("data")?.get(0)?.asJsonObject?.get("b64_json")?.asString
                ?: obj?.getAsJsonArray("data")?.get(0)?.asJsonObject?.get("url")?.asString ?: raw
            logger.i(AppLogger.CAT_API, "图片生成成功")
            Result.Success(b64)
        } catch (e: Exception) { logger.e(AppLogger.CAT_API, "图片生成失败：${e.message}"); Result.Failure(e) }
    }

    private fun normalizeUrl(url: String): String =
        if (url.contains("/images") || url.contains("/generations")) url else url.trimEnd('/') + "/v1/images/generations"
}
