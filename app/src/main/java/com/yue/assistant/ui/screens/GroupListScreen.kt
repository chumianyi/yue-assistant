package com.yue.assistant.ui.screens
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.yue.assistant.ui.components.NeoTextField

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.theme.NeoColors

/** AI 聊群列表：创建群聊，群数据全部本地 */
@Composable
fun GroupListScreen(navController: NavController, embedded: Boolean = false, vm: GroupViewModel = hiltViewModel()) {
    val groups by vm.groups.observeGroups().collectAsState(emptyList())
    val agents by vm.agents.observeAll().collectAsState(emptyList())
    var showCreate by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            if (!embedded) item { Spacer(Modifier.height(16.dp)); Text("AI 聊群", style = MaterialTheme.typography.headlineMedium) }
            item { Spacer(Modifier.height(12.dp)) }
            items(groups, key = { it.id }) { g ->
                NeoCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), onClick = { navController.navigate("group/${g.id}") }) {
                    Text(g.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(g.announcement.ifBlank { "点击群聊查看消息" }, style = MaterialTheme.typography.bodyMedium,
                        color = NeoColors.TextSecondary, maxLines = 1)
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        FloatingActionButton(onClick = { showCreate = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp), containerColor = NeoColors.Primary) {
            Icon(Icons.Default.Add, "创建群聊", tint = androidx.compose.ui.graphics.Color.White)
        }
    }

    if (showCreate) AlertDialog(onDismissRequest = { showCreate = false }, title = { Text("创建 AI 聊群") },
        text = {
            Column {
                NeoTextField(name, { name = it }, placeholder = "群名称")
                Spacer(Modifier.height(12.dp))
                Text("选择智能体成员：", style = MaterialTheme.typography.bodyMedium)
                agents.forEach { a ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = a.id in selected, onCheckedChange = {
                            selected = if (it) selected + a.id else selected - a.id
                        })
                        Text(a.name)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = {
            vm.createGroup(name, selected.toList()); name = ""; selected = emptySet(); showCreate = false
        }) { Text("创建") } },
        dismissButton = { TextButton(onClick = { showCreate = false }) { Text("取消") } })
}
