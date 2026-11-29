package com.yue.assistant.ui.screens
import androidx.compose.foundation.background
import com.yue.assistant.ui.components.NeoIconButton

import androidx.compose.foundation.layout.*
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
import com.yue.assistant.ai.LlmClient
import com.yue.assistant.core.Constants
import com.yue.assistant.core.Result
import com.yue.assistant.data.db.entity.ApiConfigEntity
import com.yue.assistant.data.repository.ConfigRepository
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.components.NeoTextField
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

class ApiConfigViewModel @Inject constructor(val config: ConfigRepository, val llmClient: LlmClient) : ViewModel() {
    val testResult = MutableStateFlow<String?>(null)

    fun save(agentId: String, type: String, cfg: ApiConfigEntity, onDone: () -> Unit) = viewModelScope.launch {
        config.saveConfig(cfg.copy(agentId = agentId, type = type))
        onDone()
    }
    fun test(cfg: ApiConfigEntity) = viewModelScope.launch {
        testResult.value = "正在测试连接…"
        when (val r = llmClient.testConnection(cfg)) {
            is Result.Success -> testResult.value = "✓ ${r.data}"
            is Result.Failure -> testResult.value = "✗ ${r.message}"
            else -> {}
        }
    }
}

/** API 配置页：每个智能体独立隔离配置语言/图像/搜索，自定义请求头/体、超时、上下文、采样参数，连通性测试 */
@Composable
fun ApiConfigScreen(navController: NavController, agentId: String, vm: ApiConfigViewModel = hiltViewModel()) {
    var type by remember { mutableStateOf(Constants.API_LLM) }
    var baseUrl by remember { mutableStateOf("") }
    var apiKey by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var headers by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var timeout by remember { mutableStateOf("30000") }
    var context by remember { mutableStateOf("8192") }
    var temperature by remember { mutableStateOf("0.8") }
    var topP by remember { mutableStateOf("0.9") }
    var maxTokens by remember { mutableStateOf("1024") }
    val testResult by vm.testResult.collectAsState()

    val types = listOf(Constants.API_LLM to "语言模型", Constants.API_VISION to "图像模型", Constants.API_SEARCH to "搜索 API")
    val currentCfg = ApiConfigEntity(
        agentId = agentId, type = type, baseUrl = baseUrl, apiKey = apiKey, model = model,
        customHeaders = headers.ifBlank { null }, customBody = body.ifBlank { null },
        timeoutMs = timeout.toIntOrNull() ?: 30000, maxContextWindow = context.toIntOrNull() ?: 8192,
        temperature = temperature.toFloatOrNull() ?: 0.8f, topP = topP.toFloatOrNull() ?: 0.9f,
        maxTokens = maxTokens.toIntOrNull() ?: 1024
    )

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Text("API 配置", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text("为智能体 $agentId 独立配置，各套配置互相隔离", style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                types.forEach { (key, label) -> FilterChip(selected = type == key, onClick = { type = key }, label = { Text(label) }) }
            }
            Spacer(Modifier.height(16.dp))
            NeoTextField(baseUrl, { baseUrl = it }, placeholder = "API 地址（如 https://api.xxx.com/v1/chat/completions）")
            Spacer(Modifier.height(10.dp))
            NeoTextField(apiKey, { apiKey = it }, placeholder = "API Key", password = true)
            Spacer(Modifier.height(10.dp))
            NeoTextField(model, { model = it }, placeholder = "模型名称（如 gpt-4o-mini）")
            Spacer(Modifier.height(10.dp))
            NeoTextField(headers, { headers = it }, placeholder = "自定义请求头 JSON（可选）")
            Spacer(Modifier.height(10.dp))
            NeoTextField(body, { body = it }, placeholder = "自定义请求体参数 JSON（可选）")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { NeoTextField(timeout, { timeout = it }, placeholder = "超时ms") }
                Box(Modifier.weight(1f)) { NeoTextField(context, { context = it }, placeholder = "上下文窗口") }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { NeoTextField(temperature, { temperature = it }, placeholder = "温度") }
                Box(Modifier.weight(1f)) { NeoTextField(topP, { topP = it }, placeholder = "Top-P") }
                Box(Modifier.weight(1f)) { NeoTextField(maxTokens, { maxTokens = it }, placeholder = "最大Token") }
            }
            Spacer(Modifier.height(16.dp))
            if (testResult != null) {
                Text(testResult!!, style = MaterialTheme.typography.bodyMedium,
                    color = if (testResult!!.startsWith("✓")) NeoColors.Success else NeoColors.Error)
                Spacer(Modifier.height(8.dp))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeoButton("测试连通性", { vm.test(currentCfg) }, Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = NeoColors.TextPrimary)
                NeoButton("保存配置", { vm.save(agentId, type, currentCfg) { navController.popBackStack() } }, Modifier.weight(1f))
            }
            Spacer(Modifier.height(30.dp))
            // 本地模型入口说明
            Text("本地模型（可选）", style = MaterialTheme.typography.titleMedium, color = NeoColors.Primary)
            Spacer(Modifier.height(6.dp))
            Text("默认使用 API 方案。如需本地运行，请到设置页导入 GGUF 权重文件并手动开启本地模型模式。",
                style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
            Spacer(Modifier.height(40.dp))
        }
    }
}
