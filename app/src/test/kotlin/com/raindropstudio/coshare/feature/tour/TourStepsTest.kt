package com.raindropstudio.coshare.feature.tour

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

class TourStepsTest {
  @Test
  fun everyTargetHasExactlyOneStep() {
    val targets = TourSteps.all.map { it.target }
    assertEquals(targets.size, targets.toSet().size)
    assertEquals(TourTarget.entries.toSet(), targets.toSet())
  }

  @Test
  fun stepsFollowScreenOrder() {
    val screens = TourSteps.all.map { it.screen }
    assertEquals(screens.sortedBy { it.ordinal }, screens)
    assertTrue(TourSteps.all.size >= 2)
  }
}
