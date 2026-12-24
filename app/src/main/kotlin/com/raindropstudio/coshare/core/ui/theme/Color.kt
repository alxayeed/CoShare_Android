package com.raindropstudio.coshare.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

// Brand Accent (V2 Deep Cyan -> Bright Cyan / Teal)
val BrandPrimary = Color(0xFF0891B2)
val BrandSecondary = Color(0xFF06B6D4)
val BrandHeroStart = Color(0xFF065F73)
val BrandHeroEnd = Color(0xFF14B8A6)
val BrandAccentLight = Color(0xFF22D3EE)
val BrandAccentTextLight = Color(0xFF0E7490)
val BrandAccentTextDark = Color(0xFF22D3EE)

// Light Theme Surfaces & Text (V2 #F3F5FA / #FFFFFF)
val LightCanvas = Color(0xFFF3F5FA)
val LightCard = Color(0xFFFFFFFF)
val LightCardBorder = Color(0x0F0F172A)
val LightSurfaceSoft = Color(0xFFEDF1F7)
val LightSurfaceBorder = Color(0x140F172A)
val LightHeader = Color(0xE6F3F5FA)
val LightDivider = Color(0x0F0F172A)
val LightInputBg = Color(0xFFFFFFFF)
val LightInputBorder = Color(0x140F172A)
val LightTextPrimary = Color(0xFF0B1220)
val LightTextMuted = Color(0xFF5B677D)
val LightTextSubtle = Color(0xFF8C97AC)
val LightGlass = Color(0xC7FFFFFF)
val LightGlassBorder = Color(0xB8FFFFFF)
val LightPaper = Color(0xFFFFFDF8)
val LightPaperBorder = Color(0x170F172A)
val LightPaperText = Color(0xFF161F30)
val LightPaperMuted = Color(0xFF64748B)
val LightPaperRule = Color(0x57475569)
val LightPaperDot = Color(0x47475569)

// Dark Theme Surfaces & Text (V2 #0B0F1A / #131928)
val DarkCanvas = Color(0xFF0B0F1A)
val DarkCard = Color(0xFF131928)
val DarkCardBorder = Color(0x12FFFFFF)
val DarkSurfaceSoft = Color(0xFF1B2235)
val DarkSurfaceBorder = Color(0x14FFFFFF)
val DarkHeader = Color(0xE60B0F1A)
val DarkDivider = Color(0x12FFFFFF)
val DarkInputBg = Color(0xFF1B2235)
val DarkInputBorder = Color(0x14FFFFFF)
val DarkTextPrimary = Color(0xFFEEF2FA)
val DarkTextMuted = Color(0xFF93A1B8)
val DarkTextSubtle = Color(0xFF64738C)
val DarkGlass = Color(0xCC131928)
val DarkGlassBorder = Color(0x1AFFFFFF)
val DarkPaper = Color(0xFF171E2E)
val DarkPaperBorder = Color(0x1AFFFFFF)
val DarkPaperText = Color(0xFFE8EEF8)
val DarkPaperMuted = Color(0xFF94A3B8)
val DarkPaperRule = Color(0x4094A3B8)
val DarkPaperDot = Color(0x3394A3B8)

// V2 Semantic Colors — Light
val SemanticPositiveLight = Color(0xFF059669)
val SemanticPositiveSoftLight = Color(0x1F10B981)
val SemanticPositiveBorderLight = Color(0x4710B981)
val SemanticNegativeLight = Color(0xFFE11D48)
val SemanticNegativeSoftLight = Color(0x1AF43F5E)
val SemanticNegativeBorderLight = Color(0x47F43F5E)
val SemanticWarningLight = Color(0xFFB45309)
val SemanticWarningSoftLight = Color(0x21F59E0B)
val SemanticWarningBorderLight = Color(0x52F59E0B)
val SemanticInfoLight = Color(0xFF0369A1)
val SemanticInfoSoftLight = Color(0x1F0284C7)
val SemanticInfoBorderLight = Color(0x470284C7)

// V2 Semantic Colors — Dark
val SemanticPositiveDark = Color(0xFF34D399)
val SemanticPositiveSoftDark = Color(0x2434D399)
val SemanticPositiveBorderDark = Color(0x4D34D399)
val SemanticNegativeDark = Color(0xFFFB7185)
val SemanticNegativeSoftDark = Color(0x24FB7185)
val SemanticNegativeBorderDark = Color(0x4DFB7185)
val SemanticWarningDark = Color(0xFFFBBF24)
val SemanticWarningSoftDark = Color(0x24FBBF24)
val SemanticWarningBorderDark = Color(0x4DFBBF24)
val SemanticInfoDark = Color(0xFF38BDF8)
val SemanticInfoSoftDark = Color(0x2438BDF8)
val SemanticInfoBorderDark = Color(0x4D38BDF8)

// Backward-compatible semantic aliases
val SemanticPositive = SemanticPositiveLight
val SemanticPositiveSoft = SemanticPositiveSoftLight
val SemanticNegative = SemanticNegativeLight
val SemanticNegativeSoft = SemanticNegativeSoftLight
val SemanticNegativeBorder = SemanticNegativeBorderLight
val SemanticWarning = SemanticWarningLight
val SemanticWarningSoft = SemanticWarningSoftLight
val SemanticWarningHighlight = Color(0xFFFDE68A)
val OnGradientLink = Color(0xFFCFFAFE)
val SemanticTeal = Color(0xFF0D9488)
val BrandSoftLight = Color(0x1C0891B2)
val BrandSoftDark = Color(0x330891B2)
val BrandBannerBgLight = Color(0xD9ECFEFF)
val BrandBannerBgDark = Color(0x59083344)
val BrandBannerBorder = Color(0x520891B2)

// Dark scrim / overlay helpers
val ScrimDark = Color(0x73050814)
val HeroOverlayTrack = Color(0x33FFFFFF)
val HeroOverlayChip = Color(0x29FFFFFF)
val HeroOverlayChipStrong = Color(0x38FFFFFF)
val HeroOverlayBorder = Color(0x29FFFFFF)
val HeroOverlayBorderStrong = Color(0x57FFFFFF)
val HeroPulseOut = Color(0xBFFFB4C4)

data class PresetProjectColor(
  val id: String,
  val label: String,
  val hex: String,
  val color: Color,
)

val PresetProjectColors: List<PresetProjectColor> = listOf(
  PresetProjectColor("cyan", "Cyan", "#0891B2", Color(0xFF0891B2)),
  PresetProjectColor("indigo", "Indigo", "#4F46E5", Color(0xFF4F46E5)),
  PresetProjectColor("violet", "Violet", "#7C3AED", Color(0xFF7C3AED)),
  PresetProjectColor("emerald", "Emerald", "#059669", Color(0xFF059669)),
  PresetProjectColor("berry", "Rose", "#DB2777", Color(0xFFDB2777)),
  PresetProjectColor("coral", "Terracotta", "#EA580C", Color(0xFFEA580C)),
  PresetProjectColor("amber", "Amber", "#D97706", Color(0xFFD97706)),
  PresetProjectColor("ocean", "Ocean", "#0284C7", Color(0xFF0284C7)),
  PresetProjectColor("crimson", "Crimson", "#E11D48", Color(0xFFE11D48)),
  PresetProjectColor("slate", "Graphite", "#475569", Color(0xFF475569)),
)

@Immutable
data class ProjectColorScheme(
  val hex: String,
  val name: String,
  val primary: Color,
  val primarySoft: Color,
  val primaryBorder: Color,
  val primaryText: Color,
  val gradientStart: Color,
  val gradientEnd: Color,
  val buttonEnd: Color = gradientEnd,
) {
  val heroGradient: Brush
    get() = Brush.linearGradient(colors = listOf(gradientStart, primary, gradientEnd))

  val buttonGradient: Brush
    get() = Brush.linearGradient(colors = listOf(primary, buttonEnd))
}

fun buildProjectColorScheme(
  hex: String?,
  isDark: Boolean,
): ProjectColorScheme {
  val normalized = normalizeHexOrNull(hex) ?: "#0891B2"
  val preset = PresetProjectColors.firstOrNull { it.hex.equals(normalized, ignoreCase = true) }
  // Exact V2 gradient stops for default cyan
  if (normalized.equals("#0891B2", ignoreCase = true)) {
    return ProjectColorScheme(
      hex = "#0891B2",
      name = preset?.label ?: "Cyan",
      primary = BrandPrimary,
      primarySoft = if (isDark) BrandSoftDark else BrandSoftLight,
      primaryBorder = BrandBannerBorder,
      primaryText = if (isDark) BrandAccentTextDark else BrandAccentTextLight,
      gradientStart = BrandHeroStart,
      gradientEnd = BrandHeroEnd,
      buttonEnd = BrandSecondary,
    )
  }
  val base = parseHexColor(normalized)
  val darkBase = shadeColor(base, 0.62f)
  val lightShift = mixWithWhite(base, 0.18f)
  val btnEnd = mixWithWhite(base, 0.14f)
  val primaryText = if (isDark) mixWithWhite(base, 0.45f) else shadeColor(base, 0.72f)
  val primarySoft = base.copy(alpha = if (isDark) 0.22f else 0.11f)
  val primaryBorder = base.copy(alpha = 0.34f)
  return ProjectColorScheme(
    hex = normalized,
    name = preset?.label ?: normalized.uppercase(),
    primary = base,
    primarySoft = primarySoft,
    primaryBorder = primaryBorder,
    primaryText = primaryText,
    gradientStart = darkBase,
    gradientEnd = lightShift,
    buttonEnd = btnEnd,
  )
}

fun normalizeHexOrNull(raw: String?): String? {
  val clean = raw?.trim()?.removePrefix("#") ?: return null
  val expanded = when (clean.length) {
    3 -> clean.map { "$it$it" }.joinToString("")
    6 -> clean
    else -> return null
  }
  return if (expanded.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
    "#${expanded.uppercase()}"
  } else {
    null
  }
}

private fun parseHexColor(hex: String): Color {
  val rgb = hex.removePrefix("#").toLong(16)
  return Color(0xFF000000L or rgb)
}

private fun shadeColor(color: Color, factor: Float): Color = Color(
  red = (color.red * factor).coerceIn(0f, 1f),
  green = (color.green * factor).coerceIn(0f, 1f),
  blue = (color.blue * factor).coerceIn(0f, 1f),
  alpha = color.alpha,
)

private fun mixWithWhite(color: Color, ratio: Float): Color = Color(
  red = ((color.red + (1f - color.red) * ratio) * 255f).roundToInt().coerceIn(0, 255) / 255f,
  green = ((color.green + (1f - color.green) * ratio) * 255f).roundToInt().coerceIn(0, 255) / 255f,
  blue = ((color.blue + (1f - color.blue) * ratio) * 255f).roundToInt().coerceIn(0, 255) / 255f,
  alpha = color.alpha,
)
