package com.yue.assistant.ui.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yue.assistant.agent.AgentEngine
import com.yue.assistant.agent.ConversationManager
import com.yue.assistant.ai.*
import com.yue.assistant.core.Constants
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.data.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject

class ChatViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    val engine: AgentEngine,
    val conversation: ConversationManager,
    val chats: ChatRepository,
    val agents: AgentRepository,
    val tts: TtsManager,
    val asr: AsrManager,
    val search: SearchClient,
    val prefs: SettingsDataStore,
    val fileManager: LocalFileManager
) : ViewModel() {
    val sessionId = MutableStateFlow("")
    val agent = MutableStateFlow<com.yue.assistant.data.db.entity.AgentEntity?>(null)
    val messages = MutableStateFlow<List<com.yue.assistant.data.db.entity.ChatMessageEntity>>(emptyList())
    val streaming = MutableStateFlow("")
    val generating = MutableStateFlow(false)
    val asrEnabled = MutableStateFlow(true)
    val autoTts = MutableStateFlow(true)
    val searchEnabled = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            prefs.getBoolean(SettingsDataStore.Keys.AUTO_TTS, true).collect { autoTts.value = it }
            prefs.getBoolean(SettingsDataStore.Keys.SEARCH_ENABLED, false).collect { searchEnabled.value = it }
        }
        viewModelScope.launch {
            conversation.streaming.collect { state ->
                when (state) {
                    is ConversationManager.StreamState.Streaming -> { streaming.value = state.text; generating.value = true }
                    is ConversationManager.StreamState.Error -> { streaming.value = ""; generating.value = false }
                    is ConversationManager.StreamState.Idle -> { streaming.value = ""; generating.value = false }
                }
            }
        }
    }

    fun initSession(agentId: String) = viewModelScope.launch {
        val sid = "session_${agentId}"
        sessionId.value = sid
        chats.ensureSession(sid, agentId)
        agent.value = agents.get(agentId)
        chats.observeMessages(sid).collect { messages.value = it }
    }

    /** 发送消息：若启用搜索，先本地 API 检索再把结果并入用户问题 */
    fun send(text: String) = viewModelScope.launch {
        if (text.isBlank()) return@launch
        var finalText = text
        if (searchEnabled.value) {
            when (val r = search.search(text)) {
                is com.yue.assistant.core.Result.Success -> finalText = "$text\n\n[联网搜索资料]\n${r.data.take(1500)}"
                else -> {}
            }
        }
        engine.chat(sessionId.value, agent.value?.id ?: "", finalText)
    }

    /** TTS 播报（自动或手动） */
    fun speak(text: String) { if (autoTts.value) tts.speak(text) }

    /** 开始语音录音 */
    fun startVoice(): Boolean {
        val file = File(fileManager.cacheImagesDir, "asr_${System.currentTimeMillis()}.pcm")
        return asr.startRecording(file).also { if (it) currentVoiceFile = file }
    }
    private var currentVoiceFile: File? = null

    /** 停止录音并识别，返回文字 */
    suspend fun stopVoice(): String? {
        val f = currentVoiceFile ?: return null
        return when (val r = asr.stopAndRecognize(f)) {
            is com.yue.assistant.core.Result.Success -> r.data.ifBlank { null }
            else -> null
        }
    }

    fun setAutoTts(v: Boolean) { autoTts.value = v; viewModelScope.launch { prefs.setBoolean(SettingsDataStore.Keys.AUTO_TTS, v) } }
    fun setSearch(v: Boolean) { searchEnabled.value = v; viewModelScope.launch { prefs.setBoolean(SettingsDataStore.Keys.SEARCH_ENABLED, v) } }
}
