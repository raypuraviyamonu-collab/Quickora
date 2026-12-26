package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.domain.model.ThemeMode

private val QuickoraDarkColorScheme = darkColorScheme(
    primary = QuickoraBlueLight,
    onPrimary = DarkNavyDeep,
    primaryContainer = QuickoraBlueContainerDark,
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = QuickoraCyanLight,
    onSecondary = DarkNavyDeep,
    secondaryContainer = QuickoraCyanContainerDark,
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = QuickoraVioletLight,
    onTertiary = DarkNavyDeep,
    tertiaryContainer = QuickoraVioletContainerDark,
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    surfaceContainerLowest = DarkNavyDeep,
    surfaceContainerLow = Color(0xFF111A31),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = Color(0xFF1A2542),
    surfaceContainerHighest = DarkSurfaceVariant,
)

private val QuickoraLightColorScheme = lightColorScheme(
    primary = QuickoraBlue,
    onPrimary = Color.White,
    primaryContainer = QuickoraBlueContainerLight,
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = QuickoraCyanDark,
    onSecondary = Color.White,
    secondaryContainer = QuickoraCyanContainerLight,
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = QuickoraViolet,
    onTertiary = Color.White,
    tertiaryContainer = QuickoraVioletContainerLight,
    onTertiaryContainer = Color(0xFF4C1D95),
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = Color(0xFF991B1B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = Color(0xFFF1F5FB),
    surfaceContainerHighest = LightSurfaceVariant,
)

@Composable
fun QuickoraTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) QuickoraDarkColorScheme else QuickoraLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuickoraTypography,
        shapes = QuickoraShapes,
        content = content,
    )
}
