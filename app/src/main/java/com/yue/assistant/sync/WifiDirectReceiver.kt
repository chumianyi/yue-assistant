package com.yue.assistant.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** WiFi 直连接收器，转交 WifiDirectSync 处理 */
@AndroidEntryPoint
class WifiDirectReceiver : BroadcastReceiver() {
    @Inject lateinit var wifiDirectSync: WifiDirectSync

    override fun onReceive(context: Context, intent: Intent) {
        wifiDirectSync.handleBroadcast(intent)
    }
}
