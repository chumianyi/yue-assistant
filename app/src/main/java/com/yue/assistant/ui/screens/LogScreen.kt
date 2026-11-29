package com.yue.assistant.ui.screens
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Divider

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.data.repository.MiscRepository
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

class LogViewModel @Inject constructor(val misc: MiscRepository) : ViewModel() {
    fun clear() = viewModelScope.launch { misc.clearLogs() }
}

/** 本地日志页：Agent动作、API调用、文件操作记录，可查看、清空 */
@Composable
fun LogScreen(navController: NavController, vm: LogViewModel = hiltViewModel()) {
    var logs by remember { mutableStateOf(listOf<com.yue.assistant.data.db.entity.LogEntity>()) }
    var showClear by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { logs = vm.misc.logs(500) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Text("本地日志", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f).padding(start = 8.dp))
            NeoIconButton(Icons.Default.Delete, { showClear = true }, tint = NeoColors.Error, description = "清空日志")
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            items(logs, key = { it.id }) { log ->
                Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
                    Text("[$time] [${log.level}] [${log.category}] ${log.message}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (log.level == "E") NeoColors.Error else NeoColors.TextPrimary)
                }
                Divider(color = NeoColors.DarkShadow.copy(alpha = 0.2f))
            }
        }
    }
    if (showClear) AlertDialog(onDismissRequest = { showClear = false }, title = { Text("清空日志") },
        text = { Text("确定清空全部本地日志吗？") },
        confirmButton = { TextButton(onClick = { vm.clear(); logs = emptyList(); showClear = false }) { Text("清空", color = NeoColors.Error) } },
        dismissButton = { TextButton(onClick = { showClear = false }) { Text("取消") } })
}
