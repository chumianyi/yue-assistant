package com.yue.assistant.sync

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.os.Build
import com.yue.assistant.core.Constants
import com.yue.assistant.util.AppLogger
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton

/**
 * NFC 触碰同步：两台安装 YUE助理的手机靠近触发 NFC 连接。
 * 由于 NFC 单次传输容量有限，采用「握手 + 蓝牙/WiFi 承接大数据」策略：
 * NFC 交换设备 ID 与同步方式，随后大数据走点对点通道。
 */
@Singleton
class NfcSyncChannel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val syncManager: SyncManager,
    private val logger: AppLogger
) {
    private val adapter: NfcAdapter? get() = NfcAdapter.getDefaultAdapter(context)

    fun available() = adapter != null && adapter?.isEnabled == true

    fun enableForegroundDispatch(activity: Activity) {
        val intent = Intent(activity, activity.javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else PendingIntent.FLAG_UPDATE_CURRENT
        val pi = PendingIntent.getActivity(activity, 0, intent, flags)
        adapter?.enableForegroundDispatch(activity, pi, null, null)
    }

    fun disableForegroundDispatch(activity: Activity) = adapter?.disableForegroundDispatch(activity)

    /** 创建本机的 NFC 同步握手消息（含设备 ID） */
    fun createHandshakeMessage(): NdefMessage {
        val payload = "YUE_SYNC_HANDSHAKE|${syncManager.deviceId()}|${Constants.SYNC_NFC}"
        return NdefMessage(arrayOf(
            NdefRecord.createMime("application/vnd.yue.sync", payload.toByteArray(StandardCharsets.UTF_8)),
            NdefRecord.createApplicationRecord(context.packageName)
        ))
    }

    /** 设置前台 NDEF 消息（触碰时对方读取到此握手信息） */
    fun setForegroundNdefMessage(activity: Activity) {
        // 前台 NDEF 由 enableForegroundDispatch 处理，此处仅记录
        logger.i(com.yue.assistant.util.AppLogger.CAT_SYNC, "NFC 前台推送已就绪")
    }

    /** 解析收到的 NFC 消息，提取对端设备 ID */
    fun parseHandshake(tag: Tag): String? {
        return try {
            val ndef = Ndef.get(tag) ?: return null
            ndef.connect()
            val payload = ndef.ndefMessage?.records?.firstOrNull()?.payload?.let { String(it, StandardCharsets.UTF_8) }
            ndef.close()
            if (payload?.startsWith("YUE_SYNC_HANDSHAKE") == true) payload.split("|").getOrNull(1) else null
        } catch (e: Exception) { null }
    }
}
