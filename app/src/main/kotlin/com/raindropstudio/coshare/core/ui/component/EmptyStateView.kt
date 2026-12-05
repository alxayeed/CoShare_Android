package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun EmptyStateView(
  title: String,
  message: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  useProjectAccent: Boolean = false,
  icon: (@Composable () -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  CoShareCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      if (icon != null) {
        icon()
        Spacer(modifier = Modifier.height(12.dp))
      }
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = colors.textPrimary,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textMuted,
        textAlign = TextAlign.Center,
      )
      if (!actionLabel.isNullOrBlank() && onAction != null) {
        Spacer(modifier = Modifier.height(16.dp))
        CoSharePrimaryButton(
          text = actionLabel,
          onClick = onAction,
          useProjectAccent = useProjectAccent,
        )
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun EmptyStateViewPreview() {
  CoShareTheme {
    Surface(color = CoShareTheme.colors.canvas) {
      EmptyStateView(
        title = "No entries match this filter",
        message = "Try switching the time period or clearing partner filters.",
        actionLabel = "Reset Filters",
        onAction = {},
        modifier = Modifier.padding(16.dp),
      )
    }
  }
}
