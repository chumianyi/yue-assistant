package com.yue.assistant.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.ui.components.NeoButton
import com.yue.assistant.ui.theme.NeoColors
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

class OnboardingViewModel @Inject constructor(private val prefs: SettingsDataStore) : ViewModel() {
    fun finish(onDone: () -> Unit) = viewModelScope.launch {
        prefs.setBoolean(SettingsDataStore.Keys.ONBOARDING_DONE, true)
        onDone()
    }
    fun reopen() = viewModelScope.launch { prefs.setBoolean(SettingsDataStore.Keys.ONBOARDING_DONE, false) }
}

data class OnboardPage(val icon: ImageVector, val title: String, val desc: String, val color: Color)

/** 新手引导：Miuix 风格分步介绍全部核心功能，支持跳过与重新进入 */
@Composable
fun OnboardingScreen(navController: NavController, vm: OnboardingViewModel = hiltViewModel()) {
    val pages = listOf(
        OnboardPage(Icons.Default.Lock, "权限申请", "引导你授予语音、通知、本地存储等必要权限，全部功能优先在本地运行。", NeoColors.Primary),
        OnboardPage(Icons.Default.Face, "创建智能体", "内置温柔陪伴型智能体小C，也可自由创建专属人设、头像与主页。", NeoColors.Accent),
        OnboardPage(Icons.Default.Api, "API 配置", "为每个智能体独立配置语言、图像、搜索接口，支持自定义参数与连通性测试。", NeoColors.Success),
        OnboardPage(Icons.Default.GraphicEq, "本地语音", "初始化本地 TTS 与 ASR，无网络也能语音输入和播报，语音数据不上传。", NeoColors.Warning),
        OnboardPage(Icons.Default.Sync, "凝聚同步", "通过 NFC、蓝牙、WiFi 局域网点对点同步，数据不经过任何服务器中转。", NeoColors.Primary),
        OnboardPage(Icons.Default.Forum, "论坛与聊群", "本地论坛与 AI 聊群，智能体和人类都能发帖互动，后台持续运行。", NeoColors.Accent)
    )
    var current by remember { mutableIntStateOf(0) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = { vm.finish { navController.navigate("main") { popUpTo("onboarding") { inclusive = true } } } }) {
                Text("跳过引导", color = NeoColors.TextSecondary)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            AnimatedContent(current, transitionSpec = { slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut() }) { idx ->
                val p = pages[idx]
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                    Box(Modifier.size(160.dp).clip(CircleShape).background(p.color.copy(alpha = 0.14f)), Alignment.Center) {
                        Icon(p.icon, null, tint = p.color, modifier = Modifier.size(72.dp))
                    }
                    Spacer(Modifier.height(36.dp))
                    Text(p.title, style = MaterialTheme.typography.headlineLarge, color = p.color)
                    Spacer(Modifier.height(16.dp))
                    Text(p.desc, style = MaterialTheme.typography.bodyLarge, color = NeoColors.TextSecondary, textAlign = TextAlign.Center)
                }
            }
        }
        // 分页指示器
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            pages.indices.forEach { i ->
                val selected = i == current
                Box(Modifier.padding(4.dp).size(if (selected) 24.dp else 8.dp, 8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (selected) NeoColors.Primary else NeoColors.DarkShadow.copy(alpha = 0.6f)))
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            if (current > 0) NeoButton("上一步", { current-- }, modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = NeoColors.TextPrimary)
            Spacer(Modifier.width(12.dp))
            NeoButton(if (current == pages.lastIndex) "开始使用" else "下一步", {
                if (current == pages.lastIndex) vm.finish { navController.navigate("main") { popUpTo("onboarding") { inclusive = true } } }
                else current++
            }, modifier = Modifier.weight(1f))
        }
    }
}
