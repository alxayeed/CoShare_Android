package com.raindropstudio.coshare.feature.chat.inbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular

@Composable
fun ChatInboxScreen(
  uiState: ChatInboxUiState,
  onAction: (ChatInboxAction) -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val subtitle = when {
    uiState.totalUnreadCount > 0 -> stringResource(
      R.string.chat_inbox_subtitle_unread,
      uiState.totalUnreadCount,
      uiState.items.size,
    )
    uiState.items.isNotEmpty() -> pluralStringResource(
      R.plurals.chat_inbox_subtitle_chats,
      uiState.items.size,
      uiState.items.size,
    )
    else -> null
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(colors.canvas),
  ) {
    CoShareTopAppBar(
      title = stringResource(R.string.chat_inbox_title),
      subtitle = subtitle,
      onBackClick = onBackClick,
    )

    if (uiState.items.isNotEmpty()) {
      InboxFilterStrip(
        activeFilter = uiState.activeFilter,
        onSelectFilter = { onAction(ChatInboxAction.SelectFilter(it)) },
      )
    }

    PullToRefreshBox(
      isRefreshing = uiState.isRefreshing,
      onRefresh = { onAction(ChatInboxAction.Refresh) },
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      CoShareAdaptiveContainer(
        maxContentWidth = 880.dp,
        modifier = Modifier.fillMaxSize(),
      ) {
        when {
          uiState.isLoading && uiState.items.isEmpty() -> ChatInboxSkeleton()
          uiState.items.isEmpty() -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              EmptyStateView(
                title = stringResource(R.string.chat_inbox_empty_title),
                message = stringResource(R.string.chat_inbox_empty_desc),
                illustration = CoShareIllustrationKind.INBOX_NONE,
              )
            }
          }
          uiState.visibleItems.isEmpty() -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
              contentAlignment = Alignment.Center,
            ) {
              EmptyStateView(
                title = stringResource(R.string.chat_inbox_filtered_empty_title),
                message = stringResource(R.string.chat_inbox_filtered_empty_desc),
                illustration = CoShareIllustrationKind.INBOX_CAUGHT_UP,
              )
            }
          }
          else -> {
            LazyColumn(
              modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
              contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
              verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
              items(
                items = uiState.visibleItems,
                key = { it.projectId },
              ) { row ->
                ChatInboxRowCard(
                  row = row,
                  coverPhotoUrl = uiState.coverUrls[row.projectId],
                  onClick = { onAction(ChatInboxAction.OpenProjectChat(row.projectId)) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun InboxFilterStrip(
  activeFilter: ChatInboxFilter,
  onSelectFilter: (ChatInboxFilter) -> Unit,
) {
  val colors = CoShareTheme.colors
  LazyRow(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.canvas),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    items(ChatInboxFilter.entries) { filter ->
      val selected = filter == activeFilter
      val label = when (filter) {
        ChatInboxFilter.ALL -> stringResource(R.string.chat_inbox_filter_all)
        ChatInboxFilter.UNREAD -> stringResource(R.string.chat_inbox_filter_unread)
        ChatInboxFilter.MENTIONS -> stringResource(R.string.chat_inbox_filter_mentions)
      }
      Surface(
        shape = CircleShape,
        color = if (selected) colors.project.primarySoft else colors.card,
        border = BorderStroke(
          width = 1.dp,
          color = if (selected) colors.project.primaryBorder else colors.surfaceBorder,
        ),
        modifier = Modifier
          .clip(CircleShape)
          .clickable(role = Role.Tab) { onSelectFilter(filter) },
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
          fontWeight = FontWeight.SemiBold,
          color = if (selected) colors.project.primaryText else colors.textPrimary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }
  }
}

@Composable
private fun ChatInboxRowCard(
  row: ChatInboxRowUi,
  coverPhotoUrl: String?,
  onClick: () -> Unit,
) {
  CoShareTheme(accentHex = row.colorHex) {
    val colors = CoShareTheme.colors
    val hasUnread = row.unreadCount > 0
    val hasMention = row.unreadMentionCount > 0

    CoShareCard(
      modifier = Modifier.fillMaxWidth(),
      border = if (hasMention) BorderStroke(1.5.dp, colors.project.primaryBorder) else null,
      onClick = onClick,
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.project.buttonGradient),
          contentAlignment = Alignment.Center,
        ) {
          if (!coverPhotoUrl.isNullOrBlank()) {
            AsyncImage(
              model = coverPhotoUrl,
              contentDescription = row.projectName,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize(),
            )
          } else {
            val monogram = row.projectName
              .trim()
              .split(Regex("\\s+"))
              .filter { it.isNotBlank() }
              .take(2)
              .joinToString("") { it.first().uppercaseChar().toString() }
              .ifBlank { "CS" }
            Text(
              text = monogram,
              fontSize = 14.sp,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
            )
          }
        }

        Spacer(modifier = Modifier.width(11.dp))

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = row.projectName,
              style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
              fontWeight = FontWeight.ExtraBold,
              color = colors.textPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (row.isArchived) {
              Surface(
                shape = RoundedCornerShape(50),
                color = colors.surfaceSoft,
              ) {
                Text(
                  text = stringResource(R.string.home_archived_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.textSubtle,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              text = row.timeLabel.asString(),
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp).tabular(),
              fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal,
              color = if (hasUnread) colors.project.primaryText else colors.textSubtle,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = row.previewText.asString(),
              style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
              fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
              color = if (hasUnread) colors.textPrimary else colors.textMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            if (hasMention) {
              Box(
                modifier = Modifier
                  .height(18.dp)
                  .widthIn(min = 18.dp)
                  .clip(CircleShape)
                  .background(colors.project.primarySoft)
                  .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "@",
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                  fontWeight = FontWeight.ExtraBold,
                  color = colors.project.primaryText,
                )
              }
            }
            if (hasUnread) {
              Box(
                modifier = Modifier
                  .height(18.dp)
                  .defaultMinSize(minWidth = 18.dp)
                  .clip(CircleShape)
                  .background(colors.project.buttonGradient)
                  .padding(horizontal = 5.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (row.unreadCount > 99) "99+" else row.unreadCount.toString(),
                  style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp).tabular(),
                  fontWeight = FontWeight.ExtraBold,
                  color = Color.White,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChatInboxSkeleton() {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(9.dp),
  ) {
    repeat(6) {
      CoShareCard(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ShimmerBox(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(14.dp),
          )
          Spacer(modifier = Modifier.width(11.dp))
          Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(14.dp))
            ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(12.dp))
          }
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun ChatInboxPreview() {
  val sampleRows = listOf(
    ChatInboxRowUi(
      projectId = "p-1",
      projectName = "Bogra Agro Batch 01",
      colorHex = "#0891B2",
      previewText = UiText.DynamicString("Rahim: @Tanvir Rahman Uploaded the fertilizer receipt"),
      timeLabel = UiText.DynamicString("6:42 PM"),
      lastMentionedMe = true,
      unreadCount = 4,
      unreadMentionCount = 1,
    ),
    ChatInboxRowUi(
      projectId = "p-2",
      projectName = "Sylhet Eco Cottage",
      colorHex = "#059669",
      previewText = UiText.DynamicString("You: Settling the timber bill tonight"),
      timeLabel = UiText.DynamicString("Yesterday"),
      unreadCount = 0,
      unreadMentionCount = 0,
    ),
    ChatInboxRowUi(
      projectId = "p-3",
      projectName = "Dhaka Cold Storage",
      colorHex = "#7C3AED",
      isArchived = true,
      previewText = UiText.DynamicString("Karim · Generator fuel (4500)"),
      timeLabel = UiText.DynamicString("8 Dec"),
      isLedgerEvent = true,
      unreadCount = 2,
      unreadMentionCount = 0,
    ),
  )
  CoShareTheme {
    ChatInboxScreen(
      uiState = ChatInboxUiState(
        items = sampleRows,
        visibleItems = sampleRows,
        totalUnreadCount = 6,
        totalUnreadMentionCount = 1,
        isLoading = false,
      ),
      onAction = {},
      onBackClick = {},
    )
  }
}
