package com.raindropstudio.coshare.core.ui.adaptive

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
val LocalWindowSizeClass = staticCompositionLocalOf<WindowSizeClass> {
  WindowSizeClass.calculateFromSize(DpSize(412.dp, 915.dp))
}

@Composable
fun CoShareAdaptiveContainer(
  modifier: Modifier = Modifier,
  compactFullWidth: Boolean = true,
  maxContentWidth: Dp = 680.dp,
  fillHeight: Boolean = true,
  content: @Composable BoxScope.() -> Unit,
) {
  val widthClass = LocalWindowSizeClass.current.widthSizeClass
  val sizeModifier = if (fillHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
  val constrainedModifier = if (compactFullWidth && widthClass == WindowWidthSizeClass.Compact) {
    sizeModifier
  } else {
    Modifier
      .widthIn(max = maxContentWidth)
      .then(sizeModifier)
  }

  Box(
    modifier = modifier.then(sizeModifier),
    contentAlignment = Alignment.TopCenter,
  ) {
    Box(
      modifier = constrainedModifier,
      content = content,
    )
  }
}

/**
 * Displays two action buttons side-by-side with equalized height on standard phones/tablets,
 * or stacked vertically on ultra-compact screens / very large accessibility font scales so
 * button labels are never truncated.
 */
@Composable
fun CoShareAdaptiveButtonPair(
  modifier: Modifier = Modifier,
  spacing: Dp = 10.dp,
  stackThreshold: Dp = 300.dp,
  primaryFirstWhenStacked: Boolean = true,
  secondaryButton: @Composable (Modifier) -> Unit,
  primaryButton: @Composable (Modifier) -> Unit,
) {
  val fontScale = LocalDensity.current.fontScale
  val effectiveThreshold = if (fontScale >= 1.25f) 340.dp else stackThreshold

  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    if (maxWidth < effectiveThreshold) {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
      ) {
        if (primaryFirstWhenStacked) {
          primaryButton(Modifier.fillMaxWidth())
          secondaryButton(Modifier.fillMaxWidth())
        } else {
          secondaryButton(Modifier.fillMaxWidth())
          primaryButton(Modifier.fillMaxWidth())
        }
      }
    } else {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        CoShareEqualHeightButtons(
          secondaryButton = secondaryButton,
          primaryButton = primaryButton,
        )
      }
    }
  }
}

@Composable
private fun RowScope.CoShareEqualHeightButtons(
  secondaryButton: @Composable (Modifier) -> Unit,
  primaryButton: @Composable (Modifier) -> Unit,
) {
  secondaryButton(Modifier.weight(1f).fillMaxHeight())
  primaryButton(Modifier.weight(1f).fillMaxHeight())
}
