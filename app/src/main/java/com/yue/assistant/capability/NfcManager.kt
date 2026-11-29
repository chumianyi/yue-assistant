package com.yue.assistant.capability

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import android.os.Parcelable
import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.data.repository.MiscRepository
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * NFC 能力：电子票证刷取核验 + 触碰同步触发。
 * 票证文件仅保存在本机，核验为本地比对，不联网。
 */
@Singleton
class NfcManager @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val miscRepo: MiscRepository,
    private val permissionGuard: PermissionGuard,
    private val logger: AppLogger
) {
    private val adapter: NfcAdapter? get() = NfcAdapter.getDefaultAdapter(context)

    fun isAvailable() = adapter != null && adapter?.isEnabled == true

    fun enableForegroundDispatch(activity: Activity) {
        val intent = Intent(activity, activity.javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pi = android.app.PendingIntent.getActivity(activity, 0, intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) android.app.PendingIntent.FLAG_MUTABLE else 0)
        val filters = arrayOf<Intent.FilterSpecification>()
        adapter?.enableForegroundDispatch(activity, pi, filters, null)
    }

    fun disableForegroundDispatch(activity: Activity) { adapter?.disableForegroundDispatch(activity) }

    /** 处理读到的 NFC Tag：解析票证 payload 并在本地数据库核验 */
    suspend fun handleTag(tag: Tag): Result<String> {
        val ndef = Ndef.get(tag) ?: return Result.Failure(IllegalStateException("不支持的 NFC 标签"))
        return try {
            ndef.connect()
            val payload = ndef.ndefMessage?.records?.firstOrNull()?.payload?.let { String(it, StandardCharsets.UTF_8).removePrefix("en") }
            ndef.close()
            if (payload.isNullOrBlank()) return Result.Failure(IllegalStateException("标签内容为空"))
            // 本地核验：查询票证数据库
            val ticket = miscRepo.ticketByNfcPayload(payload)
            val result = if (ticket != null) "核验通过：${ticket.title}（${ticket.passenger ?: ""}）" else "未在本机找到对应票证：$payload"
            logger.i(AppLogger.CAT_SYSTEM, "NFC 核验：$result")
            Result.Success(result)
        } catch (e: Exception) { Result.Failure(e) }
    }

    /** 写入票证信息到 NFC 标签（需权限校验） */
    @SuppressLint("MissingPermission")
    suspend fun writeTicket(tag: Tag, payload: String, agentId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!permissionGuard.request(Constants.PERM_NFC_WRITE, "允许写入 NFC 标签？", agentId))
            return@withContext Result.Failure(SecurityException("用户拒绝"))
        try {
            val ndef = Ndef.get(tag) ?: return@withContext Result.Failure(IllegalStateException("标签不可写"))
            ndef.connect()
            val record = NdefRecord.createTextRecord("zh-CN", payload)
            ndef.writeNdefMessage(NdefMessage(arrayOf(record)))
            ndef.close()
            Result.Success(true)
        } catch (e: Exception) { Result.Failure(e) }
    }

    /** 构造同步用的 NDEF 消息（触碰两台手机时交换同步握手信息） */
    fun buildSyncMessage(deviceId: String, method: String = Constants.SYNC_NFC): NdefMessage {
        val payload = "YUESYNC|$method|$deviceId|${System.currentTimeMillis()}"
        return NdefMessage(arrayOf(
            NdefRecord.createMime("application/vnd.yue.sync", payload.toByteArray(StandardCharsets.UTF_8)),
            NdefRecord.createApplicationRecord(context.packageName)
        ))
    }
}
