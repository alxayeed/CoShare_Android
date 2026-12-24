package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

@Composable
fun CoShareCircleIconButton(
  onClick: () -> Unit,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  iconRes: Int,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    modifier = modifier.size(34.dp),
    shape = CircleShape,
    color = colors.card,
    contentColor = colors.textPrimary,
    border = BorderStroke(1.dp, colors.cardBorder),
    shadowElevation = if (colors.isDark) 4.dp else 1.5.dp,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = contentDescription,
        tint = colors.textPrimary,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}

@Composable
fun CoShareTopAppBar(
  title: String,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  onBackClick: (() -> Unit)? = null,
  backLabel: String? = null,
  showDivider: Boolean = false,
  trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(colors.canvas)
      .statusBarsPadding(),
  ) {
    Layout(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .padding(horizontal = 16.dp, vertical = 8.dp),
      content = {
        Box(contentAlignment = Alignment.CenterStart) {
          if (onBackClick != null) {
            if (backLabel != null) {
              Surface(
                onClick = onBackClick,
                shape = CircleShape,
                color = colors.card,
                border = BorderStroke(1.dp, colors.cardBorder),
              ) {
                Text(
                  text = backLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = colors.textPrimary,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            } else {
              CoShareCircleIconButton(
                onClick = onBackClick,
                contentDescription = stringResource(R.string.common_back),
                iconRes = R.drawable.ic_v2_back,
              )
            }
          } else {
            Spacer(modifier = Modifier.size(34.dp))
          }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
              fontSize = 14.5.sp,
              lineHeight = 19.sp,
              letterSpacing = (-0.02).em,
            ),
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 11.sp,
                lineHeight = 14.sp,
              ),
              fontWeight = FontWeight.Medium,
              color = colors.textMuted,
              textAlign = TextAlign.Center,
              maxLines = 1,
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
    if (showDivider) {
      CoShareDivider()
    }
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
        trailingContent = {
          CoShareCircleIconButton(
            onClick = {},
            contentDescription = "Edit",
            iconRes = R.drawable.ic_v2_edit,
          )
        },
      )
    }
  }
}
