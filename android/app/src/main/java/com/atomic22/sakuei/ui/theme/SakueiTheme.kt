package com.atomic22.sakuei.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SakueiColors {
    val Background = Color(0xFF0F1218)
    val Surface = Color(0xFF161B24)
    val SurfaceElevated = Color(0xFF1C222E)
    val Outline = Color(0xFF2B3342)
    val PrimaryBlue = Color(0xFF7DB8FF)
    val PrimaryBlueContainer = Color(0xFF8CC2FF)
    val OnPrimaryDark = Color(0xFF0B1A30)
    val VidClipFill = Color(0xFF275B94)
    val VidClipBorder = Color(0xFF7DB8FF)
    val VoEmerald = Color(0xFF2CC98F)
    val VoEmeraldBg = Color(0xFF133A2E)
    val PlayheadRed = Color(0xFFEF4444)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
}

private val SakueiDarkColorScheme = darkColorScheme(
    primary = SakueiColors.PrimaryBlue,
    onPrimary = SakueiColors.OnPrimaryDark,
    primaryContainer = SakueiColors.PrimaryBlueContainer,
    onPrimaryContainer = SakueiColors.OnPrimaryDark,
    secondary = SakueiColors.VoEmerald,
    onSecondary = Color(0xFF052E1C),
    background = SakueiColors.Background,
    onBackground = SakueiColors.TextPrimary,
    surface = SakueiColors.Surface,
    onSurface = SakueiColors.TextPrimary,
    surfaceVariant = SakueiColors.SurfaceElevated,
    onSurfaceVariant = SakueiColors.TextSecondary,
    outline = SakueiColors.Outline
)

@Composable
fun SakueiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SakueiDarkColorScheme,
        content = content
    )
}
