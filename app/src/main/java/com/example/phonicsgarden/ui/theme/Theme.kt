package com.example.phonicsgarden.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Cheerful, child-friendly, high-contrast garden palette.
private val GardenColors = lightColorScheme(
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

@Composable
fun PhonicsGardenTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GardenColors, content = content)
}
