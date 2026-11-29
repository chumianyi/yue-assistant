package com.yue.assistant.agent

import com.yue.assistant.core.AppEvent
import com.yue.assistant.core.Constants
import com.yue.assistant.data.prefs.SettingsDataStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 权限校验机制：每次执行屏幕点击、文件修改、蓝牙操控等高危操作前，
 * 主动向用户弹窗确认，支持永久允许 / 单次允许 / 拒绝。
 */
@Singleton
class PermissionGuard @Inject constructor(private val prefs: SettingsDataStore) {
    /** 待用户确认的授权请求，UI 层观察此状态 */
    data class PendingRequest(
        val id: Long,
        val action: String,
        val description: String,
        val agentId: String,
        val deferred: CompletableDeferred<Boolean>
    )

    private val _pending = MutableStateFlow<PendingRequest?>(null)
    val pending: StateFlow<PendingRequest?> = _pending
    private val mutex = Mutex()
    private val permanentAllowed = ConcurrentHashMap<String, Boolean>()
    private var nextId = 1L

    /** 请求执行高危操作，返回是否获准。永久允许的动作直接放行。 */
    suspend fun request(action: String, description: String, agentId: String): Boolean = mutex.withLock {
        if (permanentAllowed[action] == true) return true
        val key = prefs.getOnce(stringKey(action), "ask")
        if (key == "always") { permanentAllowed[action] = true; return true }
        if (key == "deny") return false

        val id = nextId++
        val deferred = CompletableDeferred<Boolean>()
        _pending.value = PendingRequest(id, action, description, agentId, deferred)
        AppEvent.emit(AppEvent.Event.PermissionRequest(id, action, description, agentId))
        val granted = deferred.await()
        _pending.value = null
        granted
    }

    /** UI 用户响应：mode = once(单次) / always(永久) / deny(拒绝) */
    fun resolve(id: Long, mode: String) {
        val req = _pending.value ?: return
        if (req.id != id) return
        val granted = mode == "once" || mode == "always"
        if (mode == "always") permanentAllowed[req.action] = true
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            prefs.setString(stringKey(req.action), when (mode) {
                "always" -> "always"; "deny" -> "deny"; else -> "ask"
            })
        }
        req.deferred.complete(granted)
        AppEvent.emit(AppEvent.Event.PermissionResolved(id, granted, mode == "always"))
    }

    suspend fun isPermanentAllowed(action: String): Boolean = permanentAllowed[action] == true ||
        prefs.getOnce(stringKey(action), "ask") == "always"

    private fun stringKey(action: String) =
        androidx.datastore.preferences.core.stringPreferencesKey("perm_$action")
}
