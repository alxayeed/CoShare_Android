package com.raindropstudio.coshare.feature.chat.conversation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import java.io.File

internal val QUICK_REACTION_EMOJIS = listOf("👍", "❤️", "😂", "😮", "🙏", "✅", "🎉", "🔥")

@Composable
internal fun ChatSearchBar(
  query: String,
  matchCount: Int,
  activeIndex: Int,
  onQueryChange: (String) -> Unit,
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
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = colors.surfaceSoft,
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            if (query.isEmpty()) {
              Text(
                text = "Search messages or files…",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSubtle,
              )
            }
            BasicTextField(
              value = query,
              onValueChange = onQueryChange,
              singleLine = true,
              textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
              cursorBrush = SolidColor(colors.project.primary),
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        if (query.isNotBlank()) {
          Text(
            text = if (matchCount > 0) "${activeIndex + 1}/$matchCount" else "0/0",
            style = MaterialTheme.typography.labelMedium,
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
              painter = painterResource(R.drawable.ic_arrow_up),
              contentDescription = "Previous match",
              tint = if (matchCount > 0) colors.textPrimary else colors.textSubtle,
              modifier = Modifier.size(16.dp),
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
              painter = painterResource(R.drawable.ic_arrow_down),
              contentDescription = "Next match",
              tint = if (matchCount > 0) colors.textPrimary else colors.textSubtle,
              modifier = Modifier.size(16.dp),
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
      CoShareDivider()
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
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "📌 Pinned · ${current.senderName}",
              style = MaterialTheme.typography.labelSmall,
              color = colors.project.primaryText,
              fontWeight = FontWeight.SemiBold,
            )
            if (pinnedMessages.size > 1) {
              Text(
                text = "${safeIdx + 1}/${pinnedMessages.size}",
                style = MaterialTheme.typography.labelSmall,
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
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Quick emoji reactions row
      Row(
        modifier = Modifier.fillMaxWidth(),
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

      MessageActionRow(label = "↩️  Reply", onClick = { onReply(); onDismiss() })
      MessageActionRow(
        label = if (message.isBookmarked) "★  Remove Bookmark" else "☆  Bookmark Message",
        onClick = { onToggleBookmark(); onDismiss() },
      )
      MessageActionRow(
        label = if (message.isPinned) "📌  Unpin Message" else "📌  Pin for Everyone",
        onClick = { onTogglePin(); onDismiss() },
      )
      if (message.content.isNotBlank()) {
        MessageActionRow(label = "📋  Copy Text", onClick = { onCopy(); onDismiss() })
      }
      if (onShowReceipts != null) {
        MessageActionRow(label = "✓✓  Message Info", onClick = { onShowReceipts(); onDismiss() })
      }

      Spacer(modifier = Modifier.height(6.dp))
    }
  }
}

@Composable
private fun MessageActionRow(
  label: String,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = colors.textPrimary,
      fontWeight = FontWeight.Medium,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatMediaHubSheet(
  uiState: ProjectChatUiState,
  onSelectTab: (ChatMediaHubTab) -> Unit,
  onPhotoClick: (String) -> Unit,
  onFileClick: (ChatFileAttachmentUi) -> Unit,
  onLinkClick: (String) -> Unit,
  onJumpToMessage: (String) -> Unit,
  onToggleBookmark: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val context = LocalContext.current

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 380.dp, max = 600.dp)
        .navigationBarsPadding(),
    ) {
      Text(
        text = "Media, Docs, Links & Starred",
        style = MaterialTheme.typography.titleMedium,
        color = colors.textPrimary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
      )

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
              items(uiState.mediaHubPhotos, key = { it.messageId }) { item ->
                val model: Any? = item.localPhotoPath?.let(::File)
                  ?: item.photoKey?.let { uiState.photoUrls[it] }
                Box(
                  modifier = Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceSoft)
                    .clickable(enabled = model != null, role = Role.Button) {
                      val path = (model as? File)?.absolutePath ?: model as? String
                      if (path != null) onPhotoClick(path)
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
              items(uiState.mediaHubDocs, key = { it.messageId }) { item ->
                val att = item.fileAttachment ?: return@items
                Surface(
                  onClick = { onFileClick(att) },
                  shape = RoundedCornerShape(12.dp),
                  color = colors.surfaceSoft,
                  border = BorderStroke(1.dp, colors.surfaceBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Text(text = "📄", style = MaterialTheme.typography.titleMedium)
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
                      )
                    }
                    Text(
                      text = "Open",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.project.primaryText,
                      fontWeight = FontWeight.SemiBold,
                    )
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
              items(uiState.mediaHubLinks, key = { "${it.messageId}:${it.linkUrl}" }) { item ->
                val url = item.linkUrl ?: return@items
                Surface(
                  onClick = { onLinkClick(url) },
                  shape = RoundedCornerShape(12.dp),
                  color = colors.surfaceSoft,
                  border = BorderStroke(1.dp, colors.surfaceBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Text(
                      text = "🔗 ${item.linkHost ?: url}",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.project.primaryText,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                      text = url,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textPrimary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                      Text(
                        text = "${item.senderName} · ${item.timeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                      )
                      Text(
                        text = "Jump to chat",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.project.primaryText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(role = Role.Button) {
                          onJumpToMessage(item.messageId)
                          onDismiss()
                        },
                      )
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
              items(uiState.mediaHubStarred, key = { it.messageId }) { item ->
                Surface(
                  onClick = {
                    onJumpToMessage(item.messageId)
                    onDismiss()
                  },
                  shape = RoundedCornerShape(12.dp),
                  color = colors.surfaceSoft,
                  border = BorderStroke(1.dp, colors.surfaceBorder),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                      Text(
                        text = "★ ${item.senderName} · ${item.timeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.project.primaryText,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = item.contentSnippet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    Text(
                      text = "Remove",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.textMuted,
                      modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(role = Role.Button) { onToggleBookmark(item.messageId) }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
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
