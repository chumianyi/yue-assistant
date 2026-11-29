package com.yue.assistant.ui.screens
import androidx.compose.foundation.background

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.core.Constants
import com.yue.assistant.ui.components.NeoIconButton
import com.yue.assistant.ui.components.NeoListItem
import com.yue.assistant.ui.theme.NeoColors

/** 权限管理页：列出所有高危操作类型及说明 */
@Composable
fun PermissionScreen(navController: NavController) {
    data class PermItem(val title: String, val desc: String)
    val actions = listOf(
        PermItem("屏幕点击/长按", "允许智能体模拟点击屏幕指定位置"),
        PermItem("屏幕滑动/缩放", "允许智能体滑动或双指缩放屏幕"),
        PermItem("文件修改", "允许智能体新建、编辑、删除、移动文件"),
        PermItem("蓝牙设备控制", "允许智能体向已配对蓝牙设备下发指令"),
        PermItem("NFC 写入", "允许智能体写入 NFC 标签"),
        PermItem("技能执行", "允许智能体执行本地 Skill 脚本")
    )
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            NeoIconButton(Icons.Default.ArrowBack, { navController.popBackStack() }, tint = NeoColors.TextPrimary)
            Text("高危操作权限", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 8.dp))
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            item {
                Text("每次执行高危操作前都会弹窗确认，可选择单次允许或永久允许。所有操作均在本地完成。",
                    style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
                Spacer(Modifier.height(12.dp))
            }
            items(actions.size) { i ->
                val item = actions[i]
                NeoListItem(Icons.Default.Shield, item.title, item.desc, {}) {}
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
