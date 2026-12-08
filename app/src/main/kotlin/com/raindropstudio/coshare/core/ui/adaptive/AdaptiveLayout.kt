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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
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
  val sizeModifier = if (fillHeight) Modifier.fillMaxSize().clipToBounds() else Modifier.fillMaxWidth()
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
 * or stacked vertically on ultra-compact screens / larger font scales so
 * button labels never wrap awkwardly or truncate.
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
  val effectiveThreshold = when {
    fontScale >= 1.20f -> maxOf(stackThreshold, 360.dp)
    fontScale >= 1.10f -> maxOf(stackThreshold, 332.dp)
    else -> stackThreshold
  }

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

/**
 * Places [leading] at the start and [trailing] at the end on a single row when both fit with
 * at least [horizontalSpacing] between them; otherwise cleanly wraps [trailing] onto a second
 * line at full width so neither item suffers letter-by-letter vertical squeezing or mid-word breaks.
 */
@Composable
fun CoShareAdaptiveSpaceBetween(
  modifier: Modifier = Modifier,
  horizontalSpacing: Dp = 8.dp,
  verticalSpacing: Dp = 6.dp,
  verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
  alignTrailingToEndWhenWrapped: Boolean = false,
  leading: @Composable () -> Unit,
  trailing: @Composable () -> Unit,
) {
  Layout(
    modifier = modifier.fillMaxWidth(),
    content = {
      Box { leading() }
      Box { trailing() }
    },
  ) { measurables, constraints ->
    val maxW = constraints.maxWidth
    val hGap = horizontalSpacing.roundToPx()
    val vGap = verticalSpacing.roundToPx()
    val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
    val leadPlaceable = measurables[0].measure(looseConstraints)
    val trailPlaceable = measurables[1].measure(looseConstraints)

    val fitsSideBySide = maxW == Int.MAX_VALUE ||
      (leadPlaceable.width + hGap + trailPlaceable.width <= maxW)

    if (fitsSideBySide) {
      val layoutW = if (maxW == Int.MAX_VALUE) {
        leadPlaceable.width + hGap + trailPlaceable.width
      } else {
        maxW
      }
      val layoutH = maxOf(leadPlaceable.height, trailPlaceable.height)
      layout(layoutW, layoutH) {
        val leadY = verticalAlignment.align(leadPlaceable.height, layoutH)
        val trailY = verticalAlignment.align(trailPlaceable.height, layoutH)
        leadPlaceable.placeRelative(0, leadY)
        trailPlaceable.placeRelative(layoutW - trailPlaceable.width, trailY)
      }
    } else {
      val layoutW = maxW
      val layoutH = leadPlaceable.height + vGap + trailPlaceable.height
      layout(layoutW, layoutH) {
        leadPlaceable.placeRelative(0, 0)
        val trailX = if (alignTrailingToEndWhenWrapped) {
          (layoutW - trailPlaceable.width).coerceAtLeast(0)
        } else {
          0
        }
        trailPlaceable.placeRelative(trailX, leadPlaceable.height + vGap)
      }
    }
  }
}

/**
 * Responsive metric grid that calculates the number of columns from available width and current
 * density `fontScale`, preventing tight column truncation on larger font settings.
 */
@Composable
fun CoShareAdaptiveMetricGrid(
  itemCount: Int,
  modifier: Modifier = Modifier,
  maxColumns: Int = 3,
  minColumnWidth: Dp = 104.dp,
  horizontalSpacing: Dp = 12.dp,
  verticalSpacing: Dp = 10.dp,
  itemContent: @Composable (index: Int, columns: Int) -> Unit,
) {
  val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
  val scaledMinColWidth = minColumnWidth * fontScale

  BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
    val columns = ((maxWidth + horizontalSpacing) / (scaledMinColWidth + horizontalSpacing))
      .toInt()
      .coerceIn(1, maxColumns)
    val rows = (itemCount + columns - 1) / columns
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(verticalSpacing),
    ) {
      for (rowIndex in 0 until rows) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        ) {
          for (colIndex in 0 until columns) {
            val index = rowIndex * columns + colIndex
            Box(modifier = Modifier.weight(1f)) {
              if (index < itemCount) {
                itemContent(index, columns)
              }
            }
          }
        }
      }
    }
  }
}
