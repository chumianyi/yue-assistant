package com.yue.assistant.ui.screens
import androidx.compose.foundation.background
import com.yue.assistant.ui.components.NeoIconButton

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.yue.assistant.ai.LocalModelManager
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.ui.components.NeoListItem
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class SettingsViewModel @Inject constructor(
    val prefs: SettingsDataStore,
    val localModel: LocalModelManager
) : ViewModel() {
    fun importModel(uri: Uri, name: String, onDone: (String) -> Unit) = viewModelScope.launch {
        val r = localModel.importModel(uri, name)
        onDone(if (r is com.yue.assistant.core.Result.Success) "模型已导入：${r.data.name}" else "导入失败")
    }

    /** 非 suspend 包装：供 UI 回调直接调用 */
    fun setBoolean(key: androidx.datastore.preferences.core.Preferences.Key<Boolean>, value: Boolean) =
        viewModelScope.launch { prefs.setBoolean(key, value) }

    fun setString(key: androidx.datastore.preferences.core.Preferences.Key<String>, value: String) =
        viewModelScope.launch { prefs.setString(key, value) }
}

/** 设置页：主题、语音、低内存、日志、自省、Bing Key、本地模型导入等 */
@Composable
fun SettingsScreen(navController: NavController, vm: SettingsViewModel = hiltViewModel()) {
    val autoTts by vm.prefs.getBoolean(SettingsDataStore.Keys.AUTO_TTS, true).collectAsState(true)
    val logEnabled by vm.prefs.getBoolean(SettingsDataStore.Keys.LOG_ENABLED, true).collectAsState(true)
    val autoIntrospection by vm.prefs.getBoolean(SettingsDataStore.Keys.AUTO_INTROSPECTION, true).collectAsState(true)
    val autoLowMem by vm.prefs.getBoolean(SettingsDataStore.Keys.AUTO_LOW_MEM, true).collectAsState(true)
    val forumBg by vm.prefs.getBoolean(SettingsDataStore.Keys.FORUM_BG_RUN, true).collectAsState(true)
    val groupBg by vm.prefs.getBoolean(SettingsDataStore.Keys.GROUP_BG_RUN, true).collectAsState(true)
    val screenRead by vm.prefs.getBoolean(SettingsDataStore.Keys.AUTO_SCREEN_READ, false).collectAsState(false)
    val lowMemMode by vm.prefs.getBoolean(SettingsDataStore.Keys.LOW_MEM_MODE, false).collectAsState(false)
    val bingKey by vm.prefs.getString(SettingsDataStore.Keys.BING_SUBSCRIPTION_KEY, "").collectAsState("")
    var keyInput by remember { mutableStateOf(bingKey) }
    var msg by remember { mutableStateOf("") }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.importModel(uri, "model.gguf") { msg = it }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Text("设置", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (msg.isNotBlank()) { Text(msg, style = MaterialTheme.typography.bodyMedium, color = NeoColors.Primary); Spacer(Modifier.height(10.dp)) }
            if (lowMemMode) {
                Card(Modifier.fillMaxWidth().padding(bottom = 10.dp), colors = CardDefaults.cardColors(containerColor = NeoColors.Warning.copy(alpha = 0.15f))) {
                    Text("低内存模式已启用：已自动关闭论坛/群聊后台、本地模型与自动自省，保留基础对话、提醒、本地语音。",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
            }
            SettingSwitch("自动语音播报", "智能体回复自动用本地TTS朗读", autoTts) { vm.setBoolean(SettingsDataStore.Keys.AUTO_TTS, it) }
            SettingSwitch("本地日志记录", "记录Agent动作、API与文件操作", logEnabled) { vm.setBoolean(SettingsDataStore.Keys.LOG_ENABLED, it) }
            SettingSwitch("定时后台自省", "整理记忆库、剔除冗余、压缩空间", autoIntrospection) { vm.setBoolean(SettingsDataStore.Keys.AUTO_INTROSPECTION, it) }
            SettingSwitch("低内存自动降级", "2GB运存设备自动关闭高消耗模块", autoLowMem) { vm.setBoolean(SettingsDataStore.Keys.AUTO_LOW_MEM, it) }
            SettingSwitch("论坛后台运行", "进程清除后论坛任务仍执行", forumBg) { vm.setBoolean(SettingsDataStore.Keys.FORUM_BG_RUN, it) }
            SettingSwitch("群聊后台运行", "进程清除后群Agent仍发言", groupBg) { vm.setBoolean(SettingsDataStore.Keys.GROUP_BG_RUN, it) }
            SettingSwitch("屏幕读取能力", "授权后可读取屏幕与执行触控", screenRead) { vm.setBoolean(SettingsDataStore.Keys.AUTO_SCREEN_READ, it) }
            Spacer(Modifier.height(10.dp))
            NeoListItem(Icons.Default.Security, "高危操作权限", "查看与管理已授权的操作", { navController.navigate("permissions") })
            Spacer(Modifier.height(10.dp))
            NeoListItem(Icons.Default.School, "新手引导", "重新查看完整教程", { navController.navigate("onboarding") })
            Spacer(Modifier.height(16.dp))
            Text("Bing 搜索 API Key", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            androidx.compose.foundation.text.BasicTextField(value = keyInput, onValueChange = { keyInput = it }, singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = NeoColors.TextPrimary),
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp)).padding(12.dp))
            Button(onClick = { vm.setString(SettingsDataStore.Keys.BING_SUBSCRIPTION_KEY, keyInput); msg = "Bing Key 已保存" }, Modifier.padding(top = 8.dp)) { Text("保存 Key") }
            Spacer(Modifier.height(16.dp))
            Text("内置离线语音（开箱即用）", style = MaterialTheme.typography.titleMedium, color = NeoColors.Primary)
            Spacer(Modifier.height(6.dp))
            Text("语音合成（VITS 中文）与语音识别（SenseVoice 中/英/日/韩/粤）模型已随安装包内置，基于开源 sherpa-onnx 引擎在本地推理。无需联网、无需导入，音频不会上传。",
                style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
            Spacer(Modifier.height(16.dp))
            Text("本地模型（可选附加功能）", style = MaterialTheme.typography.titleMedium, color = NeoColors.Primary)
            Spacer(Modifier.height(6.dp))
            Text("默认使用 API 方案。导入 GGUF 等权重后可手动开启本地模型模式，可能因算力有限而较慢。",
                style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
            Button(onClick = { modelPicker.launch("*/*") }, Modifier.padding(top = 8.dp)) { Text("导入本地模型权重") }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, style = MaterialTheme.typography.titleMedium); Text(subtitle, style = MaterialTheme.typography.labelSmall, color = NeoColors.TextSecondary) }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
