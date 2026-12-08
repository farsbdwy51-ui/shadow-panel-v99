package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowDarkColorScheme = darkColorScheme(
    primary = DemonCrimson,
    onPrimary = TextPrimary,
    primaryContainer = DemonCrimsonDeep,
    onPrimaryContainer = TextPrimary,
    secondary = EmberAmber,
    onSecondary = ObsidianVoid,
    secondaryContainer = ShadowCardElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldStatus,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ShadowSurface,
    onSurface = TextPrimary,
    surfaceVariant = ShadowCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ShadowSurface,
    surfaceContainer = ShadowCard,
    surfaceContainerHigh = ShadowCardElevated,
    outline = BorderSubtle,
    outlineVariant = BorderCrimson,
    error = DemonCrimsonBright,
    onError = ObsidianVoid
)

val ShadowShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ShadowPanelTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ShadowDarkColorScheme,
        typography = ShadowTypography,
        shapes = ShadowShapes,
        content = content
    )
}
