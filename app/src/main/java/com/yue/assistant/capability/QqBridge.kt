package com.yue.assistant.capability

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.yue.assistant.agent.AgentOrchestrator
import com.yue.assistant.core.Result
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * QQ 机器人本地对接：连接本机 NapCat 等本地 QQ 协议客户端的 HTTP API，
 * 消息收发全部由本机本地进程完成，不经过任何外部中转服务器。
 * 默认地址为 127.0.0.1:3000，用户可在设置中修改。
 */
@Singleton
class QqBridge @Inject constructor(
    private val agentRepo: AgentRepository,
    private val orchestrator: AgentOrchestrator,
    private val logger: AppLogger
) {
    private val gson = Gson()
    private val client = OkHttpClient.Builder().connectTimeout(5, TimeUnit.SECONDS).build()
    private val scope = CoroutineScope(Dispatchers.IO)

    @Volatile private var running = false
    var baseUrl: String = "http://127.0.0.1:3000"
    var accessToken: String = ""

    /** 检查本地 NapCat 是否可达 */
    suspend fun checkConnection(): Result<String> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url("$baseUrl/get_login_info").apply {
                accessToken.takeIf { it.isNotBlank() }?.let { header("Authorization", "Bearer $it") }
            }.build()
            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) Result.Success("本地 NapCat 已连接") else Result.Failure(java.io.IOException("HTTP ${resp.code}"))
        } catch (e: Exception) { Result.Failure(e) }
    }

    /** 发送 QQ 消息（通过本地 NapCat） */
    suspend fun sendMessage(messageType: String, targetId: Long, message: String): Result<String> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        try {
            val bodyObj = JsonObject().apply {
                addProperty("message_type", messageType)
                addProperty(if (messageType == "private") "user_id" else "group_id", targetId)
                addProperty("message", message)
            }
            val body = gson.toJson(bodyObj).toRequestBody("application/json".toMediaType())
            val req = Request.Builder().url("$baseUrl/send_msg").post(body).apply {
                accessToken.takeIf { it.isNotBlank() }?.let { header("Authorization", "Bearer $it") }
            }.build()
            val resp = client.newCall(req).execute()
            if (resp.isSuccessful) Result.Success(resp.body?.string().orEmpty()) else Result.Failure(java.io.IOException("HTTP ${resp.code}"))
        } catch (e: Exception) { Result.Failure(e) }
    }

    /** 启动本地消息轮询（间隔 2 秒，从本机 NapCat 拉取） */
    fun startPolling(agentId: String) {
        if (running) return
        running = true
        scope.launch {
            while (running) {
                kotlinx.coroutines.delay(2000)
                try {
                    val req = Request.Builder().url("$baseUrl/get_recent_events").apply {
                        accessToken.takeIf { it.isNotBlank() }?.let { header("Authorization", "Bearer $it") }
                    }.build()
                    val resp = client.newCall(req).execute()
                    if (resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        handleIncoming(agentId, raw)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private suspend fun handleIncoming(agentId: String, raw: String) {
        try {
            val obj = gson.fromJson(raw, JsonObject::class.java)
            val data = obj?.getAsJsonObject("data") ?: return
            val msgArray = data.getAsJsonArray("messages") ?: return
            if (msgArray.size() == 0) return
            val last = msgArray[msgArray.size() - 1].asJsonObject
            if (last.get("post_type")?.asString != "message") return
            val text = last.getAsJsonObject("message")?.getAsJsonArray("message")
                ?.firstOrNull()?.asJsonObject?.get("data")?.asJsonObject?.get("text")?.asString ?: return
            val reply = orchestrator.handleInteraction(agentId, "qq_user", text)
            if (!reply.isNullOrBlank()) {
                val isGroup = last.get("message_type")?.asString == "group"
                val target = if (isGroup) last.get("group_id").asLong else last.get("user_id").asLong
                sendMessage(if (isGroup) "group" else "private", target, reply)
            }
        } catch (_: Exception) {}
    }

    fun stopPolling() { running = false }
}
