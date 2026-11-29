package com.yue.assistant.util

import android.app.backup.BackupAgentHelper
import android.app.backup.SharedPreferencesBackupHelper
import android.app.backup.FileBackupHelper

/**
 * 系统备份代理：仅备份本地 SharedPreferences 配置与必要文件。
 * 注意：应用自身不主动上传任何数据；此处仅响应 Android 系统级设备备份/迁移机制。
 */
class YueBackupAgent : BackupAgentHelper() {
    override fun onCreate() {
        super.onCreate()
        try {
            addHelper("yue_prefs", SharedPreferencesBackupHelper(this, "yue_settings"))
            addHelper("yue_files", FileBackupHelper(this, "yue/backup_meta.json"))
        } catch (e: Exception) {
            // 备份代理初始化失败不影响应用主功能
        }
    }
}
