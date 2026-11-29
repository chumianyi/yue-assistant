package com.yue.assistant.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yue.assistant.ui.theme.NeoColors
import com.yue.assistant.ui.theme.NeoRadius
import com.yue.assistant.ui.theme.neoRaised

/** 拟物化按钮：按压回弹 + 涟漪触控反馈 + 阴影层级变化 */
@Composable
fun NeoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color = NeoColors.Primary,
    contentColor: Color = Color.White
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
    Box(
        modifier = modifier
            .scale(scale)
            .shadow(if (enabled) 6.dp else 2.dp, RoundedCornerShape(NeoRadius.Medium))
            .clip(RoundedCornerShape(NeoRadius.Medium))
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.5f))
            .clickable(interactionSource = interaction, indication = null) { if (enabled) onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (icon != null) Icon(icon, null, tint = contentColor, modifier = Modifier.size(20.dp))
            Text(text, color = contentColor, fontSize = 15.sp, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** 拟物化图标按钮 */
@Composable
fun NeoIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NeoColors.Primary,
    description: String = ""
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(Spring.DampingRatioMediumBouncy))
    Box(
        modifier = modifier
            .scale(scale)
            .size(48.dp)
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(interactionSource = interaction, indication = null) { onClick() },
        contentAlignment = Alignment.Center
    ) { Icon(icon, description, tint = tint, modifier = Modifier.size(22.dp)) }
}

/** 拟物化卡片容器 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (onClick != null && pressed) 0.98f else 1f, spring(Spring.DampingRatioMediumBouncy))
    Column(
        modifier = modifier
            .scale(scale)
            .neoRaised()
            .then(if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null) { onClick() } else Modifier)
            .padding(16.dp),
        content = content
    )
}

/** 拟物化开关：带弹性动画 */
@Composable
fun NeoSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val trackColor by animateColorAsState(if (checked) NeoColors.Primary else MaterialTheme.colorScheme.surfaceVariant)
    val offset by animateDpAsState(if (checked) 22.dp else 2.dp, spring(Spring.DampingRatioMediumBouncy))
    Box(
        modifier = modifier
            .size(50.dp, 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(trackColor)
            .border(1.dp, NeoColors.DarkShadow.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null) { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(24.dp)
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/** 拟物化输入框：凹陷质感 */
@Composable
fun NeoTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    password: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        textStyle = TextStyle(color = MaterialTheme.typography.bodyLarge.color, fontSize = 15.sp),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(NeoRadius.Small))
            .border(1.dp, NeoColors.DarkShadow.copy(alpha = 0.35f), RoundedCornerShape(NeoRadius.Small))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, null, tint = NeoColors.TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, color = NeoColors.TextSecondary, fontSize = 15.sp)
                    inner()
                }
            }
        }
    )
}

/** 顶部标题栏 */
@Composable
fun NeoTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) NeoIconButton(Icons.Default.ArrowBack, onBack, tint = NeoColors.TextPrimary)
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.typography.titleLarge.color)
        Spacer(Modifier.weight(1f))
        Row(content = actions)
    }
}

/** 精致加载指示器：三点脉冲 */
@Composable
fun NeoLoadingDots(color: Color = NeoColors.Primary) {
    val infinite = rememberInfiniteTransition()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        (0..2).forEach { i ->
            val alpha by infinite.animateFloat(
                initialValue = 0.3f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(600, delayMillis = i * 150), RepeatMode.Reverse)
            )
            Box(Modifier.size(8.dp).clip(CircleShape).background(color.copy(alpha = alpha)))
        }
    }
}

/** 列表项通用容器 */
@Composable
fun NeoListItem(
    icon: ImageVector? = null,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .neoRaised()
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(NeoColors.Primary.copy(alpha = 0.12f)), Alignment.Center) {
                Icon(icon, null, tint = NeoColors.Primary, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = NeoColors.TextSecondary)
        }
        trailing?.invoke()
    }
}
