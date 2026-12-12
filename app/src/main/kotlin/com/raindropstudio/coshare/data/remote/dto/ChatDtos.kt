package com.raindropstudio.coshare.data.remote.dto

import com.raindropstudio.coshare.data.remote.DecimalStringSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ReferencedEntryDto(
  val id: String,
  @SerialName("entry_type") val entryType: String,
  val description: String,
  @Serializable(with = DecimalStringSerializer::class)
  val amount: String = "0",
)

@Serializable
data class ChatReaderDto(
  @SerialName("user_id") val userId: String,
  @SerialName("full_name") val fullName: String,
  @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class ChatMessageDto(
  val id: String,
  @SerialName("project_id") val projectId: String,
  @SerialName("sender_id") val senderId: String,
  @SerialName("sender_name") val senderName: String = "Partner",
  @SerialName("sender_avatar_url") val senderAvatarUrl: String? = null,
  @SerialName("message_type") val messageType: String = "text",
  val content: String,
  @SerialName("referenced_entry_id") val referencedEntryId: String? = null,
  @SerialName("referenced_entry") val referencedEntry: ReferencedEntryDto? = null,
  @SerialName("read_by") val readBy: List<ChatReaderDto> = emptyList(),
  @SerialName("delivered_to") val deliveredTo: List<ChatReaderDto> = emptyList(),
  @SerialName("recipient_count") val recipientCount: Int = 0,
  @SerialName("photo_key") val photoKey: String? = null,
  @SerialName("mentioned_user_ids") val mentionedUserIds: List<String> = emptyList(),
  @SerialName("mentions_all") val mentionsAll: Boolean = false,
  @SerialName("created_at") val createdAt: String,
)

@Serializable
data class SendChatMessageRequest(
  val content: String,
  @SerialName("referenced_entry_id") val referencedEntryId: String? = null,
  @SerialName("photo_key") val photoKey: String? = null,
  @SerialName("mentioned_user_ids") val mentionedUserIds: List<String> = emptyList(),
  @SerialName("mentions_all") val mentionsAll: Boolean = false,
)

@Serializable
data class MarkMessagesReadRequest(
  @SerialName("last_read_message_id") val lastReadMessageId: String,
)

@Serializable
data class MarkMessagesDeliveredRequest(
  @SerialName("last_delivered_message_id") val lastDeliveredMessageId: String,
)
