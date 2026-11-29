package com.yue.assistant.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.yue.assistant.core.Constants
import com.yue.assistant.ui.components.NeoListItem
import com.yue.assistant.ui.theme.NeoColors

/** 我的页面：设置入口集合 */
@Composable
fun ProfileTab(navController: NavController) {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        item {
            Spacer(Modifier.height(12.dp))
            Text("我的", style = MaterialTheme.typography.headlineMedium, color = NeoColors.TextPrimary)
            Spacer(Modifier.height(16.dp))
        }
        item { NeoListItem(Icons.Default.Tune, "设置", "主题、语音、低内存模式等", { navController.navigate("settings") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.Api, "API 配置", "为智能体配置语言/图像/搜索接口", { navController.navigate("api_config/agent_xiaoc_default") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.Extension, "技能管理", "导入、编写、启停 Skill", { navController.navigate("skills") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.Sync, "凝聚同步", "NFC / 蓝牙 / WiFi 点对点同步", { navController.navigate("sync") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.ConfirmationNumber, "电子票证", "保存并用 NFC 核验", { navController.navigate("tickets") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.Backup, "备份与恢复", "导出/导入完整本地数据库", { navController.navigate("backup") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.Article, "本地日志", "查看与清空运行日志", { navController.navigate("logs") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.School, "重新查看引导", "重看新手教程", { navController.navigate("onboarding") }) }
        item { Spacer(Modifier.height(10.dp)) }
        item { NeoListItem(Icons.Default.Info, "关于", "作者邮箱：${Constants.AUTHOR_EMAIL}", { navController.navigate("disclaimer") }) }
        item { Spacer(Modifier.height(80.dp)) }
    }
}
