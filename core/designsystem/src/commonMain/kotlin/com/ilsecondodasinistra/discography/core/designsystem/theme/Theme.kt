package com.ilsecondodasinistra.discography.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val DiscographyShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/**
 * The colors the system lends the app: Material You on Android 12+ (they follow the wallpaper), nothing on the desktop, which uses
 * [FallbackLightScheme] / [FallbackDarkScheme].
 */
@Composable
internal expect fun platformColorScheme(darkTheme: Boolean): ColorScheme?

/** Warm "cream and vinyl" palette of the app icon, for platforms without dynamic colors. */
val FallbackLightScheme = lightColorScheme(
    primary = Color(0xFF8B4A2B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBCB),
    onPrimaryContainer = Color(0xFF330F00),
    secondary = Color(0xFF77574A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBCB),
    onSecondaryContainer = Color(0xFF2C160C),
    tertiary = Color(0xFF6A5E2F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF3E2A6),
    onTertiaryContainer = Color(0xFF221B00),
    background = Color(0xFFFFF8F5),
    onBackground = Color(0xFF221A16),
    surface = Color(0xFFFFF8F5),
    onSurface = Color(0xFF221A16),
    surfaceVariant = Color(0xFFF5DED4),
    onSurfaceVariant = Color(0xFF52443D),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1EA),
    surfaceContainer = Color(0xFFFCEBE3),
    surfaceContainerHigh = Color(0xFFF6E5DD),
    surfaceContainerHighest = Color(0xFFF0DFD7),
    outline = Color(0xFF85736C),
    outlineVariant = Color(0xFFD8C2B9),
)

val FallbackDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB693),
    onPrimary = Color(0xFF552106),
    primaryContainer = Color(0xFF703719),
    onPrimaryContainer = Color(0xFFFFDBCB),
    secondary = Color(0xFFE7BEAD),
    onSecondary = Color(0xFF442A1F),
    secondaryContainer = Color(0xFF5D4034),
    onSecondaryContainer = Color(0xFFFFDBCB),
    tertiary = Color(0xFFD6C68D),
    onTertiary = Color(0xFF3A3005),
    tertiaryContainer = Color(0xFF51461A),
    onTertiaryContainer = Color(0xFFF3E2A6),
    background = Color(0xFF1A110D),
    onBackground = Color(0xFFF0DFD7),
    surface = Color(0xFF1A110D),
    onSurface = Color(0xFFF0DFD7),
    surfaceVariant = Color(0xFF52443D),
    onSurfaceVariant = Color(0xFFD8C2B9),
    surfaceContainerLowest = Color(0xFF140C08),
    surfaceContainerLow = Color(0xFF221A16),
    surfaceContainer = Color(0xFF271E1A),
    surfaceContainerHigh = Color(0xFF322824),
    surfaceContainerHighest = Color(0xFF3D332E),
    outline = Color(0xFF9F8D85),
    outlineVariant = Color(0xFF52443D),
)

/** Material You where the system has it, light/dark follow the system. */
@Composable
fun DiscographyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorScheme: ColorScheme? = null,
    content: @Composable () -> Unit,
) {
    val scheme = colorScheme ?: platformColorScheme(darkTheme) ?: if (darkTheme) FallbackDarkScheme else FallbackLightScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = rememberDiscographyTypography(),
        shapes = DiscographyShapes,
    ) {
        // Screens draw their own backgrounds, often without a Surface: text must still follow the theme.
        CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
    }
}
