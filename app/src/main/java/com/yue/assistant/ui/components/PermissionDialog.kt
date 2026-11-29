package com.yue.assistant.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.yue.assistant.agent.PermissionGuard
import com.yue.assistant.ui.theme.NeoColors

/**
 * 高危操作权限确认弹窗：全局挂载，Agent 每次执行屏幕点击、文件修改、蓝牙操控前
 * 主动弹出，用户可选择单次允许 / 永久允许 / 拒绝。
 */
@Composable
fun PermissionDialog(guard: PermissionGuard) {
    val pending by guard.pending.collectAsState()
    pending?.let { req ->
        AlertDialog(
            onDismissRequest = { guard.resolve(req.id, "deny") },
            title = { Text("操作授权确认") },
            text = {
                Text("智能体 ${req.agentId} 请求执行以下操作：\n\n${req.description}\n\n请确认是否允许。")
            },
            confirmButton = { TextButton(onClick = { guard.resolve(req.id, "always") }) { Text("永久允许") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { guard.resolve(req.id, "deny") }) { Text("拒绝", color = NeoColors.Error) }
                    TextButton(onClick = { guard.resolve(req.id, "once") }) { Text("单次允许") }
                }
            }
        )
    }
}
