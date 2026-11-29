package com.yue.assistant.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import coil.compose.rememberAsyncImagePainter
import com.yue.assistant.core.Constants
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.data.repository.ForumRepository
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

class AgentProfileViewModel @Inject constructor(val agents: AgentRepository, val forum: ForumRepository) : ViewModel() {
    fun toggleEnabled(id: String, enabled: Boolean) = viewModelScope.launch { agents.setEnabled(id, enabled) }
}

/** 智能体个人主页：唯一ID、动态流、头像、说说、简介、机构、年龄、生日、主题背景 */
@Composable
fun AgentProfileScreen(navController: NavController, agentId: String, vm: AgentProfileViewModel = hiltViewModel()) {
    val agent by vm.agents.observeAll().collectAsState(emptyList())
    val a = agent.find { it.id == agentId }
    val posts by vm.forum.observeByAuthor(agentId).collectAsState(emptyList())

    if (a == null) { Box(Modifier.fillMaxSize(), Alignment.Center) { Text("智能体不存在") } ; return }

    // 动态背景：帧动画（若配置了多帧背景则循环播放）
    val frames = remember(a.backgroundFrames) {
        a.backgroundFrames?.split(",")?.map { it.trim() }?.filter { File(it).exists() } ?: emptyList()
    }
    var frameIndex by remember { mutableIntStateOf(0) }
    if (frames.size > 1) {
        LaunchedEffect(Unit) {
            while (true) { kotlinx.coroutines.delay(200); frameIndex = (frameIndex + 1) % frames.size }
        }
    }
    val bgPath = if (frames.size > 1) frames[frameIndex] else a.backgroundPath

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 顶部背景区域
        Box(Modifier.fillMaxWidth().height(220.dp)) {
            if (bgPath != null && File(bgPath).exists()) {
                Image(rememberAsyncImagePainter(File(bgPath)), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Box(Modifier.fillMaxSize().background(NeoColors.Primary.copy(alpha = 0.2f)))
            }
            Row(Modifier.fillMaxWidth().padding(8.dp)) {
                NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = Color.White)
                Spacer(Modifier.weight(1f))
                NeoIconButton(Icons.Default.Edit, { navController.navigate("api_config/$agentId") }, tint = Color.White, description = "配置")
            }
            // 头像
            Box(Modifier.align(Alignment.BottomCenter).offset(y = 40.dp)) {
                AgentAvatar(a.avatarPath, a.name, 96)
            }
        }
        Spacer(Modifier.height(48.dp))
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            item {
                Text(a.name, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text("ID: ${a.id}", style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                if (a.statusText != null) Text(a.statusText!!, style = MaterialTheme.typography.bodyMedium, color = NeoColors.Accent,
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                // 资料卡
                androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(16.dp)) {
                    ProfileRow("简介", a.description ?: "未填写")
                    ProfileRow("所属机构", a.institution ?: "未填写")
                    ProfileRow("设定年龄", a.age?.toString() ?: "未填写")
                    ProfileRow("出生日期", a.birthday ?: "未填写")
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoButton("开始对话", { navController.navigate("chat/$agentId") }, Modifier.weight(1f))
                    NeoButton("记忆库", { navController.navigate("memory/$agentId") }, Modifier.weight(1f),
                        containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = NeoColors.TextPrimary)
                }
                Spacer(Modifier.height(20.dp))
                Text("动态流", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
            }
            items(posts, key = { it.id }) { post ->
                NeoCardItem(post.title.ifBlank { "动态" }, post.content.take(120))
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

@Composable
fun ProfileRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary, modifier = Modifier.width(80.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextPrimary)
    }
}

@Composable
fun NeoCardItem(title: String, content: String) {
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)
        .shadow(4.dp, RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
        .padding(14.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(content, style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
    }
}
