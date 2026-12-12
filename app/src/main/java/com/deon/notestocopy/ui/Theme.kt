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

/** Brand colors: bright yellow primary, dark navy text, soft grey background. */
object Brand {
    val Yellow = Color(0xFFFFD21F)
    val Navy = Color(0xFF14213D)
    val Ink = Color(0xFF101828)
    val SoftGrey = Color(0xFFF7F7F5)
    val LinkBlue = Color(0xFF1565C0)
    val LinkBlueDark = Color(0xFF8AB4F8)
}

private val LightColors = lightColorScheme(
    primary = Brand.Yellow,
    onPrimary = Brand.Navy,
    primaryContainer = Color(0xFFFFF3C4),
    onPrimaryContainer = Brand.Navy,
    secondary = Brand.Navy,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8ECF3),
    onSecondaryContainer = Brand.Navy,
    tertiary = Color(0xFF7A6A00),
    background = Brand.SoftGrey,
    onBackground = Brand.Ink,
    surface = Color.White,
    onSurface = Brand.Ink,
    surfaceVariant = Color(0xFFF0F0EC),
    onSurfaceVariant = Color(0xFF4A5568),
    outline = Color(0xFFD8D8D2),
    outlineVariant = Color(0xFFE4E4DE),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Brand.Yellow,
    onPrimary = Brand.Navy,
    primaryContainer = Color(0xFF4A3F00),
    onPrimaryContainer = Color(0xFFFFF3C4),
    secondary = Color(0xFFB9C6E4),
    onSecondary = Brand.Navy,
    secondaryContainer = Color(0xFF2A3550),
    onSecondaryContainer = Color(0xFFDCE4F5),
    tertiary = Brand.Yellow,
    background = Color(0xFF121212),
    onBackground = Color(0xFFF2F2F0),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFF2F2F0),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB8BDC7),
    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF2E2E2E),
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
