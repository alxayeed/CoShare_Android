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

data class ChatReplyPreviewUi(
  val messageId: String,
  val senderName: String,
  val snippet: String,
)

data class ChatReactionUi(
  val emoji: String,
  val count: Int,
  val reactedByMe: Boolean,
)

data class ChatPhotoAttachmentUi(
  val key: String? = null,
  val localPath: String? = null,
)

data class ChatFileAttachmentUi(
  val key: String,
  val name: String,
  val mime: String?,
  val sizeLabel: String,
  val localPath: String? = null,
)

data class PendingFileAttachmentUi(
  val filePath: String,
  val name: String,
  val mime: String,
  val sizeBytes: Long,
  val sizeLabel: String,
)

data class PinnedMessageBannerUi(
  val messageId: String,
  val senderName: String,
  val snippet: String,
  val pinnedByName: String?,
)

enum class ChatMediaHubTab {
  MEDIA,
  DOCS,
  LINKS,
  STARRED,
}

enum class ChatSearchMatchKind {
  TEXT,
  DOC,
  IMAGE,
  LINK,
}

data class ChatSearchMatchUi(
  val messageId: String,
  val kind: ChatSearchMatchKind,
  val title: String,
  val senderShortName: String,
  val timeLabel: String,
)

data class ChatMediaHubItemUi(
  val messageId: String,
  val senderName: String,
  val timeLabel: String,
  val itemKey: String = messageId,
  val photoKey: String? = null,
  val localPhotoPath: String? = null,
  val fileAttachment: ChatFileAttachmentUi? = null,
  val linkUrl: String? = null,
  val linkHost: String? = null,
  val contentSnippet: String = "",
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
    val photos: List<ChatPhotoAttachmentUi> = emptyList(),
    val fileAttachment: ChatFileAttachmentUi? = null,
    val fileAttachments: List<ChatFileAttachmentUi> = emptyList(),
    val replyTo: ChatReplyPreviewUi? = null,
    val isPinned: Boolean = false,
    val pinnedByName: String? = null,
    val isBookmarked: Boolean = false,
    val reactions: List<ChatReactionUi> = emptyList(),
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
  val pendingPhotoPaths: List<String> = emptyList(),
  val pendingFile: PendingFileAttachmentUi? = null,
  val pendingFiles: List<PendingFileAttachmentUi> = emptyList(),
  val replyingTo: ChatReplyPreviewUi? = null,
  val photoUrls: Map<String, String> = emptyMap(),
  val pinnedMessages: List<PinnedMessageBannerUi> = emptyList(),
  val typingUserNames: List<String> = emptyList(),
  val isSearchOpen: Boolean = false,
  val searchQuery: String = "",
  val searchMatchIds: List<String> = emptyList(),
  val searchMatches: List<ChatSearchMatchUi> = emptyList(),
  val activeSearchMatchIndex: Int = 0,
  val isSearchDropdownOpen: Boolean = false,
  val searchJumpTargetId: String? = null,
  val searchJumpNonce: Int = 0,
  val showMediaHub: Boolean = false,
  val mediaHubTab: ChatMediaHubTab = ChatMediaHubTab.MEDIA,
  val mediaHubPhotos: List<ChatMediaHubItemUi> = emptyList(),
  val mediaHubDocs: List<ChatMediaHubItemUi> = emptyList(),
  val mediaHubLinks: List<ChatMediaHubItemUi> = emptyList(),
  val mediaHubStarred: List<ChatMediaHubItemUi> = emptyList(),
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
  data class MarkMessageRead(val messageId: String) : ProjectChatAction
  data class UpdateComposer(val text: String, val cursorPosition: Int = text.length) : ProjectChatAction
  data class SelectMention(val suggestion: ChatMentionSuggestionUi) : ProjectChatAction
  data object SendMessage : ProjectChatAction
  data class RetryFailedMessage(val messageId: String) : ProjectChatAction
  data class OpenAttachSheet(val show: Boolean) : ProjectChatAction
  data class SelectAttachment(val entry: ChatReferencedEntryUi?) : ProjectChatAction
  data class ClickEntry(val entryId: String) : ProjectChatAction
  data object AttachFromCamera : ProjectChatAction
  data object AttachFromGallery : ProjectChatAction
  data object AttachDocument : ProjectChatAction
  data class PhotoAttached(val filePath: String) : ProjectChatAction
  data class PhotosAttached(val filePaths: List<String>) : ProjectChatAction
  data object RemovePendingPhoto : ProjectChatAction
  data class RemovePendingPhotoAt(val index: Int) : ProjectChatAction
  data class FileAttached(
    val filePath: String,
    val name: String,
    val mime: String,
    val sizeBytes: Long,
  ) : ProjectChatAction
  data class FilesAttached(val files: List<PendingFileAttachmentUi>) : ProjectChatAction
  data object RemovePendingFile : ProjectChatAction
  data class RemovePendingFileAt(val index: Int) : ProjectChatAction
  data class StartReply(val messageId: String) : ProjectChatAction
  data object CancelReply : ProjectChatAction
  data class ToggleBookmark(val messageId: String) : ProjectChatAction
  data class TogglePin(val messageId: String) : ProjectChatAction
  data class ToggleReaction(val messageId: String, val emoji: String) : ProjectChatAction
  data class OpenFileAttachment(val attachment: ChatFileAttachmentUi) : ProjectChatAction
  data class ToggleSearch(val open: Boolean) : ProjectChatAction
  data class UpdateSearchQuery(val query: String) : ProjectChatAction
  data class SelectSearchMatch(val index: Int) : ProjectChatAction
  data object DismissSearchDropdown : ProjectChatAction
  data object NextSearchMatch : ProjectChatAction
  data object PrevSearchMatch : ProjectChatAction
  data class OpenMediaHub(val show: Boolean, val initialTab: ChatMediaHubTab? = null) : ProjectChatAction
  data class SelectMediaHubTab(val tab: ChatMediaHubTab) : ProjectChatAction
  /** A photo failed to load: ask for a fresh link (the old one may have expired or been refused). */
  data class PhotoLoadFailed(val photoKey: String) : ProjectChatAction
}

sealed interface ProjectChatEvent {
  data class ShowMessage(val message: UiText) : ProjectChatEvent
  data class NavigateToEntryDetail(val projectId: String, val entryId: String) : ProjectChatEvent
  data object LaunchCamera : ProjectChatEvent
  data object LaunchGallery : ProjectChatEvent
  data object LaunchDocumentPicker : ProjectChatEvent
  data class OpenExternalUrl(val url: String) : ProjectChatEvent
}
