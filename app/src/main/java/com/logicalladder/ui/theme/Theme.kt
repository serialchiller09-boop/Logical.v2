package com.logicalladder.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LogicalDarkColorScheme = darkColorScheme(
    primary = LogixGreen,
    onPrimary = ObsidianBg,
    primaryContainer = LogixGreenDim,
    onPrimaryContainer = LogixGreen,
    secondary = IndustrialCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = IndustrialCyanDim,
    onSecondaryContainer = IndustrialCyan,
    tertiary = PanelAmber,
    onTertiary = ObsidianBg,
    tertiaryContainer = PanelAmberDim,
    onTertiaryContainer = PanelAmber,
    error = FaultRed,
    onError = OffWhiteText,
    errorContainer = FaultRedDim,
    onErrorContainer = FaultRed,
    background = ObsidianBg,
    onBackground = OffWhiteText,
    surface = GunmetalSurface,
    onSurface = OffWhiteText,
    surfaceVariant = RecessedRail,
    onSurfaceVariant = SteelMuted,
    outline = BorderSlate,
    outlineVariant = InactiveWire
)

val LogicalShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LogicalTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LogicalDarkColorScheme,
        typography = LogicalTypography,
        shapes = LogicalShapes,
        content = content
    )
}
