package com.raindropstudio.coshare.core.ui.theme

import com.raindropstudio.coshare.domain.model.FontSizeScale
import com.raindropstudio.coshare.domain.model.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class FontSizeScaleTest {

  @Test
  fun fontSizeScaleMultipliers_matchShiftedScaleWithPreviousLargeAsDefaultMedium() {
    assertEquals(1.0f, FontSizeScale.SMALL.scaleMultiplier(), 0.0001f)
    assertEquals(1.12f, FontSizeScale.MEDIUM.scaleMultiplier(), 0.0001f)
    assertEquals(1.24f, FontSizeScale.LARGE.scaleMultiplier(), 0.0001f)
    assertEquals(FontSizeScale.MEDIUM, UserPreferences().fontSizeScale)
  }

  @Test
  fun resolveTargetFontScale_preventsDoubleScalingAndReappliesInResetWindows() {
    val rootLarge = resolveTargetFontScale(
      baseFontScale = 1.0f,
      targetMultiplier = FontSizeScale.LARGE.scaleMultiplier(),
      appliedMultiplier = null,
      appliedResultingFontScale = null,
    )
    assertEquals(1.24f, rootLarge, 0.0001f)

    // Nested CoShareTheme(accentHex = ...) inherits 1.24f and must NOT multiply again to 1.5376f
    val nestedLarge = resolveTargetFontScale(
      baseFontScale = rootLarge,
      targetMultiplier = FontSizeScale.LARGE.scaleMultiplier(),
      appliedMultiplier = FontSizeScale.LARGE.scaleMultiplier(),
      appliedResultingFontScale = rootLarge,
    )
    assertEquals(1.24f, nestedLarge, 0.0001f)

    // Separate Dialog/ModalBottomSheet window resets baseFontScale to 1.0f and must re-apply 1.24f
    val sheetLarge = resolveTargetFontScale(
      baseFontScale = 1.0f,
      targetMultiplier = FontSizeScale.LARGE.scaleMultiplier(),
      appliedMultiplier = FontSizeScale.LARGE.scaleMultiplier(),
      appliedResultingFontScale = rootLarge,
    )
    assertEquals(1.24f, sheetLarge, 0.0001f)
  }
}
