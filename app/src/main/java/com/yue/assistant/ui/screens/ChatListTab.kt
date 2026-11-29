package com.yue.assistant.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.data.repository.ChatRepository
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.flatMapLatest
import javax.inject.Inject

class ChatListViewModel @Inject constructor(val agents: AgentRepository, val chats: ChatRepository) : ViewModel()

@Composable
fun ChatListTab(navController: NavController, vm: ChatListViewModel = hiltViewModel()) {
    val agentList by vm.agents.observeAll().collectAsState(emptyList())
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("对话", style = MaterialTheme.typography.headlineMedium, color = NeoColors.TextPrimary)
            Spacer(Modifier.height(16.dp))
        }
        items(agentList, key = { it.id }) { agent ->
            NeoCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                onClick = { navController.navigate("chat/${agent.id}") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AgentAvatar(agent.avatarPath, agent.name)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(agent.name, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(agent.statusText ?: agent.description ?: "开始一段温暖的对话吧",
                            style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary, maxLines = 1)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = NeoColors.TextSecondary)
                }
            }
        }
        item { Spacer(Modifier.height(80.dp)) }
    }
}
