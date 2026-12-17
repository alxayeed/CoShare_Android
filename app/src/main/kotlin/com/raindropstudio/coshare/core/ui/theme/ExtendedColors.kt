package com.raindropstudio.coshare.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class CoShareColors(
  val isDark: Boolean,
  val canvas: Color,
  val card: Color,
  val cardBorder: Color,
  val surfaceSoft: Color,
  val surfaceBorder: Color,
  val header: Color,
  val divider: Color,
  val inputBg: Color,
  val inputBorder: Color,
  val textPrimary: Color,
  val textMuted: Color,
  val textSubtle: Color,
  val positive: Color,
  val positiveSoft: Color,
  val negative: Color,
  val negativeSoft: Color,
  val negativeBorder: Color,
  val warning: Color,
  val warningSoft: Color,
  val warningHighlight: Color,
  val onGradientLink: Color,
  val voided: Color,
  val brandPrimary: Color,
  val brandSecondary: Color,
  val brandSoft: Color,
  val brandBannerBg: Color,
  val brandBannerBorder: Color,
  val project: ProjectColorScheme,
) {
  val brandGradient: Brush
    get() = Brush.linearGradient(colors = listOf(brandPrimary, brandSecondary))
}

fun buildCoShareColors(
  isDark: Boolean,
  accentHex: String? = null,
): CoShareColors = CoShareColors(
  isDark = isDark,
  canvas = if (isDark) DarkCanvas else LightCanvas,
  card = if (isDark) DarkCard else LightCard,
  cardBorder = if (isDark) DarkCardBorder else LightCardBorder,
  surfaceSoft = if (isDark) DarkSurfaceSoft else LightSurfaceSoft,
  surfaceBorder = if (isDark) DarkSurfaceBorder else LightSurfaceBorder,
  header = if (isDark) DarkHeader else LightHeader,
  divider = if (isDark) DarkDivider else LightDivider,
  inputBg = if (isDark) DarkInputBg else LightInputBg,
  inputBorder = if (isDark) DarkInputBorder else LightInputBorder,
  textPrimary = if (isDark) DarkTextPrimary else LightTextPrimary,
  textMuted = if (isDark) DarkTextMuted else LightTextMuted,
  textSubtle = if (isDark) DarkTextSubtle else LightTextSubtle,
  positive = SemanticPositive,
  positiveSoft = SemanticPositiveSoft,
  negative = SemanticNegative,
  negativeSoft = SemanticNegativeSoft,
  negativeBorder = SemanticNegativeBorder,
  warning = SemanticWarning,
  warningSoft = SemanticWarningSoft,
  warningHighlight = SemanticWarningHighlight,
  onGradientLink = OnGradientLink,
  voided = if (isDark) DarkTextSubtle else LightTextSubtle,
  brandPrimary = BrandPrimary,
  brandSecondary = BrandSecondary,
  brandSoft = if (isDark) BrandSoftDark else BrandSoftLight,
  brandBannerBg = if (isDark) BrandBannerBgDark else BrandBannerBgLight,
  brandBannerBorder = BrandBannerBorder,
  project = buildProjectColorScheme(accentHex, isDark),
)

val LocalCoShareColors = staticCompositionLocalOf { buildCoShareColors(isDark = false) }
