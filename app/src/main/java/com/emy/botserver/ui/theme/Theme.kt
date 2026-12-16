package com.emy.botserver.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object EmyColors {
    val Bg = Color(0xFF0B1220)
    val Surface = Color(0xFF111B2E)
    val SurfaceHigh = Color(0xFF182338)
    val Outline = Color(0xFF26344D)
    val Text = Color(0xFFE6EDF7)
    val TextDim = Color(0xFF8A9AB5)
    val Blue = Color(0xFF2F7BFF)
    val Cyan = Color(0xFF22D3EE)
    val Green = Color(0xFF22C55E)
    val Red = Color(0xFFEF4444)
    val Yellow = Color(0xFFF59E0B)
}

private val scheme = darkColorScheme(
    primary = EmyColors.Blue, onPrimary = Color.White,
    secondary = EmyColors.Cyan, onSecondary = Color(0xFF00252B),
    background = EmyColors.Bg, onBackground = EmyColors.Text,
    surface = EmyColors.Surface, onSurface = EmyColors.Text,
    surfaceVariant = EmyColors.SurfaceHigh, onSurfaceVariant = EmyColors.TextDim,
    surfaceContainer = EmyColors.Surface, surfaceContainerHigh = EmyColors.SurfaceHigh,
    outline = EmyColors.Outline, outlineVariant = EmyColors.Outline,
    error = EmyColors.Red, onError = Color.White,
)

private val typography = Typography(
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
)

val MonoStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 18.sp)

@Composable
fun EmyTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
