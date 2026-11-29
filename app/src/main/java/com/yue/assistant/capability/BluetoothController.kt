package com.yue.assistant.capability

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 蓝牙设备连接与控制：Agent 在授权后可向配对设备下发控制指令。
 * 蓝牙通信为设备点对点本地通信，不经过服务器。
 */
@Singleton
class BluetoothController @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val permissionGuard: PermissionGuard,
    private val logger: AppLogger
) {
    private val manager = context.getSystemService(BluetoothManager::class.java)
    private val adapter: BluetoothAdapter? get() = manager?.adapter
    private var socket: BluetoothSocket? = null
    private var output: OutputStream? = null

    companion object {
        private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    @SuppressLint("MissingPermission")
    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<BluetoothDevice> =
        if (hasPermission()) adapter?.bondedDevices?.toList().orEmpty() else emptyList()

    @SuppressLint("MissingPermission")
    suspend fun connect(device: BluetoothDevice): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext Result.Failure(SecurityException("缺少蓝牙权限"))
        try {
            socket = device.createRfcommSocketToServiceRecord(SPP_UUID)
            adapter?.cancelDiscovery()
            socket?.connect()
            output = socket?.outputStream
            logger.i(AppLogger.CAT_SYSTEM, "蓝牙已连接：${device.name ?: device.address}")
            Result.Success(true)
        } catch (e: Exception) { Result.Failure(e) }
    }

    /** 下发控制指令（带权限校验，点对点本地） */
    suspend fun sendCommand(command: String, agentId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        if (!permissionGuard.request(Constants.PERM_BLUETOOTH_CONTROL, "允许智能体向蓝牙设备下发指令「$command」？", agentId))
            return@withContext Result.Failure(SecurityException("用户拒绝"))
        try {
            output?.write(command.toByteArray())
            output?.flush()
            logger.i(AppLogger.CAT_AGENT, "蓝牙指令已下发：$command", agentId = agentId)
            Result.Success(true)
        } catch (e: Exception) { Result.Failure(e) }
    }

    fun disconnect() {
        try { output?.close(); socket?.close() } catch (_: Exception) {}
        output = null; socket = null
    }
}
