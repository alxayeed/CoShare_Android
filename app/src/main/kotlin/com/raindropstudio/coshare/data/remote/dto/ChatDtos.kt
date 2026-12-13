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
data class ChatReplySummaryDto(
  val id: String,
  @SerialName("sender_id") val senderId: String,
  @SerialName("sender_name") val senderName: String = "Partner",
  val content: String = "",
  @SerialName("has_photo") val hasPhoto: Boolean = false,
  @SerialName("attachment_name") val attachmentName: String? = null,
)

@Serializable
data class ChatAttachmentDto(
  val kind: String = "file",
  val key: String = "",
  val name: String? = null,
  val mime: String? = null,
  val size: Long? = null,
  @SerialName("local_path") val localPath: String? = null,
)

@Serializable
data class ChatReactionGroupDto(
  val emoji: String,
  val count: Int = 0,
  @SerialName("user_ids") val userIds: List<String> = emptyList(),
  @SerialName("reacted_by_me") val reactedByMe: Boolean = false,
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
  @SerialName("attachment_key") val attachmentKey: String? = null,
  @SerialName("attachment_name") val attachmentName: String? = null,
  @SerialName("attachment_mime") val attachmentMime: String? = null,
  @SerialName("attachment_size") val attachmentSize: Long? = null,
  val attachments: List<ChatAttachmentDto> = emptyList(),
  @SerialName("reply_to_message_id") val replyToMessageId: String? = null,
  @SerialName("reply_to") val replyTo: ChatReplySummaryDto? = null,
  @SerialName("pinned_at") val pinnedAt: String? = null,
  @SerialName("pinned_by") val pinnedBy: String? = null,
  @SerialName("pinned_by_name") val pinnedByName: String? = null,
  @SerialName("is_bookmarked") val isBookmarked: Boolean = false,
  val reactions: List<ChatReactionGroupDto> = emptyList(),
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
  @SerialName("reply_to_message_id") val replyToMessageId: String? = null,
  @SerialName("attachment_key") val attachmentKey: String? = null,
  @SerialName("attachment_name") val attachmentName: String? = null,
  @SerialName("attachment_mime") val attachmentMime: String? = null,
  @SerialName("attachment_size") val attachmentSize: Long? = null,
  val attachments: List<ChatAttachmentDto> = emptyList(),
)

@Serializable
data class ToggleBookmarkResponseDto(
  @SerialName("message_id") val messageId: String,
  @SerialName("is_bookmarked") val isBookmarked: Boolean,
)

@Serializable
data class TogglePinResponseDto(
  @SerialName("message_id") val messageId: String,
  @SerialName("is_pinned") val isPinned: Boolean,
  @SerialName("pinned_at") val pinnedAt: String? = null,
  @SerialName("pinned_by") val pinnedBy: String? = null,
  @SerialName("pinned_by_name") val pinnedByName: String? = null,
)

@Serializable
data class ToggleReactionRequest(
  val emoji: String,
)

@Serializable
data class ToggleReactionResponseDto(
  @SerialName("message_id") val messageId: String,
  val reactions: List<ChatReactionGroupDto> = emptyList(),
)

@Serializable
data class MarkMessagesReadRequest(
  @SerialName("last_read_message_id") val lastReadMessageId: String,
)

@Serializable
data class MarkMessagesDeliveredRequest(
  @SerialName("last_delivered_message_id") val lastDeliveredMessageId: String,
)

@Serializable
data class ChatInboxItemDto(
  @SerialName("project_id") val projectId: String,
  @SerialName("project_name") val projectName: String,
  @SerialName("color_hex") val colorHex: String? = null,
  @SerialName("cover_photo_key") val coverPhotoKey: String? = null,
  @SerialName("project_status") val projectStatus: String = "active",
  @SerialName("member_count") val memberCount: Int = 0,
  @SerialName("last_message_id") val lastMessageId: String,
  @SerialName("last_sender_id") val lastSenderId: String,
  @SerialName("last_sender_name") val lastSenderName: String = "Partner",
  @SerialName("last_message_type") val lastMessageType: String = "text",
  @SerialName("last_content") val lastContent: String = "",
  @SerialName("last_has_photo") val lastHasPhoto: Boolean = false,
  @SerialName("last_attachment_name") val lastAttachmentName: String? = null,
  @SerialName("last_mentioned_me") val lastMentionedMe: Boolean = false,
  @SerialName("last_created_at") val lastCreatedAt: String,
  @SerialName("unread_count") val unreadCount: Int = 0,
  @SerialName("unread_mention_count") val unreadMentionCount: Int = 0,
)
