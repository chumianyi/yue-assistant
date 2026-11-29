package com.yue.assistant.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Neumorphism 拟物化修饰：凸起（raised）与凹陷（pressed）双面柔和阴影。
 * 通过叠加高光与深色阴影实现精致层级、圆角与触控反馈。
 */

/** 凸起拟物面：右下柔和阴影 + 顶部细微高光边 */
@Composable
fun Modifier.neoRaised(
    shape: Shape = RoundedCornerShape(NeoRadius.Medium),
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    darkShadow: Color = NeoColors.DarkShadow,
    elevation: Dp = 6.dp,
    borderColor: Color = NeoColors.LightShadow
): Modifier = this
    .shadow(elevation, shape, ambientColor = darkShadow, spotColor = darkShadow)
    .background(backgroundColor, shape)
    .border(1.dp, borderColor.copy(alpha = 0.7f), shape)

/** 凹陷拟物面：内嵌阴影与深色描边，用于输入框、开关轨道等 */
@Composable
fun Modifier.neoPressed(
    shape: Shape = RoundedCornerShape(NeoRadius.Medium),
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    inset: Dp = 4.dp
): Modifier = this
    .background(backgroundColor, shape)
    .border(1.dp, NeoColors.DarkShadow.copy(alpha = 0.4f), shape)
    .padding(inset)

/** 常用圆角规格 */
object NeoRadius {
    val Small = 12.dp
    val Medium = 20.dp
    val Large = 28.dp
    val Pill = 50.dp
}
