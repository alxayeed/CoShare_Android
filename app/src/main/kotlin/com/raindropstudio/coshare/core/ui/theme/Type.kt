package com.raindropstudio.coshare.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

object CoShareTextStyles {
  val displayAmount = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 30.sp,
    lineHeight = 36.sp,
    letterSpacing = (-0.02).em,
    fontFeatureSettings = "tnum",
  )

  val headlineMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.015).em,
  )

  val titleMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.01).em,
  )

  val titleSmall = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
  )

  val bodyMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Normal,
    fontSize = 13.sp,
    lineHeight = 19.sp,
  )

  val labelMedium = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.01.em,
  )

  val labelOverline = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.06.em,
  )

  val monoCode = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum",
  )

  val microBadge = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 8.sp,
    lineHeight = 10.sp,
    letterSpacing = (-0.01).em,
  )
}

val CoShareTypography = Typography(
  displaySmall = CoShareTextStyles.displayAmount,
  headlineMedium = CoShareTextStyles.headlineMedium,
  titleMedium = CoShareTextStyles.titleMedium,
  titleSmall = CoShareTextStyles.titleSmall,
  bodyLarge = CoShareTextStyles.titleSmall.copy(fontWeight = FontWeight.Normal, fontSize = 14.sp),
  bodyMedium = CoShareTextStyles.bodyMedium,
  labelLarge = CoShareTextStyles.labelMedium.copy(fontSize = 13.sp),
  labelMedium = CoShareTextStyles.labelMedium,
  labelSmall = CoShareTextStyles.labelOverline,
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
