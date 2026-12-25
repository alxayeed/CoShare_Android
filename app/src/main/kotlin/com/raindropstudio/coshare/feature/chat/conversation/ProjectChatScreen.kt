package com.raindropstudio.coshare.feature.chat.conversation

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.res.pluralStringResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.rememberTransformableState
import com.raindropstudio.coshare.core.ui.component.PickerOption
import com.raindropstudio.coshare.core.ui.component.CoShareBottomSheetPicker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import java.io.File
import kotlin.math.roundToInt
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.adaptive.CoShareAdaptiveContainer
import com.raindropstudio.coshare.core.ui.component.CoShareCard
import com.raindropstudio.coshare.core.ui.component.CoShareDivider
import com.raindropstudio.coshare.core.ui.component.CoShareTopAppBar
import androidx.compose.foundation.verticalScroll
import com.raindropstudio.coshare.core.ui.component.CoShareIllustrationKind
import com.raindropstudio.coshare.core.ui.component.CoShareSheetDragHandle
import com.raindropstudio.coshare.core.ui.component.EmptyStateChip
import com.raindropstudio.coshare.core.ui.component.EmptyStateView
import com.raindropstudio.coshare.core.ui.component.PartnerAvatar
import com.raindropstudio.coshare.core.ui.component.ShimmerBox
import com.raindropstudio.coshare.core.ui.component.ShimmerFillRows
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.theme.CoShareColors
import com.raindropstudio.coshare.core.ui.theme.CoShareTheme
import com.raindropstudio.coshare.core.ui.theme.tabular
import com.raindropstudio.coshare.feature.tour.TourTarget
import com.raindropstudio.coshare.feature.tour.tourTarget
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import com.raindropstudio.coshare.domain.model.ChatLinks
import com.raindropstudio.coshare.domain.model.ChatMentions

@Composable
fun ProjectChatScreen(
  uiState: ProjectChatUiState,
  onAction: (ProjectChatAction) -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  CoShareTheme(accentHex = uiState.colorHex) {
    val colors = CoShareTheme.colors
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    // The photo shown full screen: a local file path or a signed URL (kept as text so it survives rotation).
    var viewerPhotoSource by rememberSaveable { mutableStateOf<String?>(null) }
    var viewerPhotoMessageId by rememberSaveable { mutableStateOf<String?>(null) }
    var viewerPhotoTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var viewerPhotoSubtitle by rememberSaveable { mutableStateOf<String?>(null) }
    val openPhotoViewer: (String, String?, String?, String?) -> Unit = { source, msgId, title, subtitle ->
      viewerPhotoSource = source
      viewerPhotoMessageId = msgId
      viewerPhotoTitle = title
      viewerPhotoSubtitle = subtitle
    }
    val closePhotoViewer: () -> Unit = {
      viewerPhotoSource = null
      viewerPhotoMessageId = null
      viewerPhotoTitle = null
      viewerPhotoSubtitle = null
    }
    // The message whose "who received / who saw it" list is open.
    var receiptsMessageId by rememberSaveable { mutableStateOf<String?>(null) }
    // The message selected via long-press (shows floating emoji bar + TopAppBar action icons).
    var selectedMessageId by rememberSaveable { mutableStateOf<String?>(null) }
    var listContainerBoundsInRoot by remember { mutableStateOf<Rect?>(null) }
    var selectedBubbleBoundsInRoot by remember { mutableStateOf<Rect?>(null) }

    val items = uiState.items
    val selectedMessage = remember(selectedMessageId, items) {
      selectedMessageId?.let { id ->
        items.filterIsInstance<ChatTimelineItem.MessageItem>().firstOrNull { it.id == id }
      }
    }
    LaunchedEffect(selectedMessageId, selectedMessage) {
      if (selectedMessageId != null && selectedMessage == null) {
        selectedMessageId = null
        selectedBubbleBoundsInRoot = null
      } else if (selectedMessageId == null) {
        selectedBubbleBoundsInRoot = null
      }
    }
    BackHandler(enabled = selectedMessage != null) {
      selectedMessageId = null
    }
    var jumpedMessageId by remember { mutableStateOf<String?>(null) }
    var jumpPulseNonce by remember { mutableIntStateOf(0) }
    val jumpToMessage: (String) -> Unit = { targetId ->
      val idx = items.indexOfFirst { it is ChatTimelineItem.MessageItem && it.id == targetId }
      if (idx >= 0) {
        jumpedMessageId = targetId
        jumpPulseNonce++
        coroutineScope.launch { listState.animateScrollToItem(idx) }
      }
    }
    LaunchedEffect(jumpPulseNonce) {
      if (jumpPulseNonce > 0 && jumpedMessageId != null) {
        delay(2.seconds)
        jumpedMessageId = null
      }
    }
    LaunchedEffect(uiState.searchJumpNonce) {
      val targetId = uiState.searchJumpTargetId
      if (uiState.searchJumpNonce > 0 && targetId != null) {
        jumpToMessage(targetId)
      }
    }
    var positioned by rememberSaveable { mutableStateOf(false) }
    var previousSize by remember { mutableIntStateOf(0) }
    val atBottom by remember {
      derivedStateOf {
        val info = listState.layoutInfo
        val last = info.visibleItemsInfo.lastOrNull()
        info.totalItemsCount == 0 ||
          (last != null && last.index >= info.totalItemsCount - 1 && last.offset + last.size <= info.viewportEndOffset + 8)
      }
    }
    val resumed by LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()

    // Land on the first unread message (or the newest one when everything is read), once.
    // After that, only follow new messages if the person is already at the bottom or just sent one.
    LaunchedEffect(items.size, uiState.isReady) {
      if (!uiState.isReady || items.isEmpty()) return@LaunchedEffect
      if (!positioned) {
        val divider = items.indexOfFirst { it is ChatTimelineItem.UnreadDivider }
        listState.scrollToItem(if (divider >= 0) divider else items.lastIndex)
        positioned = true
      } else if (items.size > previousSize) {
        val newest = items.last()
        val sentByMe = newest is ChatTimelineItem.MessageItem && newest.isMine
        val wasAtBottom = (listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1) >= previousSize - 1
        if (wasAtBottom || sentByMe) listState.animateScrollToItem(items.lastIndex)
      }
      previousSize = items.size
    }

    val lastVisibleMessageId by remember {
      derivedStateOf {
        listState.layoutInfo.visibleItemsInfo
          .asReversed()
          .firstNotNullOfOrNull { info ->
            when (val item = items.getOrNull(info.index)) {
              is ChatTimelineItem.MessageItem -> item.id
              else -> null
            }
          }
      }
    }

    // Messages count as read once visible on screen (or when scrolled to the bottom).
    LaunchedEffect(atBottom, lastVisibleMessageId, positioned, items.size, resumed) {
      if (positioned && resumed.isAtLeast(Lifecycle.State.RESUMED)) {
        val visibleId = lastVisibleMessageId
        if (atBottom) {
          onAction(ProjectChatAction.MarkVisibleRead)
        } else if (visibleId != null) {
          onAction(ProjectChatAction.MarkMessageRead(visibleId))
        }
      }
    }

    val unreadBelow by remember {
      derivedStateOf {
        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
        items.drop(lastVisible + 1).count {
          (it is ChatTimelineItem.MessageItem && !it.isMine) || it is ChatTimelineItem.LedgerEventPill
        }
      }
    }

    Column(
      modifier = modifier
        .fillMaxSize()
        .background(colors.canvas)
        .imePadding(),
    ) {
      if (selectedMessage != null) {
        val hasReceipts = selectedMessage.isMine &&
          selectedMessage.deliveryStatus in setOf(
            ChatDeliveryStatus.SENT,
            ChatDeliveryStatus.DELIVERED,
            ChatDeliveryStatus.SEEN,
          )
        ChatSelectionTopBar(
          message = selectedMessage,
          hasReceipts = hasReceipts,
          onClearSelection = { selectedMessageId = null },
          onReply = {
            onAction(ProjectChatAction.StartReply(selectedMessage.id))
            selectedMessageId = null
          },
          onToggleBookmark = {
            onAction(ProjectChatAction.ToggleBookmark(selectedMessage.id))
            selectedMessageId = null
          },
          onTogglePin = {
            onAction(ProjectChatAction.TogglePin(selectedMessage.id))
            selectedMessageId = null
          },
          onCopy = {
            clipboardManager.setText(AnnotatedString(selectedMessage.content))
            selectedMessageId = null
          },
          onShowReceipts = {
            receiptsMessageId = selectedMessage.id
            selectedMessageId = null
          },
        )
      } else {
        CoShareTopAppBar(
          title = uiState.projectName.ifBlank { stringResource(R.string.chat_screen_title) },
          subtitle = if (uiState.memberCount > 0) {
            pluralStringResource(R.plurals.common_partners_count, uiState.memberCount, uiState.memberCount)
          } else {
            stringResource(R.string.chat_screen_title)
          },
          onBackClick = onBackClick,
          trailingContent = {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Surface(
                onClick = { onAction(ProjectChatAction.ToggleSearch(!uiState.isSearchOpen)) },
                shape = CircleShape,
                color = if (uiState.isSearchOpen) colors.project.primarySoft else colors.card,
                border = BorderStroke(
                  1.dp,
                  if (uiState.isSearchOpen) colors.project.primaryBorder else colors.cardBorder,
                ),
                shadowElevation = if (colors.isDark) 4.dp else 1.5.dp,
                modifier = Modifier
                  .size(34.dp)
                  .semantics { contentDescription = "Search messages" },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    painter = painterResource(R.drawable.ic_v2_search),
                    contentDescription = null,
                    tint = if (uiState.isSearchOpen) colors.project.primaryText else colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
              Surface(
                onClick = { onAction(ProjectChatAction.OpenMediaHub(show = true)) },
                shape = CircleShape,
                color = if (uiState.showMediaHub) colors.project.primarySoft else colors.card,
                border = BorderStroke(
                  1.dp,
                  if (uiState.showMediaHub) colors.project.primaryBorder else colors.cardBorder,
                ),
                shadowElevation = if (colors.isDark) 4.dp else 1.5.dp,
                modifier = Modifier
                  .size(34.dp)
                  .semantics { contentDescription = "Media, Docs, Links and Starred" },
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    painter = painterResource(R.drawable.ic_v2_folder),
                    contentDescription = null,
                    tint = if (uiState.showMediaHub) colors.project.primaryText else colors.textPrimary,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
          },
        )
      }

      if (uiState.isSearchOpen) {
        ChatSearchBar(
          query = uiState.searchQuery,
          matchCount = uiState.searchMatchIds.size,
          activeIndex = uiState.activeSearchMatchIndex,
          searchMatches = uiState.searchMatches,
          isDropdownOpen = uiState.isSearchDropdownOpen,
          onQueryChange = { onAction(ProjectChatAction.UpdateSearchQuery(it)) },
          onSelectMatch = { index -> onAction(ProjectChatAction.SelectSearchMatch(index)) },
          onJumpCurrentMatch = {
            if (uiState.searchMatches.isNotEmpty()) {
              onAction(ProjectChatAction.SelectSearchMatch(uiState.activeSearchMatchIndex))
            }
          },
          onPrev = { onAction(ProjectChatAction.PrevSearchMatch) },
          onNext = { onAction(ProjectChatAction.NextSearchMatch) },
          onClose = { onAction(ProjectChatAction.ToggleSearch(false)) },
        )
      }

      PinnedMessageBanner(
        pinnedMessages = uiState.pinnedMessages,
        onJumpToMessage = jumpToMessage,
        onUnpin = { onAction(ProjectChatAction.TogglePin(it)) },
      )

      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .clipToBounds()
          .onGloballyPositioned { listContainerBoundsInRoot = it.boundsInRoot() },
      ) {
        PullToRefreshBox(
          isRefreshing = uiState.isRefreshing,
          onRefresh = { onAction(ProjectChatAction.Refresh) },
          modifier = Modifier.fillMaxSize(),
        ) {
          CoShareAdaptiveContainer(
            maxContentWidth = 960.dp,
            modifier = Modifier.fillMaxSize(),
          ) {
            when {
              (uiState.isLoading && uiState.items.isEmpty()) || !uiState.isReady -> ProjectChatSkeleton()
              uiState.items.isEmpty() -> {
                val helloText = stringResource(R.string.chat_starter_hello_text)
                val mentionText = stringResource(R.string.chat_starter_mention_text)
                val chips = if (uiState.canSend) {
                  listOf(
                    EmptyStateChip(
                      label = stringResource(R.string.chat_starter_hello_chip),
                      onClick = { onAction(ProjectChatAction.UpdateComposer(helloText, helloText.length)) },
                    ),
                    EmptyStateChip(
                      label = stringResource(R.string.chat_starter_mention_chip),
                      onClick = { onAction(ProjectChatAction.UpdateComposer(mentionText, mentionText.length)) },
                    ),
                  )
                } else {
                  emptyList()
                }
                Box(
                  modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 92.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  EmptyStateView(
                    title = stringResource(R.string.chat_empty_title),
                    message = stringResource(R.string.chat_empty_desc),
                    chips = chips,
                    illustration = CoShareIllustrationKind.CHAT,
                    currencyCode = uiState.currency,
                    useProjectAccent = true,
                  )
                }
              }
              else -> {
                LazyColumn(
                  state = listState,
                  modifier = Modifier.fillMaxSize(),
                  contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 86.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  items(
                    items = uiState.items,
                    key = { it.stableKey },
                  ) { item ->
                    when (item) {
                      is ChatTimelineItem.UnreadDivider -> UnreadDividerRow(count = item.count)
                      is ChatTimelineItem.DateSeparator -> {
                        DateDividerRow(label = item.label.asString())
                      }
                      is ChatTimelineItem.LedgerEventPill -> {
                        LedgerEventPillItem(
                          item = item,
                        ) { item.entryId?.let { onAction(ProjectChatAction.ClickEntry(it)) } }
                      }
                      is ChatTimelineItem.MessageItem -> {
                        val photoModel = item.localPhotoPath?.let(::File)
                          ?: item.photoKey?.let { uiState.photoUrls[it] }
                        val isSelected = item.id == selectedMessage?.id
                        BubbleMessageRow(
                          item = item,
                          photoModel = photoModel,
                          photoUrls = uiState.photoUrls,
                          isHighlighted = item.id == jumpedMessageId,
                          isSelected = isSelected,
                          jumpPulseNonce = jumpPulseNonce,
                          onSelectedBubbleBounds = if (isSelected) {
                            { bounds -> selectedBubbleBoundsInRoot = bounds }
                          } else {
                            null
                          },
                          onRowTapWhenSelected = if (selectedMessage != null) {
                            { selectedMessageId = null }
                          } else {
                            null
                          },
                          onPhotoFailed = { key -> onAction(ProjectChatAction.PhotoLoadFailed(key)) },
                          onPhotoClick = { pathOrUrl ->
                            if (selectedMessage != null) {
                              selectedMessageId = null
                            } else {
                              openPhotoViewer(
                                pathOrUrl,
                                item.id,
                                item.content.takeIf { it.isNotBlank() }?.replace('\n', ' ')?.trim() ?: "Photo",
                                "${item.senderShortName} · ${item.timeLabel}",
                              )
                            }
                          },
                          onFileClick = { file ->
                            if (selectedMessage != null) {
                              selectedMessageId = null
                            } else {
                              onAction(ProjectChatAction.OpenFileAttachment(file))
                            }
                          },
                          onReplyClick = { targetId ->
                            if (selectedMessage != null) {
                              selectedMessageId = null
                            } else {
                              jumpToMessage(targetId)
                            }
                          },
                          onReactionClick = { emoji ->
                            onAction(ProjectChatAction.ToggleReaction(item.id, emoji))
                          },
                          onOpenActions = if (!item.id.startsWith("local:")) {
                            {
                              selectedBubbleBoundsInRoot = null
                              selectedMessageId = item.id
                            }
                          } else {
                            null
                          },
                          onLongPress = {
                            if (!item.id.startsWith("local:")) {
                              selectedBubbleBoundsInRoot = null
                              selectedMessageId = item.id
                            }
                          },
                          onEntryClick = { entryId ->
                            if (selectedMessage != null) {
                              selectedMessageId = null
                            } else {
                              onAction(ProjectChatAction.ClickEntry(entryId))
                            }
                          },
                          onRetryClick = { onAction(ProjectChatAction.RetryFailedMessage(item.id)) },
                          onReceiptsClick = { receiptsMessageId = item.id },
                        )
                      }
                    }
                  }
                }
              }
            }
          }
          val showJumpToMention = uiState.isReady && uiState.unreadMentionMessageIds.isNotEmpty()
          val showJumpToLatest = !atBottom && uiState.isReady && items.isNotEmpty()
          if (showJumpToLatest && selectedMessage == null) {
            JumpToLatestButton(
              unread = unreadBelow,
              onClick = { coroutineScope.launch { listState.animateScrollToItem(items.lastIndex) } },
              modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp),
            )
          }
          if (showJumpToMention && selectedMessage == null) {
            JumpToMentionButton(
              count = uiState.unreadMentionMessageIds.size,
              onClick = {
                val targetId = uiState.unreadMentionMessageIds.firstOrNull()
                val idx = items.indexOfFirst { it is ChatTimelineItem.MessageItem && it.id == targetId }
                if (idx >= 0) {
                  coroutineScope.launch { listState.animateScrollToItem(idx) }
                }
              },
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 86.dp),
            )
          }
        }

        if (selectedMessage != null) {
          val density = LocalDensity.current
          var barHeightPx by remember { mutableIntStateOf(with(density) { 50.dp.roundToPx() }) }
          val gapPx = with(density) { 8.dp.roundToPx() }
          val topPadPx = with(density) { 8.dp.roundToPx() }
          val containerBounds = listContainerBoundsInRoot
          val bubbleBounds = selectedBubbleBoundsInRoot
          val yOffsetPx = if (containerBounds != null && bubbleBounds != null) {
            val bubbleTop = (bubbleBounds.top - containerBounds.top).roundToInt()
            val bubbleBottom = (bubbleBounds.bottom - containerBounds.top).roundToInt()
            val containerH = containerBounds.height.roundToInt()
            val aboveY = bubbleTop - barHeightPx - gapPx
            if (aboveY >= topPadPx) {
              aboveY
            } else {
              (bubbleBottom + gapPx).coerceAtMost((containerH - barHeightPx - gapPx).coerceAtLeast(topPadPx))
            }
          } else {
            topPadPx
          }

          Box(
            modifier = Modifier
              .matchParentSize()
              .zIndex(2f)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { selectedMessageId = null },
              ),
          ) {
            ChatFloatingReactionBar(
              message = selectedMessage,
              onReact = { emoji ->
                onAction(ProjectChatAction.ToggleReaction(selectedMessage.id, emoji))
                selectedMessageId = null
              },
              modifier = Modifier
                .align(if (selectedMessage.isMine) Alignment.TopEnd else Alignment.TopStart)
                .padding(horizontal = 14.dp)
                .offset { IntOffset(0, yOffsetPx) }
                .onSizeChanged { barHeightPx = it.height },
            )
          }
        }

        Column(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(),
        ) {
          TypingIndicatorRow(typingUserNames = uiState.typingUserNames)
          Box(modifier = Modifier.tourTarget(TourTarget.CHAT_COMPOSER)) {
            ChatComposerBar(
              uiState = uiState,
              onAction = onAction,
            )
          }
        }
      }
    }

    if (uiState.showMediaHub) {
      ChatMediaHubSheet(
        uiState = uiState,
        onSelectTab = { onAction(ProjectChatAction.SelectMediaHubTab(it)) },
        onPhotoClick = { path, msgId, title, subtitle ->
          onAction(ProjectChatAction.OpenMediaHub(show = false))
          openPhotoViewer(path, msgId, title, subtitle)
        },
        onFileClick = { att -> onAction(ProjectChatAction.OpenFileAttachment(att)) },
        onLinkClick = { url -> runCatching { uriHandler.openUri(url) } },
        onJumpToMessage = jumpToMessage,
        onToggleBookmark = { onAction(ProjectChatAction.ToggleBookmark(it)) },
        onDismiss = { onAction(ProjectChatAction.OpenMediaHub(show = false)) },
      )
    }

    receiptsMessageId?.let { id ->
      val message = uiState.items.filterIsInstance<ChatTimelineItem.MessageItem>().firstOrNull { it.id == id }
      if (message == null) {
        receiptsMessageId = null
      } else {
        MessageReceiptsDialog(message = message, onDismiss = { receiptsMessageId = null })
      }
    }

    viewerPhotoSource?.let { source ->
      FullscreenChatPhoto(
        model = if (source.startsWith("http")) source else File(source),
        title = viewerPhotoTitle,
        subtitle = viewerPhotoSubtitle,
        onShowInChat = viewerPhotoMessageId?.let { msgId ->
          {
            closePhotoViewer()
            jumpToMessage(msgId)
          }
        },
        onDismiss = closePhotoViewer,
      )
    }

    if (uiState.showAttachSheet) {
      CoShareBottomSheetPicker(
        title = stringResource(R.string.chat_attach_sheet_title),
        options = listOf(
          PickerOption(
            key = "camera",
            title = stringResource(R.string.chat_attach_camera),
            subtitle = stringResource(R.string.chat_attach_camera_sub),
            iconRes = R.drawable.ic_v2_camera,
          ),
          PickerOption(
            key = "gallery",
            title = stringResource(R.string.chat_attach_gallery),
            subtitle = stringResource(R.string.chat_attach_gallery_sub),
            iconRes = R.drawable.ic_gallery,
          ),
          PickerOption(
            key = "document",
            title = stringResource(R.string.chat_attach_document),
            subtitle = stringResource(R.string.chat_attach_document_sub),
            iconRes = R.drawable.ic_v2_file,
          ),
        ),
        selectedKey = "",
        onSelect = { key ->
          when (key) {
            "camera" -> onAction(ProjectChatAction.AttachFromCamera)
            "gallery" -> onAction(ProjectChatAction.AttachFromGallery)
            "document" -> onAction(ProjectChatAction.AttachDocument)
          }
        },
        onDismiss = { onAction(ProjectChatAction.OpenAttachSheet(show = false)) },
      )
    }
  }
}

@Composable
private fun ChatPhoto(
  model: Any?,
  cacheKey: String?,
  onClick: () -> Unit,
  onFailed: () -> Unit,
  compactHeight: Boolean = false,
) {
  val colors = CoShareTheme.colors
  // Reset whenever a new link arrives, so a retry gets a clean attempt.
  var failed by remember(model) { mutableStateOf(false) }
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .then(if (compactHeight) Modifier.fillMaxSize() else Modifier.height(180.dp))
      .clip(RoundedCornerShape(12.dp))
      .background(colors.surfaceSoft)
      .clickable(enabled = model != null) {
        if (failed) onFailed() else onClick()
      },
    contentAlignment = Alignment.Center,
  ) {
    if (model != null) {
      // The signed link changes every few minutes, so cache by the photo's own key instead of the link.
      val request = ImageRequest.Builder(LocalContext.current)
        .data(model)
        .apply {
          if (cacheKey != null) {
            memoryCacheKey(cacheKey)
            diskCacheKey(cacheKey)
          }
        }
        .build()
      AsyncImage(
        model = request,
        contentDescription = stringResource(R.string.chat_photo_cd),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
        onError = { state ->
          Log.w("ChatPhoto", "Photo failed to load: ${state.result.throwable}")
          failed = true
          onFailed()
        },
      )
      if (failed) {
        Text(
          text = stringResource(R.string.chat_photo_failed),
          style = MaterialTheme.typography.bodySmall,
          color = colors.textMuted,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(16.dp),
        )
      }
    } else {
      ShimmerBox(modifier = Modifier.fillMaxSize())
    }
  }
}

/** Full-screen photo: pinch to zoom, drag when zoomed, tap anywhere or the X to close, or jump to chat. */
@Composable
private fun FullscreenChatPhoto(
  model: Any,
  title: String? = null,
  subtitle: String? = null,
  onShowInChat: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  var scale by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }
  val transformState = rememberTransformableState { zoom, pan, _ ->
    scale = (scale * zoom).coerceIn(1f, 5f)
    offset = if (scale > 1f) offset + pan else Offset.Zero
  }
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        ),
    ) {
      AsyncImage(
        model = model,
        contentDescription = stringResource(R.string.chat_photo_cd),
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .graphicsLayer(
            scaleX = scale,
            scaleY = scale,
            translationX = offset.x,
            translationY = offset.y,
          )
          .transformable(state = transformState),
      )
      Row(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          if (!title.isNullOrBlank()) {
            Text(
              text = title,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (!subtitle.isNullOrBlank()) {
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(
          painter = painterResource(R.drawable.ic_v2_x),
          contentDescription = stringResource(R.string.chat_photo_close_cd),
          tint = Color.White,
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(role = Role.Button, onClick = onDismiss)
            .padding(6.dp),
        )
      }
      if (onShowInChat != null) {
        Row(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 16.dp),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
              .background(colors.project.buttonGradient)
              .clickable(role = Role.Button, onClick = onShowInChat)
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_jump_chat),
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(15.dp),
            )
            Text(
              text = stringResource(R.string.chat_jump_show_in_chat),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DateDividerRow(
  label: String,
) {
  val colors = CoShareTheme.colors
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 6.dp, bottom = 2.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.sp,
      ),
      color = colors.textSubtle,
    )
  }
}

@Composable
private fun LedgerEventPillItem(
  item: ChatTimelineItem.LedgerEventPill,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val amountColor = if (item.isPositive) colors.positive else colors.negative
  val badgeBg = if (item.isPositive) colors.positiveSoft else colors.negativeSoft
  val badgeIcon = if (item.isPositive) R.drawable.ic_v2_down else R.drawable.ic_v2_up

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp, vertical = 2.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(16.dp),
      color = colors.card,
      border = BorderStroke(1.dp, colors.cardBorder),
      shadowElevation = if (colors.isDark) 3.dp else 1.dp,
      modifier = Modifier
        .widthIn(max = 320.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(
          enabled = item.entryId != null,
          role = Role.Button,
          onClick = onClick,
        ),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(badgeBg),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(badgeIcon),
            contentDescription = null,
            tint = amountColor,
            modifier = Modifier.size(12.dp),
          )
        }
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Text(
            text = buildAnnotatedString {
              withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = colors.textPrimary)) {
                append(item.actorName)
              }
              append(" · ${item.summary}")
              if (!item.amountText.isNullOrBlank()) {
                append(" ")
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold, color = amountColor)) {
                  append(item.amountText)
                }
              }
            },
            style = MaterialTheme.typography.bodySmall.copy(
              fontSize = 11.5.sp,
              lineHeight = 15.5.sp,
            ).tabular(),
            color = colors.textMuted,
          )
          Text(
            text = item.timeLabel,
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 9.5.sp,
              lineHeight = 12.sp,
              fontWeight = FontWeight.Medium,
              letterSpacing = 0.sp,
            ),
            color = colors.textSubtle,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BubbleMessageRow(
  item: ChatTimelineItem.MessageItem,
  photoModel: Any?,
  photoUrls: Map<String, String>,
  isHighlighted: Boolean,
  isSelected: Boolean = false,
  jumpPulseNonce: Int = 0,
  onSelectedBubbleBounds: ((Rect) -> Unit)? = null,
  onRowTapWhenSelected: (() -> Unit)? = null,
  onPhotoClick: (String) -> Unit,
  onPhotoFailed: (String) -> Unit,
  onFileClick: (ChatFileAttachmentUi) -> Unit,
  onReplyClick: (String) -> Unit,
  onReactionClick: (String) -> Unit,
  onOpenActions: (() -> Unit)?,
  onLongPress: () -> Unit,
  onEntryClick: (String) -> Unit,
  onRetryClick: () -> Unit,
  onReceiptsClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val pulseScale = remember { Animatable(1f) }
  LaunchedEffect(isHighlighted, jumpPulseNonce) {
    if (isHighlighted) {
      pulseScale.snapTo(1.015f)
      pulseScale.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
      )
    } else {
      pulseScale.snapTo(1f)
    }
  }
  val highlightModifier = when {
    isHighlighted -> {
      Modifier
        .graphicsLayer {
          scaleX = pulseScale.value
          scaleY = pulseScale.value
        }
        .clip(RoundedCornerShape(16.dp))
        .background(colors.project.primarySoft.copy(alpha = 0.50f))
        .border(1.5.dp, colors.project.primary, RoundedCornerShape(16.dp))
        .padding(6.dp)
    }
    isSelected -> {
      Modifier
        .clip(RoundedCornerShape(16.dp))
        .background(colors.project.primarySoft.copy(alpha = 0.42f))
        .padding(6.dp)
    }
    else -> Modifier
  }
  val measureSelectedModifier = if (onSelectedBubbleBounds != null) {
    Modifier.onGloballyPositioned { coords -> onSelectedBubbleBounds.invoke(coords.boundsInRoot()) }
  } else {
    Modifier
  }
  val hasReceipts = item.isMine &&
    item.deliveryStatus in setOf(ChatDeliveryStatus.SENT, ChatDeliveryStatus.DELIVERED, ChatDeliveryStatus.SEEN)
  val resolvedPhotos = remember(item.photos, item.photoKey, item.localPhotoPath, photoModel, photoUrls) {
    if (item.photos.isNotEmpty()) {
      item.photos.map { p ->
        val model: Any? = p.localPath?.let(::File) ?: p.key?.let { photoUrls[it] }
        Triple(model, p.key, (model as? File)?.absolutePath ?: model as? String)
      }
    } else if (item.photoKey != null || item.localPhotoPath != null) {
      listOf(Triple(photoModel, item.photoKey, (photoModel as? File)?.absolutePath ?: photoModel as? String))
    } else {
      emptyList()
    }
  }
  val resolvedFiles = remember(item.fileAttachments, item.fileAttachment) {
    item.fileAttachments.ifEmpty { listOfNotNull(item.fileAttachment) }
  }

  if (item.isMine) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .then(highlightModifier),
      horizontalAlignment = Alignment.End,
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = 18.dp,
        bottomEnd = 6.dp,
      )
      val hasReactions = item.reactions.isNotEmpty()
      Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = if (hasReactions) Arrangement.spacedBy((-10).dp) else Arrangement.Top,
      ) {
        Box(
          modifier = Modifier
            .widthIn(max = 290.dp)
            .then(measureSelectedModifier)
            .shadow(
              elevation = if (colors.isDark) 6.dp else 2.dp,
              shape = shape,
              ambientColor = colors.project.primary.copy(alpha = 0.22f),
              spotColor = colors.project.primary.copy(alpha = 0.26f),
            )
            .clip(shape)
            .background(colors.project.buttonGradient)
            .combinedClickable(
              onClick = {
                when {
                  onRowTapWhenSelected != null -> onRowTapWhenSelected()
                  item.deliveryStatus == ChatDeliveryStatus.FAILED -> onRetryClick()
                  hasReceipts -> onReceiptsClick()
                }
              },
              onLongClick = onLongPress,
            )
            .padding(
              start = 12.dp,
              end = 12.dp,
              top = 10.dp,
              bottom = if (hasReactions) 14.dp else 10.dp,
            ),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item.replyTo?.let { reply ->
              ReplyQuoteBlock(
                reply = reply,
                isMine = true,
                onClick = { onReplyClick(reply.messageId) },
              )
            }
            if (resolvedPhotos.isNotEmpty()) {
              ChatPhotoGrid(
                photos = resolvedPhotos,
                onPhotoClick = onPhotoClick,
                onPhotoFailed = onPhotoFailed,
              )
            }
            resolvedFiles.forEach { file ->
              ChatFileAttachmentCard(
                file = file,
                isMine = true,
                onClick = { onFileClick(file) },
              )
            }
            if (item.content.isNotBlank()) {
              Text(
                text = buildMentionAnnotatedText(
                  content = item.content,
                  knownNames = item.mentionHighlightNames,
                  myFullName = item.myFullName,
                  highlightAll = item.mentionsAll || item.content.contains("@all", ignoreCase = true),
                  isMine = true,
                  colors = colors,
                ),
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontSize = 12.5.sp,
                  lineHeight = 18.sp,
                ),
                color = Color.White,
              )
            }
            item.referencedEntry?.let { entry ->
              ReferencedEntryCard(
                entry = entry,
                isMine = true,
                onClick = { onEntryClick(entry.id) },
              )
            }
            if (item.isPinned || item.isBookmarked) {
              Row(
                modifier = Modifier.align(Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                if (item.isPinned) {
                  Icon(
                    painter = painterResource(R.drawable.ic_pin_filled),
                    contentDescription = "Pinned",
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(12.dp),
                  )
                }
                if (item.isBookmarked) {
                  Icon(
                    painter = painterResource(R.drawable.ic_bookmark_filled),
                    contentDescription = "Bookmarked",
                    tint = colors.warningHighlight,
                    modifier = Modifier.size(12.dp),
                  )
                }
              }
            }
          }
        }

        if (hasReactions) {
          MessageReactionsRow(
            reactions = item.reactions,
            alignEnd = true,
            onToggle = onReactionClick,
            onOpenActions = onOpenActions,
            modifier = Modifier
              .zIndex(1f)
              .padding(end = 10.dp),
          )
        }
      }

      Row(
        modifier = Modifier.padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = item.timeLabel,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
          ),
          color = colors.textSubtle,
        )
        DeliveryTick(status = item.deliveryStatus)
      }

      DeliveryCaption(
        status = item.deliveryStatus,
        seenByNames = item.seenByNames,
        onRetryClick = onRetryClick,
        onClick = if (hasReceipts) onReceiptsClick else null,
      )
    }
  } else {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .then(highlightModifier),
      horizontalArrangement = Arrangement.Start,
      verticalAlignment = Alignment.Bottom,
    ) {
      val hasReactions = item.reactions.isNotEmpty()
      PartnerAvatar(
        name = item.senderName,
        avatarUrl = item.senderAvatarUrl,
        size = 28.dp,
        modifier = Modifier.padding(bottom = if (hasReactions) 8.dp else 0.dp),
      )
      Spacer(modifier = Modifier.width(8.dp))
      Column(
        modifier = Modifier.widthIn(max = 300.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.senderShortName,
            style = MaterialTheme.typography.labelSmall.copy(
              fontSize = 10.5.sp,
              lineHeight = 14.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 0.sp,
            ),
            color = colors.textMuted,
          )
          if (item.mentionsMe) {
            Text(
              text = stringResource(R.string.chat_mention_you_pill),
              style = MaterialTheme.typography.labelSmall,
              color = colors.project.primaryText,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(colors.project.primarySoft)
                .padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
        val shape = RoundedCornerShape(
          topStart = 18.dp,
          topEnd = 18.dp,
          bottomEnd = 18.dp,
          bottomStart = 6.dp,
        )
        Column(
          horizontalAlignment = Alignment.Start,
          verticalArrangement = if (hasReactions) Arrangement.spacedBy((-10).dp) else Arrangement.Top,
        ) {
          CoShareCard(
            shape = shape,
            border = if (item.mentionsMe) BorderStroke(1.5.dp, colors.project.primaryBorder) else null,
            modifier = measureSelectedModifier.combinedClickable(
              onClick = { onRowTapWhenSelected?.invoke() },
              onLongClick = onLongPress,
            ),
          ) {
            Column(
              modifier = Modifier.padding(
                start = 12.dp,
                end = 12.dp,
                top = 10.dp,
                bottom = if (hasReactions) 14.dp else 10.dp,
              ),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              item.replyTo?.let { reply ->
                ReplyQuoteBlock(
                  reply = reply,
                  isMine = false,
                  onClick = { onReplyClick(reply.messageId) },
                )
              }
              if (resolvedPhotos.isNotEmpty()) {
                ChatPhotoGrid(
                  photos = resolvedPhotos,
                  onPhotoClick = onPhotoClick,
                  onPhotoFailed = onPhotoFailed,
                )
              }
              resolvedFiles.forEach { file ->
                ChatFileAttachmentCard(
                  file = file,
                  isMine = false,
                  onClick = { onFileClick(file) },
                )
              }
              if (item.content.isNotBlank()) {
                Text(
                  text = buildMentionAnnotatedText(
                    content = item.content,
                    knownNames = item.mentionHighlightNames,
                    myFullName = item.myFullName,
                    highlightAll = item.mentionsAll || item.content.contains("@all", ignoreCase = true),
                    isMine = false,
                    colors = colors,
                  ),
                  style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                  ),
                  color = colors.textPrimary,
                )
              }
              item.referencedEntry?.let { entry ->
                ReferencedEntryCard(
                  entry = entry,
                  onClick = { onEntryClick(entry.id) },
                )
              }
              if (item.isPinned || item.isBookmarked) {
                Row(
                  modifier = Modifier.align(Alignment.End),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  if (item.isPinned) {
                    Icon(
                      painter = painterResource(R.drawable.ic_pin_filled),
                      contentDescription = "Pinned",
                      tint = colors.project.primaryText,
                      modifier = Modifier.size(12.dp),
                    )
                  }
                  if (item.isBookmarked) {
                    Icon(
                      painter = painterResource(R.drawable.ic_bookmark_filled),
                      contentDescription = "Bookmarked",
                      tint = colors.warning,
                      modifier = Modifier.size(12.dp),
                    )
                  }
                }
              }
            }
          }
          if (hasReactions) {
            MessageReactionsRow(
              reactions = item.reactions,
              alignEnd = false,
              onToggle = onReactionClick,
              onOpenActions = onOpenActions,
              modifier = Modifier
                .zIndex(1f)
                .padding(start = 10.dp),
            )
          }
        }
        Text(
          text = item.timeLabel,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.5.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.sp,
          ),
          color = colors.textSubtle,
          modifier = Modifier.padding(start = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun ChatPhotoGrid(
  photos: List<Triple<Any?, String?, String?>>,
  onPhotoClick: (String) -> Unit,
  onPhotoFailed: (String) -> Unit,
) {
  if (photos.size == 1) {
    val (model, key, viewerPath) = photos.first()
    ChatPhoto(
      model = model,
      cacheKey = key,
      onClick = { if (viewerPath != null) onPhotoClick(viewerPath) },
      onFailed = { if (key != null) onPhotoFailed(key) },
    )
    return
  }
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    photos.chunked(2).forEach { rowPhotos ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        rowPhotos.forEach { (model, key, viewerPath) ->
          Box(
            modifier = Modifier
              .weight(1f)
              .aspectRatio(1f),
          ) {
            ChatPhoto(
              model = model,
              cacheKey = key,
              onClick = { if (viewerPath != null) onPhotoClick(viewerPath) },
              onFailed = { if (key != null) onPhotoFailed(key) },
              compactHeight = true,
            )
          }
        }
        if (rowPhotos.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun ReplyQuoteBlock(
  reply: ChatReplyPreviewUi,
  isMine: Boolean,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val bg = if (isMine) Color.White.copy(alpha = 0.16f) else colors.surfaceSoft
  val bar = if (isMine) Color.White.copy(alpha = 0.7f) else colors.project.primary
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .clickable(role = Role.Button, onClick = onClick)
      .padding(horizontal = 9.dp, vertical = 7.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier = Modifier
        .width(3.dp)
        .height(28.dp)
        .clip(RoundedCornerShape(2.dp))
        .background(bar),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = reply.senderName,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = if (isMine) Color.White else colors.project.primaryText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = reply.snippet,
        style = MaterialTheme.typography.labelSmall,
        color = if (isMine) Color.White.copy(alpha = 0.85f) else colors.textMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun ChatFileAttachmentCard(
  file: ChatFileAttachmentUi,
  isMine: Boolean,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val bg = if (isMine) Color.White.copy(alpha = 0.16f) else colors.surfaceSoft
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(bg)
      .clickable(enabled = file.key.isNotBlank(), role = Role.Button, onClick = onClick)
      .padding(horizontal = 10.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    ChatFileTypeTile(fileName = file.name, isOnGradient = isMine)
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = file.name,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = if (isMine) Color.White else colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (file.sizeLabel.isNotBlank()) {
        Text(
          text = file.sizeLabel,
          style = MaterialTheme.typography.labelSmall,
          color = if (isMine) Color.White.copy(alpha = 0.8f) else colors.textMuted,
        )
      }
    }
    Icon(
      painter = painterResource(R.drawable.ic_open_external),
      contentDescription = null,
      tint = if (isMine) Color.White.copy(alpha = 0.9f) else colors.project.primaryText,
      modifier = Modifier.size(15.dp),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MessageReactionsRow(
  reactions: List<ChatReactionUi>,
  alignEnd: Boolean,
  onToggle: (String) -> Unit,
  onOpenActions: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val activeBg = remember(colors) { colors.project.primarySoft.compositeOver(colors.card) }
  FlowRow(
    horizontalArrangement = if (alignEnd) Arrangement.spacedBy(5.dp, Alignment.End) else Arrangement.spacedBy(5.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
    itemVerticalAlignment = Alignment.CenterVertically,
    modifier = modifier,
  ) {
    reactions.forEach { reaction ->
      Surface(
        shape = CircleShape,
        color = if (reaction.reactedByMe) activeBg else colors.card,
        border = BorderStroke(
          width = if (reaction.reactedByMe) 1.25.dp else 1.dp,
          color = if (reaction.reactedByMe) colors.project.primary else colors.surfaceBorder,
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
          .heightIn(min = 24.dp)
          .clip(CircleShape)
          .clickable(role = Role.Button) { onToggle(reaction.emoji) },
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = reaction.emoji,
            style = MaterialTheme.typography.labelSmall,
          )
          if (reaction.count > 0) {
            Text(
              text = reaction.count.toString(),
              style = MaterialTheme.typography.labelSmall.tabular(),
              color = if (reaction.reactedByMe) colors.project.primaryText else colors.textPrimary,
              fontWeight = if (reaction.reactedByMe) FontWeight.Bold else FontWeight.SemiBold,
            )
          }
        }
      }
    }
    if (onOpenActions != null) {
      Surface(
        shape = CircleShape,
        color = colors.card,
        border = BorderStroke(1.dp, colors.surfaceBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
          .size(24.dp)
          .clip(CircleShape)
          .clickable(role = Role.Button, onClick = onOpenActions),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            painter = painterResource(R.drawable.ic_smile_plus),
            contentDescription = stringResource(R.string.chat_add_reaction_cd),
            tint = colors.textMuted,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ReferencedEntryCard(
  entry: ChatReferencedEntryUi,
  isMine: Boolean = false,
  onClick: () -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(12.dp),
    color = if (isMine) colors.card else colors.surfaceSoft,
    border = BorderStroke(1.dp, if (isMine) colors.cardBorder else colors.surfaceBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 8.dp),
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
          painter = painterResource(if (entry.isPositive) R.drawable.ic_v2_down else R.drawable.ic_v2_up),
          contentDescription = null,
          tint = if (entry.isPositive) colors.project.primaryText else colors.negative,
          modifier = Modifier.size(13.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.title,
          style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
          ),
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = entry.subtitle,
          style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 0.sp,
          ),
          color = colors.textMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = entry.amountText,
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = 11.5.sp,
          lineHeight = 15.sp,
        ).tabular(),
        fontWeight = FontWeight.ExtraBold,
        color = if (entry.isPositive) colors.positive else colors.negative,
        maxLines = 1,
        softWrap = false,
      )
    }
  }
}

@Composable
private fun UnreadDividerRow(count: Int) {
  val colors = CoShareTheme.colors
  Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
    Surface(
      shape = CircleShape,
      color = colors.project.primarySoft,
      border = BorderStroke(1.dp, colors.project.primaryBorder),
    ) {
      Text(
        text = pluralStringResource(R.plurals.chat_new_messages, count, count),
        style = MaterialTheme.typography.labelSmall.copy(
          fontSize = 10.5.sp,
          lineHeight = 14.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.sp,
        ),
        color = colors.project.primaryText,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
      )
    }
  }
}

@Composable
private fun JumpToMentionButton(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val colors = CoShareTheme.colors
  val cd = stringResource(R.string.chat_jump_to_mention)
  Box(modifier = modifier) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = colors.project.primarySoft,
      shadowElevation = 6.dp,
      border = BorderStroke(1.5.dp, colors.project.primaryBorder),
      modifier = Modifier
        .size(44.dp)
        .semantics { contentDescription = cd },
    ) {
      Box(contentAlignment = Alignment.Center) {
        Text(
          text = "@",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = colors.project.primaryText,
        )
      }
    }
    if (count > 0) {
      Text(
        text = if (count > 99) "99+" else count.toString(),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = 6.dp, y = (-6).dp)
          .clip(RoundedCornerShape(50))
          .background(colors.project.primary)
          .padding(horizontal = 6.dp, vertical = 1.dp),
      )
    }
  }
}

@Composable
private fun JumpToLatestButton(unread: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
  val colors = CoShareTheme.colors
  Box(modifier = modifier) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = colors.card,
      shadowElevation = 6.dp,
      border = BorderStroke(1.dp, colors.surfaceBorder),
      modifier = Modifier.size(44.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          painter = painterResource(R.drawable.ic_v2_down),
          contentDescription = stringResource(R.string.chat_jump_to_latest),
          tint = colors.textPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    if (unread > 0) {
      Text(
        text = if (unread > 99) "99+" else unread.toString(),
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .offset(x = 6.dp, y = (-6).dp)
          .clip(RoundedCornerShape(50))
          .background(colors.project.primary)
          .padding(horizontal = 6.dp, vertical = 1.dp),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MessageReceiptsDialog(
  message: ChatTimelineItem.MessageItem,
  onDismiss: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val sheetState = rememberBottomSheetState(
    initialValue = SheetValue.Hidden,
    enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = colors.card,
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    dragHandle = { CoShareSheetDragHandle() },
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.chat_receipts_title),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.ExtraBold,
        color = colors.textPrimary,
      )
      ReceiptGroup(stringResource(R.string.chat_receipts_sent), listOf(message.timeLabel))
      ReceiptGroup(stringResource(R.string.chat_receipts_seen), message.seenBy)
      ReceiptGroup(stringResource(R.string.chat_receipts_delivered), message.deliveredOnlyTo)
      Surface(
        onClick = onDismiss,
        shape = CircleShape,
        color = colors.surfaceSoft,
        border = BorderStroke(1.dp, colors.surfaceBorder),
        modifier = Modifier
          .fillMaxWidth()
          .height(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = stringResource(R.string.chat_receipts_close),
            style = MaterialTheme.typography.labelLarge,
            color = colors.textPrimary,
          )
        }
      }
    }
  }
}

@Composable
private fun ReceiptGroup(title: String, names: List<String>) {
  val colors = CoShareTheme.colors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.surfaceSoft,
    border = BorderStroke(1.dp, colors.surfaceBorder),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
        color = colors.textMuted,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = if (names.isEmpty()) stringResource(R.string.chat_receipts_nobody) else names.joinToString("\n"),
        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
        color = colors.textPrimary,
      )
    }
  }
}

@Composable
private fun DeliveryCaption(
  status: ChatDeliveryStatus,
  seenByNames: String?,
  onRetryClick: () -> Unit,
  onClick: (() -> Unit)? = null,
) {
  val colors = CoShareTheme.colors
  val tap = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
  when {
    status == ChatDeliveryStatus.FAILED -> {
      Text(
        text = stringResource(R.string.chat_status_failed),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp),
        color = colors.negative,
        modifier = Modifier.clickable(role = Role.Button, onClick = onRetryClick),
      )
    }
    status == ChatDeliveryStatus.SENDING -> {
      Text(
        text = stringResource(R.string.chat_status_sending),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp),
        color = colors.textSubtle,
      )
    }
    !seenByNames.isNullOrBlank() -> {
      Text(
        text = stringResource(R.string.chat_seen_by, seenByNames),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp),
        color = colors.textSubtle,
        modifier = tap,
      )
    }
    else -> Unit
  }
}

@Composable
private fun DeliveryTick(status: ChatDeliveryStatus) {
  val colors = CoShareTheme.colors
  when (status) {
    ChatDeliveryStatus.SENDING -> Text(
      text = "…",
      style = MaterialTheme.typography.labelSmall,
      color = colors.textSubtle,
    )
    ChatDeliveryStatus.SENT -> Icon(
      painter = painterResource(R.drawable.ic_v2_check),
      contentDescription = null,
      tint = colors.textSubtle,
      modifier = Modifier.size(13.dp),
    )
    ChatDeliveryStatus.DELIVERED,
    ChatDeliveryStatus.SEEN,
    -> Icon(
      painter = painterResource(R.drawable.ic_receipts_check),
      contentDescription = null,
      tint = if (status == ChatDeliveryStatus.SEEN) colors.project.primaryText else colors.textSubtle,
      modifier = Modifier.size(14.dp),
    )
    ChatDeliveryStatus.FAILED -> Text(
      text = "!",
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = colors.negative,
    )
  }
}

@Composable
private fun ChatComposerBar(
  uiState: ProjectChatUiState,
  onAction: (ProjectChatAction) -> Unit,
) {
  val colors = CoShareTheme.colors
  var textFieldValue by remember {
    mutableStateOf(
      TextFieldValue(
        text = uiState.composerText,
        selection = TextRange(uiState.composerCursorPosition.coerceIn(0, uiState.composerText.length)),
      ),
    )
  }
  LaunchedEffect(uiState.composerEditNonce) {
    if (uiState.composerEditNonce > 0 || textFieldValue.text != uiState.composerText) {
      val clamped = uiState.composerCursorPosition.coerceIn(0, uiState.composerText.length)
      textFieldValue = TextFieldValue(
        text = uiState.composerText,
        selection = TextRange(clamped),
      )
    }
  }
  val mentionVisualTransformation = remember(
    uiState.mentionHighlightNames,
    colors.project.primaryText,
    colors.project.primarySoft,
  ) {
    VisualTransformation { input ->
      TransformedText(
        text = buildComposerMentionAnnotatedText(
          input = input,
          knownNames = uiState.mentionHighlightNames,
          colors = colors,
        ),
        offsetMapping = OffsetMapping.Identity,
      )
    }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .background(
        androidx.compose.ui.graphics.Brush.verticalGradient(
          colors = listOf(Color.Transparent, colors.canvas.copy(alpha = 0.86f), colors.canvas),
        ),
      ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding(),
    ) {
      if (uiState.canSend && uiState.mentionSuggestions.isNotEmpty()) {
        CoShareAdaptiveContainer(
          maxContentWidth = 960.dp,
          fillHeight = false,
          modifier = Modifier.fillMaxWidth(),
        ) {
          MentionSuggestionsCard(
            suggestions = uiState.mentionSuggestions,
            onSelect = { onAction(ProjectChatAction.SelectMention(it)) },
          )
        }
      }

      CoShareAdaptiveContainer(
        maxContentWidth = 960.dp,
        fillHeight = false,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          if (!uiState.canSend) {
            Text(
              text = stringResource(R.string.chat_permission_read_only),
              style = MaterialTheme.typography.labelMedium,
              color = colors.textMuted,
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
            return@Column
          }

      uiState.replyingTo?.let { reply ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.project.primaryBorder),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .width(3.dp)
                  .height(26.dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(colors.project.primary),
              )
              Icon(
                painter = painterResource(R.drawable.ic_reply),
                contentDescription = null,
                tint = colors.project.primaryText,
                modifier = Modifier.size(14.dp),
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Replying to ${reply.senderName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.project.primaryText,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = reply.snippet,
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.textMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Icon(
                painter = painterResource(R.drawable.ic_v2_x),
                contentDescription = "Cancel reply",
                tint = colors.textMuted,
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape)
                  .clickable(role = Role.Button) { onAction(ProjectChatAction.CancelReply) },
              )
            }
          }
        }
      }

      val pendingFilesList = uiState.pendingFiles.ifEmpty { listOfNotNull(uiState.pendingFile) }
      if (pendingFilesList.isNotEmpty()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          pendingFilesList.forEachIndexed { idx, file ->
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = colors.project.primarySoft,
              border = BorderStroke(1.dp, colors.project.primaryBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_file),
                  contentDescription = null,
                  tint = colors.project.primaryText,
                  modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = file.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.project.primaryText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (file.sizeLabel.isNotBlank()) {
                    Text(
                      text = "${file.sizeLabel} · ${idx + 1}/${pendingFilesList.size} (max 3)",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.textMuted,
                    )
                  }
                }
                Icon(
                  painter = painterResource(R.drawable.ic_v2_x),
                  contentDescription = "Remove file",
                  tint = colors.project.primaryText,
                  modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                      onAction(ProjectChatAction.RemovePendingFileAt(idx))
                    },
                )
              }
            }
          }
        }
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
            shape = RoundedCornerShape(14.dp),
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
                painter = painterResource(R.drawable.ic_v2_x),
                contentDescription = stringResource(R.string.chat_remove_attachment_cd),
                tint = colors.project.primaryText,
                modifier = Modifier
                  .size(18.dp)
                  .clip(CircleShape)
                  .clickable(role = Role.Button) { onAction(ProjectChatAction.SelectAttachment(null)) },
              )
            }
          }
        }
      }

      val pendingPhotosList = uiState.pendingPhotoPaths.ifEmpty { listOfNotNull(uiState.pendingPhotoPath) }
      if (pendingPhotosList.isNotEmpty()) {
        LazyRow(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          itemsIndexed(pendingPhotosList) { idx, path ->
            Box(modifier = Modifier.size(60.dp)) {
              AsyncImage(
                model = File(path),
                contentDescription = stringResource(R.string.chat_photo_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                  .fillMaxSize()
                  .clip(RoundedCornerShape(10.dp))
                  .background(colors.surfaceSoft),
              )
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(2.dp)
                  .size(20.dp)
                  .clip(CircleShape)
                  .background(Color.Black.copy(alpha = 0.65f))
                  .clickable(role = Role.Button) {
                    onAction(ProjectChatAction.RemovePendingPhotoAt(idx))
                  },
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  painter = painterResource(R.drawable.ic_v2_x),
                  contentDescription = stringResource(R.string.chat_remove_attachment_cd),
                  tint = Color.White,
                  modifier = Modifier.size(12.dp),
                )
              }
            }
          }
          item {
            Text(
              text = "${pendingPhotosList.size}/5",
              style = MaterialTheme.typography.labelSmall,
              color = colors.textMuted,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.card,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = if (colors.isDark) 8.dp else 4.dp,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            onClick = { onAction(ProjectChatAction.OpenAttachSheet(true)) },
            shape = CircleShape,
            color = if (uiState.pendingPhotoPath != null) colors.project.primarySoft else colors.surfaceSoft,
            modifier = Modifier.size(34.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                painter = painterResource(R.drawable.ic_v2_clip),
                contentDescription = stringResource(R.string.chat_attach_entry_cd),
                tint = if (uiState.pendingPhotoPath != null) colors.project.primaryText else colors.textMuted,
                modifier = Modifier.size(16.dp),
              )
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 34.dp)
              .padding(horizontal = 6.dp, vertical = 6.dp),
            contentAlignment = Alignment.CenterStart,
          ) {
            if (textFieldValue.text.isEmpty()) {
              Text(
                text = stringResource(R.string.chat_composer_placeholder),
                style = MaterialTheme.typography.bodyMedium.copy(
                  fontSize = 12.5.sp,
                  lineHeight = 18.sp,
                ),
                color = colors.textSubtle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            BasicTextField(
              value = textFieldValue,
              onValueChange = { next ->
                textFieldValue = next
                onAction(ProjectChatAction.UpdateComposer(next.text, next.selection.end))
              },
              textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = colors.textPrimary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
              ),
              cursorBrush = SolidColor(colors.project.primary),
              visualTransformation = mentionVisualTransformation,
              maxLines = 4,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
              keyboardActions = KeyboardActions(onSend = { onAction(ProjectChatAction.SendMessage) }),
              modifier = Modifier.fillMaxWidth(),
            )
          }

          val canSubmit = uiState.composerText.isNotBlank() ||
            pendingPhotosList.isNotEmpty() ||
            pendingFilesList.isNotEmpty()
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(colors.project.buttonGradient)
              .alpha(if (canSubmit) 1f else 0.45f)
              .clickable(enabled = canSubmit, role = Role.Button) {
                onAction(ProjectChatAction.SendMessage)
              },
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_v2_send),
              contentDescription = stringResource(R.string.chat_send_button),
              tint = Color.White,
              modifier = Modifier.size(16.dp),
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
private fun MentionSuggestionsCard(
  suggestions: List<ChatMentionSuggestionUi>,
  onSelect: (ChatMentionSuggestionUi) -> Unit,
) {
  val colors = CoShareTheme.colors
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = colors.card,
    border = BorderStroke(1.dp, colors.cardBorder),
    shadowElevation = 4.dp,
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 10.dp, vertical = 6.dp),
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(max = 200.dp),
      contentPadding = PaddingValues(vertical = 4.dp),
    ) {
      items(
        items = suggestions,
        key = { it.stableKey },
      ) { suggestion ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { onSelect(suggestion) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (suggestion) {
            is ChatMentionSuggestionUi.All -> {
              Box(
                modifier = Modifier
                  .size(32.dp)
                  .clip(CircleShape)
                  .background(colors.project.primarySoft),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "@",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = colors.project.primaryText,
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.chat_mention_all_title),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = colors.textPrimary,
                )
                Text(
                  text = stringResource(R.string.chat_mention_all_sub, suggestion.partnerCount),
                  style = MaterialTheme.typography.labelSmall,
                  color = colors.textMuted,
                )
              }
              Text(
                text = ChatMentions.ALL_HANDLE,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.project.primaryText,
              )
            }
            is ChatMentionSuggestionUi.Member -> {
              PartnerAvatar(
                name = suggestion.fullName,
                avatarUrl = suggestion.avatarUrl,
                size = 32.dp,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = suggestion.fullName,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = colors.textPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (suggestion.roleName.isNotBlank()) {
                  Text(
                    text = suggestion.roleName,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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

private sealed interface ChatRichSpan {
  val start: Int
  val end: Int
  data class Mention(override val start: Int, override val end: Int, val isSelfOrAll: Boolean) : ChatRichSpan
  data class Link(override val start: Int, override val end: Int, val url: String) : ChatRichSpan
}

private fun buildMentionAnnotatedText(
  content: String,
  knownNames: List<String>,
  myFullName: String?,
  highlightAll: Boolean,
  isMine: Boolean,
  colors: CoShareColors,
): AnnotatedString {
  val mentionSpans = ChatMentions.findMentionSpans(
    content = content,
    knownNames = knownNames,
    selfNames = setOfNotNull(myFullName),
    highlightAll = highlightAll,
  )
  val linkSpans = ChatLinks.extractSpans(content)
  if (mentionSpans.isEmpty() && linkSpans.isEmpty()) return AnnotatedString(content)

  val merged = buildList {
    mentionSpans.forEach { add(ChatRichSpan.Mention(it.start, it.end, it.isSelfOrAll)) }
    linkSpans.forEach { link ->
      val overlapsMention = mentionSpans.any { link.start < it.end && it.start < link.end }
      if (!overlapsMention) add(ChatRichSpan.Link(link.start, link.end, link.url))
    }
  }.sortedBy { it.start }

  return buildAnnotatedString {
    var cursor = 0
    merged.forEach { span ->
      if (span.start < cursor) return@forEach
      if (span.start > cursor) {
        append(content.substring(cursor, span.start))
      }
      when (span) {
        is ChatRichSpan.Mention -> {
          val style = if (isMine) {
            SpanStyle(
              fontWeight = FontWeight.Bold,
              color = Color.White,
              background = Color.White.copy(alpha = 0.22f),
            )
          } else {
            SpanStyle(
              fontWeight = if (span.isSelfOrAll) FontWeight.Bold else FontWeight.SemiBold,
              color = colors.project.primaryText,
              background = colors.project.primarySoft,
            )
          }
          withStyle(style) {
            append(content.substring(span.start, span.end))
          }
        }
        is ChatRichSpan.Link -> {
          val linkColor = if (isMine) colors.onGradientLink else colors.project.primaryText
          withLink(
            LinkAnnotation.Url(
              url = span.url,
              styles = TextLinkStyles(
                style = SpanStyle(
                  color = linkColor,
                  textDecoration = TextDecoration.Underline,
                  fontWeight = FontWeight.Medium,
                ),
              ),
            ),
          ) {
            append(content.substring(span.start, span.end))
          }
        }
      }
      cursor = span.end
    }
    if (cursor < content.length) {
      append(content.substring(cursor))
    }
  }
}

internal fun buildComposerMentionAnnotatedText(
  input: AnnotatedString,
  knownNames: List<String>,
  colors: CoShareColors,
): AnnotatedString {
  val spans = ChatMentions.findMentionSpans(
    content = input.text,
    knownNames = knownNames,
    selfNames = emptySet(),
    highlightAll = true,
  )
  if (spans.isEmpty()) return input

  return buildAnnotatedString {
    append(input)
    spans.forEach { span ->
      addStyle(
        style = SpanStyle(
          fontWeight = if (span.isSelfOrAll) FontWeight.Bold else FontWeight.SemiBold,
          color = colors.project.primaryText,
          background = colors.project.primarySoft,
        ),
        start = span.start,
        end = span.end,
      )
    }
  }
}

@Composable
private fun ProjectChatSkeleton() {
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
    ShimmerFillRows(modifier = Modifier.weight(1f))
  }
}

@PreviewLightDark
@Composable
private fun ProjectChatBlendedPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    ProjectChatScreen(
      uiState = sampleChatPreviewState(),
      onAction = {},
      onBackClick = {},
    )
  }
}

@PreviewLightDark
@Composable
private fun ProjectChatMentionPickerPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    ProjectChatScreen(
      uiState = sampleChatPreviewState().copy(
        composerText = "Hey @Rahim Uddin and @",
        composerCursorPosition = 22,
        mentionHighlightNames = listOf("Rahim Uddin", "Karim Mia"),
        mentionSuggestions = listOf(
          ChatMentionSuggestionUi.All(partnerCount = 2),
          ChatMentionSuggestionUi.Member(
            userId = "u2",
            fullName = "Rahim Uddin",
            avatarUrl = null,
            roleName = "Partner",
          ),
          ChatMentionSuggestionUi.Member(
            userId = "u3",
            fullName = "Karim Mia",
            avatarUrl = null,
            roleName = "Partner",
          ),
        ),
      ),
      onAction = {},
      onBackClick = {},
    )
  }
}

private val QUICK_REACTION_EMOJIS = listOf("👍", "❤️", "😂", "😮", "🙏", "✅", "🎉", "🔥")

@Composable
private fun ChatSelectionTopBar(
  message: ChatTimelineItem.MessageItem,
  hasReceipts: Boolean,
  onClearSelection: () -> Unit,
  onReply: () -> Unit,
  onToggleBookmark: () -> Unit,
  onTogglePin: () -> Unit,
  onCopy: () -> Unit,
  onShowReceipts: () -> Unit,
) {
  val colors = CoShareTheme.colors
  val bookmarkCd = stringResource(
    if (message.isBookmarked) R.string.chat_action_bookmark_remove_title else R.string.chat_action_bookmark_add_title,
  )
  val pinCd = stringResource(
    if (message.isPinned) R.string.chat_action_pin_remove_title else R.string.chat_action_pin_add_title,
  )
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(colors.card)
      .statusBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClearSelection),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_v2_back),
            contentDescription = stringResource(R.string.chat_selection_clear_cd),
            tint = colors.textPrimary,
            modifier = Modifier.size(20.dp),
          )
        }
        Text(
          text = "1",
          style = MaterialTheme.typography.titleMedium.tabular(),
          fontWeight = FontWeight.Bold,
          color = colors.textPrimary,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        SelectionAppBarIconButton(
          iconRes = R.drawable.ic_reply,
          contentDescription = stringResource(R.string.chat_action_reply_title),
          tint = colors.textPrimary,
          onClick = onReply,
        )
        SelectionAppBarIconButton(
          iconRes = if (message.isBookmarked) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
          contentDescription = bookmarkCd,
          tint = if (message.isBookmarked) colors.warning else colors.textPrimary,
          onClick = onToggleBookmark,
        )
        SelectionAppBarIconButton(
          iconRes = if (message.isPinned) R.drawable.ic_pin_filled else R.drawable.ic_pin,
          contentDescription = pinCd,
          tint = if (message.isPinned) colors.project.primaryText else colors.textPrimary,
          onClick = onTogglePin,
        )
        if (message.content.isNotBlank()) {
          SelectionAppBarIconButton(
            iconRes = R.drawable.ic_v2_copy,
            contentDescription = stringResource(R.string.chat_action_copy_title),
            tint = colors.textPrimary,
            onClick = onCopy,
          )
        }
        if (hasReceipts) {
          SelectionAppBarIconButton(
            iconRes = R.drawable.ic_receipts_check,
            contentDescription = stringResource(R.string.chat_action_info_title),
            tint = colors.textPrimary,
            onClick = onShowReceipts,
          )
        }
      }
    }
    CoShareDivider()
  }
}

@Composable
private fun SelectionAppBarIconButton(
  iconRes: Int,
  contentDescription: String,
  tint: Color,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(38.dp)
      .clip(CircleShape)
      .clickable(role = Role.Button, onClick = onClick)
      .semantics { this.contentDescription = contentDescription },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      painter = painterResource(iconRes),
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(19.dp),
    )
  }
}

@Composable
private fun ChatFloatingReactionBar(
  message: ChatTimelineItem.MessageItem,
  onReact: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = CoShareTheme.colors
  val myEmoji = remember(message.reactions) {
    message.reactions.firstOrNull { it.reactedByMe }?.emoji
  }
  Surface(
    shape = CircleShape,
    color = colors.card,
    border = BorderStroke(1.dp, colors.cardBorder),
    shadowElevation = 6.dp,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier
        .horizontalScroll(rememberScrollState())
        .padding(horizontal = 8.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.spacedBy(4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      QUICK_REACTION_EMOJIS.forEach { emoji ->
        val selected = emoji == myEmoji
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (selected) colors.project.primarySoft else Color.Transparent)
            .then(
              if (selected) Modifier.border(1.dp, colors.project.primary, CircleShape) else Modifier,
            )
            .clickable(role = Role.Button) { onReact(emoji) },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = emoji,
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}

@PreviewLightDark
@Composable
private fun ProjectChatSelectionPreview() {
  CoShareTheme(accentHex = "#0891B2") {
    val msg = sampleChatPreviewState().items.filterIsInstance<ChatTimelineItem.MessageItem>().first()
    Column(modifier = Modifier.background(CoShareTheme.colors.canvas)) {
      ChatSelectionTopBar(
        message = msg,
        hasReceipts = true,
        onClearSelection = {},
        onReply = {},
        onToggleBookmark = {},
        onTogglePin = {},
        onCopy = {},
        onShowReceipts = {},
      )
      Spacer(modifier = Modifier.height(12.dp))
      ChatFloatingReactionBar(
        message = msg,
        onReact = {},
        modifier = Modifier.padding(horizontal = 14.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}

private fun sampleChatPreviewState(): ProjectChatUiState {
  val items = listOf(
    ChatTimelineItem.DateSeparator("d1", UiText.DynamicString("Today, 6 Dec")),
    ChatTimelineItem.LedgerEventPill(
      stableKey = "ev1",
      entryId = "e1",
      actorName = "Al",
      summary = "Land & architectural planning capital (Al Xayeed)",
      amountText = "৳ 4,50,000",
      isPositive = true,
      timeLabel = "11:15 PM",
    ),
    ChatTimelineItem.LedgerEventPill(
      stableKey = "ev2",
      entryId = "e2",
      actorName = "Rahim",
      summary = "paid Urea Fertilizer & field transport expense",
      amountText = "৳ 1,200",
      isPositive = false,
      timeLabel = "6:40 PM",
    ),
    ChatTimelineItem.MessageItem(
      stableKey = "m1",
      id = "m1",
      senderName = "Rahim Uddin",
      senderShortName = "Rahim",
      senderAvatarUrl = null,
      isOrganizerSender = false,
      isMine = false,
      content = "@Tanvir Rahman Uploaded the receipt above—let me know when we settle pocket spends.",
      timeLabel = "6:42 PM",
      deliveryStatus = ChatDeliveryStatus.SENT,
      seenByNames = null,
      mentionsMe = true,
      isUnreadMentionForMe = true,
      mentionHighlightNames = listOf("Tanvir Rahman", "Rahim Uddin"),
      myFullName = "Tanvir Rahman",
      reactions = listOf(
        ChatReactionUi("👍", 2, true),
        ChatReactionUi("🎉", 1, false),
      ),
      referencedEntry = ChatReferencedEntryUi(
        id = "e1",
        title = "Urea Fertilizer",
        subtitle = "Expense",
        amountText = "-৳ 1,200",
        isPositive = false,
      ),
    ),
    ChatTimelineItem.MessageItem(
      stableKey = "m2",
      id = "m2",
      senderName = "Tanvir Rahman",
      senderShortName = "Tanvir",
      senderAvatarUrl = null,
      isOrganizerSender = true,
      isMine = true,
      content = "@All Just deposited Round #2! We can pay back your pocket spend this Friday.",
      timeLabel = "10:18 AM",
      deliveryStatus = ChatDeliveryStatus.SEEN,
      seenByNames = "Rahim, Karim",
      mentionsAll = true,
      mentionHighlightNames = listOf("Tanvir Rahman", "Rahim Uddin"),
      myFullName = "Tanvir Rahman",
      reactions = listOf(ChatReactionUi("🔥", 1, true)),
      referencedEntry = null,
    ),
  )
  return ProjectChatUiState(
    projectId = "p-1",
    projectName = "Sylhet Eco Cottage",
    memberCount = 3,
    colorHex = "#0891B2",
    items = items,
    unreadMentionMessageIds = listOf("m1"),
    isLoading = false,
  )
}
