package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppColorTheme

private val GoldDarkScheme = darkColorScheme(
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

private val CyberDarkScheme = darkColorScheme(
    primary = CyberPrimary,
    onPrimary = Color(0xFF031B21),
    primaryContainer = CyberContainer,
    onPrimaryContainer = CyberPrimaryBright,
    secondary = MoltenGold,
    onSecondary = OnMoltenGold,
    secondaryContainer = MoltenGoldContainer,
    onSecondaryContainer = MoltenGoldBright,
    tertiary = SuccessEmerald,
    onTertiary = CyberVoid,
    tertiaryContainer = SuccessContainer,
    onTertiaryContainer = SuccessEmerald,
    background = CyberVoid,
    onBackground = PlatinumText,
    surface = CyberSurface,
    onSurface = PlatinumText,
    surfaceVariant = CyberCard,
    onSurfaceVariant = SteelMutedText,
    surfaceContainerLowest = CyberVoid,
    surfaceContainerLow = CyberSurface,
    surfaceContainer = CyberCard,
    surfaceContainerHigh = Color(0xFF1B2B3F),
    surfaceContainerHighest = Color(0xFF283D57),
    outline = Color(0xFF23384F),
    outlineVariant = Color(0xFF334E6B),
    error = CrimsonAlert,
    onError = PlatinumText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

private val CrimsonDarkScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color(0xFF26050B),
    primaryContainer = CrimsonThemeContainer,
    onPrimaryContainer = CrimsonPrimaryBright,
    secondary = MoltenGold,
    onSecondary = OnMoltenGold,
    secondaryContainer = MoltenGoldContainer,
    onSecondaryContainer = MoltenGoldBright,
    tertiary = SuccessEmerald,
    onTertiary = CrimsonVoid,
    tertiaryContainer = SuccessContainer,
    onTertiaryContainer = SuccessEmerald,
    background = CrimsonVoid,
    onBackground = PlatinumText,
    surface = CrimsonSurface,
    onSurface = PlatinumText,
    surfaceVariant = CrimsonCard,
    onSurfaceVariant = Color(0xFFB59BA4),
    surfaceContainerLowest = CrimsonVoid,
    surfaceContainerLow = CrimsonSurface,
    surfaceContainer = CrimsonCard,
    surfaceContainerHigh = Color(0xFF311D25),
    surfaceContainerHighest = Color(0xFF472A35),
    outline = Color(0xFF422731),
    outlineVariant = Color(0xFF5A3643),
    error = CrimsonAlert,
    onError = PlatinumText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

private val EmeraldDarkScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF031F15),
    primaryContainer = EmeraldThemeContainer,
    onPrimaryContainer = EmeraldPrimaryBright,
    secondary = TacticalCyan,
    onSecondary = OnTacticalCyan,
    secondaryContainer = TacticalCyanContainer,
    onSecondaryContainer = TacticalCyan,
    tertiary = MoltenGold,
    onTertiary = OnMoltenGold,
    tertiaryContainer = MoltenGoldContainer,
    onTertiaryContainer = MoltenGoldBright,
    background = EmeraldVoid,
    onBackground = PlatinumText,
    surface = EmeraldSurface,
    onSurface = PlatinumText,
    surfaceVariant = EmeraldCard,
    onSurfaceVariant = Color(0xFF91B3A7),
    surfaceContainerLowest = EmeraldVoid,
    surfaceContainerLow = EmeraldSurface,
    surfaceContainer = EmeraldCard,
    surfaceContainerHigh = Color(0xFF1D332B),
    surfaceContainerHighest = Color(0xFF2A473C),
    outline = Color(0xFF234036),
    outlineVariant = Color(0xFF33594B),
    error = CrimsonAlert,
    onError = PlatinumText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

private val AmethystDarkScheme = darkColorScheme(
    primary = AmethystPrimary,
    onPrimary = Color(0xFF1C052E),
    primaryContainer = AmethystContainer,
    onPrimaryContainer = AmethystPrimaryBright,
    secondary = TacticalCyan,
    onSecondary = OnTacticalCyan,
    secondaryContainer = TacticalCyanContainer,
    onSecondaryContainer = TacticalCyan,
    tertiary = SuccessEmerald,
    onTertiary = AmethystVoid,
    tertiaryContainer = SuccessContainer,
    onTertiaryContainer = SuccessEmerald,
    background = AmethystVoid,
    onBackground = PlatinumText,
    surface = AmethystSurface,
    onSurface = PlatinumText,
    surfaceVariant = AmethystCard,
    onSurfaceVariant = Color(0xFFA799BD),
    surfaceContainerLowest = AmethystVoid,
    surfaceContainerLow = AmethystSurface,
    surfaceContainer = AmethystCard,
    surfaceContainerHigh = Color(0xFF281D3D),
    surfaceContainerHighest = Color(0xFF3A2B57),
    outline = Color(0xFF362850),
    outlineVariant = Color(0xFF4A386B),
    error = CrimsonAlert,
    onError = PlatinumText,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

fun colorSchemeFor(theme: AppColorTheme): ColorScheme = when (theme) {
    AppColorTheme.GOLD -> GoldDarkScheme
    AppColorTheme.CYBER -> CyberDarkScheme
    AppColorTheme.CRIMSON -> CrimsonDarkScheme
    AppColorTheme.EMERALD -> EmeraldDarkScheme
    AppColorTheme.AMETHYST -> AmethystDarkScheme
}

fun previewDotColorFor(theme: AppColorTheme): Color = when (theme) {
    AppColorTheme.GOLD -> MoltenGold
    AppColorTheme.CYBER -> CyberPrimary
    AppColorTheme.CRIMSON -> CrimsonPrimary
    AppColorTheme.EMERALD -> EmeraldPrimary
    AppColorTheme.AMETHYST -> AmethystPrimary
}

private val HolyShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun HolyProjectTheme(
    appColorTheme: AppColorTheme = AppColorTheme.GOLD,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = colorSchemeFor(appColorTheme),
        typography = HolyProjectTypography,
        shapes = HolyShapes,
        content = content
    )
}
