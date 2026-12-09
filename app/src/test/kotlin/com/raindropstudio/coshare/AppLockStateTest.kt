package com.raindropstudio.coshare

import com.raindropstudio.coshare.core.navigation.HomeKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockStateTest {

  @Test
  fun startsUnlockedWithNothingEvaluated() {
    val state = AppLockState()
    assertFalse(state.isAppLocked)
    assertFalse(state.hasEvaluatedInitialColdLock)
    assertFalse(state.hasAutoPromptedCurrentLock)
    assertNull(state.pendingDeepLink)
  }

  @Test
  fun keepsLockAndPendingLinkUntilTheCallerClearsThem() {
    val state = AppLockState()
    state.hasEvaluatedInitialColdLock = true
    state.isAppLocked = true
    state.pendingDeepLink = listOf(HomeKey)

    // A recreated Activity reads the same instance, so nothing is re-evaluated or lost.
    assertTrue(state.hasEvaluatedInitialColdLock)
    assertTrue(state.isAppLocked)
    assertEquals(listOf(HomeKey), state.pendingDeepLink)
  }
}
