package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun CoShareCard(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(20.dp),
  onClick: (() -> Unit)? = null,
  containerColor: Color? = null,
  elevation: Dp = if (CoShareTheme.colors.isDark) 6.dp else 2.dp,
  border: BorderStroke? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = CoShareTheme.colors
  val resolvedColor = containerColor ?: colors.card
  val resolvedBorder = border ?: BorderStroke(1.dp, colors.cardBorder)
  if (onClick != null) {
    Surface(
      onClick = onClick,
      modifier = modifier,
      shape = shape,
      color = resolvedColor,
      contentColor = colors.textPrimary,
      border = resolvedBorder,
      shadowElevation = elevation,
    ) {
      Column(content = content)
    }
  } else {
    Surface(
      modifier = modifier,
      shape = shape,
      color = resolvedColor,
      contentColor = colors.textPrimary,
      border = resolvedBorder,
      shadowElevation = elevation,
    ) {
      Column(content = content)
    }
  }
}

@Composable
fun CoShareDivider(modifier: Modifier = Modifier) {
  HorizontalDivider(
    modifier = modifier,
    thickness = 1.dp,
    color = CoShareTheme.colors.divider,
  )
}

@PreviewLightDark
@Composable
private fun CoShareCardPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      CoShareCard(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
      ) {
        Text(
          text = "Bogra Agro Batch 01",
          modifier = Modifier.padding(16.dp),
        )
        CoShareDivider()
        Text(
          text = "4 active partners",
          color = CoShareTheme.colors.textMuted,
          modifier = Modifier.padding(16.dp),
        )
      }
    }
  }
}
