package com.yue.assistant.ui.screens
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.yue.assistant.ui.theme.NeoColors
import kotlinx.coroutines.delay

/** 启动页：精致的品牌动画，纯本地渲染 */
@Composable
fun SplashScreen(navController: NavController) {
    val infinite = rememberInfiniteTransition()
    val alpha by infinite.animateFloat(0.6f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse))
    val scale by animateFloatAsState(1f, tween(800))
    LaunchedEffect(Unit) { delay(1400); navController.navigate("disclaimer") { popUpTo("splash") { inclusive = true } } }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(220.dp)) {
            drawCircle(NeoColors.Primary.copy(alpha = 0.12f), radius = size.minDimension / 2)
            drawCircle(NeoColors.Primary.copy(alpha = 0.2f), radius = size.minDimension / 2.6f)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(com.yue.assistant.R.drawable.ic_launcher_foreground),
                contentDescription = "YUE助理",
                modifier = Modifier.size(96.dp).scale(scale)
            )
            Spacer(Modifier.height(16.dp))
            androidx.compose.material3.Text("YUE 助理", style = MaterialTheme.typography.displayLarge, color = NeoColors.Primary)
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.Text("你的专属长期陪伴 · 全部数据仅存本机", style = MaterialTheme.typography.bodyMedium,
                color = NeoColors.TextSecondary, textAlign = TextAlign.Center,
                modifier = Modifier.then(androidx.compose.ui.draw.alpha(alpha)))
        }
    }
}
