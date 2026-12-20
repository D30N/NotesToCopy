package com.deon.notestocopy.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.deon.notestocopy.data.ThemeMode

/** Brand colors matching the app icon: indigo, lavender and white. */
object Brand {
    val Indigo = Color(0xFF4B42D6)
    val DeepIndigo = Color(0xFF1E1A5E)
    val OnIndigo = Color.White
    val Lavender = Color(0xFFC9C6F5)
    val Ink = Color(0xFF17142E)
    val LavenderBg = Color(0xFFF5F4FF)
    val LinkBlue = Color(0xFF4B42D6)
    val LinkBlueDark = Color(0xFFB3AEFF)
}

private val LightColors = lightColorScheme(
    primary = Brand.Indigo,
    onPrimary = Brand.OnIndigo,
    primaryContainer = Color(0xFFE3E1FF),
    onPrimaryContainer = Color(0xFF241E7A),
    secondary = Color(0xFF6C63E8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9E7FF),
    onSecondaryContainer = Brand.DeepIndigo,
    tertiary = Color(0xFF5A52C9),
    background = Brand.LavenderBg,
    onBackground = Brand.Ink,
    surface = Color.White,
    onSurface = Brand.Ink,
    surfaceVariant = Color(0xFFECEAFF),
    onSurfaceVariant = Color(0xFF4E4A75),
    outline = Color(0xFFC9C6E8),
    outlineVariant = Color(0xFFDDDAF5),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA5A0FF),
    onPrimary = Color(0xFF1E1A5E),
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = Color(0xFFE3E1FF),
    secondary = Color(0xFFC9C6F5),
    onSecondary = Brand.DeepIndigo,
    secondaryContainer = Color(0xFF2E2A6B),
    onSecondaryContainer = Color(0xFFE9E7FF),
    tertiary = Color(0xFFB3AEFF),
    background = Color(0xFF12101F),
    onBackground = Color(0xFFF1EFFF),
    surface = Color(0xFF1D1A33),
    onSurface = Color(0xFFF1EFFF),
    surfaceVariant = Color(0xFF2A2650),
    onSurfaceVariant = Color(0xFFC6C2E8),
    outline = Color(0xFF454078),
    outlineVariant = Color(0xFF332E63),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp),
    titleSmall = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, lineHeight = 16.sp)
)

@Composable
fun NotesToCopyTheme(themeMode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
