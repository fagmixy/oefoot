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
  val kickoffPillBg: Color,
  val kickoffText: Color,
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
  kickoffPillBg = KickoffPillDark,
  kickoffText = Color.White,
  heroScrimStart = Color(0xF00A0B0E),
  heroScrimEnd = Color(0x880A0B0E),
  isDark = true,
)

private val LightSemanticColors = OELiveSemanticColors(
  livePulse = DeepCrimson,
  liveSurface = LivePulseRedLightSurface,
  focusRing = FocusRingLight,
  cardBorder = LightOutline,
  surfaceElevated = DaylightSurfaceElevated,
  favoriteGold = FavoriteGoldLight,
  kickoffPillBg = KickoffPillLight,
  kickoffText = Color.White,
  heroScrimStart = Color(0xF00A0B0E),
  heroScrimEnd = Color(0x880A0B0E),
  isDark = false,
)

val LocalOELiveColors = staticCompositionLocalOf { DarkSemanticColors }

private val OELiveDarkColorScheme = darkColorScheme(
  primary = BroadcastCrimson,
  onPrimary = Color.White,
  primaryContainer = BroadcastCrimsonContainer,
  onPrimaryContainer = BroadcastCrimsonOnContainer,
  secondary = BroadcastCrimsonBright,
  onSecondary = Color.White,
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
  primary = DeepCrimson,
  onPrimary = Color.White,
  primaryContainer = DeepCrimsonContainer,
  onPrimaryContainer = DeepCrimsonOnContainer,
  secondary = BroadcastCrimson,
  onSecondary = Color.White,
  background = DaylightBackground,
  onBackground = LightTextPrimary,
  surface = DaylightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = DaylightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = LightOutline,
  error = DeepCrimson,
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
