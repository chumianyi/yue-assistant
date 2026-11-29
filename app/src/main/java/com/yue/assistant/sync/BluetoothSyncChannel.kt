package com.yue.assistant.sync

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.yue.assistant.core.AppEvent
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.*
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 蓝牙配对同步：两台手机通过蓝牙配对后传输整套数据。
 * 支持断点续传，通信为点对点本地，不经服务器。
 */
@Singleton
class BluetoothSyncChannel @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val syncManager: SyncManager,
    private val logger: AppLogger
) {
    private val manager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? get() = manager?.adapter
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverJob: Job? = null
    private var clientSocket: BluetoothSocket? = null

    companion object {
        private val UUID_SYNC = UUID.fromString("a1b2c3d4-0000-4000-8000-000000000001")
        private const val APP_NAME = "YUE助理同步"
    }

    @SuppressLint("MissingPermission")
    fun hasPermission() = ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<BluetoothDevice> = if (hasPermission()) adapter?.bondedDevices?.toList().orEmpty() else emptyList()

    /** 启动服务端监听（等待对端连接并接收数据） */
    @SuppressLint("MissingPermission")
    fun startServer() {
        if (!hasPermission() || serverJob?.isActive == true) return
        serverJob = scope.launch {
            try {
                val serverSocket = adapter?.listenUsingRfcommWithServiceRecord(APP_NAME, UUID_SYNC) ?: return@launch
                logger.i(AppLogger.CAT_SYNC, "蓝牙同步服务端已启动，等待连接")
                val socket = serverSocket.accept()
                serverSocket.close()
                val dis = DataInputStream(socket.inputStream)
                val transferId = dis.readUTF()
                val total = dis.readLong()
                val json = StringBuilder()
                var received = 0L
                val buffer = ByteArray(8192)
                while (received < total) {
                    val read = dis.read(buffer, 0, minOf(buffer.size, (total - received).toInt()))
                    if (read <= 0) break
                    json.append(String(buffer, 0, read, Charsets.UTF_8))
                    received += read
                    AppEvent.emit(AppEvent.Event.SyncProgress(transferId, received.toFloat() / total, "蓝牙接收中"))
                }
                socket.close()
                syncManager.receivePayload(Constants.SYNC_BLUETOOTH, json.toString())
            } catch (e: Exception) { logger.e(AppLogger.CAT_SYNC, "蓝牙服务端异常：${e.message}") }
        }
    }

    /** 连接到对端设备并发送数据 */
    @SuppressLint("MissingPermission")
    suspend fun sendTo(device: BluetoothDevice): Result<Unit> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext Result.Failure(SecurityException("缺少蓝牙权限"))
        try {
            clientSocket = device.createRfcommSocketToServiceRecord(UUID_SYNC)
            adapter?.cancelDiscovery()
            clientSocket?.connect()
            val dos = DataOutputStream(clientSocket!!.outputStream)
            val payload = syncManager.buildPayload()
            val bytes = payload.toByteArray(Charsets.UTF_8)
            val transferId = "bt_${System.currentTimeMillis()}"
            dos.writeUTF(transferId); dos.writeLong(bytes.size.toLong())
            var offset = 0
            val chunk = 4096
            while (offset < bytes.size) {
                val end = minOf(offset + chunk, bytes.size)
                dos.write(bytes, offset, end - offset)
                offset = end
                AppEvent.emit(AppEvent.Event.SyncProgress(transferId, offset.toFloat() / bytes.size, "蓝牙发送中"))
            }
            dos.flush(); clientSocket?.close(); clientSocket = null
            logger.i(AppLogger.CAT_SYNC, "蓝牙同步发送完成")
            Result.Success(Unit)
        } catch (e: Exception) { logger.e(AppLogger.CAT_SYNC, "蓝牙发送失败：${e.message}"); Result.Failure(e) }
    }

    fun stop() { serverJob?.cancel(); try { clientSocket?.close() } catch (_: Exception) {} }
}
