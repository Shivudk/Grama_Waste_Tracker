package com.grama.waste.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF1B7F5A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDF4E9),
    onPrimaryContainer = Color(0xFF082416),
    secondary = Color(0xFF2864A6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1EEFF),
    onSecondaryContainer = Color(0xFF071B36),
    tertiary = Color(0xFFC98313),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE7B8),
    onTertiaryContainer = Color(0xFF2A1700),
    background = Color(0xFFF7FAF8),
    onBackground = Color(0xFF17211B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF17211B),
    surfaceVariant = Color(0xFFE5ECE7),
    onSurfaceVariant = Color(0xFF3F4A43),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7EDCB3),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF0C5F43),
    onPrimaryContainer = Color(0xFFDDF4E9),
    secondary = Color(0xFFA9CFFF),
    onSecondary = Color(0xFF00315F),
    secondaryContainer = Color(0xFF164B82),
    onSecondaryContainer = Color(0xFFE1EEFF),
    tertiary = Color(0xFFFFCC76),
    onTertiary = Color(0xFF452B00),
    tertiaryContainer = Color(0xFF8A5A00),
    onTertiaryContainer = Color(0xFFFFE7B8),
    background = Color(0xFF111712),
    onBackground = Color(0xFFE0E5E0),
    surface = Color(0xFF18201A),
    onSurface = Color(0xFFE0E5E0),
    surfaceVariant = Color(0xFF3F4A43),
    onSurfaceVariant = Color(0xFFC5CEC7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun GramaWasteTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        shapes = AppShapes,
        content = content
    )
}
