package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun CoShareTopAppBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBackClick: (() -> Unit)? = null,
  backLabel: String? = null,
  trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(colors.header)
      .statusBarsPadding(),
  ) {
    Layout(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .padding(horizontal = 16.dp, vertical = 10.dp),
      content = {
        Box(contentAlignment = Alignment.CenterStart) {
          if (onBackClick != null) {
            if (backLabel != null) {
              Text(
                text = backLabel,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                maxLines = 1,
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable(role = Role.Button, onClick = onBackClick)
                  .padding(horizontal = 6.dp, vertical = 4.dp),
              )
            } else {
              Box(
                modifier = Modifier
                  .size(34.dp)
                  .clip(CircleShape)
                  .clickable(role = Role.Button, onClick = onBackClick),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_chevron_left),
                  contentDescription = stringResource(R.string.common_back),
                  tint = colors.textMuted,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          } else {
            Spacer(modifier = Modifier.size(34.dp))
          }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelMedium,
              color = colors.textMuted,
              textAlign = TextAlign.Center,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (trailingContent != null) {
            trailingContent()
          } else {
            Spacer(modifier = Modifier.size(34.dp))
          }
        }
      },
    ) { measurables, constraints ->
      val maxW = constraints.maxWidth
      val gap = 8.dp.roundToPx()
      val loose = constraints.copy(minWidth = 0, minHeight = 0)
      val leftPlaceable = measurables[0].measure(loose)
      val rightPlaceable = measurables[2].measure(loose)

      val centerMaxW = (maxW - leftPlaceable.width - rightPlaceable.width - gap * 2).coerceAtLeast(0)
      val centerPlaceable = measurables[1].measure(
        constraints.copy(minWidth = 0, maxWidth = centerMaxW, minHeight = 0),
      )

      val layoutH = maxOf(leftPlaceable.height, centerPlaceable.height, rightPlaceable.height)
      val centeredX = (maxW - centerPlaceable.width) / 2
      val minCenterX = leftPlaceable.width + gap
      val maxCenterX = (maxW - rightPlaceable.width - gap - centerPlaceable.width).coerceAtLeast(minCenterX)
      val centerX = centeredX.coerceIn(minCenterX, maxCenterX)

      layout(maxW, layoutH) {
        leftPlaceable.placeRelative(0, (layoutH - leftPlaceable.height) / 2)
        centerPlaceable.placeRelative(centerX, (layoutH - centerPlaceable.height) / 2)
        rightPlaceable.placeRelative(maxW - rightPlaceable.width, (layoutH - rightPlaceable.height) / 2)
      }
    }
    CoShareDivider()
  }
}

@PreviewLightDark
@Composable
private fun CoShareTopAppBarPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.canvas) {
      CoShareTopAppBar(
        title = "Project Details",
        onBackClick = {},
        backLabel = "Back",
        trailingContent = {
          Text(
            text = "Edit",
            style = MaterialTheme.typography.labelMedium,
            color = CoShareTheme.colors.project.primaryText,
          )
        },
      )
    }
  }
}
