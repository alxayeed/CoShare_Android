package com.raindropstudio.coshare.feature.chat.conversation

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus

data class ChatReferencedEntryUi(
  val id: String,
  val title: String,
  val subtitle: String,
  val amountText: String,
  val isPositive: Boolean,
)

sealed interface ChatMentionSuggestionUi {
  val stableKey: String

  data class All(
    val partnerCount: Int,
  ) : ChatMentionSuggestionUi {
    override val stableKey: String = "mention:all"
  }

  data class Member(
    val userId: String,
    val fullName: String,
    val avatarUrl: String?,
    val roleName: String,
  ) : ChatMentionSuggestionUi {
    override val stableKey: String = "mention:$userId"
  }
}

sealed interface ChatTimelineItem {
  val stableKey: String

  data class DateSeparator(
    override val stableKey: String,
    val label: UiText,
  ) : ChatTimelineItem

  /** "N new messages": placed before the first message that was unread when the chat was opened. */
  data class UnreadDivider(
    override val stableKey: String = "unread-divider",
    val count: Int,
  ) : ChatTimelineItem

  data class LedgerEventPill(
    override val stableKey: String,
    val entryId: String?,
    val actorName: String,
    val summary: String,
    val amountText: String?,
    val isPositive: Boolean,
    val timeLabel: String,
  ) : ChatTimelineItem

  data class MessageItem(
    override val stableKey: String,
    val id: String,
    val senderName: String,
    val senderShortName: String,
    val senderAvatarUrl: String?,
    val isOrganizerSender: Boolean,
    val isMine: Boolean,
    val content: String,
    val timeLabel: String,
    val deliveryStatus: ChatDeliveryStatus,
    val seenByNames: String?,
    val seenBy: List<String> = emptyList(),
    val deliveredOnlyTo: List<String> = emptyList(),
    val referencedEntry: ChatReferencedEntryUi?,
    val photoKey: String? = null,
    val localPhotoPath: String? = null,
    val mentionsMe: Boolean = false,
    val isUnreadMentionForMe: Boolean = false,
    val mentionHighlightNames: List<String> = emptyList(),
    val mentionsAll: Boolean = false,
    val myFullName: String? = null,
  ) : ChatTimelineItem
}

data class ProjectChatUiState(
  val projectId: String = "",
  val projectName: String = "",
  val memberCount: Int = 0,
  val colorHex: String? = null,
  val currency: String = "BDT",
  val items: List<ChatTimelineItem> = emptyList(),
  val composerText: String = "",
  val composerCursorPosition: Int = 0,
  val composerEditNonce: Int = 0,
  val mentionSuggestions: List<ChatMentionSuggestionUi> = emptyList(),
  val mentionHighlightNames: List<String> = emptyList(),
  val unreadMentionMessageIds: List<String> = emptyList(),
  val selectedAttachment: ChatReferencedEntryUi? = null,
  val recentEntries: List<ChatReferencedEntryUi> = emptyList(),
  val showAttachSheet: Boolean = false,
  val pendingPhotoPath: String? = null,
  val photoUrls: Map<String, String> = emptyMap(),
  val canSend: Boolean = true,
  val isLoading: Boolean = true,
  /** False until the first sync decides where the unread divider goes; the list waits for it. */
  val isReady: Boolean = true,
  val isRefreshing: Boolean = false,
)

sealed interface ProjectChatAction {
  data object Refresh : ProjectChatAction
  data object ScreenResumed : ProjectChatAction
  data object MarkVisibleRead : ProjectChatAction
  data class UpdateComposer(val text: String, val cursorPosition: Int = text.length) : ProjectChatAction
  data class SelectMention(val suggestion: ChatMentionSuggestionUi) : ProjectChatAction
  data object SendMessage : ProjectChatAction
  data class RetryFailedMessage(val messageId: String) : ProjectChatAction
  data class OpenAttachSheet(val show: Boolean) : ProjectChatAction
  data class SelectAttachment(val entry: ChatReferencedEntryUi?) : ProjectChatAction
  data class ClickEntry(val entryId: String) : ProjectChatAction
  data object AttachFromCamera : ProjectChatAction
  data object AttachFromGallery : ProjectChatAction
  data class PhotoAttached(val filePath: String) : ProjectChatAction
  data object RemovePendingPhoto : ProjectChatAction
  /** A photo failed to load: ask for a fresh link (the old one may have expired or been refused). */
  data class PhotoLoadFailed(val photoKey: String) : ProjectChatAction
}

sealed interface ProjectChatEvent {
  data class ShowMessage(val message: UiText) : ProjectChatEvent
  data class NavigateToEntryDetail(val projectId: String, val entryId: String) : ProjectChatEvent
  data object LaunchCamera : ProjectChatEvent
  data object LaunchGallery : ProjectChatEvent
}
