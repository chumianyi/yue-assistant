package com.yue.assistant.sync

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import com.yue.assistant.core.Constants
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** WiFi 直连同步前台服务，保证同步期间进程存活 */
@AndroidEntryPoint
class WifiDirectSyncService : Service() {
    @Inject lateinit var wifiDirectSync: WifiDirectSync

    override fun onCreate() {
        super.onCreate()
        createChannel()
        wifiDirectSync.startServer()
        startForeground(3003, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onDestroy() { wifiDirectSync.stop(); super.onDestroy() }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(Constants.CHANNEL_AGENT, "凝聚同步", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            Notification.Builder(this, Constants.CHANNEL_AGENT)
        else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setContentTitle("YUE助理 · 凝聚同步")
            .setContentText("WiFi 直连同步服务运行中")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .build()
    }
}
