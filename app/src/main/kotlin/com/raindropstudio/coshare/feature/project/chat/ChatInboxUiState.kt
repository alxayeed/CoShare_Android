package com.raindropstudio.coshare.feature.project.chat

import com.raindropstudio.coshare.core.ui.error.UiText

enum class ChatInboxFilter {
  ALL,
  UNREAD,
  MENTIONS,
}

data class ChatInboxRowUi(
  val projectId: String,
  val projectName: String,
  val colorHex: String? = null,
  val coverPhotoKey: String? = null,
  val isArchived: Boolean = false,
  val memberCount: Int = 0,
  val previewText: UiText,
  val timeLabel: UiText,
  val isLedgerEvent: Boolean = false,
  val lastMentionedMe: Boolean = false,
  val unreadCount: Int = 0,
  val unreadMentionCount: Int = 0,
)

data class ChatInboxUiState(
  val items: List<ChatInboxRowUi> = emptyList(),
  val visibleItems: List<ChatInboxRowUi> = emptyList(),
  val activeFilter: ChatInboxFilter = ChatInboxFilter.ALL,
  val totalUnreadCount: Int = 0,
  val totalUnreadMentionCount: Int = 0,
  val coverUrls: Map<String, String> = emptyMap(),
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
)

sealed interface ChatInboxAction {
  data object Refresh : ChatInboxAction
  data object ScreenResumed : ChatInboxAction
  data class SelectFilter(val filter: ChatInboxFilter) : ChatInboxAction
  data class OpenProjectChat(val projectId: String) : ChatInboxAction
}

sealed interface ChatInboxEvent {
  data class NavigateToProjectChat(val projectId: String) : ChatInboxEvent
  data class ShowMessage(val message: UiText) : ChatInboxEvent
}
