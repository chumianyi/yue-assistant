package com.yue.assistant.core

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/** 应用内事件总线（进程内本地通信，无服务器） */
object AppEvent {
    private val _events = MutableSharedFlow<Event>(extraBufferCapacity = 64, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<Event> = _events

    fun emit(event: Event) { _events.tryEmit(event) }

    sealed class Event {
        data class AgentMessage(val agentId: String, val content: String, val batchId: String? = null) : Event()
        data class PermissionRequest(val id: Long, val action: String, val description: String, val agentId: String) : Event()
        data class PermissionResolved(val id: Long, val granted: Boolean, val permanent: Boolean) : Event()
        data class LowMemory(val level: String) : Event()
        data class SyncProgress(val transferId: String, val progress: Float, val item: String) : Event()
        data class TaskDue(val taskId: Long) : Event()
        data class TtsState(val speaking: Boolean) : Event()
        data class Log(val category: String, val message: String) : Event()
    }
}
