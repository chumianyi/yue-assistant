package com.yue.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.yue.assistant.data.repository.AgentRepository
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

class AgentListViewModel @Inject constructor(val agents: AgentRepository) : ViewModel()

@Composable
fun AgentListTab(navController: NavController, vm: AgentListViewModel = hiltViewModel()) {
    val agentList by vm.agents.observeAll().collectAsState(emptyList())
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item {
                Spacer(Modifier.height(12.dp))
                Text("我的智能体", style = MaterialTheme.typography.headlineMedium, color = NeoColors.TextPrimary)
                Spacer(Modifier.height(16.dp))
            }
            items(agentList, key = { it.id }) { agent ->
                NeoCard(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    onClick = { navController.navigate("agent_profile/${agent.id}") }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AgentAvatar(agent.avatarPath, agent.name)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(agent.name, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text("ID: ${agent.id.take(16)}", style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
                            Spacer(Modifier.height(4.dp))
                            Text(agent.description ?: "点击查看主页", style = MaterialTheme.typography.bodyMedium,
                                color = NeoColors.TextSecondary, maxLines = 2)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        FloatingActionButton(onClick = { navController.navigate("agent_create") },
            Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = NeoColors.Primary) {
            Icon(Icons.Default.Add, "创建智能体", tint = androidx.compose.ui.graphics.Color.White)
        }
    }
}
