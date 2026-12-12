package com.raindropstudio.coshare.feature.project.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.raindropstudio.coshare.R
import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.core.ui.error.toUiText
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.AuthState
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ProjectStatus
import com.raindropstudio.coshare.domain.repository.AuthRepository
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ChatInboxViewModel @Inject constructor(
  private val chatRepository: ChatRepository,
  private val projectRepository: ProjectRepository,
  private val authRepository: AuthRepository,
) : ViewModel() {

  private val _uiState = MutableStateFlow(ChatInboxUiState())
  val uiState: StateFlow<ChatInboxUiState> = _uiState.asStateFlow()

  private val _events = Channel<ChatInboxEvent>(Channel.BUFFERED)
  val events = _events.receiveAsFlow()

  private val loadedCoverKeys = mutableMapOf<String, String>()
  private var skipNextResumeRefresh = true

  init {
    observeInbox()
    refresh(isManual = false)
  }

  fun onAction(action: ChatInboxAction) {
    when (action) {
      ChatInboxAction.Refresh -> refresh(isManual = true)
      ChatInboxAction.ScreenResumed -> {
        if (skipNextResumeRefresh) {
          skipNextResumeRefresh = false
        } else {
          refresh(isManual = false)
        }
      }
      is ChatInboxAction.SelectFilter -> {
        _uiState.update { state ->
          state.copy(
            activeFilter = action.filter,
            visibleItems = filterRows(state.items, action.filter),
          )
        }
      }
      is ChatInboxAction.OpenProjectChat -> {
        viewModelScope.launch {
          _events.send(ChatInboxEvent.NavigateToProjectChat(action.projectId))
        }
      }
    }
  }

  private fun observeInbox() {
    viewModelScope.launch {
      combine(
        chatRepository.observeChatInbox(),
        authRepository.authState,
      ) { items, authState ->
        val currentUserId = (authState as? AuthState.Authenticated)?.user?.id.orEmpty()
        items to currentUserId
      }.collect { (items, currentUserId) ->
        val nonEmptyItems = items.filter { it.lastMessageId.isNotBlank() }
        val rows = nonEmptyItems.map { item ->
          item.toRowUi(currentUserId = currentUserId)
        }
        val totalUnread = rows.sumOf { it.unreadCount }
        val totalMentions = rows.sumOf { it.unreadMentionCount }

        _uiState.update { state ->
          state.copy(
            items = rows,
            visibleItems = filterRows(rows, state.activeFilter),
            totalUnreadCount = totalUnread,
            totalUnreadMentionCount = totalMentions,
            isLoading = rows.isEmpty() && state.isLoading,
          )
        }
        resolveCoverUrls(nonEmptyItems)
      }
    }
  }

  private fun refresh(isManual: Boolean) {
    viewModelScope.launch {
      _uiState.update { state ->
        state.copy(
          isLoading = !isManual && state.items.isEmpty(),
          isRefreshing = isManual,
        )
      }
      when (val result = chatRepository.refreshChatInbox()) {
        is AppResult.Success -> Unit
        is AppResult.Error -> {
          if (isManual) {
            _events.send(ChatInboxEvent.ShowMessage(result.error.toUiText()))
          }
        }
      }
      _uiState.update { it.copy(isLoading = false, isRefreshing = false) }
    }
  }

  private fun resolveCoverUrls(items: List<ChatInboxItem>) {
    items.forEach { item ->
      val key = item.coverPhotoKey ?: return@forEach
      if (loadedCoverKeys[item.projectId] == key && _uiState.value.coverUrls.containsKey(item.projectId)) {
        return@forEach
      }
      loadedCoverKeys[item.projectId] = key
      viewModelScope.launch {
        when (val result = projectRepository.getSignedPhotoUrl(item.projectId, key)) {
          is AppResult.Success -> {
            _uiState.update { state ->
              state.copy(coverUrls = state.coverUrls + (item.projectId to result.data))
            }
          }
          is AppResult.Error -> {
            if (loadedCoverKeys[item.projectId] == key) {
              loadedCoverKeys.remove(item.projectId)
            }
          }
        }
      }
    }
  }

  internal fun filterRows(
    rows: List<ChatInboxRowUi>,
    filter: ChatInboxFilter,
  ): List<ChatInboxRowUi> = when (filter) {
    ChatInboxFilter.ALL -> rows
    ChatInboxFilter.UNREAD -> rows.filter { it.unreadCount > 0 }
    ChatInboxFilter.MENTIONS -> rows.filter { it.unreadMentionCount > 0 }
  }

  internal fun ChatInboxItem.toRowUi(
    currentUserId: String,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
  ): ChatInboxRowUi {
    val isMine = currentUserId.isNotBlank() && lastSenderId == currentUserId
    val senderShort = lastSenderName.trim().substringBefore(' ').ifBlank { "Partner" }
    val preview = when {
      lastMessageType == ChatMessageType.LEDGER_EVENT -> {
        val summary = lastContent.trim()
        UiText.DynamicString("$senderShort · $summary")
      }
      lastContent.isNotBlank() && isMine -> {
        UiText.StringResource(R.string.chat_inbox_you_preview, lastContent.trim())
      }
      lastContent.isNotBlank() -> {
        UiText.DynamicString("$senderShort: ${lastContent.trim()}")
      }
      lastHasPhoto && isMine -> {
        UiText.StringResource(R.string.chat_inbox_you_photo)
      }
      lastHasPhoto -> {
        UiText.StringResource(R.string.chat_inbox_sender_photo, senderShort)
      }
      else -> UiText.DynamicString("")
    }

    return ChatInboxRowUi(
      projectId = projectId,
      projectName = projectName,
      colorHex = colorHex,
      coverPhotoKey = coverPhotoKey,
      isArchived = projectStatus == ProjectStatus.ARCHIVED,
      memberCount = memberCount,
      previewText = preview,
      timeLabel = formatInboxTime(lastCreatedAt, today, zoneId),
      isLedgerEvent = lastMessageType == ChatMessageType.LEDGER_EVENT,
      lastMentionedMe = lastMentionedMe,
      unreadCount = unreadCount,
      unreadMentionCount = unreadMentionCount,
    )
  }

  private fun formatInboxTime(
    instant: Instant,
    today: LocalDate,
    zoneId: ZoneId,
  ): UiText {
    val zoned = instant.atZone(zoneId)
    val date = zoned.toLocalDate()
    return when {
      date == today -> UiText.DynamicString(zoned.format(TIME_FORMATTER))
      date == today.minusDays(1) -> UiText.StringResource(R.string.chat_inbox_yesterday)
      date.year == today.year -> UiText.DynamicString(date.format(DAY_MONTH_FORMATTER))
      else -> UiText.DynamicString(date.format(FULL_DATE_FORMATTER))
    }
  }

  private companion object {
    val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    val DAY_MONTH_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.US)
    val FULL_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
  }
}
