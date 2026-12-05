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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.CenterStart,
      ) {
        if (onBackClick != null) {
          if (backLabel != null) {
            Text(
              text = backLabel,
              style = MaterialTheme.typography.labelMedium,
              color = colors.textMuted,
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

      Column(
        modifier = Modifier.weight(2.2f),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
          Text(
            text = subtitle,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.weight(1f),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (trailingContent != null) {
          trailingContent()
        } else {
          Spacer(modifier = Modifier.size(34.dp))
        }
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
