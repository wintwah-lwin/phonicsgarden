package com.example.phonicsgarden.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Cheerful, child-friendly, high-contrast light garden palette.
private val LightGardenColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F5E9),
    onPrimaryContainer = Color(0xFF1B5E20),
    secondary = Color(0xFFFFA000),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF8E1),
    onSecondaryContainer = Color(0xFFF57F17),
    tertiary = Color(0xFFAB47BC),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF3E5F5),
    background = Color(0xFFF4F8F1),
    surface = Color.White,
    surfaceVariant = Color(0xFFEFEBE9),
    outline = Color(0xFF81C784)
)

// Cozy, child-friendly, high-contrast dark garden palette.
private val DarkGardenColors = darkColorScheme(
    primary = Color(0xFF81C784),
    onPrimary = Color(0xFF003300),
    primaryContainer = Color(0xFF1B5E20),
    onPrimaryContainer = Color(0xFFE8F5E9),
    secondary = Color(0xFFFFB300),
    onSecondary = Color(0xFF3E2723),
    secondaryContainer = Color(0xFFF57F17),
    onSecondaryContainer = Color(0xFFFFF8E1),
    tertiary = Color(0xFFCE93D8),
    onTertiary = Color(0xFF4A148C),
    tertiaryContainer = Color(0xFF6A1B9A),
    background = Color(0xFF121A13),
    surface = Color(0xFF1E281F),
    surfaceVariant = Color(0xFF2A362B),
    outline = Color(0xFF81C784)
)

@Composable
fun PhonicsGardenTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkGardenColors else LightGardenColors
    MaterialTheme(colorScheme = colors, content = content)
}
