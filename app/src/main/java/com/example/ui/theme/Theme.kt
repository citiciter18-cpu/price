package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HolyDarkColorScheme = darkColorScheme(
    primary = MoltenGold,
    onPrimary = OnMoltenGold,
    primaryContainer = MoltenGoldContainer,
    onPrimaryContainer = MoltenGoldBright,
    secondary = TacticalCyan,
    onSecondary = OnTacticalCyan,
    secondaryContainer = TacticalCyanContainer,
    onSecondaryContainer = TacticalCyan,
    tertiary = SuccessEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = SuccessContainer,
    onTertiaryContainer = SuccessEmerald,
    background = ObsidianVoid,
    onBackground = PlatinumText,
    surface = ObsidianSurface,
    onSurface = PlatinumText,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SteelMutedText,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianOutline,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineStrong,
    error = CrimsonAlert,
    onError = PlatinumText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

private val HolyShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun HolyProjectTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HolyDarkColorScheme,
        typography = HolyProjectTypography,
        shapes = HolyShapes,
        content = content
    )
}
