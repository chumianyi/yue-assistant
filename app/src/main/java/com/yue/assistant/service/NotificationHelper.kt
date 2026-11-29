package com.yue.assistant.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.yue.assistant.R
import com.yue.assistant.core.Constants
import com.yue.assistant.ui.MainActivity
import javax.inject.Inject
import javax.inject.Singleton

/** 统一通知推送工具：提醒、闹钟、论坛、群聊消息等 */
@Singleton
class NotificationHelper(private val context: Context) {
    init { createChannels() }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            val channels = listOf(
                Constants.CHANNEL_REMINDER to "提醒",
                Constants.CHANNEL_AGENT to "智能体后台",
                Constants.CHANNEL_FORUM to "论坛",
                Constants.CHANNEL_GROUP to "群聊"
            )
            channels.forEach { (id, name) ->
                val importance = if (id == Constants.CHANNEL_REMINDER) NotificationManager.IMPORTANCE_HIGH else NotificationManager.IMPORTANCE_LOW
                nm.createNotificationChannel(NotificationChannel(id, name, importance))
            }
        }
    }

    fun show(channel: String, id: Int, title: String, content: String) {
        val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_UPDATE_CURRENT
        val pi = PendingIntent.getActivity(context, id, intent, flags)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(pi)
            .setAutoCancel(true)
            .setPriority(if (channel == Constants.CHANNEL_REMINDER) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_LOW)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(id, notification)
    }

    fun foreground(channel: String, title: String, content: String): android.app.Notification {
        val intent = Intent(context, MainActivity::class.java)
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_IMMUTABLE else 0
        val pi = PendingIntent.getActivity(context, 0, intent, flags)
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(android.R.drawable.stat_notify_chat)
            .setContentTitle(title)
            .setContentText(content)
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }
}
