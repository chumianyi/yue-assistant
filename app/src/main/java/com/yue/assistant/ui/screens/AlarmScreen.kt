package com.yue.assistant.ui.screens
import androidx.compose.ui.Alignment

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.agent.AgentEngine
import com.yue.assistant.data.db.entity.TaskEntity
import com.yue.assistant.data.repository.TaskRepository
import com.yue.assistant.service.AlarmScheduler
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoCard
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class AlarmViewModel @Inject constructor(
    val tasks: TaskRepository,
    val engine: AgentEngine,
    val scheduler: AlarmScheduler
) : ViewModel() {
    fun addAlarm(title: String, triggerAt: Long) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val id = tasks.add(TaskEntity(agentId = "agent_xiaoc_default", title = title, type = "alarm", triggerAt = triggerAt))
        tasks.get(id)?.let { scheduler.schedule(it) }
    }
    fun addReminder(title: String, desc: String, triggerAt: Long, repeat: String?) = viewModelScope.launch {
        if (title.isBlank()) return@launch
        val id = tasks.add(TaskEntity(agentId = "agent_xiaoc_default", title = title, description = desc,
            type = "reminder", triggerAt = triggerAt, repeatRule = repeat))
        tasks.get(id)?.let { scheduler.schedule(it) }
    }
    fun delete(t: TaskEntity) = viewModelScope.launch { scheduler.cancel(t); tasks.delete(t) }
}

/** 闹钟提醒页：创建闹钟/定时提醒，系统原生闹钟保证进程清理后仍触发 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmScreen(navController: NavController, vm: AlarmViewModel = hiltViewModel()) {
    val taskList by vm.tasks.observeAll().collectAsState(emptyList())
    var showAdd by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var hour by remember { mutableStateOf("8") }
    var minute by remember { mutableStateOf("0") }
    var isAlarm by remember { mutableStateOf(true) }
    var repeat by remember { mutableStateOf("不重复") }

    val repeats = listOf("不重复" to null, "每天" to "daily", "每周" to "weekly", "每小时" to "hourly")

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item { Spacer(Modifier.height(16.dp)); Text("闹钟与提醒", style = MaterialTheme.typography.headlineMedium); Spacer(Modifier.height(12.dp)) }
            items(taskList, key = { it.id }) { t ->
                NeoCard(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
                    Text(t.title, style = MaterialTheme.typography.titleMedium)
                    Text("${if (t.type == "alarm") "闹钟" else "提醒"} · ${t.status}", style = MaterialTheme.typography.labelSmall, color = NeoColors.Primary)
                    t.triggerAt?.let {
                        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(it))
                        Text("触发时间：$fmt", style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
                    }
                    TextButton(onClick = { vm.delete(t) }) { Text("删除", color = NeoColors.Error) }
                }
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
        FloatingActionButton(onClick = { showAdd = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp), containerColor = NeoColors.Primary) {
            Icon(Icons.Default.Add, "添加", tint = androidx.compose.ui.graphics.Color.White)
        }
    }

    if (showAdd) AlertDialog(onDismissRequest = { showAdd = false }, title = { Text("新建闹钟/提醒") },
        text = {
            Column {
                Row { FilterChip(selected = isAlarm, onClick = { isAlarm = true }, label = { Text("闹钟") }); Spacer(Modifier.width(8.dp)); FilterChip(selected = !isAlarm, onClick = { isAlarm = false }, label = { Text("提醒") }) }
                Spacer(Modifier.height(8.dp))
                NeoTextField(title, { title = it }, placeholder = "标题")
                if (!isAlarm) { Spacer(Modifier.height(8.dp)); NeoTextField(desc, { desc = it }, placeholder = "提醒内容") }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) { NeoTextField(hour, { hour = it }, placeholder = "时") }
                    Box(Modifier.weight(1f)) { NeoTextField(minute, { minute = it }, placeholder = "分") }
                }
                Spacer(Modifier.height(8.dp))
                Text("重复：", style = MaterialTheme.typography.labelSmall)
                repeats.forEach { (label, _) -> FilterChip(selected = repeat == label, onClick = { repeat = label }, label = { Text(label) }) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour.toIntOrNull() ?: 8)
                    set(Calendar.MINUTE, minute.toIntOrNull() ?: 0)
                    set(Calendar.SECOND, 0)
                }
                var time = cal.timeInMillis
                if (time <= System.currentTimeMillis()) time += 24 * 3600 * 1000L
                val repeatRule = repeats.find { it.first == repeat }?.second
                if (isAlarm) vm.addAlarm(title, time) else vm.addReminder(title, desc, time, repeatRule)
                title = ""; desc = ""; showAdd = false
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = { showAdd = false }) { Text("取消") } })
}
