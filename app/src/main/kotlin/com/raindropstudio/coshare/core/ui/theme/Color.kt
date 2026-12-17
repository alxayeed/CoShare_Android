package com.raindropstudio.coshare.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.roundToInt

// Brand Accent (Royal Violet)
val BrandPrimary = Color(0xFF7C3AED)
val BrandSecondary = Color(0xFFA855F7)

// Light Theme Surfaces & Text (#F6F7FB / #FFFFFF)
val LightCanvas = Color(0xFFF6F7FB)
val LightCard = Color(0xFFFFFFFF)
val LightCardBorder = Color(0x0D0F172A)
val LightSurfaceSoft = Color(0xFFF1F5F9)
val LightSurfaceBorder = Color(0xFFE2E8F0)
val LightHeader = Color(0xEBFFFFFF)
val LightDivider = Color(0xFFF1F5F9)
val LightInputBg = Color(0xFFFFFFFF)
val LightInputBorder = Color(0xFFE2E8F0)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextMuted = Color(0xFF64748B)
val LightTextSubtle = Color(0xFF94A3B8)

// Soft Obsidian Dark Theme (#121622 / #1A2030)
val DarkCanvas = Color(0xFF121622)
val DarkCard = Color(0xFF1A2030)
val DarkCardBorder = Color(0x0FFFFFFF)
val DarkSurfaceSoft = Color(0xFF22293C)
val DarkSurfaceBorder = Color(0x14FFFFFF)
val DarkHeader = Color(0xEB171C2B)
val DarkDivider = Color(0x0FFFFFFF)
val DarkInputBg = Color(0xFF1E2536)
val DarkInputBorder = Color(0x14FFFFFF)
val DarkTextPrimary = Color(0xFFE2E8F0)
val DarkTextMuted = Color(0xFF94A3B8)
val DarkTextSubtle = Color(0xFF64748B)

// Semantic Colors (Consistent across themes)
val SemanticPositive = Color(0xFF0284C7)
val SemanticPositiveSoft = Color(0x1F0284C7)
val SemanticNegative = Color(0xFFF43F5E)
val SemanticNegativeSoft = Color(0x1FF43F5E)
val SemanticNegativeBorder = Color(0x40F43F5E)
val SemanticWarning = Color(0xFFD97706)
val SemanticWarningSoft = Color(0x1FD97706)
val SemanticWarningHighlight = Color(0xFFFDE68A)
val OnGradientLink = Color(0xFFE0F2FE)
val SemanticTeal = Color(0xFF0D9488)
val BrandSoftLight = Color(0x1F7C3AED)
val BrandSoftDark = Color(0x337C3AED)
val BrandBannerBgLight = Color(0xD9F5F3FF)
val BrandBannerBgDark = Color(0x592E1065)
val BrandBannerBorder = Color(0x738B5CF6)

data class PresetProjectColor(
  val id: String,
  val label: String,
  val hex: String,
  val color: Color,
)

val PresetProjectColors: List<PresetProjectColor> = listOf(
  PresetProjectColor("cyan", "Deep Cyan", "#0891B2", Color(0xFF0891B2)),
  PresetProjectColor("indigo", "Royal Indigo", "#4F46E5", Color(0xFF4F46E5)),
  PresetProjectColor("violet", "Plum Violet", "#7C3AED", Color(0xFF7C3AED)),
  PresetProjectColor("berry", "Berry Rose", "#DB2777", Color(0xFFDB2777)),
  PresetProjectColor("coral", "Terracotta", "#EA580C", Color(0xFFEA580C)),
  PresetProjectColor("amber", "Warm Gold", "#D97706", Color(0xFFD97706)),
  PresetProjectColor("ocean", "Ocean Blue", "#0284C7", Color(0xFF0284C7)),
  PresetProjectColor("magenta", "Fuchsia", "#C026D3", Color(0xFFC026D3)),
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
) {
  val heroGradient: Brush
    get() = Brush.linearGradient(colors = listOf(gradientStart, primary, gradientEnd))

  val buttonGradient: Brush
    get() = Brush.linearGradient(colors = listOf(primary, gradientEnd))
}

fun buildProjectColorScheme(
  hex: String?,
  isDark: Boolean,
): ProjectColorScheme {
  val normalized = normalizeHexOrNull(hex) ?: "#7C3AED"
  val preset = PresetProjectColors.firstOrNull { it.hex.equals(normalized, ignoreCase = true) }
  val base = parseHexColor(normalized)
  val darkBase = shadeColor(base, 0.62f)
  val lightShift = mixWithWhite(base, 0.18f)
  val primaryText = if (isDark) mixWithWhite(base, 0.45f) else shadeColor(base, 0.72f)
  val primarySoft = base.copy(alpha = if (isDark) 0.22f else 0.10f)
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
