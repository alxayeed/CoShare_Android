package com.raindropstudio.coshare.domain.repository

import com.raindropstudio.coshare.data.remote.source.ChatRealtimeEvent
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatLocalFileUpload
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatReactionGroup
import com.raindropstudio.coshare.domain.model.ChatReplySummary
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

interface ChatRepository {
  fun observeChatInbox(): Flow<List<ChatInboxItem>>

  suspend fun refreshChatInbox(): AppResult<List<ChatInboxItem>>

  fun observeMessages(projectId: String): Flow<List<ChatMessage>>

  fun observeRealtimeSignals(projectId: String): Flow<Unit>

  fun observeRealtimeStream(projectId: String): Flow<ChatRealtimeEvent> = emptyFlow()

  fun sendTyping(projectId: String, userId: String, userName: String, isTyping: Boolean) = Unit

  suspend fun refreshMessages(
    projectId: String,
    afterMessageId: String? = null,
    limit: Int = 50,
  ): AppResult<List<ChatMessage>>

  suspend fun sendMessage(
    projectId: String,
    content: String,
    referencedEntryId: String? = null,
    actorUserId: String,
    actorName: String,
    referencedEntry: ReferencedEntrySummary? = null,
    photoPath: String? = null,
    mentionedUserIds: List<String> = emptyList(),
    mentionsAll: Boolean = false,
    replyToMessageId: String? = null,
    replyTo: ChatReplySummary? = null,
    attachmentPath: String? = null,
    attachmentName: String? = null,
    attachmentMime: String? = null,
    attachmentSize: Long? = null,
  ): AppResult<ChatMessage>

  suspend fun sendMessageWithAttachments(
    projectId: String,
    content: String,
    referencedEntryId: String? = null,
    actorUserId: String,
    actorName: String,
    referencedEntry: ReferencedEntrySummary? = null,
    photoPaths: List<String> = emptyList(),
    localFiles: List<ChatLocalFileUpload> = emptyList(),
    mentionedUserIds: List<String> = emptyList(),
    mentionsAll: Boolean = false,
    replyToMessageId: String? = null,
    replyTo: ChatReplySummary? = null,
  ): AppResult<ChatMessage> = sendMessage(
    projectId = projectId,
    content = content,
    referencedEntryId = referencedEntryId,
    actorUserId = actorUserId,
    actorName = actorName,
    referencedEntry = referencedEntry,
    photoPath = photoPaths.firstOrNull(),
    mentionedUserIds = mentionedUserIds,
    mentionsAll = mentionsAll,
    replyToMessageId = replyToMessageId,
    replyTo = replyTo,
    attachmentPath = localFiles.firstOrNull()?.filePath,
    attachmentName = localFiles.firstOrNull()?.name,
    attachmentMime = localFiles.firstOrNull()?.mime,
    attachmentSize = localFiles.firstOrNull()?.sizeBytes,
  )

  suspend fun toggleBookmark(
    projectId: String,
    messageId: String,
  ): AppResult<Boolean> = AppResult.Success(false)

  suspend fun togglePin(
    projectId: String,
    messageId: String,
  ): AppResult<Boolean> = AppResult.Success(false)

  suspend fun toggleReaction(
    projectId: String,
    messageId: String,
    emoji: String,
  ): AppResult<List<ChatReactionGroup>> = AppResult.Success(emptyList())

  suspend fun retryFailedMessage(
    projectId: String,
    localMessageId: String,
  ): AppResult<ChatMessage>

  suspend fun markMessagesRead(
    projectId: String,
    lastReadMessageId: String,
  ): AppResult<Unit>

  /** Tells the server this device has received messages up to [lastDeliveredMessageId]. */
  suspend fun markMessagesDelivered(
    projectId: String,
    lastDeliveredMessageId: String,
  ): AppResult<Unit>
}
