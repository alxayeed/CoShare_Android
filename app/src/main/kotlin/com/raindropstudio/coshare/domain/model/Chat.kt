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
  val mentionedUserIds: List<String> = emptyList(),
  val mentionsAll: Boolean = false,
  val createdAt: Instant,
  val isPendingLocal: Boolean = false,
  val isFailedLocal: Boolean = false,
) {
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
  val lastMentionedMe: Boolean = false,
  val lastCreatedAt: Instant,
  val unreadCount: Int = 0,
  val unreadMentionCount: Int = 0,
)
