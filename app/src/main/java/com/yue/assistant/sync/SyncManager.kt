package com.yue.assistant.sync

import com.yue.assistant.core.AppEvent
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.data.db.YueDatabase
import com.yue.assistant.data.repository.MiscRepository
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.*
import java.net.Socket
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 凝聚同步管理器：NFC / 蓝牙 / WiFi 局域网三种点对点方式，
 * 双向同步全部数据，支持断点续传，结束后弹出结果报告。
 */
@Singleton
class SyncManager @Inject constructor(
    private val db: YueDatabase,
    private val misc: MiscRepository,
    private val prefs: SettingsDataStore,
    private val logger: AppLogger
) {
    private val bundle = SyncDataBundle()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _progress = MutableStateFlow<SyncProgress>(SyncProgress.Idle)
    val progress: StateFlow<SyncProgress> = _progress

    sealed class SyncProgress {
        object Idle : SyncProgress()
        data class Running(val transferId: String, val percent: Float, val item: String) : SyncProgress()
        data class Done(val report: SyncReport) : SyncProgress()
    }

    data class SyncReport(
        val method: String,
        val successItems: List<String>,
        val failedItems: List<String>,
        val totalBytes: Long
    )

    fun deviceId(): String {
        var id = runBlocking { prefs.getOnce(stringKey("device_id"), "") }
        if (id.isBlank()) { id = "yue_" + java.util.UUID.randomUUID().toString().take(8); runBlocking { prefs.setString(stringKey("device_id"), id) } }
        return id
    }
    private fun stringKey(k: String) = androidx.datastore.preferences.core.stringPreferencesKey(k)

    /** 生成待同步的全量数据包字符串 */
    suspend fun buildPayload(): String = bundle.export(db, deviceId())

    /** 处理收到的数据包（导入并生成报告） */
    suspend fun receivePayload(method: String, json: String): SyncReport {
        val recordId = misc.addSyncRecord(com.yue.assistant.data.db.entity.SyncRecordEntity(method = method, peerId = "peer"))
        val result = bundle.import(db, json)
        val report = SyncReport(
            method = method,
            successItems = listOf("智能体档案", "记忆库", "技能列表"),
            failedItems = if (result.fail > 0) listOf("${result.fail} 项数据校验未通过") else emptyList(),
            totalBytes = json.toByteArray().size.toLong()
        )
        misc.finishSync(recordId, "success", report.successItems.size, report.failedItems.size, gsonReport(report))
        _progress.value = SyncProgress.Done(report)
        AppEvent.emit(AppEvent.Event.SyncProgress("sync", 1f, "同步完成"))
        logger.i(AppLogger.CAT_SYNC, "$method 同步完成：成功 ${result.success} 项")
        return report
    }

    private fun gsonReport(report: SyncReport): String =
        com.google.gson.Gson().toJson(mapOf("success" to report.successItems, "failed" to report.failedItems))

    /**
     * WiFi 局域网点对点传输（带断点续传）：以 TCP Socket 分块发送数据包，
     * 每个块写入检查点，中断后从 lastOffset 继续。
     */
    suspend fun sendOverSocket(host: String, port: Int, payload: String, transferId: String): Result<SyncReport> = withContext(Dispatchers.IO) {
        try {
            val bytes = payload.toByteArray()
            val chunkSize = 64 * 1024
            val socket = Socket(host, port)
            val out = DataOutputStream(socket.getOutputStream())
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            out.writeUTF(transferId); out.writeLong(bytes.size.toLong()); out.writeUTF(digest)
            var offset = misc.getCheckpoint(transferId, "payload")?.lastOffset?.toInt() ?: 0
            out.writeInt(offset)
            val start = System.currentTimeMillis()
            while (offset < bytes.size) {
                val end = minOf(offset + chunkSize, bytes.size)
                out.write(bytes, offset, end - offset)
                offset = end
                misc.saveCheckpoint(com.yue.assistant.data.db.entity.SyncCheckpointEntity(transferId, "payload", offset.toLong(), bytes.size.toLong(), digest))
                val pct = offset * 100f / bytes.size
                _progress.value = SyncProgress.Running(transferId, pct / 100f, "已传输 $offset/${bytes.size} 字节")
                AppEvent.emit(AppEvent.Event.SyncProgress(transferId, pct / 100f, "传输中"))
            }
            out.flush(); socket.close()
            misc.clearCheckpoints(transferId)
            val report = SyncReport(Constants.SYNC_WIFI, listOf("全部数据（${bytes.size} 字节）"), emptyList(), bytes.size.toLong())
            _progress.value = SyncProgress.Done(report)
            logger.i(AppLogger.CAT_SYNC, "WiFi 同步发送完成，耗时 ${System.currentTimeMillis() - start}ms")
            Result.Success(report)
        } catch (e: Exception) { logger.e(AppLogger.CAT_SYNC, "WiFi 同步失败：${e.message}"); Result.Failure(e) }
    }

    /** 导入单个智能体数据包 */
    suspend fun importAgentPackage(json: String) = bundle.import(db, json)
}
