package com.yue.assistant.ui.screens
import androidx.compose.foundation.background
import com.yue.assistant.ui.components.NeoTextField

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.core.Constants
import com.yue.assistant.data.db.entity.MemoryEntity
import com.yue.assistant.data.repository.MemoryRepository
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class MemoryViewModel @Inject constructor(val memory: MemoryRepository) : ViewModel() {
    fun delete(id: Long) = viewModelScope.launch { memory.delete(id) }
    fun clear(agentId: String) = viewModelScope.launch { memory.clear(agentId) }
    fun clearAll() = viewModelScope.launch { memory.clearAll() }
    fun edit(m: MemoryEntity, content: String) = viewModelScope.launch { memory.update(m.copy(content = content, updatedAt = System.currentTimeMillis())) }
    fun deleteVariable(agentId: String, key: String) = viewModelScope.launch { memory.deleteVariable(agentId, key) }
}

/** 记忆管理页：全部记忆条目可查看、分类筛选、检索、回溯、修改、删除、一键清空 */
@Composable
fun MemoryScreen(navController: NavController, agentId: String, vm: MemoryViewModel = hiltViewModel()) {
    val all by vm.memory.observe(agentId).collectAsState(emptyList())
    val variables by vm.memory.observeVariables(agentId).collectAsState(emptyList())
    var filter by remember { mutableStateOf("all") }
    var query by remember { mutableStateOf("") }
    var showClearDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MemoryEntity?>(null) }
    var editText by remember { mutableStateOf("") }

    val types = listOf("all" to "全部", Constants.MEM_SHORT to "短期会话", Constants.MEM_LONG to "长期档案",
        Constants.MEM_EVENT to "事件任务", Constants.MEM_INTERACTION to "智能体交互")

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Spacer(Modifier.width(8.dp))
            Text("记忆库", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            NeoIconButton(Icons.Default.DeleteForever, { showClearDialog = true }, tint = NeoColors.Error, description = "清空")
        }
        // 分类标签
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            types.take(4).forEach { (key, label) ->
                FilterChip(selected = filter == key, onClick = { filter = key }, label = { Text(label) })
            }
        }
        // 搜索框
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            NeoTextField(query, { query = it }, placeholder = "检索记忆内容…", leadingIcon = Icons.Default.Search)
        }
        // 变量记忆区
        if (variables.isNotEmpty()) {
            Text("记住的个人信息（${variables.size}）", style = MaterialTheme.typography.titleMedium,
                color = NeoColors.Primary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
            LazyColumn(Modifier.weight(0.3f).padding(horizontal = 16.dp)) {
                items(variables, key = { it.key }) { v ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("[${v.category}] ${v.key}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(v.value, style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
                        IconButton(onClick = { vm.deleteVariable(agentId, v.key) }) {
                            Icon(Icons.Default.Close, null, tint = NeoColors.Error, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        // 记忆条目
        val shown = all.filter { filter == "all" || it.type == filter }
            .filter { query.isBlank() || it.content.contains(query, true) }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            items(shown, key = { it.id }) { m ->
                NeoCard(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(typeLabel(m.type), style = MaterialTheme.typography.labelSmall, color = NeoColors.Primary)
                        Spacer(Modifier.weight(1f))
                        Text("重要度 ${(m.importance * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(m.content, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    Row {
                        TextButton(onClick = { editing = m; editText = m.content }) { Text("修改") }
                        TextButton(onClick = { vm.delete(m.id) }) { Text("删除", color = NeoColors.Error) }
                    }
                }
            }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }

    if (showClearDialog) AlertDialog(onDismissRequest = { showClearDialog = false },
        title = { Text("清空记忆库") }, text = { Text("确定要清空该智能体的全部记忆吗？此操作不可撤销。") },
        confirmButton = { TextButton(onClick = { vm.clear(agentId); showClearDialog = false }) { Text("确定清空", color = NeoColors.Error) } },
        dismissButton = { TextButton(onClick = { showClearDialog = false }) { Text("取消") } })

    editing?.let { m ->
        AlertDialog(onDismissRequest = { editing = null }, title = { Text("修改记忆") },
            text = { NeoTextField(editText, { editText = it }, singleLine = false) },
            confirmButton = { TextButton(onClick = { vm.edit(m, editText); editing = null }) { Text("保存") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("取消") } })
    }
}

private fun typeLabel(t: String) = when (t) {
    Constants.MEM_SHORT -> "短期会话"
    Constants.MEM_LONG -> "长期档案"
    Constants.MEM_EVENT -> "事件任务"
    Constants.MEM_INTERACTION -> "智能体交互"
    else -> "记忆"
}
