package com.yue.assistant.ui.screens
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.capability.SkillEngine
import com.yue.assistant.data.repository.ConfigRepository
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class SkillViewModel @Inject constructor(val engine: SkillEngine, val config: ConfigRepository) : ViewModel() {
    fun import(name: String, script: String, onDone: () -> Unit) = viewModelScope.launch {
        if (name.isNotBlank() && script.isNotBlank()) { engine.importSkill(name, script); onDone() }
    }
    fun toggle(id: String, enabled: Boolean) = viewModelScope.launch { engine.setEnabled(id, enabled) }
    fun delete(skill: com.yue.assistant.data.db.entity.SkillEntity) = viewModelScope.launch { engine.deleteSkill(skill) }
}

/** 技能管理：导入/编写 Skill，独立开关，本地解析执行 */
@Composable
fun SkillScreen(navController: NavController, vm: SkillViewModel = hiltViewModel()) {
    val skills by vm.config.observeSkills().collectAsState(emptyList())
    var showImport by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var script by remember { mutableStateOf("def main(params):\n    return \"你好，技能已运行\"\n") }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item { Spacer(Modifier.height(16.dp)); Text("技能管理", style = MaterialTheme.typography.headlineMedium); Spacer(Modifier.height(12.dp)) }
            items(skills, key = { it.id }) { s ->
                NeoCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, style = MaterialTheme.typography.titleMedium)
                            Text(s.description.ifBlank { "本地脚本：${s.scriptPath.substringAfterLast('/')}" },
                                style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
                        }
                        Switch(checked = s.enabled, onCheckedChange = { vm.toggle(s.id, it) })
                    }
                    TextButton(onClick = { vm.delete(s) }) { Text("删除", color = NeoColors.Error) }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        FloatingActionButton(onClick = { showImport = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp), containerColor = NeoColors.Primary) {
            Icon(Icons.Default.Add, "导入技能", tint = androidx.compose.ui.graphics.Color.White)
        }
    }

    if (showImport) AlertDialog(onDismissRequest = { showImport = false }, title = { Text("导入 / 编写技能") },
        text = {
            Column {
                NeoTextField(name, { name = it }, placeholder = "技能名称")
                Spacer(Modifier.height(10.dp))
                NeoTextField(script, { script = it }, placeholder = "Python 脚本内容", singleLine = false)
                Spacer(Modifier.height(6.dp))
                Text("脚本在本地解析执行，入口函数默认为 main(params)", style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                vm.import(name, script) {
                    name = ""
                    showImport = false
                }
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = { showImport = false }) { Text("取消") } }
    )
}
