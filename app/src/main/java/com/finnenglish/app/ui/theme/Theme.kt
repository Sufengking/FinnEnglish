package com.finnenglish.app.ui.theme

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

val TealPrimary = Color(0xFF0F766E)
val TealBright = Color(0xFF14B8A6)
val TealContainer = Color(0xFFD9F3EE)
val TealOnContainer = Color(0xFF073B37)

val AmberAccent = Color(0xFFD97706)
val AmberContainer = Color(0xFFFFEFC7)
val AmberOnContainer = Color(0xFF4A2500)

val IndigoSoft = Color(0xFF3F51B5)
val IndigoContainer = Color(0xFFE1E6FB)

val SuccessGreen = Color(0xFF15803D)
val ErrorRed = Color(0xFFB91C1C)

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = Color.White,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = AmberAccent,
    onSecondary = Color.White,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = IndigoSoft,
    onTertiary = Color.White,
    tertiaryContainer = IndigoContainer,
    onTertiaryContainer = Color(0xFF13206B),
    background = Color(0xFFF5F8F7),
    onBackground = Color(0xFF132120),
    surface = Color.White,
    onSurface = Color(0xFF132120),
    surfaceVariant = Color(0xFFE6EFED),
    onSurfaceVariant = Color(0xFF445A57),
    outline = Color(0xFFBACAC7),
    outlineVariant = Color(0xFFD6E3E0)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4FD1C5),
    onPrimary = Color(0xFF003733),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFB8F5EC),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF452100),
    secondaryContainer = Color(0xFF6B3A00),
    onSecondaryContainer = Color(0xFFFFE7AE),
    tertiary = Color(0xFFA5B4FC),
    onTertiary = Color(0xFF1E2B75),
    tertiaryContainer = Color(0xFF2D3C8F),
    onTertiaryContainer = Color(0xFFE0E7FF),
    background = Color(0xFF0E1618),
    onBackground = Color(0xFFE4F0EE),
    surface = Color(0xFF152124),
    onSurface = Color(0xFFE4F0EE),
    surfaceVariant = Color(0xFF203135),
    onSurfaceVariant = Color(0xFF9FB5B2),
    outline = Color(0xFF3A5255),
    outlineVariant = Color(0xFF26393D)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun FinnEnglishTheme(
    darkModePref: String = "system",
    content: @Composable () -> Unit
) {
    val isDark = when (darkModePref) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (isDark) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
