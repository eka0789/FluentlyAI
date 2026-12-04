package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val FluentlyDarkColorScheme = darkColorScheme(
    primary = ElectricIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF282259),
    onPrimaryContainer = Color(0xFFE3DFFF),
    secondary = MintCyan,
    onSecondary = Color(0xFF04261B),
    secondaryContainer = Color(0xFF10372B),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = SoftViolet,
    onTertiary = Color(0xFF1E1042),
    tertiaryContainer = Color(0xFF2C1F56),
    onTertiaryContainer = Color(0xFFEDE9FE),
    background = MidnightNavy,
    onBackground = SlateInkLight,
    surface = SurfaceNavy,
    onSurface = SlateInkLight,
    surfaceVariant = SurfaceNavyElevated,
    onSurfaceVariant = SlateMutedDark,
    surfaceContainerLowest = MidnightNavy,
    surfaceContainerLow = Color(0xFF101629),
    surfaceContainer = SurfaceNavy,
    surfaceContainerHigh = SurfaceNavyElevated,
    surfaceContainerHighest = SurfaceNavyHigh,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1E2945),
    error = CoralRose,
    onError = Color(0xFF3E0713),
    errorContainer = Color(0xFF4C1120),
    onErrorContainer = Color(0xFFFFD9E0)
)

private val FluentlyLightColorScheme = lightColorScheme(
    primary = ElectricIndigoDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E6FF),
    onPrimaryContainer = Color(0xFF1C1068),
    secondary = MintCyanDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEDE9FE),
    onTertiaryContainer = Color(0xFF3B0764),
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF9FAFE),
    surfaceContainer = Color(0xFFF3F5FC),
    surfaceContainerHigh = Color(0xFFEBEFFA),
    surfaceContainerHighest = Color(0xFFE2E7F5),
    outline = LightOutline,
    outlineVariant = Color(0xFFE4E9F5),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

private val FluentlyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FluentlyAiTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) FluentlyDarkColorScheme else FluentlyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FluentlyShapes,
        content = content
    )
}
