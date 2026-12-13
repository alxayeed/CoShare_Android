package com.raindropstudio.coshare.domain.model

import java.math.BigDecimal
import java.time.Instant

enum class ChatMessageType(val wireValue: String) {
  TEXT("text"),
  LEDGER_EVENT("ledger_event"),
  ;

  companion object {
    fun fromWire(value: String?): ChatMessageType =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: TEXT
  }
}

enum class ChatDeliveryStatus {
  SENDING,
  SENT,
  DELIVERED,
  SEEN,
  FAILED,
}

data class ReferencedEntrySummary(
  val id: String,
  val entryType: LedgerEntryType,
  val description: String,
  val amount: BigDecimal,
)

data class ChatReader(
  val userId: String,
  val fullName: String,
  val avatarUrl: String? = null,
)

data class ChatReplySummary(
  val id: String,
  val senderId: String,
  val senderName: String,
  val content: String,
  val hasPhoto: Boolean = false,
  val attachmentName: String? = null,
)

data class ChatReactionGroup(
  val emoji: String,
  val count: Int,
  val userIds: List<String> = emptyList(),
  val reactedByMe: Boolean = false,
)

enum class ChatAttachmentKind(val wireValue: String) {
  IMAGE("image"),
  FILE("file"),
  ;

  companion object {
    fun fromWire(value: String?): ChatAttachmentKind =
      if (value.equals("image", ignoreCase = true)) IMAGE else FILE
  }
}

data class ChatAttachment(
  val kind: ChatAttachmentKind = ChatAttachmentKind.FILE,
  val key: String,
  val name: String,
  val mime: String? = null,
  val size: Long? = null,
  val localPath: String? = null,
)

data class ChatLocalFileUpload(
  val filePath: String,
  val name: String,
  val mime: String,
  val sizeBytes: Long,
)

object ChatAttachmentLimits {
  const val MAX_IMAGES = 5
  const val MAX_FILES = 3
}

data class ChatTypingState(
  val userId: String,
  val userName: String,
  val isTyping: Boolean,
)

data class ChatMessage(
  val id: String,
  val projectId: String,
  val senderId: String,
  val senderName: String,
  val senderAvatarUrl: String? = null,
  val messageType: ChatMessageType,
  val content: String,
  val referencedEntryId: String? = null,
  val referencedEntry: ReferencedEntrySummary? = null,
  val readBy: List<ChatReader> = emptyList(),
  val deliveredTo: List<ChatReader> = emptyList(),
  val recipientCount: Int = 0,
  val photoKey: String? = null,
  val localPhotoPath: String? = null,
  val attachment: ChatAttachment? = null,
  val localAttachmentPath: String? = null,
  val attachments: List<ChatAttachment> = emptyList(),
  val replyToMessageId: String? = null,
  val replyTo: ChatReplySummary? = null,
  val pinnedAt: Instant? = null,
  val pinnedBy: String? = null,
  val pinnedByName: String? = null,
  val isBookmarked: Boolean = false,
  val reactions: List<ChatReactionGroup> = emptyList(),
  val mentionedUserIds: List<String> = emptyList(),
  val mentionsAll: Boolean = false,
  val createdAt: Instant,
  val isPendingLocal: Boolean = false,
  val isFailedLocal: Boolean = false,
) {
  val isPinned: Boolean get() = pinnedAt != null

  /** All image attachments on this message, with fallback to legacy photoKey/localPhotoPath. */
  val allImages: List<ChatAttachment>
    get() {
      val fromList = attachments.filter { it.kind == ChatAttachmentKind.IMAGE }
      if (fromList.isNotEmpty()) return fromList
      if (!photoKey.isNullOrBlank() || !localPhotoPath.isNullOrBlank()) {
        return listOf(
          ChatAttachment(
            kind = ChatAttachmentKind.IMAGE,
            key = photoKey.orEmpty(),
            name = "Photo",
            mime = "image/jpeg",
            localPath = localPhotoPath,
          ),
        )
      }
      return emptyList()
    }

  /** All file/document attachments on this message, with fallback to legacy attachment. */
  val allFiles: List<ChatAttachment>
    get() {
      val fromList = attachments.filter { it.kind == ChatAttachmentKind.FILE }
      if (fromList.isNotEmpty()) return fromList
      return listOfNotNull(attachment)
    }
  /** Every other active member's device has received this message (a read implies delivery). */
  private val isDeliveredToEveryone: Boolean
    get() {
      val reached = (deliveredTo.map { it.userId } + readBy.map { it.userId }).toSet().size
      return if (recipientCount > 0) reached >= recipientCount else reached > 0
    }

  /** Someone else's message that this person has not read yet. */
  fun isUnreadFor(userId: String): Boolean =
    userId.isNotBlank() && senderId != userId && !isPendingLocal && !isFailedLocal &&
      readBy.none { it.userId == userId }

  /** Someone else's message that explicitly mentions this user or @All. */
  fun isMentioning(userId: String): Boolean =
    userId.isNotBlank() && senderId != userId && (mentionsAll || userId in mentionedUserIds)

  /** Unread message from another partner that mentions this user or @All. */
  fun isUnreadMentionFor(userId: String): Boolean =
    isUnreadFor(userId) && isMentioning(userId)

  val deliveryStatus: ChatDeliveryStatus
    get() = when {
      isFailedLocal -> ChatDeliveryStatus.FAILED
      isPendingLocal -> ChatDeliveryStatus.SENDING
      readBy.isNotEmpty() -> ChatDeliveryStatus.SEEN
      isDeliveredToEveryone -> ChatDeliveryStatus.DELIVERED
      else -> ChatDeliveryStatus.SENT
    }
}

data class ChatInboxItem(
  val projectId: String,
  val projectName: String,
  val colorHex: String? = null,
  val coverPhotoKey: String? = null,
  val projectStatus: ProjectStatus = ProjectStatus.ACTIVE,
  val memberCount: Int = 0,
  val lastMessageId: String,
  val lastSenderId: String,
  val lastSenderName: String,
  val lastMessageType: ChatMessageType,
  val lastContent: String,
  val lastHasPhoto: Boolean = false,
  val lastAttachmentName: String? = null,
  val lastMentionedMe: Boolean = false,
  val lastCreatedAt: Instant,
  val unreadCount: Int = 0,
  val unreadMentionCount: Int = 0,
)
