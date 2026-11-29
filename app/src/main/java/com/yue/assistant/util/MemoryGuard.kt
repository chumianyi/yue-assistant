package com.yue.assistant.util

import android.app.ActivityManager
import android.content.Context
import com.yue.assistant.core.AppEvent
import com.yue.assistant.core.Constants
import com.yue.assistant.data.prefs.SettingsDataStore
import kotlinx.coroutines.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 低内存守卫：针对 2GB 运存设备做内存回收与任务降级。
 * 自动检测可用内存，低于阈值时关闭高消耗子模块（论坛/群聊后台、本地模型、多智能体并行），
 * 保留基础对话、提醒、本地 TTS、本地 ASR，避免 OOM 崩溃。
 */
@Singleton
class MemoryGuard @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val prefs: SettingsDataStore,
    private val logger: AppLogger
) {
    private val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    private var monitorJob: Job? = null
    @Volatile private var lowMemMode = false

    fun startMonitoring() {
        if (monitorJob?.isActive == true) return
        monitorJob = CoroutineScope(Dispatchers.IO).launch {
            while (isActive) {
                val info = ActivityManager.MemoryInfo()
                activityManager.getMemoryInfo(info)
                val availMb = info.availMem / (1024 * 1024)
                val shouldEnterLow = availMb < Constants.LOW_MEM_THRESHOLD_MB
                if (shouldEnterLow && !lowMemMode) enterLowMemory(availMb)
                else if (!shouldEnterLow && lowMemMode && availMb > Constants.LOW_MEM_THRESHOLD_MB * 1.5f) exitLowMemory()
                delay(30_000L)
            }
        }
    }

    fun stopMonitoring() { monitorJob?.cancel(); monitorJob = null }

    private suspend fun enterLowMemory(availMb: Long) {
        lowMemMode = true
        logger.w(AppLogger.CAT_SYSTEM, "进入低内存模式，可用内存 ${availMb}MB，降级高消耗模块")
        prefs.setBoolean(SettingsDataStore.Keys.LOW_MEM_MODE, true)
        applyDegradation(true)
        AppEvent.emit(AppEvent.Event.LowMemory("low"))
        // 触发 GC 回收
        System.gc()
    }

    private suspend fun exitLowMemory() {
        lowMemMode = false
        prefs.setBoolean(SettingsDataStore.Keys.LOW_MEM_MODE, false)
        applyDegradation(false)
        AppEvent.emit(AppEvent.Event.LowMemory("normal"))
    }

    /** 降级策略：关闭/恢复高消耗子模块，保留基础功能 */
    private suspend fun applyDegradation(low: Boolean) {
        if (low) {
            prefs.setBoolean(SettingsDataStore.Keys.FORUM_BG_RUN, false)
            prefs.setBoolean(SettingsDataStore.Keys.GROUP_BG_RUN, false)
            prefs.setBoolean(SettingsDataStore.Keys.LOCAL_LLM_ENABLED, false)
            prefs.setBoolean(SettingsDataStore.Keys.AUTO_INTROSPECTION, false)
        } else {
            prefs.setBoolean(SettingsDataStore.Keys.FORUM_BG_RUN, true)
            prefs.setBoolean(SettingsDataStore.Keys.GROUP_BG_RUN, true)
            prefs.setBoolean(SettingsDataStore.Keys.AUTO_INTROSPECTION, true)
        }
    }

    fun isLowMemoryMode() = lowMemMode

    /** 应用启动时立即检测一次 */
    suspend fun checkOnStartup() {
        val info = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(info)
        val availMb = info.availMem / (1024 * 1024)
        val auto = prefs.getOnce(SettingsDataStore.Keys.AUTO_LOW_MEM, true)
        if (auto && availMb < Constants.LOW_MEM_THRESHOLD_MB) enterLowMemory(availMb)
    }
}
