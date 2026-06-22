package com.example.kinoguru

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KinoOrange = Color(0xFFF29231)
private val KinoOrangeLight = Color(0xFFFFB35C)
private val KinoBlue = Color(0xFF2E6B85)
private val KinoBlueDark = Color(0xFF1D4E63)
private val KinoBackgroundDark = Color(0xFF0B1118)
private val KinoSurfaceDark = Color(0xFF141C26)
private val KinoSurfaceVariantDark = Color(0xFF1E2A38)
private val KinoBackgroundLight = Color(0xFFF3F6F9)
private val KinoSurfaceLight = Color(0xFFFFFFFF)

private val DarkColorScheme = darkColorScheme(
    primary = KinoOrange,
    onPrimary = Color(0xFF1A1208),
    primaryContainer = Color(0xFF5C3D14),
    onPrimaryContainer = Color(0xFFFFE2C2),
    secondary = KinoBlue,
    onSecondary = Color(0xFFE8F4FA),
    secondaryContainer = KinoBlueDark,
    onSecondaryContainer = Color(0xFFB8D4E3),
    tertiary = Color(0xFF4A8FB8),
    onTertiary = Color(0xFF001A28),
    background = KinoBackgroundDark,
    onBackground = Color(0xFFE8EDF2),
    surface = KinoSurfaceDark,
    onSurface = Color(0xFFE8EDF2),
    surfaceVariant = KinoSurfaceVariantDark,
    onSurfaceVariant = Color(0xFFB8C5D3),
    outline = Color(0xFF3D4F63),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1A0808)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFD97A1A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE8CC),
    onPrimaryContainer = Color(0xFF3D2608),
    secondary = KinoBlueDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD4E8F2),
    onSecondaryContainer = Color(0xFF0D2A38),
    tertiary = KinoBlue,
    onTertiary = Color.White,
    background = KinoBackgroundLight,
    onBackground = Color(0xFF1A2330),
    surface = KinoSurfaceLight,
    onSurface = Color(0xFF1A2330),
    surfaceVariant = Color(0xFFE4EBF2),
    onSurfaceVariant = Color(0xFF4A5C6E),
    outline = Color(0xFF9AADBE),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

@Composable
fun KinoZaruTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MaterialTheme.typography,
        content = content
    )
}

/** @deprecated Użyj KinoZaruTheme */
@Composable
fun KinoGuruTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) = KinoZaruTheme(darkTheme, content)
