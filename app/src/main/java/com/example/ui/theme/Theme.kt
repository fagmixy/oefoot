package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class OELiveSemanticColors(
  val livePulse: Color,
  val liveSurface: Color,
  val focusRing: Color,
  val cardBorder: Color,
  val surfaceElevated: Color,
  val favoriteGold: Color,
  val heroScrimStart: Color,
  val heroScrimEnd: Color,
  val isDark: Boolean,
)

private val DarkSemanticColors = OELiveSemanticColors(
  livePulse = LivePulseRed,
  liveSurface = LivePulseRedDarkSurface,
  focusRing = FocusRingDark,
  cardBorder = DarkOutline,
  surfaceElevated = SlateSurfaceElevated,
  favoriteGold = FavoriteGold,
  heroScrimStart = Color(0xEC090D12),
  heroScrimEnd = Color(0x55090D12),
  isDark = true,
)

private val LightSemanticColors = OELiveSemanticColors(
  livePulse = LivePulseRed,
  liveSurface = LivePulseRedLightSurface,
  focusRing = FocusRingLight,
  cardBorder = LightOutline,
  surfaceElevated = DaylightSurfaceElevated,
  favoriteGold = FavoriteGoldLight,
  heroScrimStart = Color(0xEE090D12),
  heroScrimEnd = Color(0x66090D12),
  isDark = false,
)

val LocalOELiveColors = staticCompositionLocalOf { DarkSemanticColors }

private val OELiveDarkColorScheme = darkColorScheme(
  primary = StadiumEmerald,
  onPrimary = Color(0xFF041F15),
  primaryContainer = StadiumEmeraldContainer,
  onPrimaryContainer = StadiumEmeraldOnContainer,
  secondary = Color(0xFF38BDF8),
  onSecondary = Color(0xFF041E2B),
  background = ObsidianBackground,
  onBackground = DarkTextPrimary,
  surface = SlateSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = SlateSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkOutline,
  error = LivePulseRed,
  onError = Color.White,
)

private val OELiveLightColorScheme = lightColorScheme(
  primary = DeepEmerald,
  onPrimary = Color.White,
  primaryContainer = DeepEmeraldContainer,
  onPrimaryContainer = DeepEmeraldOnContainer,
  secondary = Color(0xFF0284C7),
  onSecondary = Color.White,
  background = DaylightBackground,
  onBackground = LightTextPrimary,
  surface = DaylightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = DaylightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = LightOutline,
  error = LivePulseRed,
  onError = Color.White,
)

@Composable
fun OELiveTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) OELiveDarkColorScheme else OELiveLightColorScheme
  val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

  CompositionLocalProvider(LocalOELiveColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = OELiveTypography,
      content = content,
    )
  }
}

object OELiveThemeTokens {
  val colors: OELiveSemanticColors
    @Composable get() = LocalOELiveColors.current
}
