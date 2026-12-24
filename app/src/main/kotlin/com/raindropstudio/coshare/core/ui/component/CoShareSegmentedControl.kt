package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

data class SegmentItem<T>(
  val key: T,
  val label: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> CoShareSegmentedControl(
  items: List<SegmentItem<T>>,
  selectedKey: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
  useProjectAccent: Boolean = false,
) {
  val colors = CoShareTheme.colors
  val activeTextColor = if (useProjectAccent) colors.project.primaryText else colors.textPrimary
  val selectedFill = if (useProjectAccent) colors.project.primarySoft else colors.card
  val selectedBorder = if (useProjectAccent) colors.project.primaryBorder else colors.cardBorder
  val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
  val maxLabelChars = items.maxOfOrNull { it.label.length } ?: 6
  val minPerSegment = (maxLabelChars * 6.5f + 12f).coerceAtLeast(56f).dp * fontScale

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(13.dp),
    color = colors.surfaceSoft,
    border = BorderStroke(1.dp, colors.surfaceBorder),
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .padding(3.dp),
    ) {
      val fitsInSingleRow = items.isEmpty() || (maxWidth / items.size) >= minPerSegment
      if (fitsInSingleRow) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          items.forEach { item ->
            SegmentChip(
              item = item,
              selected = item.key == selectedKey,
              activeTextColor = activeTextColor,
              selectedFill = selectedFill,
              selectedBorder = selectedBorder,
              elevated = !useProjectAccent,
              onClick = { onSelect(item.key) },
              modifier = Modifier.weight(1f),
            )
          }
        }
      } else {
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(3.dp),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          items.forEach { item ->
            SegmentChip(
              item = item,
              selected = item.key == selectedKey,
              activeTextColor = activeTextColor,
              selectedFill = selectedFill,
              selectedBorder = selectedBorder,
              elevated = !useProjectAccent,
              onClick = { onSelect(item.key) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun <T> SegmentChip(
  item: SegmentItem<T>,
  selected: Boolean,
  activeTextColor: Color,
  selectedFill: Color,
  selectedBorder: Color,
  elevated: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val itemShape = RoundedCornerShape(10.dp)
  Surface(
    modifier = modifier
      .clip(itemShape)
      .clickable(
        role = Role.Tab,
        onClick = onClick,
      ),
    shape = itemShape,
    color = if (selected) selectedFill else Color.Transparent,
    border = if (selected) BorderStroke(1.dp, selectedBorder) else null,
    shadowElevation = if (selected && elevated) {
      if (colors.isDark) 3.dp else 1.5.dp
    } else {
      0.dp
    },
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = item.label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        color = if (selected) activeTextColor else colors.textMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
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
          SegmentItem("collections", "Collections"),
          SegmentItem("partners", "Partners"),
          SegmentItem("details", "Details"),
        ),
        selectedKey = "collections",
        onSelect = {},
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
      )
    }
  }
}
