package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FfProDarkColorScheme = darkColorScheme(
    primary = StrikeRed,
    onPrimary = IceWhite,
    primaryContainer = StrikeRedDark,
    onPrimaryContainer = IceWhite,
    secondary = ElectricBlue,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElectricBlueDark,
    onSecondaryContainer = IceWhite,
    tertiary = IgniteOrange,
    onTertiary = ObsidianBlack,
    tertiaryContainer = ElevatedGraphite,
    onTertiaryContainer = IgniteOrangeGlow,
    background = ObsidianBlack,
    onBackground = IceWhite,
    surface = DeepCarbon,
    onSurface = IceWhite,
    surfaceVariant = TacticalSlate,
    onSurfaceVariant = SteelText,
    surfaceContainerLowest = ObsidianBlack,
    surfaceContainerLow = DeepCarbon,
    surfaceContainer = TacticalSlate,
    surfaceContainerHigh = ElevatedGraphite,
    surfaceContainerHighest = Color(0xFF222C3D),
    outline = BorderHairline,
    outlineVariant = MutedSlate,
    error = StrikeRed,
    onError = IceWhite
)

private fun Color(value: Long) = androidx.compose.ui.graphics.Color(value)

val FfProShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun FfProTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FfProDarkColorScheme,
        typography = FfProTypography,
        shapes = FfProShapes,
        content = content
    )
}
