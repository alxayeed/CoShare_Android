package com.raindropstudio.coshare.core.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme

enum class CoShareDockItem {
  OVERVIEW,
  RECEIPTS,
  PEOPLE,
  CHAT,
}

@Composable
fun CoShareBottomDock(
  selectedItem: CoShareDockItem?,
  onSelectItem: (CoShareDockItem) -> Unit,
  onQuickRecordClick: () -> Unit,
  modifier: Modifier = Modifier,
  peopleBadgeCount: Int = 0,
  chatBadgeCount: Int = 0,
  showQuickRecord: Boolean = true,
) {
  val colors = CoShareTheme.colors
  val dockShape = RoundedCornerShape(26.dp)
  val glowColor = colors.project.primary

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .height(62.dp)
        .shadow(
          elevation = if (colors.isDark) 20.dp else 14.dp,
          shape = dockShape,
          ambientColor = Color.Black.copy(alpha = if (colors.isDark) 0.55f else 0.16f),
          spotColor = Color.Black.copy(alpha = if (colors.isDark) 0.65f else 0.20f),
        ),
      shape = dockShape,
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
    ) {
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        DockTabButton(
          label = stringResource(R.string.dashboard_tab_summary),
          iconRes = R.drawable.ic_v2_home,
          selected = selectedItem == CoShareDockItem.OVERVIEW,
          onClick = { onSelectItem(CoShareDockItem.OVERVIEW) },
          modifier = Modifier.weight(1f),
        )
        DockTabButton(
          label = stringResource(R.string.dashboard_tab_feed),
          iconRes = R.drawable.ic_v2_receipt,
          selected = selectedItem == CoShareDockItem.RECEIPTS,
          onClick = { onSelectItem(CoShareDockItem.RECEIPTS) },
          modifier = Modifier.weight(1f),
        )
        // Reserved slot for raised center FAB
        Box(modifier = Modifier.size(width = 62.dp, height = 62.dp))
        DockTabButton(
          label = stringResource(R.string.dashboard_tab_people),
          iconRes = R.drawable.ic_v2_people,
          selected = selectedItem == CoShareDockItem.PEOPLE,
          badgeCount = peopleBadgeCount,
          onClick = { onSelectItem(CoShareDockItem.PEOPLE) },
          modifier = Modifier.weight(1f),
        )
        DockTabButton(
          label = stringResource(R.string.dashboard_tab_chat),
          iconRes = R.drawable.ic_v2_chat,
          selected = selectedItem == CoShareDockItem.CHAT,
          badgeCount = chatBadgeCount,
          onClick = { onSelectItem(CoShareDockItem.CHAT) },
          modifier = Modifier.weight(1f),
        )
      }
    }

    if (showQuickRecord) {
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .offset(y = (-18).dp)
          .size(56.dp)
          .clip(CircleShape)
          .background(colors.canvas)
          .padding(3.dp)
          .shadow(
            elevation = 10.dp,
            shape = CircleShape,
            ambientColor = glowColor.copy(alpha = 0.4f),
            spotColor = glowColor.copy(alpha = 0.45f),
          )
          .clip(CircleShape)
          .background(colors.project.buttonGradient)
          .clickable(
            role = Role.Button,
            onClick = onQuickRecordClick,
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          painter = painterResource(R.drawable.ic_v2_plus),
          contentDescription = stringResource(R.string.dashboard_add_entry_cta),
          tint = Color.White,
          modifier = Modifier.size(22.dp),
        )
      }
    }
  }
}

@Composable
private fun DockTabButton(
  label: String,
  iconRes: Int,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  badgeCount: Int = 0,
) {
  val colors = CoShareTheme.colors
  val tint = if (selected) colors.project.primaryText else colors.textSubtle
  val interactionSource = remember { MutableInteractionSource() }

  Box(
    modifier = modifier
      .height(54.dp)
      .clip(RoundedCornerShape(16.dp))
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        role = Role.Tab,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Box(contentAlignment = Alignment.TopEnd) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = label,
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
        if (badgeCount > 0) {
          Box(
            modifier = Modifier
              .offset(x = 8.dp, y = (-5).dp)
              .background(colors.card, CircleShape)
              .padding(1.5.dp)
              .background(colors.negative, CircleShape)
              .padding(horizontal = 4.dp, vertical = 1.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (badgeCount > 9) "9+" else badgeCount.toString(),
              style = CoShareTextStyles.microBadge.copy(fontSize = 8.5.sp, lineHeight = 10.sp),
              color = Color.White,
              maxLines = 1,
            )
          }
        }
      }
      Text(
        text = label,
        style = CoShareTextStyles.dockLabel.copy(
          fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        ),
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun CoShareBottomDockPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.canvas) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(120.dp),
        contentAlignment = Alignment.BottomCenter,
      ) {
        CoShareBottomDock(
          selectedItem = CoShareDockItem.OVERVIEW,
          onSelectItem = {},
          onQuickRecordClick = {},
          peopleBadgeCount = 1,
          chatBadgeCount = 3,
        )
      }
    }
  }
}
