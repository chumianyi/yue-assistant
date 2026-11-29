package com.yue.assistant.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * Neumorphism 开源版主题：柔和的浅色底色、双向柔和阴影、低对比精致配色。
 * 全部在本地渲染，无服务器下发资源。
 */
object NeoColors {
    val LightBackground = Color(0xFFE8EBF0)
    val DarkBackground = Color(0xFF2B2E36)
    val Primary = Color(0xFF6C7AFF)
    val PrimaryDark = Color(0xFF5564E8)
    val Accent = Color(0xFFFF8FA3)
    val TextPrimary = Color(0xFF3A3F4A)
    val TextSecondary = Color(0xFF8A909E)
    val LightShadow = Color(0xFFFFFFFF)
    val DarkShadow = Color(0xFFC3C7CF)
    val Success = Color(0xFF4CAF88)
    val Warning = Color(0xFFF5A623)
    val Error = Color(0xFFE86A6A)
    val BubbleUser = Color(0xFF6C7AFF)
    val BubbleAgent = Color(0xFFFFFFFF)
}

private val LightColorScheme = lightColorScheme(
    primary = NeoColors.Primary,
    onPrimary = Color.White,
    secondary = NeoColors.Accent,
    background = NeoColors.LightBackground,
    onBackground = NeoColors.TextPrimary,
    surface = NeoColors.LightBackground,
    onSurface = NeoColors.TextPrimary,
    surfaceVariant = Color(0xFFE2E6EC),
    error = NeoColors.Error
)

private val DarkColorScheme = darkColorScheme(
    primary = NeoColors.Primary,
    onPrimary = Color.White,
    secondary = NeoColors.Accent,
    background = NeoColors.DarkBackground,
    onBackground = Color(0xFFE8EBF0),
    surface = NeoColors.DarkBackground,
    onSurface = Color(0xFFE8EBF0),
    surfaceVariant = Color(0xFF343843),
    error = NeoColors.Error
)

@Composable
fun YueTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = YueTypography,
        content = content
    )
}
