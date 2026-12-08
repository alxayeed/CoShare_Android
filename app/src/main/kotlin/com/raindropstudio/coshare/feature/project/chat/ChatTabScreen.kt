package com.raindropstudio.coshare.feature.project.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveSpaceBetween
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareSegmentedControl
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.SegmentItem
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.avatarColorForName
import com.raindropstudio.coshare.core.ui.component.initialsForName
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.theme.CoShareInheritFontScale
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import com.raindropstudio.coshare.domain.model.ChatViewStyle

@Composable
fun ChatTabScreen(
  uiState: ChatTabUiState,
  onAction: (ChatAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val listState = rememberLazyListState()

  LaunchedEffect(uiState.items.size) {
    if (uiState.items.isNotEmpty()) {
      listState.animateScrollToItem(uiState.items.lastIndex)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .background(colors.canvas),
  ) {
    // Style switcher strip
    Surface(
      color = colors.canvas,
      modifier = Modifier.fillMaxWidth(),
    ) {
      CoShareSegmentedControl(
        items = listOf(
          SegmentItem(ChatViewStyle.BLENDED, stringResource(R.string.chat_style_blended)),
          SegmentItem(ChatViewStyle.BUBBLES, stringResource(R.string.chat_style_bubbles)),
          SegmentItem(ChatViewStyle.THREAD, stringResource(R.string.chat_style_thread)),
        ),
        selectedKey = uiState.chatStyle,
        onSelect = { onAction(ChatAction.SelectStyle(it)) },
        useProjectAccent = true,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 8.dp),
      )
    }

    PullToRefreshBox(
      isRefreshing = uiState.isRefreshing,
      onRefresh = { onAction(ChatAction.Refresh) },
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      when {
        uiState.isLoading && uiState.items.isEmpty() -> ChatTabSkeleton()
        uiState.items.isEmpty() -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            EmptyStateView(
              title = stringResource(R.string.chat_empty_title),
              message = stringResource(R.string.chat_empty_desc),
            )
          }
        }
        else -> {
          val isThread = uiState.chatStyle == ChatViewStyle.THREAD
          LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = if (isThread) {
              PaddingValues(bottom = 12.dp)
            } else {
              PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            },
            verticalArrangement = if (isThread) Arrangement.Top else Arrangement.spacedBy(10.dp),
          ) {
            items(
              items = uiState.items,
              key = { it.stableKey },
            ) { item ->
              when (item) {
                is ChatTimelineItem.DateSeparator -> {
                  DateDividerRow(
                    label = item.label.asString(),
                    isThread = isThread,
                  )
                }
                is ChatTimelineItem.LedgerEventPill -> {
                  LedgerEventPillItem(
                    item = item,
                  ) { item.entryId?.let { onAction(ChatAction.ClickEntry(it)) } }
                }
                is ChatTimelineItem.MessageItem -> {
                  if (isThread) {
                    ThreadMessageRow(
                      item = item,
                      onEntryClick = { onAction(ChatAction.ClickEntry(it)) },
                      onRetryClick = { onAction(ChatAction.RetryFailedMessage(item.id)) },
                    )
                    CoShareDivider()
                  } else {
                    BubbleMessageRow(
                      item = item,
                      onEntryClick = { onAction(ChatAction.ClickEntry(it)) },
                      onRetryClick = { onAction(ChatAction.RetryFailedMessage(item.id)) },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    ChatComposerBar(
      uiState = uiState,
      onAction = onAction,
    )
  }

  if (uiState.showAttachSheet) {
    AttachEntryBottomSheet(
      entries = uiState.recentEntries,
      selectedEntryId = uiState.selectedAttachment?.id,
      onSelect = { onAction(ChatAction.SelectAttachment(it)) },
      onDismiss = { onAction(ChatAction.OpenAttachSheet(show = false)) },
    )
  }
}

@Composable
private fun DateDividerRow(
  label: String,
  isThread: Boolean,
) {
  val colors = CoShareTheme.colors
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = if (isThread) 8.dp else 4.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (isThread) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = colors.textMuted,
      )
    } else {
      Surface(
        shape = CircleShape,
        color = colors.surfaceSoft,
        border = BorderStroke(1.dp, colors.surfaceBorder),
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp),
        )
      }
    }
  }
}

@Composable
private fun LedgerEventPillItem(
  item: ChatTimelineItem.LedgerEventPill,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val dotColor = if (item.isPositive) colors.project.primary else colors.negative
  val highlightColor = if (item.isPositive) colors.project.primaryText else colors.textPrimary

  Box(
    modifier = Modifier.fillMaxWidth(),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = CircleShape,
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
      shadowElevation = if (colors.isDark) 2.dp else 1.dp,
      modifier = Modifier
        .widthIn(max = 360.dp)
        .clip(CircleShape)
        .clickable(enabled = item.entryId != null, role = Role.Button, onClick = onClick),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(8.dp)
            .clip(CircleShape)
            .background(dotColor),
        )
        Text(
          text = buildAnnotatedString {
            append("${item.actorName} · ${item.summary}")
            if (!item.amountText.isNullOrBlank()) {
              append(" ")
              withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = highlightColor)) {
                append(item.amountText)
              }
            }
            append(" · ${item.timeLabel}")
          },
          style = MaterialTheme.typography.labelMedium.tabular(),
          color = colors.textMuted,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun BubbleMessageRow(
  item: ChatTimelineItem.MessageItem,
  onEntryClick: (String) -> Unit,
  onRetryClick: () -> Unit,
) {
  val colors = CoShareTheme.colors

  if (item.isMine) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = 18.dp,
        bottomEnd = 4.dp,
      )
      Box(
        modifier = Modifier
          .widthIn(max = 300.dp)
          .clip(shape)
          .background(colors.project.buttonGradient)
          .then(
            if (item.deliveryStatus == ChatDeliveryStatus.FAILED) {
              Modifier.clickable(role = Role.Button, onClick = onRetryClick)
            } else {
              Modifier
            },
          )
          .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = item.content,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
          )
          item.referencedEntry?.let { entry ->
            ReferencedEntryCard(
              entry = entry,
              onClick = { onEntryClick(entry.id) },
            )
          }
          Row(
            modifier = Modifier.align(Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = item.timeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.82f),
            )
            Text(
              text = deliveryTick(item.deliveryStatus),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.88f),
            )
          }
        }
      }

      DeliveryCaption(
        status = item.deliveryStatus,
        seenByNames = item.seenByNames,
        onRetryClick = onRetryClick,
      )
    }
  } else {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.Start,
      verticalAlignment = Alignment.Bottom,
    ) {
      PartnerAvatar(
        name = item.senderName,
        avatarUrl = item.senderAvatarUrl,
        size = 28.dp,
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(
        modifier = Modifier.widthIn(max = 300.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = item.senderShortName,
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
          fontWeight = FontWeight.Medium,
        )
        val shape = RoundedCornerShape(
          topStart = 18.dp,
          topEnd = 18.dp,
          bottomEnd = 18.dp,
          bottomStart = 4.dp,
        )
        CoShareCard(shape = shape) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = item.content,
              style = MaterialTheme.typography.bodyMedium,
              color = colors.textPrimary,
            )
            item.referencedEntry?.let { entry ->
              ReferencedEntryCard(
                entry = entry,
                onClick = { onEntryClick(entry.id) },
              )
            }
            Text(
              text = item.timeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = colors.textSubtle,
              modifier = Modifier.align(Alignment.End),
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThreadMessageRow(
  item: ChatTimelineItem.MessageItem,
  onEntryClick: (String) -> Unit,
  onRetryClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.canvas)
      .then(
        if (item.deliveryStatus == ChatDeliveryStatus.FAILED) {
          Modifier.clickable(role = Role.Button, onClick = onRetryClick)
        } else {
          Modifier
        },
      )
      .padding(horizontal = 16.dp, vertical = 14.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .size(32.dp)
        .clip(RoundedCornerShape(10.dp))
        .then(
          if (item.isMine) {
            Modifier.background(colors.project.buttonGradient)
          } else {
            Modifier.background(avatarColorForName(item.senderName))
          },
        ),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = initialsForName(item.senderName),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      CoShareAdaptiveSpaceBetween(
        verticalSpacing = 2.dp,
        leading = {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = item.senderName,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = colors.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (item.isOrganizerSender) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = colors.project.primarySoft,
              ) {
                Text(
                  text = stringResource(R.string.common_role_organizer),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.project.primaryText,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
        },
        trailing = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = item.timeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = colors.textSubtle,
            )
            if (item.isMine) {
              Text(
                text = deliveryTick(item.deliveryStatus),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSubtle,
              )
            }
          }
        },
      )

      Text(
        text = item.content,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textPrimary,
      )

      item.referencedEntry?.let { entry ->
        val stripeColor = if (entry.isPositive) colors.project.primary else colors.negative
        CoShareCard(
          onClick = { onEntryClick(entry.id) },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(stripeColor),
            )
            CoShareAdaptiveSpaceBetween(
              modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 9.dp),
              verticalSpacing = 4.dp,
              leading = {
                Text(
                  text = "${entry.title} · ${entry.subtitle}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.textPrimary,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              trailing = {
                Text(
                  text = entry.amountText,
                  style = MaterialTheme.typography.labelMedium.tabular(),
                  fontWeight = FontWeight.Bold,
                  color = if (entry.isPositive) colors.positive else colors.negative,
                )
              },
            )
          }
        }
      }

      if (item.isMine) {
        DeliveryCaption(
          status = item.deliveryStatus,
          seenByNames = item.seenByNames,
          onRetryClick = onRetryClick,
        )
      }
    }
  }
}

@Composable
private fun ReferencedEntryCard(
  entry: ChatReferencedEntryUi,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = colors.surfaceSoft,
    border = BorderStroke(1.dp, colors.surfaceBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    CoShareAdaptiveSpaceBetween(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalSpacing = 6.dp,
      alignTrailingToEndWhenWrapped = true,
      leading = {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(26.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(if (entry.isPositive) colors.project.primarySoft else colors.negativeSoft),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              painter = painterResource(if (entry.isPositive) R.drawable.ic_arrow_down else R.drawable.ic_arrow_up),
              contentDescription = null,
              tint = if (entry.isPositive) colors.project.primaryText else colors.negative,
              modifier = Modifier.size(14.dp),
            )
          }
          Column {
            Text(
              text = entry.title,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.SemiBold,
              color = colors.textPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = entry.subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = colors.textSubtle,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      },
      trailing = {
        Text(
          text = entry.amountText,
          style = MaterialTheme.typography.labelMedium.tabular(),
          fontWeight = FontWeight.Bold,
          color = if (entry.isPositive) colors.positive else colors.negative,
        )
      },
    )
  }
}

@Composable
private fun DeliveryCaption(
  status: ChatDeliveryStatus,
  seenByNames: String?,
  onRetryClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  when {
    status == ChatDeliveryStatus.FAILED -> {
      Text(
        text = stringResource(R.string.chat_status_failed),
        style = MaterialTheme.typography.labelSmall,
        color = colors.negative,
        modifier = Modifier.clickable(role = Role.Button, onClick = onRetryClick),
      )
    }
    status == ChatDeliveryStatus.SENDING -> {
      Text(
        text = stringResource(R.string.chat_status_sending),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSubtle,
      )
    }
    !seenByNames.isNullOrBlank() -> {
      Text(
        text = stringResource(R.string.chat_seen_by, seenByNames),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSubtle,
      )
    }
    else -> {
      Text(
        text = stringResource(R.string.chat_status_sent),
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSubtle,
      )
    }
  }
}

private fun deliveryTick(status: ChatDeliveryStatus): String = when (status) {
  ChatDeliveryStatus.SENDING -> "…"
  ChatDeliveryStatus.SENT -> "✓"
  ChatDeliveryStatus.DELIVERED,
  ChatDeliveryStatus.SEEN,
  -> "✓✓"
  ChatDeliveryStatus.FAILED -> "!"
}

@Composable
private fun ChatComposerBar(
  uiState: ChatTabUiState,
  onAction: (ChatAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    color = colors.header,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .imePadding(),
    ) {
      CoShareDivider()

      if (!uiState.canSend) {
        Text(
          text = stringResource(R.string.chat_permission_read_only),
          style = MaterialTheme.typography.labelMedium,
          color = colors.textMuted,
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
        return@Column
      }

      uiState.selectedAttachment?.let { attachment ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.project.primarySoft,
            border = BorderStroke(1.dp, colors.project.primaryBorder),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "${attachment.title} · ${attachment.amountText}",
                style = MaterialTheme.typography.labelMedium.tabular(),
                color = colors.project.primaryText,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Icon(
                painter = painterResource(R.drawable.ic_close_small),
                contentDescription = stringResource(R.string.chat_remove_attachment_cd),
                tint = colors.project.primaryText,
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape)
                  .clickable(role = Role.Button) { onAction(ChatAction.SelectAttachment(null)) },
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          onClick = { onAction(ChatAction.OpenAttachSheet(true)) },
          shape = RoundedCornerShape(12.dp),
          color = colors.card,
          border = BorderStroke(1.dp, colors.surfaceBorder),
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              painter = painterResource(R.drawable.ic_paperclip),
              contentDescription = stringResource(R.string.chat_attach_entry_cd),
              tint = if (uiState.selectedAttachment != null) colors.project.primaryText else colors.textMuted,
              modifier = Modifier.size(18.dp),
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = colors.surfaceSoft,
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .defaultMinSize(minHeight = 40.dp)
              .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            if (uiState.composerText.isEmpty()) {
              Text(
                text = stringResource(R.string.chat_composer_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            BasicTextField(
              value = uiState.composerText,
              onValueChange = { onAction(ChatAction.UpdateComposer(it)) },
              textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
              cursorBrush = SolidColor(colors.project.primary),
              maxLines = 4,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
              keyboardActions = KeyboardActions(onSend = { onAction(ChatAction.SendMessage) }),
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        val canSubmit = uiState.composerText.isNotBlank()
        Box(
          modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
              if (canSubmit) colors.project.buttonGradient else SolidColor(colors.surfaceSoft),
            )
            .clickable(enabled = canSubmit, role = Role.Button) {
              onAction(ChatAction.SendMessage)
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = stringResource(R.string.chat_send_button),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = if (canSubmit) Color.White else colors.textSubtle,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AttachEntryBottomSheet(
  entries: List<ChatReferencedEntryUi>,
  selectedEntryId: String?,
  onSelect: (ChatReferencedEntryUi) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = colors.card,
  ) {
    CoShareInheritFontScale {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = stringResource(R.string.chat_attach_sheet_title),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
        )
        Text(
          text = stringResource(R.string.chat_attach_sheet_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
        )

        if (entries.isEmpty()) {
          Text(
            text = stringResource(R.string.chat_attach_sheet_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            modifier = Modifier.padding(vertical = 20.dp),
          )
        } else {
          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .height(280.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(entries, key = { it.id }) { entry ->
              val isSelected = entry.id == selectedEntryId
              Surface(
                onClick = { onSelect(entry) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) colors.project.primarySoft else colors.surfaceSoft,
                border = BorderStroke(
                  width = 1.dp,
                  color = if (isSelected) colors.project.primaryBorder else colors.surfaceBorder,
                ),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = entry.title,
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.SemiBold,
                      color = colors.textPrimary,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = entry.subtitle,
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.textMuted,
                      maxLines = 2,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = entry.amountText,
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = if (entry.isPositive) colors.positive else colors.negative,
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

@Composable
private fun ChatTabSkeleton() {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    ShimmerBox(
      modifier = Modifier
        .align(Alignment.CenterHorizontally)
        .width(120.dp)
        .height(22.dp),
      shape = CircleShape,
    )
    ShimmerBox(
      modifier = Modifier
        .align(Alignment.CenterHorizontally)
        .fillMaxWidth(0.75f)
        .height(30.dp),
      shape = CircleShape,
    )
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth(0.78f)
        .height(68.dp),
      shape = RoundedCornerShape(18.dp),
    )
    ShimmerBox(
      modifier = Modifier
        .align(Alignment.End)
        .fillMaxWidth(0.72f)
        .height(74.dp),
      shape = RoundedCornerShape(18.dp),
    )
    ShimmerBox(
      modifier = Modifier
        .fillMaxWidth(0.65f)
        .height(54.dp),
      shape = RoundedCornerShape(18.dp),
    )
  }
}

@PreviewLightDark
@Composable
private fun ChatTabBlendedPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    ChatTabScreen(
      uiState = sampleChatPreviewState(ChatViewStyle.BLENDED),
      onAction = {},
    )
  }
}

@PreviewLightDark
@Composable
private fun ChatTabThreadPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    ChatTabScreen(
      uiState = sampleChatPreviewState(ChatViewStyle.THREAD),
      onAction = {},
    )
  }
}

private fun sampleChatPreviewState(style: ChatViewStyle): ChatTabUiState {
  val items = buildList {
    add(ChatTimelineItem.DateSeparator("d1", UiText.DynamicString("Today, 6 Dec")))
    if (style == ChatViewStyle.BLENDED) {
      add(
        ChatTimelineItem.LedgerEventPill(
          stableKey = "ev1",
          entryId = "e1",
          actorName = "Rahim",
          summary = "paid Urea Fertilizer",
          amountText = "৳ 1,200",
          isPositive = false,
          timeLabel = "6:40 PM",
        ),
      )
    }
    add(
      ChatTimelineItem.MessageItem(
        stableKey = "m1",
        id = "m1",
        senderName = "Rahim Uddin",
        senderShortName = "Rahim",
        senderAvatarUrl = null,
        isOrganizerSender = false,
        isMine = false,
        content = "Uploaded the receipt above—let me know when we settle pocket spends.",
        timeLabel = "6:42 PM",
        deliveryStatus = ChatDeliveryStatus.SENT,
        seenByNames = null,
        referencedEntry = ChatReferencedEntryUi(
          id = "e1",
          title = "Urea Fertilizer",
          subtitle = "Expense",
          amountText = "-৳ 1,200",
          isPositive = false,
        ),
      ),
    )
    add(
      ChatTimelineItem.MessageItem(
        stableKey = "m2",
        id = "m2",
        senderName = "Tanvir Rahman",
        senderShortName = "Tanvir",
        senderAvatarUrl = null,
        isOrganizerSender = true,
        isMine = true,
        content = "Just deposited Round #2! We can pay back your pocket spend this Friday.",
        timeLabel = "10:18 AM",
        deliveryStatus = ChatDeliveryStatus.SEEN,
        seenByNames = "Rahim, Karim",
        referencedEntry = null,
      ),
    )
  }
  return ChatTabUiState(
    projectId = "p-1",
    colorHex = "#0891B2",
    chatStyle = style,
    items = items,
    isLoading = false,
  )
}
