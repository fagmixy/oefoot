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
import androidx.compose.ui.graphics.luminance
import com.example.data.model.BackgroundColorPreset
import com.example.data.model.BorderColorPreset
import com.example.data.model.FontColorPreset
import com.example.data.model.FontScalePreset
import kotlin.math.max
import kotlin.math.min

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

private fun contrastRatio(foreground: Color, background: Color): Float {
  val l1 = max(foreground.luminance(), background.luminance()) + 0.05f
  val l2 = min(foreground.luminance(), background.luminance()) + 0.05f
  return l1 / l2
}

private fun ensureReadableContrast(
  candidate: Color,
  background: Color,
  surface: Color,
  fallback: Color,
  minRatio: Float = 4.2f,
): Color {
  val bgRatio = contrastRatio(candidate, background)
  val surfaceRatio = contrastRatio(candidate, surface)
  return if (bgRatio >= minRatio && surfaceRatio >= minRatio) candidate else fallback
}

@Composable
fun OELiveTheme(
  darkTheme: Boolean = true,
  fontScalePreset: FontScalePreset = FontScalePreset.MEDIUM,
  fontScaleFloat: Float = fontScalePreset.scale,
  fontColorPreset: FontColorPreset = FontColorPreset.WHITE,
  borderColorPreset: BorderColorPreset = BorderColorPreset.LIGHT_RED,
  backgroundColorPreset: BackgroundColorPreset = if (darkTheme) BackgroundColorPreset.DEEP_BLACK else BackgroundColorPreset.CLEAN_LIGHT,
  content: @Composable () -> Unit,
) {
  val effectiveIsDark = !backgroundColorPreset.isLightBackground
  val bgColor = remember(backgroundColorPreset) { Color(backgroundColorPreset.backgroundHex) }
  val surfaceColor = remember(backgroundColorPreset) { Color(backgroundColorPreset.surfaceHex) }
  val surfaceVariantColor = remember(backgroundColorPreset) { Color(backgroundColorPreset.surfaceVariantHex) }
  val surfaceElevatedColor = remember(backgroundColorPreset) { Color(backgroundColorPreset.surfaceElevatedHex) }
  val borderColor = remember(backgroundColorPreset) { Color(backgroundColorPreset.borderHex) }
  val kickoffPillColor = remember(backgroundColorPreset) { Color(backgroundColorPreset.kickoffPillHex) }

  val resolvedTextColor = remember(effectiveIsDark, fontColorPreset, bgColor, surfaceColor) {
    val candidate = Color(if (effectiveIsDark) fontColorPreset.colorHex else fontColorPreset.lightModeHex)
    val fallback = if (effectiveIsDark) Color(0xFFF8FAFC) else Color(0xFF0F172A)
    ensureReadableContrast(candidate, bgColor, surfaceColor, fallback)
  }
  val resolvedFocusRing = remember(effectiveIsDark, borderColorPreset, bgColor, surfaceColor) {
    val candidate = Color(if (effectiveIsDark) borderColorPreset.colorHex else borderColorPreset.lightModeHex)
    val fallback = if (effectiveIsDark) Color(0xFFFF6B7A) else Color(0xFFB91C1C)
    ensureReadableContrast(candidate, bgColor, surfaceColor, fallback, minRatio = 3.0f)
  }
  val resolvedKickoffText = remember(kickoffPillColor, resolvedTextColor) {
    if (contrastRatio(Color.White, kickoffPillColor) >= 4.5f) Color.White else Color(0xFF0F172A)
  }
  val clampedFontScale = remember(fontScaleFloat) { fontScaleFloat.coerceIn(0.70f, 1.60f) }
  val typography = remember(clampedFontScale) {
    scaledOELiveTypography(clampedFontScale)
  }

  val colorScheme = remember(
    effectiveIsDark,
    bgColor,
    surfaceColor,
    surfaceVariantColor,
    borderColor,
    resolvedTextColor,
    resolvedFocusRing,
  ) {
    if (effectiveIsDark) {
      darkColorScheme(
        primary = resolvedFocusRing,
        onPrimary = Color.White,
        primaryContainer = BroadcastCrimsonContainer,
        onPrimaryContainer = BroadcastCrimsonOnContainer,
        secondary = BroadcastCrimsonBright,
        onSecondary = Color.White,
        background = bgColor,
        onBackground = resolvedTextColor,
        surface = surfaceColor,
        onSurface = resolvedTextColor,
        surfaceVariant = surfaceVariantColor,
        onSurfaceVariant = resolvedTextColor.copy(alpha = 0.78f),
        outline = borderColor,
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
        background = bgColor,
        onBackground = resolvedTextColor,
        surface = surfaceColor,
        onSurface = resolvedTextColor,
        surfaceVariant = surfaceVariantColor,
        onSurfaceVariant = resolvedTextColor.copy(alpha = 0.78f),
        outline = borderColor,
        error = DeepCrimson,
        onError = Color.White,
      )
    }
  }

  val semanticColors = remember(
    effectiveIsDark,
    clampedFontScale,
    resolvedTextColor,
    resolvedFocusRing,
    borderColor,
    surfaceElevatedColor,
    kickoffPillColor,
    resolvedKickoffText,
  ) {
    if (effectiveIsDark) {
      OELiveSemanticColors(
        livePulse = LivePulseRed,
        liveSurface = LivePulseRedDarkSurface,
        focusRing = resolvedFocusRing,
        cardBorder = borderColor,
        surfaceElevated = surfaceElevatedColor,
        favoriteGold = FavoriteGold,
        kickoffPillBg = kickoffPillColor,
        kickoffText = resolvedKickoffText,
        heroScrimStart = Color(0xF00A0B0E),
        heroScrimEnd = Color(0x880A0B0E),
        fontScale = clampedFontScale,
        primaryTextColor = resolvedTextColor,
        isDark = true,
      )
    } else {
      OELiveSemanticColors(
        livePulse = DeepCrimson,
        liveSurface = LivePulseRedLightSurface,
        focusRing = resolvedFocusRing,
        cardBorder = borderColor,
        surfaceElevated = surfaceElevatedColor,
        favoriteGold = FavoriteGoldLight,
        kickoffPillBg = kickoffPillColor,
        kickoffText = resolvedKickoffText,
        heroScrimStart = Color(0xF00A0B0E),
        heroScrimEnd = Color(0x880A0B0E),
        fontScale = clampedFontScale,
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
