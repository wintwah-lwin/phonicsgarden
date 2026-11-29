package com.example.phonicsgarden.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

// Sunny "sky garden" palette: soft sky blue background, white cards with light-blue borders,
// and bright, friendly accents (green, orange, purple). Text stays dark for strong contrast.
private val LightGardenColors = lightColorScheme(
    primary = Color(0xFF2A9D3F),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFF5E1),
    onPrimaryContainer = Color(0xFF14532D),
    secondary = Color(0xFFFF9F1C),
    onSecondary = Color(0xFF3B2300),
    secondaryContainer = Color(0xFFFFF1CC),
    onSecondaryContainer = Color(0xFF7A4B00),
    tertiary = Color(0xFF8E5CF0),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE3FF),
    background = Color(0xFFE3F4FD),
    onBackground = Color(0xFF16324F),
    surface = Color.White,
    onSurface = Color(0xFF16324F),
    surfaceVariant = Color(0xFFEAF5FC),
    onSurfaceVariant = Color(0xFF4A6580),
    outline = Color(0xFF9AD0EE)
)

// Night-time version of the same garden: deep navy sky, softer accents.
private val DarkGardenColors = darkColorScheme(
    primary = Color(0xFF6FD07C),
    onPrimary = Color(0xFF05260D),
    primaryContainer = Color(0xFF1E5B2A),
    onPrimaryContainer = Color(0xFFDFF5E1),
    secondary = Color(0xFFFFB84D),
    onSecondary = Color(0xFF3B2300),
    secondaryContainer = Color(0xFF7A4B00),
    onSecondaryContainer = Color(0xFFFFF1CC),
    tertiary = Color(0xFFC4A6FF),
    onTertiary = Color(0xFF2E1065),
    tertiaryContainer = Color(0xFF4C2A99),
    background = Color(0xFF0E1A2B),
    onBackground = Color(0xFFE6F1FB),
    surface = Color(0xFF182A44),
    onSurface = Color(0xFFE6F1FB),
    surfaceVariant = Color(0xFF21385A),
    onSurfaceVariant = Color(0xFFB4C8DC),
    outline = Color(0xFF4A7BA8)
)

private val base = Typography()

// Heavier weights read more clearly for early readers.
private val GardenTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold)
)

private val GardenShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PhonicsGardenTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkGardenColors else LightGardenColors
    MaterialTheme(
        colorScheme = colors,
        typography = GardenTypography,
        shapes = GardenShapes,
        content = content
    )
}
