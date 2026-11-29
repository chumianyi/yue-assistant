package com.yue.assistant.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.yue.assistant.ui.theme.NeoColors
import java.io.File

/** 智能体头像组件：有头像显示本地图片，无头像显示首字母占位圆 */
@Composable
fun AgentAvatar(path: String?, name: String, size: Int = 56) {
    if (path != null && File(path).exists()) {
        AsyncImage(model = File(path), contentDescription = name,
            modifier = Modifier.size(size.dp).clip(CircleShape))
    } else {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.size(size.dp).clip(CircleShape)
                .background(NeoColors.Primary.copy(alpha = 0.15f)),
            contentAlignment = androidx.compose.ui.Alignment.Center
        ) {
            androidx.compose.material3.Text(name.take(1), color = NeoColors.Primary,
                style = MaterialTheme.typography.titleLarge)
        }
    }
}
