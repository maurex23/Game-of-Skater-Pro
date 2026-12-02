package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SkateArcadeColorScheme = darkColorScheme(
    primary = HazardYellow,
    onPrimary = AsphaltBlack,
    primaryContainer = HazardYellowDark,
    onPrimaryContainer = ChalkWhite,
    secondary = ElectricCyan,
    onSecondary = AsphaltBlack,
    secondaryContainer = ElectricCyanDark,
    onSecondaryContainer = ChalkWhite,
    tertiary = SpecialOrange,
    onTertiary = AsphaltBlack,
    background = AsphaltBlack,
    onBackground = ChalkWhite,
    surface = ConcreteDark,
    onSurface = ChalkWhite,
    surfaceVariant = ConcreteElevated,
    onSurfaceVariant = MutedConcrete,
    surfaceContainerLowest = AsphaltBlack,
    surfaceContainerLow = ConcreteDark,
    surfaceContainer = ConcreteElevated,
    surfaceContainerHigh = GripTapeSurface,
    outline = SteelBorder,
    outlineVariant = GripTapeSurface,
    error = BailRed,
    onError = ChalkWhite
)

private val SkateArcadeShapes = Shapes(
    extraSmall = CutCornerShape(4.dp),
    small = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
    medium = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
    large = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),
    extraLarge = CutCornerShape(topStart = 20.dp, bottomEnd = 20.dp)
)

@Composable
fun SkateparkProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SkateArcadeColorScheme,
        typography = AppTypography,
        shapes = SkateArcadeShapes,
        content = content
    )
}
