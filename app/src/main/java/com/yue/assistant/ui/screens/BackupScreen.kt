package com.yue.assistant.ui.screens
import androidx.compose.foundation.background

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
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
import com.yue.assistant.core.Result
import com.yue.assistant.data.files.LocalFileManager
import com.yue.assistant.sync.SyncDataBundle
import com.yue.assistant.sync.SyncManager
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

class BackupViewModel @Inject constructor(
    val bundle: SyncDataBundle,
    val sync: SyncManager,
    val fileManager: LocalFileManager,
    val database: com.yue.assistant.data.db.YueDatabase,
    @dagger.hilt.android.qualifiers.ApplicationContext val appContext: android.content.Context
) : ViewModel() {
    val message = MutableStateFlow("")

    fun export(uri: Uri?) = viewModelScope.launch {
        message.value = "正在导出…"
        try {
            val json = bundle.export(database, sync.deviceId())
            if (uri != null) {
                appContext.contentResolver.openOutputStream(uri)?.use {
                    it.write(json.toByteArray())
                }
                message.value = "数据库备份已导出到指定位置"
            } else {
                val out = File(fileManager.backupsDir, "backup_${System.currentTimeMillis()}.json")
                out.writeText(json)
                message.value = "备份已保存到：${out.absolutePath}"
            }
        } catch (e: Exception) { message.value = "导出失败：${e.message}" }
    }

    fun import(uri: Uri, onDone: (String) -> Unit) = viewModelScope.launch {
        message.value = "正在导入…"
        try {
            val json = appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
            val report = bundle.import(database, json)
            val msg = "恢复完成：成功 ${report.success} 项，失败 ${report.fail} 项。${report.message}"
            message.value = msg
            onDone(msg)
        } catch (e: Exception) { message.value = "导入失败：${e.message}" }
    }
}

/** 备份与恢复：导出完整本地数据库备份包，导入后完整恢复 */
@Composable
fun BackupScreen(navController: NavController, vm: BackupViewModel = hiltViewModel()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val msg by vm.message.collectAsState()
    var showResult by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> vm.export(uri) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) vm.import(uri) { showResult = true } }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            androidx.compose.material3.IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.Default.ArrowBack, null) }
            Text("备份与恢复", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
        }
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Text("所有备份文件仅保存在您指定的本机目录，不上传云端。", style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
            Spacer(Modifier.height(24.dp))
            NeoButton("导出完整数据库备份", { exportLauncher.launch("yue_backup_${System.currentTimeMillis()}.json") }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            NeoButton("导入备份并恢复", { importLauncher.launch("application/json") }, Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = NeoColors.TextPrimary)
            Spacer(Modifier.height(24.dp))
            if (msg.isNotBlank()) Text(msg, style = MaterialTheme.typography.bodyMedium, color = NeoColors.Primary)
            Spacer(Modifier.height(40.dp))
            Text("恢复将覆盖同 ID 的现有数据，请谨慎操作。", style = MaterialTheme.typography.labelSmall, color = NeoColors.Error)
        }
    }
    if (showResult) AlertDialog(onDismissRequest = { showResult = false }, title = { Text("恢复结果") },
        text = { Text(msg) }, confirmButton = { TextButton(onClick = { showResult = false }) { Text("知道了") } })
}
