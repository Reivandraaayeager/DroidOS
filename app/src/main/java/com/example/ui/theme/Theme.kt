package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.domain.model.ThemeMode

private val AeroDarkColorScheme = darkColorScheme(
    primary = AeroBlue,
    onPrimary = Color.White,
    secondary = AeroTeal,
    tertiary = AeroIndigo,
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    error = BadgeRed,
    onError = Color.White
)

private val AeroLightColorScheme = lightColorScheme(
    primary = AeroBlueLight,
    onPrimary = Color.White,
    secondary = AeroTeal,
    tertiary = AeroIndigo,
    background = LightBg,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    error = BadgeRed,
    onError = Color.White
)

@Composable
fun AeroHomeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (isDark) AeroDarkColorScheme else AeroLightColorScheme,
        typography = AeroTypography,
        content = content
    )
}
