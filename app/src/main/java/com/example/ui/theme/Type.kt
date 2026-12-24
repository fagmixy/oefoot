package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.fagmixy.oefoot.R

val CairoFontFamily = FontFamily(
  Font(R.font.cairo, FontWeight.Normal),
  Font(R.font.cairo, FontWeight.Medium),
  Font(R.font.cairo, FontWeight.SemiBold),
  Font(R.font.cairo, FontWeight.Bold),
)

val JetBrainsMonoFontFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
  Font(R.font.jetbrains_mono, FontWeight.SemiBold),
  Font(R.font.jetbrains_mono, FontWeight.Bold),
)

val ScoreDisplayStyle = TextStyle(
  fontFamily = JetBrainsMonoFontFamily,
  fontWeight = FontWeight.Bold,
  fontSize = 22.sp,
  lineHeight = 26.sp,
  fontFeatureSettings = "tnum",
)

val ClockTabularStyle = TextStyle(
  fontFamily = JetBrainsMonoFontFamily,
  fontWeight = FontWeight.Bold,
  fontSize = 18.sp,
  lineHeight = 22.sp,
  fontFeatureSettings = "tnum",
)

val BadgeMonoStyle = TextStyle(
  fontFamily = JetBrainsMonoFontFamily,
  fontWeight = FontWeight.Bold,
  fontSize = 12.sp,
  lineHeight = 15.sp,
  letterSpacing = 0.4.sp,
  fontFeatureSettings = "tnum",
)

/**
 * Generates bold, TV-optimized typography scaled by the user's chosen FontScalePreset.
 */
fun scaledOEFootTypography(scale: Float = 1.0f): Typography {
  val s = scale.coerceIn(0.95f, 1.35f)
  return Typography(
    displaySmall = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (30f * s).sp,
      lineHeight = (36f * s).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (25f * s).sp,
      lineHeight = (31f * s).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (21f * s).sp,
      lineHeight = (27f * s).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (18f * s).sp,
      lineHeight = (24f * s).sp,
    ),
    titleSmall = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (15f * s).sp,
      lineHeight = (21f * s).sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (16f * s).sp,
      lineHeight = (22f * s).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (15f * s).sp,
      lineHeight = (21f * s).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (15f * s).sp,
      lineHeight = (20f * s).sp,
    ),
    labelMedium = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (13f * s).sp,
      lineHeight = (18f * s).sp,
    ),
    labelSmall = TextStyle(
      fontFamily = CairoFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (12f * s).sp,
      lineHeight = (16f * s).sp,
    ),
  )
}

val OEFootTypography: Typography = scaledOEFootTypography(1.0f)
