package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

data class SegmentItem<T>(
  val key: T,
  val label: String,
)

@Composable
fun <T> CoShareSegmentedControl(
  items: List<SegmentItem<T>>,
  selectedKey: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  useProjectAccent: Boolean = true,
) {
  val colors = CoShareTheme.colors
  val activeTextColor = if (useProjectAccent) colors.project.primaryText else colors.brandPrimary

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = colors.surfaceSoft,
    border = BorderStroke(1.dp, colors.surfaceBorder),
  ) {
    Row(modifier = Modifier.padding(3.dp)) {
      items.forEach { item ->
        val selected = item.key == selectedKey
        val itemShape = RoundedCornerShape(9.dp)
        Surface(
          modifier = Modifier
            .weight(1f)
            .clip(itemShape)
            .clickable(
              role = Role.Tab,
              onClick = { onSelect(item.key) },
            ),
          shape = itemShape,
          color = if (selected) colors.card else androidx.compose.ui.graphics.Color.Transparent,
          shadowElevation = if (selected) 1.dp else 0.dp,
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = item.label,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = if (selected) activeTextColor else colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun CoShareSegmentedControlPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.canvas) {
      CoShareSegmentedControl(
        items = listOf(
          SegmentItem("feed", "Feed"),
          SegmentItem("summary", "Summary"),
          SegmentItem("chat", "Chat"),
        ),
        selectedKey = "summary",
        onSelect = {},
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
      )
    }
  }
}
