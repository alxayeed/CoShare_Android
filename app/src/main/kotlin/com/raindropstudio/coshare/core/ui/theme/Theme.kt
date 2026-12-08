package com.raindropstudio.coshare.core.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.ThemePreference

private val LocalDarkModeState = staticCompositionLocalOf<Boolean?> { null }
private val LocalFontScaleState = staticCompositionLocalOf<FontSizeScale?> { null }

@Composable
fun CoShareTheme(
  darkTheme: Boolean? = null,
  fontSizeScale: FontSizeScale? = null,
  accentHex: String? = null,
  content: @Composable () -> Unit,
) {
  val resolvedDark = darkTheme ?: LocalDarkModeState.current ?: isSystemInDarkTheme()
  val resolvedScale = fontSizeScale ?: LocalFontScaleState.current ?: FontSizeScale.MEDIUM
  val coShareColors = buildCoShareColors(isDark = resolvedDark, accentHex = accentHex)

  val primaryAccent = if (accentHex != null) coShareColors.project.primary else BrandPrimary
  val colorScheme = if (resolvedDark) {
    darkColorScheme(
      primary = primaryAccent,
      onPrimary = Color.White,
      primaryContainer = coShareColors.project.primarySoft,
      onPrimaryContainer = coShareColors.project.primaryText,
      secondary = BrandSecondary,
      background = DarkCanvas,
      onBackground = DarkTextPrimary,
      surface = DarkCard,
      onSurface = DarkTextPrimary,
      surfaceVariant = DarkSurfaceSoft,
      onSurfaceVariant = DarkTextMuted,
      outline = DarkInputBorder,
      outlineVariant = DarkDivider,
      error = SemanticNegative,
      onError = Color.White,
    )
  } else {
    lightColorScheme(
      primary = primaryAccent,
      onPrimary = Color.White,
      primaryContainer = coShareColors.project.primarySoft,
      onPrimaryContainer = coShareColors.project.primaryText,
      secondary = BrandSecondary,
      background = LightCanvas,
      onBackground = LightTextPrimary,
      surface = LightCard,
      onSurface = LightTextPrimary,
      surfaceVariant = LightSurfaceSoft,
      onSurfaceVariant = LightTextMuted,
      outline = LightInputBorder,
      outlineVariant = LightDivider,
      error = SemanticNegative,
      onError = Color.White,
    )
  }

  val scaleMultiplier = resolvedScale.scaleMultiplier()
  val baseDensity = LocalDensity.current
  val scaledDensity = Density(
    density = baseDensity.density,
    fontScale = baseDensity.fontScale * scaleMultiplier,
  )

  CompositionLocalProvider(
    LocalCoShareColors provides coShareColors,
    LocalDarkModeState provides resolvedDark,
    LocalFontScaleState provides resolvedScale,
    LocalDensity provides scaledDensity,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = CoShareTypography,
      content = content,
    )
  }
}

fun FontSizeScale.scaleMultiplier(): Float = when (this) {
  FontSizeScale.SMALL -> 1.0f
  FontSizeScale.MEDIUM -> 1.12f
  FontSizeScale.LARGE -> 1.24f
}

@Composable
fun ThemePreference.isDarkResolved(): Boolean = when (this) {
  ThemePreference.SYSTEM -> isSystemInDarkTheme()
  ThemePreference.LIGHT -> false
  ThemePreference.DARK -> true
}

object CoShareTheme {
  val colors: CoShareColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCoShareColors.current
}
