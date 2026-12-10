package com.raindropstudio.coshare.feature.tour

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/** The on-screen controls the product tour can point at. */
enum class TourTarget {
  HOME_FAB,
  HOME_PROJECT,
  FEED_FILTERS,
  FEED_TOTALS,
  RECORD_MONEY,
  SUMMARY_CASH,
  SUMMARY_ROUND,
  SUMMARY_WHO,
  CHAT_COMPOSER,
  DETAILS_INVITE,
}

/** Collects where each tagged control ended up on screen while the tour is showing. */
@Stable
class TourRegistry {
  private val bounds = mutableStateMapOf<TourTarget, Rect>()

  fun report(target: TourTarget, rect: Rect) {
    if (bounds[target] != rect) bounds[target] = rect
  }

  fun boundsOf(target: TourTarget): Rect? = bounds[target]

  /** The control the tour is explaining now; it is scrolled into view if it sits off screen. */
  var active by mutableStateOf<TourTarget?>(null)
}

/** Null outside the tour, so tagging a control costs nothing during normal use. */
val LocalTourRegistry = compositionLocalOf<TourRegistry?> { null }

/**
 * Marks a control as something the tour can highlight. The real screens are drawn as usual, so the
 * spotlight is always measured from the actual view and stays exact on every phone and font size.
 */
@Composable
fun Modifier.tourTarget(target: TourTarget): Modifier {
  val registry = LocalTourRegistry.current ?: return this
  val requester = remember { BringIntoViewRequester() }
  LaunchedEffect(registry.active) {
    if (registry.active == target) requester.bringIntoView()
  }
  return this
    .bringIntoViewRequester(requester)
    .onGloballyPositioned { registry.report(target, it.boundsInRoot()) }
}
