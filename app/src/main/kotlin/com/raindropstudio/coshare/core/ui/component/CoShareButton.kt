package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun CoSharePrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  isLoading: Boolean = false,
  useProjectAccent: Boolean = false,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  val brush = if (useProjectAccent) colors.project.buttonGradient else colors.brandButtonGradient
  val glowColor = if (useProjectAccent) colors.project.primary else colors.brandPrimary
  val shape = RoundedCornerShape(15.dp)
  val interactive = enabled && !isLoading

  Box(
    modifier = modifier
      .defaultMinSize(minHeight = 46.dp)
      .graphicsLayer {
        alpha = if (interactive) 1f else 0.45f
        shadowElevation = if (interactive) 8.dp.toPx() else 0f
        this.shape = shape
        clip = true
        ambientShadowColor = glowColor.copy(alpha = 0.28f)
        spotShadowColor = glowColor.copy(alpha = 0.34f)
      }
      .background(brush = brush, shape = shape)
      .clickable(
        enabled = interactive,
        role = Role.Button,
        onClick = onClick,
      )
      .padding(horizontal = 16.dp, vertical = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = Color.White,
          )
        } else if (leadingIcon != null) {
          leadingIcon()
        }
        Text(
          text = text,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          textAlign = TextAlign.Center,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun CoShareOutlinedButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val colors = CoShareTheme.colors
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.defaultMinSize(minHeight = 46.dp),
    shape = RoundedCornerShape(15.dp),
    border = BorderStroke(1.dp, colors.surfaceBorder),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = colors.card,
      contentColor = colors.textPrimary,
    ),
    contentPadding = contentPadding,
    content = content,
  )
}

@Composable
fun CoShareSoftButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.defaultMinSize(minHeight = 44.dp),
    shape = RoundedCornerShape(15.dp),
    color = colors.card,
    contentColor = colors.textPrimary,
    border = BorderStroke(1.dp, colors.surfaceBorder),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
      if (leadingIcon != null) leadingIcon()
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun CoShareDangerButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.defaultMinSize(minHeight = 44.dp),
    shape = RoundedCornerShape(15.dp),
    color = colors.negativeSoft,
    contentColor = colors.negative,
    border = BorderStroke(1.dp, colors.negativeBorder),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
      if (leadingIcon != null) leadingIcon()
      Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun CoShareButtonPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.canvas) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CoSharePrimaryButton(
          text = "Save",
          onClick = {},
          useProjectAccent = true,
          modifier = Modifier.weight(1f),
        )
        CoShareSoftButton(
          text = "Edit",
          onClick = {},
          modifier = Modifier.weight(1f),
        )
        CoShareDangerButton(
          text = "Cancel",
          onClick = {},
        )
      }
    }
  }
}
