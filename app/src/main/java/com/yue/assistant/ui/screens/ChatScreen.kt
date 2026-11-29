package com.yue.assistant.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.yue.assistant.core.Constants
import com.yue.assistant.data.db.entity.ChatMessageEntity
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.components.NeoLoadingDots
import com.yue.assistant.ui.theme.NeoColors
import kotlinx.coroutines.launch

/** 核心对话页：多消息气泡、打断输入合并、语音识别、自动播报、联网搜索 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun ChatScreen(navController: NavController, agentId: String, vm: ChatViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    val messages by vm.messages.collectAsState()
    val streaming by vm.streaming.collectAsState()
    val generating by vm.generating.collectAsState()
    val agent by vm.agent.collectAsState()
    val autoTts by vm.autoTts.collectAsState()
    val searchEnabled by vm.searchEnabled.collectAsState()

    LaunchedEffect(agentId) { vm.initSession(agentId) }
    LaunchedEffect(messages.size, streaming) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部栏
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Spacer(Modifier.width(8.dp))
            AgentAvatar(agent?.avatarPath, agent?.name ?: "小C", 42)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(agent?.name ?: "智能体", style = MaterialTheme.typography.titleMedium)
                Text(if (generating) "正在思考…" else "在线陪伴中", style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
            }
            NeoIconButton(Icons.Default.VolumeUp, { vm.setAutoTts(!autoTts) }, tint = if (autoTts) NeoColors.Primary else NeoColors.TextSecondary, description = "自动播报")
            NeoIconButton(Icons.Default.Person, { navController.navigate("agent_profile/$agentId") }, tint = NeoColors.Primary, description = "智能体主页")
        }

        // 消息列表
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp)) {
            items(messages, key = { it.id }) { msg ->
                MessageBubble(msg, agent?.name ?: "小C", onSpeak = { vm.tts.speak(msg.content) })
            }
            if (streaming.isNotBlank()) {
                item {
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        MessageBubbleContent(Constants.ROLE_ASSISTANT, streaming, agent?.name ?: "小C")
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }

        // 输入区
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.Bottom) {
            NeoIconButton(Icons.Default.Mic, {
                if (vm.asr.isRecording()) {
                    scope.launch {
                        val text = vm.stopVoice()
                        if (!text.isNullOrBlank()) { input = text; vm.send(text) }
                        else Toast.makeText(context, "未识别到语音", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    if (vm.startVoice()) Toast.makeText(context, "正在聆听…", Toast.LENGTH_SHORT).show()
                    else Toast.makeText(context, "请授予麦克风权限", Toast.LENGTH_SHORT).show()
                }
            }, tint = if (vm.asr.isRecording()) NeoColors.Error else NeoColors.Primary, description = "语音输入")

            Spacer(Modifier.width(8.dp))

            Box(Modifier.weight(1f)) {
                androidx.compose.foundation.text.BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    singleLine = false,
                    maxLines = 4,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = NeoColors.TextPrimary),
                    modifier = Modifier.fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    decorationBox = { inner ->
                        if (input.isEmpty()) Text("说点什么…", color = NeoColors.TextSecondary)
                        inner()
                    }
                )
            }
            Spacer(Modifier.width(8.dp))
            NeoIconButton(Icons.Default.Search, { vm.setSearch(!searchEnabled) }, tint = if (searchEnabled) NeoColors.Primary else NeoColors.TextSecondary, description = "联网搜索")
            Spacer(Modifier.width(6.dp))
            NeoIconButton(Icons.Default.Send, {
                if (input.isNotBlank()) { vm.send(input); input = "" }
            }, tint = NeoColors.Primary, description = "发送")
        }
    }
}

@Composable
fun MessageBubble(msg: ChatMessageEntity, agentName: String, onSpeak: () -> Unit) {
    val isUser = msg.role == Constants.ROLE_USER
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
        MessageBubbleContent(msg.role, msg.content, agentName, onSpeak = if (!isUser) onSpeak else null,
            interrupted = msg.status == "interrupted")
    }
}

@Composable
fun MessageBubbleContent(role: String, content: String, agentName: String, onSpeak: (() -> Unit)? = null, interrupted: Boolean = false) {
    val isUser = role == Constants.ROLE_USER
    Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
        if (!isUser) Text(agentName, style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary, modifier = Modifier.padding(horizontal = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isUser && onSpeak != null) {
                androidx.compose.material3.IconButton(onClick = onSpeak, modifier = Modifier.size(32.dp)) {
                    androidx.compose.material3.Icon(Icons.Default.VolumeUp, null, tint = NeoColors.TextSecondary, modifier = Modifier.size(16.dp))
                }
            }
            Box(
                Modifier.widthIn(max = 280.dp)
                    .shadow(4.dp, RoundedCornerShape(18.dp))
                    .background(if (isUser) NeoColors.BubbleUser else NeoColors.BubbleAgent,
                        RoundedCornerShape(
                            topStart = 18.dp, topEnd = 18.dp,
                            bottomStart = if (isUser) 18.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 18.dp
                        ))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(content, color = if (isUser) Color.White else NeoColors.TextPrimary,
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = if (isUser) TextAlign.End else TextAlign.Start)
            }
        }
        if (interrupted) Text("（已中断）", style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
    }
}
