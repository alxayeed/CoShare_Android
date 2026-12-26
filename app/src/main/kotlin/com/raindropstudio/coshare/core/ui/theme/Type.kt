package com.raindropstudio.coshare.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R

@OptIn(ExperimentalTextApi::class)
val PlusJakartaSans = FontFamily(
  Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(400)),
  ),
  Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(FontVariation.weight(500)),
  ),
  Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(600)),
  ),
  Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(FontVariation.weight(700)),
  ),
  Font(
    resId = R.font.plus_jakarta_sans,
    weight = FontWeight.ExtraBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(800)),
  ),
)

@OptIn(ExperimentalTextApi::class)
val JetBrainsMono = FontFamily(
  Font(
    resId = R.font.jetbrains_mono,
    weight = FontWeight.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(400)),
  ),
  Font(
    resId = R.font.jetbrains_mono,
    weight = FontWeight.Medium,
    variationSettings = FontVariation.Settings(FontVariation.weight(500)),
  ),
  Font(
    resId = R.font.jetbrains_mono,
    weight = FontWeight.SemiBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(600)),
  ),
  Font(
    resId = R.font.jetbrains_mono,
    weight = FontWeight.Bold,
    variationSettings = FontVariation.Settings(FontVariation.weight(700)),
  ),
  Font(
    resId = R.font.jetbrains_mono,
    weight = FontWeight.ExtraBold,
    variationSettings = FontVariation.Settings(FontVariation.weight(800)),
  ),
)

object CoShareTextStyles {
  val displayAmount = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 33.sp,
    lineHeight = 36.sp,
    // Keep 0.em tracking: negative letterSpacing with tnum + fallback currency glyphs (e.g. ৳)
    // causes Compose Text to underestimate wrap width and truncate with ellipsis.
    letterSpacing = 0.em,
    fontFeatureSettings = "tnum",
  )

  val displayHero = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 30.sp,
    lineHeight = 34.sp,
    letterSpacing = 0.em,
    fontFeatureSettings = "tnum",
  )

  val displayMedium = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 24.sp,
    lineHeight = 28.sp,
    letterSpacing = 0.em,
    fontFeatureSettings = "tnum",
  )

  val headlineMedium = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 20.sp,
    lineHeight = 25.sp,
    letterSpacing = (-0.025).em,
  )

  val titleMedium = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = (-0.015).em,
  )

  val titleSmall = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 18.sp,
    letterSpacing = (-0.01).em,
  )

  val bodyLarge = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    lineHeight = 19.sp,
  )

  val bodyMedium = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 18.sp,
  )

  val labelLarge = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    lineHeight = 16.sp,
  )

  val labelMedium = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 11.5.sp,
    lineHeight = 15.sp,
    letterSpacing = 0.01.em,
  )

  val labelOverline = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 10.sp,
    lineHeight = 13.sp,
    letterSpacing = 0.08.em,
  )

  val monoCode = TextStyle(
    fontFamily = JetBrainsMono,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.5.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum",
  )

  val monoAmount = TextStyle(
    fontFamily = JetBrainsMono,
    fontWeight = FontWeight.Bold,
    fontSize = 12.5.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum",
  )

  val microBadge = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 9.sp,
    lineHeight = 11.sp,
    letterSpacing = 0.01.em,
  )

  val dockLabel = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Bold,
    fontSize = 9.5.sp,
    lineHeight = 12.sp,
    letterSpacing = 0.01.em,
  )
}

val CoShareTypography = Typography(
  displayLarge = CoShareTextStyles.displayAmount,
  displayMedium = CoShareTextStyles.displayHero,
  displaySmall = CoShareTextStyles.displayAmount,
  headlineLarge = CoShareTextStyles.displayHero,
  headlineMedium = CoShareTextStyles.headlineMedium,
  headlineSmall = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 18.sp,
    lineHeight = 23.sp,
    letterSpacing = (-0.02).em,
  ),
  titleLarge = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 17.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.02).em,
  ),
  titleMedium = CoShareTextStyles.titleMedium,
  titleSmall = CoShareTextStyles.titleSmall,
  bodyLarge = CoShareTextStyles.bodyLarge,
  bodyMedium = CoShareTextStyles.bodyMedium,
  bodySmall = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    lineHeight = 16.sp,
  ),
  labelLarge = CoShareTextStyles.labelLarge,
  labelMedium = CoShareTextStyles.labelMedium,
  labelSmall = CoShareTextStyles.labelOverline,
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
