package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val WeekendWinDarkColorScheme = darkColorScheme(
  primary = NeonGreen,
  onPrimary = OnNeonGreen,
  primaryContainer = NeonGreenContainer,
  onPrimaryContainer = NeonGreen,
  secondary = AcidLime,
  onSecondary = OnNeonGreen,
  secondaryContainer = TurfSurfaceHigh,
  onSecondaryContainer = TextPrimary,
  tertiary = GoldTrophy,
  onTertiary = OnNeonGreen,
  background = PitchBlack,
  onBackground = TextPrimary,
  surface = NightTurf,
  onSurface = TextPrimary,
  surfaceVariant = FloodlightSlate,
  onSurfaceVariant = TextSecondary,
  surfaceContainerLow = NightTurf,
  surfaceContainer = FloodlightSlate,
  surfaceContainerHigh = TurfSurfaceHigh,
  outline = BorderSubtle,
  outlineVariant = BorderSubtle,
  error = CoralError,
  onError = TextPrimary,
  errorContainer = CoralErrorContainer,
  onErrorContainer = CoralError,
)

private val WeekendWinShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun WeekendWinTheme(
  isAmharic: Boolean = false,
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = WeekendWinDarkColorScheme,
    typography = weekendWinTypography(isAmharic),
    shapes = WeekendWinShapes,
    content = content,
  )
}
