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
  val createdAt: Instant,
  val isPendingLocal: Boolean = false,
  val isFailedLocal: Boolean = false,
) {
  val deliveryStatus: ChatDeliveryStatus
    get() = when {
      isFailedLocal -> ChatDeliveryStatus.FAILED
      isPendingLocal -> ChatDeliveryStatus.SENDING
      readBy.isNotEmpty() -> ChatDeliveryStatus.SEEN
      else -> ChatDeliveryStatus.SENT
    }
}
