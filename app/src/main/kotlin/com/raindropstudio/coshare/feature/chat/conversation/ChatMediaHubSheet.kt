package com.raindropstudio.coshare.feature.chat.conversation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.theme.CoShareTextStyles
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import java.io.File

internal val QUICK_REACTION_EMOJIS = listOf("👍", "❤️", "😂", "😮", "🙏", "✅", "🎉", "🔥")

@Composable
internal fun ChatFileTypeTile(
  fileName: String,
  isOnGradient: Boolean,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val extLabel = remember(fileName) {
    fileName.substringAfterLast('.', "").trim().uppercase().take(4).ifBlank { "FILE" }
  }
  val containerColor = if (isOnGradient) Color.White.copy(alpha = 0.2f) else colors.project.primarySoft
  val contentTint = if (isOnGradient) Color.White else colors.project.primaryText

  Box(
    modifier = modifier
      .size(36.dp)
      .clip(RoundedCornerShape(10.dp))
      .background(containerColor),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_file_doc),
        contentDescription = null,
        tint = contentTint,
        modifier = Modifier.size(15.dp),
      )
      Text(
        text = extLabel,
        style = CoShareTextStyles.microBadge,
        color = contentTint,
        maxLines = 1,
      )
    }
  }
}

private val SEARCH_TRY_SAMPLES = listOf("pdf", "schedule", "photo", "link", "round")

@Composable
internal fun ChatSearchBar(
  query: String,
  matchCount: Int,
  activeIndex: Int,
  searchMatches: List<ChatSearchMatchUi> = emptyList(),
  isDropdownOpen: Boolean = false,
  onQueryChange: (String) -> Unit,
  onSelectMatch: (Int) -> Unit = {},
  onJumpCurrentMatch: () -> Unit = {},
  onPrev: () -> Unit,
  onNext: () -> Unit,
  onClose: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    color = colors.header,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.surfaceSoft,
            border = BorderStroke(1.dp, colors.surfaceBorder),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(15.dp),
              )
              Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
              ) {
                if (query.isEmpty()) {
                  Text(
                    text = stringResource(R.string.chat_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                BasicTextField(
                  value = query,
                  onValueChange = onQueryChange,
                  singleLine = true,
                  textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                  cursorBrush = SolidColor(colors.project.primary),
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                  keyboardActions = KeyboardActions(onSearch = { onJumpCurrentMatch() }),
                  modifier = Modifier.fillMaxWidth(),
                )
              }
              if (query.isNotEmpty()) {
                Box(
                  modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { onQueryChange("") },
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    painter = painterResource(R.drawable.ic_close_small),
                    contentDescription = stringResource(R.string.chat_search_clear_cd),
                    tint = colors.textMuted,
                    modifier = Modifier.size(14.dp),
                  )
                }
              }
            }
          }

          if (query.isNotBlank()) {
            Text(
              text = if (matchCount > 0) "${activeIndex + 1}/$matchCount" else "0/0",
              style = MaterialTheme.typography.labelMedium.tabular(),
              color = colors.textMuted,
            )
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(enabled = matchCount > 0, role = Role.Button, onClick = onPrev),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_chevron_up),
                contentDescription = "Previous match",
                tint = if (matchCount > 0) colors.textPrimary else colors.textSubtle,
                modifier = Modifier.size(15.dp),
              )
            }
            Box(
              modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .clickable(enabled = matchCount > 0, role = Role.Button, onClick = onNext),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = "Next match",
                tint = if (matchCount > 0) colors.textPrimary else colors.textSubtle,
                modifier = Modifier.size(15.dp),
              )
            }
          }

          Box(
            modifier = Modifier
              .size(30.dp)
              .clip(CircleShape)
              .clickable(role = Role.Button, onClick = onClose),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_close_small),
              contentDescription = "Close search",
              tint = colors.textMuted,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        if (query.isBlank()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = stringResource(R.string.chat_search_try_label),
              style = MaterialTheme.typography.labelSmall,
              color = colors.textSubtle,
            )
            SEARCH_TRY_SAMPLES.forEach { sample ->
              Surface(
                shape = CircleShape,
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.surfaceBorder),
                modifier = Modifier
                  .clip(CircleShape)
                  .clickable(role = Role.Button) { onQueryChange(sample) },
              ) {
                Text(
                  text = sample,
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.textMuted,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
              }
            }
          }
        } else if (isDropdownOpen && searchMatches.isNotEmpty()) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.surfaceBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            LazyColumn(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 180.dp),
            ) {
              itemsIndexed(
                items = searchMatches,
                key = { idx, match -> "${match.messageId}:$idx" },
              ) { index, match ->
                if (index > 0) {
                  CoShareDivider()
                }
                SearchDropdownMatchRow(
                  match = match,
                  onClick = { onSelectMatch(index) },
                )
              }
            }
          }
        }
      }
      CoShareDivider()
    }
  }
}

@Composable
private fun SearchDropdownMatchRow(
  match: ChatSearchMatchUi,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val (iconRes, kindLabel) = when (match.kind) {
    ChatSearchMatchKind.DOC -> R.drawable.ic_file_doc to stringResource(R.string.chat_search_kind_doc)
    ChatSearchMatchKind.IMAGE -> R.drawable.ic_gallery to stringResource(R.string.chat_search_kind_image)
    ChatSearchMatchKind.LINK -> R.drawable.ic_link to stringResource(R.string.chat_search_kind_link)
    ChatSearchMatchKind.TEXT -> R.drawable.ic_search to stringResource(R.string.chat_search_kind_text)
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier
        .size(28.dp)
        .clip(RoundedCornerShape(8.dp))
        .background(colors.project.primarySoft),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        painter = painterResource(iconRes),
        contentDescription = null,
        tint = colors.project.primaryText,
        modifier = Modifier.size(14.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = match.title,
        style = MaterialTheme.typography.labelMedium,
        color = colors.textPrimary,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "$kindLabel · ${match.senderShortName} · ${match.timeLabel}",
        style = MaterialTheme.typography.labelSmall,
        color = colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    ChatJumpPill(
      label = stringResource(R.string.chat_search_jump_pill),
      onClick = onClick,
    )
  }
}

@Composable
private fun ChatJumpPill(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = colors.project.primarySoft,
    border = BorderStroke(1.dp, colors.project.primaryBorder),
    modifier = modifier
      .clip(RoundedCornerShape(10.dp))
      .clickable(role = Role.Button, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        painter = painterResource(R.drawable.ic_jump_chat),
        contentDescription = null,
        tint = colors.project.primaryText,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.project.primaryText,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
internal fun PinnedMessageBanner(
  pinnedMessages: List<PinnedMessageBannerUi>,
  onJumpToMessage: (String) -> Unit,
  onUnpin: (String) -> Unit,
) {
  if (pinnedMessages.isEmpty()) return
  val colors = CoShareTheme.colors
  var activeIdx by remember(pinnedMessages.size) { mutableIntStateOf(0) }
  val safeIdx = activeIdx.coerceIn(0, pinnedMessages.lastIndex)
  val current = pinnedMessages[safeIdx]

  Surface(
    color = colors.card,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clickable(role = Role.Button) {
            onJumpToMessage(current.messageId)
            if (pinnedMessages.size > 1) {
              activeIdx = (safeIdx + 1) % pinnedMessages.size
            }
          }
          .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .width(3.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(colors.project.primary),
        )
        Icon(
          painter = painterResource(R.drawable.ic_pin_filled),
          contentDescription = null,
          tint = colors.project.primaryText,
          modifier = Modifier.size(14.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "Pinned · ${current.senderName}",
              style = MaterialTheme.typography.labelSmall,
              color = colors.project.primaryText,
              fontWeight = FontWeight.SemiBold,
            )
            if (pinnedMessages.size > 1) {
              Text(
                text = "${safeIdx + 1}/${pinnedMessages.size}",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = colors.textSubtle,
              )
            }
          }
          Text(
            text = current.snippet,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button) { onUnpin(current.messageId) },
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_close_small),
            contentDescription = "Unpin message",
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp),
          )
        }
      }
      CoShareDivider()
    }
  }
}

@Composable
internal fun TypingIndicatorRow(
  typingUserNames: List<String>,
) {
  if (typingUserNames.isEmpty()) return
  val colors = CoShareTheme.colors
  val label = when (typingUserNames.size) {
    1 -> "${typingUserNames[0]} is typing…"
    2 -> "${typingUserNames[0]} and ${typingUserNames[1]} are typing…"
    else -> "${typingUserNames[0]} and ${typingUserNames.size - 1} others are typing…"
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.canvas)
      .padding(horizontal = 16.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = "•••",
      style = MaterialTheme.typography.labelMedium,
      color = colors.project.primaryText,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = colors.textMuted,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MessageActionsSheet(
  message: ChatTimelineItem.MessageItem,
  onReact: (String) -> Unit,
  onReply: () -> Unit,
  onToggleBookmark: () -> Unit,
  onTogglePin: () -> Unit,
  onCopy: () -> Unit,
  onShowReceipts: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
  ) {
    MessageActionsSheetContent(
      message = message,
      onReact = onReact,
      onReply = onReply,
      onToggleBookmark = onToggleBookmark,
      onTogglePin = onTogglePin,
      onCopy = onCopy,
      onShowReceipts = onShowReceipts,
      onDismiss = onDismiss,
    )
  }
}

@Composable
internal fun MessageActionsSheetContent(
  message: ChatTimelineItem.MessageItem,
  onReact: (String) -> Unit,
  onReply: () -> Unit,
  onToggleBookmark: () -> Unit,
  onTogglePin: () -> Unit,
  onCopy: () -> Unit,
  onShowReceipts: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      QUICK_REACTION_EMOJIS.forEach { emoji ->
        val reacted = message.reactions.any { it.emoji == emoji && it.reactedByMe }
        Surface(
          onClick = {
            onReact(emoji)
            onDismiss()
          },
          shape = CircleShape,
          color = if (reacted) colors.project.primarySoft else colors.surfaceSoft,
          border = if (reacted) BorderStroke(1.dp, colors.project.primaryBorder) else null,
          modifier = Modifier.size(38.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Text(text = emoji, style = MaterialTheme.typography.titleMedium)
          }
        }
      }
    }

    CoShareDivider()

    MessageActionRow(
      iconRes = R.drawable.ic_reply,
      title = stringResource(R.string.chat_action_reply_title),
      subtitle = stringResource(R.string.chat_action_reply_sub),
      onClick = { onReply(); onDismiss() },
    )
    MessageActionRow(
      iconRes = if (message.isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
      title = stringResource(
        if (message.isBookmarked) R.string.chat_action_bookmark_remove_title else R.string.chat_action_bookmark_add_title,
      ),
      subtitle = stringResource(R.string.chat_action_bookmark_sub),
      iconTint = if (message.isBookmarked) colors.warning else colors.textMuted,
      iconBg = if (message.isBookmarked) colors.warningSoft else colors.surfaceSoft,
      iconBorder = if (message.isBookmarked) colors.warning.copy(alpha = 0.35f) else colors.surfaceBorder,
      onClick = { onToggleBookmark(); onDismiss() },
    )
    MessageActionRow(
      iconRes = if (message.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin,
      title = stringResource(
        if (message.isPinned) R.string.chat_action_pin_remove_title else R.string.chat_action_pin_add_title,
      ),
      subtitle = stringResource(R.string.chat_action_pin_sub),
      iconTint = if (message.isPinned) colors.project.primaryText else colors.textMuted,
      iconBg = if (message.isPinned) colors.project.primarySoft else colors.surfaceSoft,
      iconBorder = if (message.isPinned) colors.project.primaryBorder else colors.surfaceBorder,
      onClick = { onTogglePin(); onDismiss() },
    )
    if (message.content.isNotBlank()) {
      MessageActionRow(
        iconRes = R.drawable.ic_copy,
        title = stringResource(R.string.chat_action_copy_title),
        subtitle = stringResource(R.string.chat_action_copy_sub),
        onClick = { onCopy(); onDismiss() },
      )
    }
    if (onShowReceipts != null) {
      MessageActionRow(
        iconRes = R.drawable.ic_receipts_check,
        title = stringResource(R.string.chat_action_info_title),
        subtitle = stringResource(R.string.chat_action_info_sub),
        onClick = { onShowReceipts(); onDismiss() },
      )
    }

    Spacer(modifier = Modifier.height(6.dp))
  }
}

@Composable
private fun MessageActionRow(
  @DrawableRes iconRes: Int,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  iconTint: Color = CoShareTheme.colors.textMuted,
  iconBg: Color = CoShareTheme.colors.surfaceSoft,
  iconBorder: Color = CoShareTheme.colors.surfaceBorder,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(10.dp),
      color = iconBg,
      border = BorderStroke(1.dp, iconBorder),
      modifier = Modifier.size(36.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          painter = painterResource(iconRes),
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(18.dp),
        )
      }
    }
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textPrimary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatMediaHubSheet(
  uiState: ProjectChatUiState,
  onSelectTab: (ChatMediaHubTab) -> Unit,
  onPhotoClick: (source: String, messageId: String, title: String, subtitle: String) -> Unit,
  onFileClick: (ChatFileAttachmentUi) -> Unit,
  onLinkClick: (String) -> Unit,
  onJumpToMessage: (String) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
  ) {
    ChatMediaHubSheetContent(
      uiState = uiState,
      onSelectTab = onSelectTab,
      onPhotoClick = onPhotoClick,
      onFileClick = onFileClick,
      onLinkClick = onLinkClick,
      onJumpToMessage = onJumpToMessage,
      onToggleBookmark = onToggleBookmark,
      onDismiss = onDismiss,
    )
  }
}

@Composable
internal fun ChatMediaHubSheetContent(
  uiState: ProjectChatUiState,
  onSelectTab: (ChatMediaHubTab) -> Unit,
  onPhotoClick: (source: String, messageId: String, title: String, subtitle: String) -> Unit,
  onFileClick: (ChatFileAttachmentUi) -> Unit,
  onLinkClick: (String) -> Unit,
  onJumpToMessage: (String) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val context = LocalContext.current

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 380.dp, max = 600.dp)
      .navigationBarsPadding(),
  ) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
      Text(
        text = "Media, Docs, Links & Starred",
        style = MaterialTheme.typography.titleMedium,
        color = colors.textPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Open directly or jump to message in chat",
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSubtle,
      )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      HubTabPill(
        label = "Media (${uiState.mediaHubPhotos.size})",
        selected = uiState.mediaHubTab == ChatMediaHubTab.MEDIA,
        onClick = { onSelectTab(ChatMediaHubTab.MEDIA) },
        modifier = Modifier.weight(1f),
      )
      HubTabPill(
        label = "Docs (${uiState.mediaHubDocs.size})",
        selected = uiState.mediaHubTab == ChatMediaHubTab.DOCS,
        onClick = { onSelectTab(ChatMediaHubTab.DOCS) },
        modifier = Modifier.weight(1f),
      )
      HubTabPill(
        label = "Links (${uiState.mediaHubLinks.size})",
        selected = uiState.mediaHubTab == ChatMediaHubTab.LINKS,
        onClick = { onSelectTab(ChatMediaHubTab.LINKS) },
        modifier = Modifier.weight(1f),
      )
      HubTabPill(
        label = "Starred (${uiState.mediaHubStarred.size})",
        selected = uiState.mediaHubTab == ChatMediaHubTab.STARRED,
        onClick = { onSelectTab(ChatMediaHubTab.STARRED) },
        modifier = Modifier.weight(1f),
      )
    }

    Spacer(modifier = Modifier.height(10.dp))
    CoShareDivider()

    when (uiState.mediaHubTab) {
      ChatMediaHubTab.MEDIA -> {
        if (uiState.mediaHubPhotos.isEmpty()) {
          HubEmptyState("No photos shared in this chat yet.")
        } else {
          LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(uiState.mediaHubPhotos, key = { it.itemKey }) { item ->
              val model: Any? = item.localPhotoPath?.let(::File)
                ?: item.photoKey?.let { uiState.photoUrls[it] }
              val title = item.contentSnippet.takeIf { it.isNotBlank() }?.replace('\n', ' ')?.trim() ?: "Photo"
              val subtitle = "${item.senderName} · ${item.timeLabel}"
              Box(
                modifier = Modifier
                  .aspectRatio(1f)
                  .clip(RoundedCornerShape(10.dp))
                  .background(colors.surfaceSoft)
                  .clickable(enabled = model != null, role = Role.Button) {
                    val path = (model as? File)?.absolutePath ?: model as? String
                    if (path != null) onPhotoClick(path, item.messageId, title, subtitle)
                  },
              ) {
                if (model != null) {
                  AsyncImage(
                    model = ImageRequest.Builder(context).data(model).build(),
                    contentDescription = "Shared photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                Row(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .clickable(role = Role.Button) {
                      onJumpToMessage(item.messageId)
                      onDismiss()
                    }
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                  Icon(
                    painter = painterResource(R.drawable.ic_jump_chat),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(11.dp),
                  )
                  Text(
                    text = stringResource(R.string.chat_jump_in_chat),
                    style = CoShareTextStyles.microBadge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
            }
          }
        }
      }

      ChatMediaHubTab.DOCS -> {
        if (uiState.mediaHubDocs.isEmpty()) {
          HubEmptyState("No documents shared yet. Attach a PDF, spreadsheet, or doc from the composer.")
        } else {
          LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(uiState.mediaHubDocs, key = { it.itemKey }) { item ->
              val att = item.fileAttachment ?: return@items
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.surfaceBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Row(
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(8.dp))
                      .clickable(role = Role.Button) { onFileClick(att) }
                      .padding(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    ChatFileTypeTile(fileName = att.name, isOnGradient = false)
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = att.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        text = listOfNotNull(
                          att.sizeLabel.takeIf { it.isNotBlank() },
                          item.senderName,
                          item.timeLabel,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                  }
                  ChatJumpPill(
                    label = stringResource(R.string.chat_jump_in_chat),
                    onClick = {
                      onJumpToMessage(item.messageId)
                      onDismiss()
                    },
                  )
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(10.dp))
                      .background(colors.project.buttonGradient)
                      .clickable(role = Role.Button) { onFileClick(att) }
                      .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Open",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }
            }
          }
        }
      }

      ChatMediaHubTab.LINKS -> {
        if (uiState.mediaHubLinks.isEmpty()) {
          HubEmptyState("No links shared in this chat yet.")
        } else {
          LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(uiState.mediaHubLinks, key = { "${it.itemKey}:${it.linkUrl}" }) { item ->
              val url = item.linkUrl ?: return@items
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.surfaceBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(8.dp))
                      .clickable(role = Role.Button) { onLinkClick(url) },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        painter = painterResource(R.drawable.ic_link),
                        contentDescription = null,
                        tint = colors.project.primaryText,
                        modifier = Modifier.size(14.dp),
                      )
                      Text(
                        text = item.linkHost ?: url,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.project.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                    }
                    Text(
                      text = url,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textPrimary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "${item.senderName} · ${item.timeLabel}",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.textMuted,
                    )
                  }
                  CoShareDivider()
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    ChatJumpPill(
                      label = stringResource(R.string.chat_jump_show_in_chat),
                      onClick = {
                        onJumpToMessage(item.messageId)
                        onDismiss()
                      },
                    )
                    Row(
                      modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.project.buttonGradient)
                        .clickable(role = Role.Button) { onLinkClick(url) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Text(
                        text = "Open",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Icon(
                        painter = painterResource(R.drawable.ic_open_external),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }

      ChatMediaHubTab.STARRED -> {
        if (uiState.mediaHubStarred.isEmpty()) {
          HubEmptyState("No bookmarked messages yet. Long-press any message to bookmark it.")
        } else {
          LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize(),
          ) {
            items(uiState.mediaHubStarred, key = { it.itemKey }) { item ->
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceSoft,
                border = BorderStroke(1.dp, colors.surfaceBorder),
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .clickable(role = Role.Button) {
                    onJumpToMessage(item.messageId)
                    onDismiss()
                  },
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                      Icon(
                        painter = painterResource(R.drawable.ic_bookmark_filled),
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(12.dp),
                      )
                      Text(
                        text = "${item.senderName} · ${item.timeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.warning,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    Text(
                      text = item.contentSnippet,
                      style = MaterialTheme.typography.bodyMedium,
                      color = colors.textPrimary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  ChatJumpPill(
                    label = stringResource(R.string.chat_jump_in_chat),
                    onClick = {
                      onJumpToMessage(item.messageId)
                      onDismiss()
                    },
                  )
                  Box(
                    modifier = Modifier
                      .size(28.dp)
                      .clip(RoundedCornerShape(8.dp))
                      .clickable(role = Role.Button) { onToggleBookmark(item.messageId) },
                    contentAlignment = Alignment.Center,
                  ) {
                    Icon(
                      painter = painterResource(R.drawable.ic_close_small),
                      contentDescription = "Remove bookmark",
                      tint = colors.textMuted,
                      modifier = Modifier.size(15.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HubTabPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(10.dp),
    color = if (selected) colors.project.primary else colors.surfaceSoft,
    modifier = modifier,
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (selected) Color.White else colors.textMuted,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun HubEmptyState(message: String) {
  val colors = CoShareTheme.colors
  Box(
    modifier = Modifier
      .fillMaxSize()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textMuted,
    )
  }
}

@PreviewLightDark
@Composable
private fun MessageActionsSheetPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.card) {
      MessageActionsSheetContent(
        message = ChatTimelineItem.MessageItem(
          stableKey = "m1",
          id = "m1",
          senderName = "Tanvir Rahman",
          senderShortName = "Tanvir",
          senderAvatarUrl = null,
          isOrganizerSender = true,
          isMine = true,
          content = "Uploaded fertilizer invoice PDF & slip photo.",
          timeLabel = "10:18 AM",
          deliveryStatus = ChatDeliveryStatus.SEEN,
          seenByNames = "Rahim, Karim",
          referencedEntry = null,
          isBookmarked = true,
          isPinned = true,
          reactions = listOf(ChatReactionUi("👍", 2, true)),
        ),
        onReact = {},
        onReply = {},
        onToggleBookmark = {},
        onTogglePin = {},
        onCopy = {},
        onShowReceipts = {},
        onDismiss = {},
      )
    }
  }
}

@PreviewLightDark
@Composable
private fun ChatMediaHubDocsPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    Surface(color = CoShareTheme.colors.card) {
      ChatMediaHubSheetContent(
        uiState = ProjectChatUiState(
          projectId = "p1",
          mediaHubTab = ChatMediaHubTab.DOCS,
          mediaHubDocs = listOf(
            ChatMediaHubItemUi(
              messageId = "m1",
              senderName = "Rahim",
              timeLabel = "Yesterday",
              fileAttachment = ChatFileAttachmentUi(
                key = "f1",
                name = "Fertilizer_Invoice_Dec.pdf",
                mime = "application/pdf",
                sizeLabel = "412 KB",
              ),
            ),
            ChatMediaHubItemUi(
              messageId = "m0",
              senderName = "Tanvir",
              timeLabel = "2 Dec",
              fileAttachment = ChatFileAttachmentUi(
                key = "f2",
                name = "Batch01_Feed_Schedule.xlsx",
                mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                sizeLabel = "128 KB",
              ),
            ),
          ),
        ),
        onSelectTab = {},
        onPhotoClick = { _, _, _, _ -> },
        onFileClick = {},
        onLinkClick = {},
        onJumpToMessage = {},
        onToggleBookmark = {},
        onDismiss = {},
      )
    }
  }
}
