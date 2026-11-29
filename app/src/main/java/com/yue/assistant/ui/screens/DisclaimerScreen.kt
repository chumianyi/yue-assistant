package com.yue.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.core.Constants
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class DisclaimerViewModel @Inject constructor(private val prefs: SettingsDataStore) : ViewModel() {
    fun accept(onDone: () -> Unit) = viewModelScope.launch {
        prefs.setBoolean(SettingsDataStore.Keys.DISCLAIMER_ACCEPTED, true)
        onDone()
    }
}

/** 免责声明页：首次启动必须阅读并勾选同意 */
@Composable
fun DisclaimerScreen(navController: NavController, vm: DisclaimerViewModel = hiltViewModel()) {
    var agreed by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Spacer(Modifier.height(24.dp))
        Text("免责声明", style = MaterialTheme.typography.headlineLarge, color = NeoColors.Primary)
        Spacer(Modifier.height(12.dp))
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            val sections = listOf(
                "一、数据隐私" to "YUE助理所有对话记录、智能体档案、记忆库、图片缓存、本地配置与论坛数据均保存在您的手机本地，不会自动上传隐私数据、聊天内容或智能体资料到任何自建后端服务器。本应用不存在专属后台服务。",
                "二、联网 API" to "当您主动配置并使用语言模型、图像模型或搜索 API 时，相关内容会发送给您自行配置的第三方接口。请在配置前阅读对应服务商的隐私政策。您导入的图片仅在本地读取后送入您配置的图像 API，不会上传至其他平台。",
                "三、AI 内容风险" to "智能体生成的内容由 AI 模型产生，可能存在不准确或不当之处，仅供陪伴与参考，不构成任何医疗、法律、投资或重大决策建议。请理性判断，勿完全依赖。",
                "四、设备能力" to "屏幕读取、触控、文件管理、蓝牙控制、NFC 等高危操作均需您显式授权后才会执行，全部在本地完成。请谨慎授予相关权限。",
                "五、本地模型" to "本地 GGUF 等模型为可选附加功能，需您手动导入权重并开启，可能因设备算力有限出现缓慢或占用资源的情况。",
                "六、联系方式" to "作者联系邮箱：${Constants.AUTHOR_EMAIL}"
            )
            sections.forEach { (title, body) ->
                Text(title, style = MaterialTheme.typography.titleMedium, color = NeoColors.TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
                Spacer(Modifier.height(16.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Checkbox(checked = agreed, onCheckedChange = { agreed = it })
            Text("我已阅读并同意以上免责声明", style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(12.dp))
        NeoButton("同意并继续", onClick = { if (agreed) vm.accept { navController.navigate("onboarding") } }, enabled = agreed, modifier = Modifier.fillMaxWidth())
    }
}
