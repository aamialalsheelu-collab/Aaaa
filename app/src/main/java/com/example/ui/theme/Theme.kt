package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VeloraDeepObsidianScheme = darkColorScheme(
    primary = VeloraPurple,
    onPrimary = VeloraVoid,
    primaryContainer = VeloraVioletDeep,
    onPrimaryContainer = VeloraTextPrimary,
    secondary = VeloraOrchid,
    onSecondary = VeloraVoid,
    secondaryContainer = VeloraSurfaceHigh,
    onSecondaryContainer = VeloraLavender,
    tertiary = VeloraWin,
    onTertiary = VeloraVoid,
    background = VeloraObsidian,
    onBackground = VeloraTextPrimary,
    surface = VeloraSurface,
    onSurface = VeloraTextPrimary,
    surfaceVariant = VeloraSurfaceElevated,
    onSurfaceVariant = VeloraTextSecondary,
    outline = VeloraBorder,
    outlineVariant = VeloraSurfaceHigh,
    error = VeloraLoss,
    onError = VeloraTextPrimary,
    errorContainer = VeloraLossSoft,
    onErrorContainer = VeloraLoss
)

private val VeloraRoyalMidnightScheme = darkColorScheme(
    primary = VeloraLavender,
    onPrimary = VeloraVoid,
    primaryContainer = VeloraViolet,
    onPrimaryContainer = VeloraTextPrimary,
    secondary = VeloraOrchid,
    onSecondary = VeloraVoid,
    secondaryContainer = Color(0xFF2D1F52),
    onSecondaryContainer = VeloraLavender,
    tertiary = VeloraWin,
    onTertiary = VeloraVoid,
    background = Color(0xFF0E091D),
    onBackground = VeloraTextPrimary,
    surface = Color(0xFF160E2C),
    onSurface = VeloraTextPrimary,
    surfaceVariant = Color(0xFF21163E),
    onSurfaceVariant = VeloraTextSecondary,
    outline = Color(0xFF3E2D6B),
    outlineVariant = Color(0xFF2B1E4F),
    error = VeloraLoss,
    onError = VeloraTextPrimary,
    errorContainer = VeloraLossSoft,
    onErrorContainer = VeloraLoss
)

private val VeloraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VeloraTheme(
    deepObsidian: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (deepObsidian) VeloraDeepObsidianScheme else VeloraRoyalMidnightScheme,
        typography = VeloraTypography,
        shapes = VeloraShapes,
        content = content
    )
}
