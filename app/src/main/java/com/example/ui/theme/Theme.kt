package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SurfaceHighest = androidx.compose.ui.graphics.Color(0xFF232F3D)

private val TacticalDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = OnElectricBlue,
    primaryContainer = ElectricBlueContainer,
    onPrimaryContainer = ElectricBlue,
    secondary = ElectricBlueDark,
    onSecondary = OnElectricBlue,
    secondaryContainer = SlateElevated,
    onSecondaryContainer = TacticalWhite,
    tertiary = EmeraldSafe,
    onTertiary = OnElectricBlue,
    background = ObsidianBg,
    onBackground = TacticalWhite,
    surface = CharcoalSurface,
    onSurface = TacticalWhite,
    surfaceVariant = SlateCard,
    onSurfaceVariant = MutedSteel,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = SlateCard,
    surfaceContainerHigh = SlateElevated,
    surfaceContainerHighest = SurfaceHighest,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
    error = CrimsonAlert,
    onError = TacticalWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

val TacticalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun VanguardARTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = TacticalDarkColorScheme,
        typography = AppTypography,
        shapes = TacticalShapes,
        content = content
    )
}
