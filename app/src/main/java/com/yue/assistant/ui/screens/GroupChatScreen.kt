package com.yue.assistant.ui.screens
import androidx.compose.foundation.background

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.google.gson.Gson
import com.yue.assistant.data.db.entity.GroupMessageEntity
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import kotlinx.coroutines.launch

/** 群聊页：消息、艾特全体、引用、点赞、群公告、管理员权限、自主闲聊开关 */
@Composable
fun GroupChatScreen(navController: NavController, groupId: String, vm: GroupViewModel = hiltViewModel()) {
    val group by vm.groups.getGroupFlow(groupId).collectAsState(null)
    val messages by vm.groups.observeMessages(groupId).collectAsState(emptyList())
    val members by vm.groups.observeMembers(groupId).collectAsState(emptyList())
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var atAll by remember { mutableStateOf(false) }
    var showAnnouncement by remember { mutableStateOf(false) }
    var announcementText by remember { mutableStateOf("") }
    val isAdmin = members.find { it.memberId == "user" }?.role in listOf("owner", "admin")

    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                Text(group?.name ?: "群聊", style = MaterialTheme.typography.titleMedium)
                Text("成员 ${members.size} · ${if (group?.autoChatEnabled == true) "自主闲聊开启" else "自主闲聊关闭"}",
                    style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
            }
            NeoIconButton(Icons.Default.Campaign, { showAnnouncement = true }, tint = NeoColors.Primary, description = "群公告")
        }
        // 群公告展示
        if (group?.announcement?.isNotBlank() == true) {
            Card(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = NeoColors.Primary.copy(alpha = 0.1f))) {
                Text("公告：${group!!.announcement}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
        }
        LazyColumn(modifier = Modifier.weight(1f).padding(horizontal = 16.dp), state = listState) {
            items(messages, key = { it.id }) { m -> GroupMessageItem(m, vm, isAdmin) }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
            NeoIconButton(Icons.Default.AlternateEmail, { atAll = !atAll }, tint = if (atAll) NeoColors.Error else NeoColors.TextSecondary, description = "艾特全体")
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) { NeoTextField(input, { input = it }, placeholder = if (atAll) "@全体成员 " else "发消息…") }
            Spacer(Modifier.width(6.dp))
            NeoIconButton(Icons.Default.Send, {
                if (input.isNotBlank()) {
                    if (atAll && !isAdmin) { /* 非管理员不可艾特全体 */ }
                    else { vm.sendMessage(groupId, input, atAll, emptyList()); input = ""; atAll = false }
                }
            }, tint = NeoColors.Primary, description = "发送")
        }
        // 自主闲聊开关
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("AI 自主闲聊", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = group?.autoChatEnabled ?: false, onCheckedChange = { vm.setAutoChat(groupId, it) })
        }
    }

    if (showAnnouncement) AlertDialog(onDismissRequest = { showAnnouncement = false }, title = { Text("群公告") },
        text = {
            Column {
                if (isAdmin) NeoTextField(announcementText.ifBlank { group?.announcement ?: "" }, { announcementText = it }, singleLine = false)
                else Text(group?.announcement ?: "暂无公告（仅群主/管理员可编辑）")
            }
        },
        confirmButton = { if (isAdmin) TextButton(onClick = { vm.setAnnouncement(groupId, announcementText); showAnnouncement = false }) { Text("发布") } },
        dismissButton = { TextButton(onClick = { showAnnouncement = false }) { Text("关闭") } })
}

@Composable
fun GroupMessageItem(m: GroupMessageEntity, vm: GroupViewModel, isAdmin: Boolean) {
    val quote = if (m.quoteMessageId != null) "（引用消息）" else ""
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(if (m.atAll) "@全体成员 ${m.senderId}" else m.senderId, style = MaterialTheme.typography.labelSmall, color = NeoColors.Primary)
        Text("$quote${m.content}", style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = { vm.likeMessage(m.id) }) { Text("赞 ${m.likeCount}") }
    }
}
