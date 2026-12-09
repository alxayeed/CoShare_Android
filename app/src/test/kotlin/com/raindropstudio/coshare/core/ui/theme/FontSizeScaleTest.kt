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
}
