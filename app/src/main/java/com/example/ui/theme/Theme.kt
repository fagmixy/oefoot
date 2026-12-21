package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.data.model.BorderColorPreset
import com.example.data.model.FontColorPreset
import com.example.data.model.FontScalePreset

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
  val fontScale: Float,
  val primaryTextColor: Color,
  val isDark: Boolean,
)

private val DefaultDarkSemanticColors = OELiveSemanticColors(
  livePulse = LivePulseRed,
  liveSurface = LivePulseRedDarkSurface,
  focusRing = Color(BorderColorPreset.LIGHT_RED.colorHex),
  cardBorder = DarkOutline,
  surfaceElevated = SlateSurfaceElevated,
  favoriteGold = FavoriteGold,
  kickoffPillBg = KickoffPillDark,
  kickoffText = Color.White,
  heroScrimStart = Color(0xF00A0B0E),
  heroScrimEnd = Color(0x880A0B0E),
  fontScale = 1.0f,
  primaryTextColor = DarkTextPrimary,
  isDark = true,
)

val LocalOELiveColors = staticCompositionLocalOf { DefaultDarkSemanticColors }

@Composable
fun OELiveTheme(
  darkTheme: Boolean = true,
  fontScalePreset: FontScalePreset = FontScalePreset.MEDIUM,
  fontColorPreset: FontColorPreset = FontColorPreset.WHITE,
  borderColorPreset: BorderColorPreset = BorderColorPreset.LIGHT_RED,
  content: @Composable () -> Unit,
) {
  val resolvedTextColor = remember(darkTheme, fontColorPreset) {
    Color(if (darkTheme) fontColorPreset.colorHex else fontColorPreset.lightModeHex)
  }
  val resolvedFocusRing = remember(darkTheme, borderColorPreset) {
    Color(if (darkTheme) borderColorPreset.colorHex else borderColorPreset.lightModeHex)
  }
  val typography = remember(fontScalePreset) {
    scaledOELiveTypography(fontScalePreset.scale)
  }

  val colorScheme = remember(darkTheme, resolvedTextColor, resolvedFocusRing) {
    if (darkTheme) {
      darkColorScheme(
        primary = resolvedFocusRing,
        onPrimary = Color.White,
        primaryContainer = BroadcastCrimsonContainer,
        onPrimaryContainer = BroadcastCrimsonOnContainer,
        secondary = BroadcastCrimsonBright,
        onSecondary = Color.White,
        background = ObsidianBackground,
        onBackground = resolvedTextColor,
        surface = SlateSurface,
        onSurface = resolvedTextColor,
        surfaceVariant = SlateSurfaceVariant,
        onSurfaceVariant = resolvedTextColor.copy(alpha = 0.72f),
        outline = DarkOutline,
        error = LivePulseRed,
        onError = Color.White,
      )
    } else {
      lightColorScheme(
        primary = resolvedFocusRing,
        onPrimary = Color.White,
        primaryContainer = DeepCrimsonContainer,
        onPrimaryContainer = DeepCrimsonOnContainer,
        secondary = BroadcastCrimson,
        onSecondary = Color.White,
        background = DaylightBackground,
        onBackground = resolvedTextColor,
        surface = DaylightSurface,
        onSurface = resolvedTextColor,
        surfaceVariant = DaylightSurfaceVariant,
        onSurfaceVariant = resolvedTextColor.copy(alpha = 0.72f),
        outline = LightOutline,
        error = DeepCrimson,
        onError = Color.White,
      )
    }
  }

  val semanticColors = remember(darkTheme, fontScalePreset, resolvedTextColor, resolvedFocusRing) {
    if (darkTheme) {
      OELiveSemanticColors(
        livePulse = LivePulseRed,
        liveSurface = LivePulseRedDarkSurface,
        focusRing = resolvedFocusRing,
        cardBorder = DarkOutline,
        surfaceElevated = SlateSurfaceElevated,
        favoriteGold = FavoriteGold,
        kickoffPillBg = KickoffPillDark,
        kickoffText = resolvedTextColor,
        heroScrimStart = Color(0xF00A0B0E),
        heroScrimEnd = Color(0x880A0B0E),
        fontScale = fontScalePreset.scale,
        primaryTextColor = resolvedTextColor,
        isDark = true,
      )
    } else {
      OELiveSemanticColors(
        livePulse = DeepCrimson,
        liveSurface = LivePulseRedLightSurface,
        focusRing = resolvedFocusRing,
        cardBorder = LightOutline,
        surfaceElevated = DaylightSurfaceElevated,
        favoriteGold = FavoriteGoldLight,
        kickoffPillBg = KickoffPillLight,
        kickoffText = Color.White,
        heroScrimStart = Color(0xF00A0B0E),
        heroScrimEnd = Color(0x880A0B0E),
        fontScale = fontScalePreset.scale,
        primaryTextColor = resolvedTextColor,
        isDark = false,
      )
    }
  }

  CompositionLocalProvider(LocalOELiveColors provides semanticColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = typography,
      content = content,
    )
  }
}

object OELiveThemeTokens {
  val colors: OELiveSemanticColors
    @Composable get() = LocalOELiveColors.current
}
