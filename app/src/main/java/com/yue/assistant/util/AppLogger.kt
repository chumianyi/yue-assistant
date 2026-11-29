package com.yue.assistant.util

import android.util.Log
import com.yue.assistant.core.AppEvent
import com.yue.assistant.data.prefs.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本地日志：所有 Agent 动作、API 调用、文件操作写入本地数据库 + 文件，仅存本机。
 */
@Singleton
class AppLogger @Inject constructor(
    private val prefs: SettingsDataStore
) {
    private val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    companion object {
        const val CAT_AGENT = "agent"
        const val CAT_API = "api"
        const val CAT_FILE = "file"
        const val CAT_SYNC = "sync"
        const val CAT_SKILL = "skill"
        const val CAT_SYSTEM = "system"
    }

    private var repositoryProvider: (() -> com.yue.assistant.data.repository.MiscRepository)? = null
    fun bindRepository(provider: () -> com.yue.assistant.data.repository.MiscRepository) { repositoryProvider = provider }

    fun d(cat: String, msg: String, detail: String? = null, agentId: String? = null) = log("D", cat, msg, detail, agentId)
    fun i(cat: String, msg: String, detail: String? = null, agentId: String? = null) = log("I", cat, msg, detail, agentId)
    fun w(cat: String, msg: String, detail: String? = null, agentId: String? = null) = log("W", cat, msg, detail, agentId)
    fun e(cat: String, msg: String, detail: String? = null, agentId: String? = null) = log("E", cat, msg, detail, agentId)

    private fun log(level: String, cat: String, msg: String, detail: String?, agentId: String?) {
        when (level) {
            "D" -> Log.d("YUE/$cat", msg)
            "I" -> Log.i("YUE/$cat", msg)
            "W" -> Log.w("YUE/$cat", msg)
            "E" -> Log.e("YUE/$cat", msg, detail?.let { Throwable(it) })
        }
        AppEvent.emit(AppEvent.Event.Log(cat, msg))
        scope.launch(Dispatchers.IO) {
            try {
                if (prefs.getOnce(SettingsDataStore.Keys.LOG_ENABLED, true)) {
                    repositoryProvider?.invoke()?.log(cat, level, msg, detail, agentId)
                }
            } catch (_: Exception) {}
        }
    }
}
