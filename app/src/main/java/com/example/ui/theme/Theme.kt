package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RoyalColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = EmeraldDeep,
    primaryContainer = GoldDark,
    onPrimaryContainer = CreamText,
    secondary = LudoGreenLight,
    onSecondary = EmeraldDeep,
    secondaryContainer = EmeraldElevated,
    onSecondaryContainer = CreamText,
    tertiary = LudoBlueLight,
    onTertiary = CreamText,
    background = EmeraldDeep,
    onBackground = CreamText,
    surface = EmeraldVelvet,
    onSurface = CreamText,
    surfaceVariant = EmeraldCard,
    onSurfaceVariant = SageMuted,
    outline = EmeraldBorder,
    outlineVariant = EmeraldElevated,
    error = StatusError,
    onError = EmeraldDeep
)

private val RoyalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LudoRoyaleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RoyalColorScheme,
        typography = AppTypography,
        shapes = RoyalShapes,
        content = content
    )
}
