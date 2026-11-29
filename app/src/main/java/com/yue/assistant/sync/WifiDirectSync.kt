package com.yue.assistant.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import com.yue.assistant.core.AppEvent
import com.yue.assistant.core.Result
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.*
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import javax.inject.Inject
import javax.inject.Singleton

/**
 * WiFi 局域网点对点同步：两台设备接入同一局域网，建立点对点连接批量同步。
 * 支持断点续传，传输结束生成结果报告。
 */
@Singleton
class WifiDirectSync @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val syncManager: SyncManager,
    private val logger: AppLogger
) {
    private val manager: WifiP2pManager? = context.getSystemService(WifiP2pManager::class.java)
    private var channel: WifiP2pManager.Channel? = manager?.initialize(context, context.mainLooper, null)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverJob: Job? = null
    private val port = 8888

    /** 发现附近对等设备 */
    fun discoverPeers(onSuccess: () -> Unit, onError: (String) -> Unit) {
        manager?.discoverPeers(channel, object : WifiP2pManager.ActionListener {
            override fun onSuccess() = onSuccess()
            override fun onFailure(reason: Int) = onError("发现失败：$reason")
        })
    }

    /** 连接到指定对等设备 */
    fun connect(device: WifiP2pDevice, onSuccess: () -> Unit, onError: (String) -> Unit) {
        val config = WifiP2pConfig().apply { deviceAddress = device.deviceAddress }
        manager?.connect(channel, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() = onSuccess()
            override fun onFailure(reason: Int) = onError("连接失败：$reason")
        })
    }

    /** 作为 Group Owner 启动接收服务器 */
    fun startServer() {
        if (serverJob?.isActive == true) return
        serverJob = scope.launch {
            try {
                val server = ServerSocket(port)
                logger.i(AppLogger.CAT_SYNC, "WiFi 直连同步服务已启动，端口 $port")
                while (isActive) {
                    val socket = server.accept()
                    launch { handleClient(socket) }
                }
            } catch (e: Exception) { logger.e(AppLogger.CAT_SYNC, "WiFi 服务端异常：${e.message}") }
        }
    }

    private suspend fun handleClient(socket: Socket) = withContext(Dispatchers.IO) {
        try {
            val dis = java.io.DataInputStream(socket.getInputStream())
            val transferId = dis.readUTF()
            val total = dis.readLong()
            val sb = StringBuilder()
            var received = 0L
            val buf = ByteArray(16384)
            while (received < total) {
                val read = dis.read(buf, 0, minOf(buf.size, (total - received).toInt()))
                if (read <= 0) break
                sb.append(String(buf, 0, read, Charsets.UTF_8))
                received += read
                AppEvent.emit(AppEvent.Event.SyncProgress(transferId, received.toFloat() / total, "WiFi 接收中"))
            }
            socket.close()
            syncManager.receivePayload(com.yue.assistant.core.Constants.SYNC_WIFI, sb.toString())
        } catch (e: Exception) { logger.e(AppLogger.CAT_SYNC, "WiFi 接收异常：${e.message}") }
    }

    /** 作为客户端向 Group Owner 发送全量数据（断点续传由 SyncManager 负责） */
    suspend fun sendToHost(hostAddress: String): Result<SyncManager.SyncReport> = withContext(Dispatchers.IO) {
        val payload = syncManager.buildPayload()
        syncManager.sendOverSocket(hostAddress, port, payload, "wifi_${System.currentTimeMillis()}")
    }

    fun stop() { serverJob?.cancel() }

    /** 处理 P2P 状态变化广播（由 WifiDirectReceiver 转交） */
    fun handleBroadcast(intent: Intent) {
        when (intent.action) {
            WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                val enabled = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1) == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                logger.i(AppLogger.CAT_SYNC, "WiFi P2P 状态：${if (enabled) "可用" else "不可用"}")
            }
            WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                val info: WifiP2pInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
                    intent.getParcelableExtra(WifiP2pManager.EXTRA_WIFI_P2P_INFO, WifiP2pInfo::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(WifiP2pManager.EXTRA_WIFI_P2P_INFO)
                if (info?.isGroupOwner == true) startServer()
            }
        }
    }
}
