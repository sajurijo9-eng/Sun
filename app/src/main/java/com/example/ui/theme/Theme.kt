package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SolsticeColorScheme = darkColorScheme(
    primary = SolsticeGold,
    onPrimary = OnSolsticeGold,
    primaryContainer = SolsticeGoldContainer,
    onPrimaryContainer = SandstoneCream,
    secondary = RiftCyan,
    onSecondary = OnRiftCyan,
    secondaryContainer = RiftCyanContainer,
    onSecondaryContainer = RiftCyanGlow,
    tertiary = AstralBlue,
    onTertiary = ObsidianNight,
    background = ObsidianNight,
    onBackground = SandstoneCream,
    surface = DeepIndigoSurface,
    onSurface = SandstoneCream,
    surfaceVariant = DuskSlateVariant,
    onSurfaceVariant = DuskMuted,
    outline = SubtleOutline,
    outlineVariant = CardGlassBorder,
    error = EmberCoral,
    onError = ObsidianNight,
    errorContainer = EmberContainer,
    onErrorContainer = SandstoneCream
)

val SolsticeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SolsticeRiftTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SolsticeColorScheme,
        typography = SolsticeTypography,
        shapes = SolsticeShapes,
        content = content
    )
}
