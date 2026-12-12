package com.raindropstudio.coshare.domain.repository

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
  fun observeChatInbox(): Flow<List<ChatInboxItem>>

  suspend fun refreshChatInbox(): AppResult<List<ChatInboxItem>>

  fun observeMessages(projectId: String): Flow<List<ChatMessage>>

  fun observeRealtimeSignals(projectId: String): Flow<Unit>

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
  ): AppResult<ChatMessage>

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
