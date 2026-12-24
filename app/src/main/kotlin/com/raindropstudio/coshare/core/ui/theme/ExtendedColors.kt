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
  val glass: Color,
  val glassBorder: Color,
  val paper: Color,
  val paperBorder: Color,
  val paperText: Color,
  val paperMuted: Color,
  val paperRule: Color,
  val paperDot: Color,
  val positive: Color,
  val positiveSoft: Color,
  val positiveBorder: Color,
  val negative: Color,
  val negativeSoft: Color,
  val negativeBorder: Color,
  val warning: Color,
  val warningSoft: Color,
  val warningBorder: Color,
  val warningHighlight: Color,
  val info: Color,
  val infoSoft: Color,
  val infoBorder: Color,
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
    get() = Brush.linearGradient(colors = listOf(BrandHeroStart, brandPrimary, BrandHeroEnd))

  val brandButtonGradient: Brush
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
  glass = if (isDark) DarkGlass else LightGlass,
  glassBorder = if (isDark) DarkGlassBorder else LightGlassBorder,
  paper = if (isDark) DarkPaper else LightPaper,
  paperBorder = if (isDark) DarkPaperBorder else LightPaperBorder,
  paperText = if (isDark) DarkPaperText else LightPaperText,
  paperMuted = if (isDark) DarkPaperMuted else LightPaperMuted,
  paperRule = if (isDark) DarkPaperRule else LightPaperRule,
  paperDot = if (isDark) DarkPaperDot else LightPaperDot,
  positive = if (isDark) SemanticPositiveDark else SemanticPositiveLight,
  positiveSoft = if (isDark) SemanticPositiveSoftDark else SemanticPositiveSoftLight,
  positiveBorder = if (isDark) SemanticPositiveBorderDark else SemanticPositiveBorderLight,
  negative = if (isDark) SemanticNegativeDark else SemanticNegativeLight,
  negativeSoft = if (isDark) SemanticNegativeSoftDark else SemanticNegativeSoftLight,
  negativeBorder = if (isDark) SemanticNegativeBorderDark else SemanticNegativeBorderLight,
  warning = if (isDark) SemanticWarningDark else SemanticWarningLight,
  warningSoft = if (isDark) SemanticWarningSoftDark else SemanticWarningSoftLight,
  warningBorder = if (isDark) SemanticWarningBorderDark else SemanticWarningBorderLight,
  warningHighlight = SemanticWarningHighlight,
  info = if (isDark) SemanticInfoDark else SemanticInfoLight,
  infoSoft = if (isDark) SemanticInfoSoftDark else SemanticInfoSoftLight,
  infoBorder = if (isDark) SemanticInfoBorderDark else SemanticInfoBorderLight,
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
