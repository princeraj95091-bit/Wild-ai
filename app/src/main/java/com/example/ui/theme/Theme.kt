package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

private val WildDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = SageSecondaryDark,
    onSecondary = OnSageSecondaryDark,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = OnSageContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = OnAmberTertiaryDark,
    tertiaryContainer = AmberContainerDark,
    onTertiaryContainer = OnAmberContainerDark,
    background = ObsidianBgDark,
    onBackground = OnObsidianDark,
    surface = ObsidianSurfaceDark,
    onSurface = OnObsidianDark,
    surfaceVariant = ObsidianSurfaceHighDark,
    onSurfaceVariant = OnObsidianVariantDark,
    surfaceContainerLowest = ObsidianBgDark,
    surfaceContainerLow = ObsidianSurfaceDark,
    surfaceContainer = ObsidianSurfaceHighDark,
    surfaceContainerHigh = ObsidianSurfaceHighestDark,
    surfaceContainerHighest = ObsidianSurfaceHighestDark,
    outline = ObsidianOutlineDark,
    outlineVariant = ObsidianOutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark
)

private val WildLightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = OnEmeraldPrimaryLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = SageSecondaryLight,
    onSecondary = OnSageSecondaryLight,
    secondaryContainer = SageContainerLight,
    onSecondaryContainer = OnSageContainerLight,
    tertiary = AmberTertiaryLight,
    onTertiary = OnAmberTertiaryLight,
    tertiaryContainer = AmberContainerLight,
    onTertiaryContainer = OnAmberContainerLight,
    background = ParchmentBgLight,
    onBackground = OnParchmentLight,
    surface = ParchmentSurfaceLight,
    onSurface = OnParchmentLight,
    surfaceVariant = ParchmentSurfaceHighLight,
    onSurfaceVariant = OnParchmentVariantLight,
    surfaceContainerLowest = ParchmentSurfaceLight,
    surfaceContainerLow = ParchmentBgLight,
    surfaceContainer = ParchmentSurfaceHighLight,
    surfaceContainerHigh = ParchmentSurfaceHighestLight,
    surfaceContainerHighest = ParchmentSurfaceHighestLight,
    outline = ParchmentOutlineLight,
    outlineVariant = ParchmentOutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
    errorContainer = ErrorContainerLight
)

val WildShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WildAiTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    MaterialTheme(
        colorScheme = if (useDark) WildDarkColorScheme else WildLightColorScheme,
        typography = WildTypography,
        shapes = WildShapes,
        content = content
    )
}
