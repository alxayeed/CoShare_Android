package com.raindropstudio.coshare.core.ui.adaptive

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
  content: @Composable BoxScope.() -> Unit,
) {
  val widthClass = LocalWindowSizeClass.current.widthSizeClass
  val constrainedModifier = if (compactFullWidth && widthClass == WindowWidthSizeClass.Compact) {
    Modifier.fillMaxSize()
  } else {
    Modifier
      .widthIn(max = maxContentWidth)
      .fillMaxSize()
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Box(
      modifier = constrainedModifier,
      content = content,
    )
  }
}
