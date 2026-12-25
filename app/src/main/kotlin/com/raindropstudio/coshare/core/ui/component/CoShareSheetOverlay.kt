package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

/**
 * V2 dimmed-backdrop bottom sheet shell used by modal Navigation 3 routes
 * (Quick Record Add/Edit Receipt and Cash Memo Entry Details).
 * Renders at the bottom of the screen over the live dashboard with a drag handle,
 * rounded top corners (28.dp), tap-outside dismissal, and an optional local SnackbarHost
 * so feedback appears above the dialog window instead of behind it.
 */
@Composable
fun CoShareModalRouteSheet(
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
  maxHeightFraction: Float = 0.92f,
  handleModifier: Modifier = Modifier,
  snackbarHostState: SnackbarHostState? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = CoShareTheme.colors
  val dismissInteraction = remember { MutableInteractionSource() }
  val sheetInteraction = remember { MutableInteractionSource() }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(Color.Black.copy(alpha = if (colors.isDark) 0.56f else 0.42f))
      .clickable(
        interactionSource = dismissInteraction,
        indication = null,
        onClick = onDismiss,
      ),
    contentAlignment = Alignment.BottomCenter,
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .imePadding(),
      contentAlignment = Alignment.BottomCenter,
    ) {
      val maxSheetHeight = maxHeight * maxHeightFraction

      Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = colors.canvas,
        contentColor = colors.textPrimary,
        shadowElevation = 24.dp,
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .heightIn(max = maxSheetHeight)
          .clickable(
            interactionSource = sheetInteraction,
            indication = null,
            onClick = {},
          ),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          CoShareSheetDragHandle(
            modifier = Modifier
              .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
              .then(handleModifier),
          )
          content()
        }
      }

      if (snackbarHostState != null) {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        )
      }
    }
  }
}

/**
 * Compact drag handle shared by all CoShare bottom sheets so top spacing stays tight and consistent
 * instead of Material 3's default 48.dp handle container.
 */
@Composable
fun CoShareSheetDragHandle(
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxWidth()
      .padding(top = 10.dp, bottom = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .width(38.dp)
        .height(4.dp)
        .clip(CircleShape)
        .background(CoShareTheme.colors.textSubtle.copy(alpha = 0.35f)),
    )
  }
}
