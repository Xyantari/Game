package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AbyssalColorScheme = darkColorScheme(
    primary = BiolumeCyan,
    onPrimary = AbyssVoid,
    primaryContainer = BiolumeCyanContainer,
    onPrimaryContainer = TextPrimary,
    secondary = PearlGold,
    onSecondary = AbyssVoid,
    secondaryContainer = PearlGoldContainer,
    onSecondaryContainer = PearlGold,
    tertiary = CoralPink,
    onTertiary = AbyssVoid,
    tertiaryContainer = CoralPinkContainer,
    onTertiaryContainer = TextPrimary,
    background = AbyssVoid,
    onBackground = TextPrimary,
    surface = AbyssDeep,
    onSurface = TextPrimary,
    surfaceVariant = AbyssTrench,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = AbyssDeep,
    surfaceContainer = AbyssTrench,
    surfaceContainerHigh = AbyssSurface,
    surfaceContainerHighest = AbyssSurfaceHigh,
    outline = AbyssBorder,
    outlineVariant = AbyssSurfaceHigh,
    error = DangerRed,
    onError = AbyssVoid,
    errorContainer = DangerContainer,
    onErrorContainer = TextPrimary
)

val AbyssalShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun AbyssalReefTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AbyssalColorScheme,
        typography = AbyssalTypography,
        shapes = AbyssalShapes,
        content = content
    )
}
