package com.raindropstudio.coshare.feature.project.chat

import com.raindropstudio.coshare.core.ui.error.UiText
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import com.raindropstudio.coshare.domain.model.ChatViewStyle

data class ChatReferencedEntryUi(
  val id: String,
  val title: String,
  val subtitle: String,
  val amountText: String,
  val isPositive: Boolean,
)

sealed interface ChatTimelineItem {
  val stableKey: String

  data class DateSeparator(
    override val stableKey: String,
    val label: UiText,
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
    val referencedEntry: ChatReferencedEntryUi?,
  ) : ChatTimelineItem
}

data class ChatTabUiState(
  val projectId: String = "",
  val colorHex: String? = null,
  val currency: String = "BDT",
  val chatStyle: ChatViewStyle = ChatViewStyle.BLENDED,
  val items: List<ChatTimelineItem> = emptyList(),
  val composerText: String = "",
  val selectedAttachment: ChatReferencedEntryUi? = null,
  val recentEntries: List<ChatReferencedEntryUi> = emptyList(),
  val showAttachSheet: Boolean = false,
  val canSend: Boolean = true,
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
)

sealed interface ChatAction {
  data object Refresh : ChatAction
  data object ScreenResumed : ChatAction
  data object MarkVisibleRead : ChatAction
  data class SelectStyle(val style: ChatViewStyle) : ChatAction
  data class UpdateComposer(val text: String) : ChatAction
  data object SendMessage : ChatAction
  data class RetryFailedMessage(val messageId: String) : ChatAction
  data class OpenAttachSheet(val show: Boolean) : ChatAction
  data class SelectAttachment(val entry: ChatReferencedEntryUi?) : ChatAction
  data class ClickEntry(val entryId: String) : ChatAction
}

sealed interface ChatEvent {
  data class ShowMessage(val message: UiText) : ChatEvent
  data class NavigateToEntryDetail(val projectId: String, val entryId: String) : ChatEvent
}
