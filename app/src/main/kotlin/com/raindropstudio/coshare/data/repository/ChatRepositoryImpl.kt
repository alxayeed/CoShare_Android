package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.data.local.db.dao.ChatDao
import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import com.raindropstudio.coshare.data.mapper.toDomain
import com.raindropstudio.coshare.data.mapper.toDto
import com.raindropstudio.coshare.data.mapper.toEntity
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesDeliveredRequest
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesReadRequest
import com.raindropstudio.coshare.data.remote.dto.SendChatMessageRequest
import com.raindropstudio.coshare.data.remote.safeCall
import com.raindropstudio.coshare.data.remote.source.ChatRealtimeSource
import com.raindropstudio.coshare.data.remote.source.ChatRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.repository.ChatRepository
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@Singleton
class ChatRepositoryImpl @Inject constructor(
  private val chatDao: ChatDao,
  private val remoteDataSource: ChatRemoteDataSource,
  private val realtimeSource: ChatRealtimeSource,
  private val receiptFileStorage: ReceiptFileStorage,
  private val json: Json,
) : ChatRepository {

  private val lastDeliveredAcked = ConcurrentHashMap<String, String>()

  override fun observeChatInbox(): Flow<List<ChatInboxItem>> =
    chatDao.observeChatInbox().map { entities ->
      entities
        .filter { it.lastMessageId.isNotBlank() }
        .map { it.toDomain() }
    }

  override suspend fun refreshChatInbox(): AppResult<List<ChatInboxItem>> = safeCall(json) {
    val dtos = remoteDataSource.getChatInbox()
      .filter { it.lastMessageId.isNotBlank() }
    chatDao.replaceChatInbox(dtos.map { it.toEntity() })
    dtos.map { it.toDomain() }
  }

  override fun observeMessages(projectId: String): Flow<List<ChatMessage>> =
    chatDao.observeMessages(projectId).map { entities ->
      entities.map { it.toDomain(json) }
    }

  override fun observeRealtimeSignals(projectId: String): Flow<Unit> =
    realtimeSource.observeProjectChatEvents(projectId)

  override suspend fun refreshMessages(
    projectId: String,
    afterMessageId: String?,
    limit: Int,
  ): AppResult<List<ChatMessage>> = safeCall(json) {
    val dtos = remoteDataSource.getMessages(
      projectId = projectId,
      afterMessageId = afterMessageId,
      limit = limit,
    )
    val entities = dtos.map { it.toEntity(json) }
    if (afterMessageId.isNullOrBlank()) {
      chatDao.replaceSyncedMessages(projectId = projectId, messages = entities)
    } else if (entities.isNotEmpty()) {
      chatDao.upsertMessages(entities)
    }
    acknowledgeDelivery(projectId, dtos.maxWithOrNull(compareBy({ it.createdAt }, { it.id }))?.id)
    dtos.map { it.toDomain() }
  }

  /** Best-effort delivery receipt; a failure is retried on the next refresh. */
  private suspend fun acknowledgeDelivery(projectId: String, newestMessageId: String?) {
    if (newestMessageId == null || lastDeliveredAcked[projectId] == newestMessageId) return
    val result = markMessagesDelivered(projectId, newestMessageId)
    if (result is AppResult.Success) lastDeliveredAcked[projectId] = newestMessageId
  }

  override suspend fun sendMessage(
    projectId: String,
    content: String,
    referencedEntryId: String?,
    actorUserId: String,
    actorName: String,
    referencedEntry: ReferencedEntrySummary?,
    photoPath: String?,
    mentionedUserIds: List<String>,
    mentionsAll: Boolean,
  ): AppResult<ChatMessage> {
    val trimmed = content.trim()
    val localId = "local:${UUID.randomUUID()}"
    val optimistic = ChatMessageEntity(
      id = localId,
      projectId = projectId,
      senderId = actorUserId,
      senderName = actorName,
      senderAvatarUrl = null,
      messageType = ChatMessageType.TEXT.wireValue,
      content = trimmed,
      referencedEntryId = referencedEntryId,
      referencedEntryJson = referencedEntry?.toDto()?.let { json.encodeToString(it) },
      readByJson = "[]",
      deliveredToJson = "[]",
      createdAtIso = Instant.now().toString(),
      isPendingLocal = true,
      isFailedLocal = false,
      localPhotoPath = photoPath,
      mentionedUserIdsJson = json.encodeToString(mentionedUserIds),
      mentionsAll = mentionsAll,
    )
    chatDao.upsertMessage(optimistic)

    return dispatchLocalMessage(
      projectId = projectId,
      localEntity = optimistic,
    )
  }

  override suspend fun retryFailedMessage(
    projectId: String,
    localMessageId: String,
  ): AppResult<ChatMessage> {
    val existing = chatDao.getMessageById(localMessageId)
      ?: return AppResult.Error(AppError.NotFound())
    val pendingEntity = existing.copy(isPendingLocal = true, isFailedLocal = false)
    chatDao.upsertMessage(pendingEntity)
    return dispatchLocalMessage(projectId = projectId, localEntity = pendingEntity)
  }

  private suspend fun dispatchLocalMessage(
    projectId: String,
    localEntity: ChatMessageEntity,
  ): AppResult<ChatMessage> {
    val result = safeCall(json) {
      val photoKey = when {
        !localEntity.photoKey.isNullOrBlank() -> localEntity.photoKey
        !localEntity.localPhotoPath.isNullOrBlank() -> {
          val bytes = receiptFileStorage.readPhotoBytes(localEntity.localPhotoPath)
            ?: throw IllegalStateException("Photo file not found")
          remoteDataSource.uploadPhoto(
            projectId = projectId,
            objectKey = "chat/${UUID.randomUUID()}.jpg",
            bytes = bytes,
          )
        }
        else -> null
      }
      val mentionedIds = runCatching {
        json.decodeFromString<List<String>>(localEntity.mentionedUserIdsJson)
      }.getOrDefault(emptyList())
      val serverDto = remoteDataSource.sendMessage(
        projectId = projectId,
        request = SendChatMessageRequest(
          content = localEntity.content,
          referencedEntryId = localEntity.referencedEntryId,
          photoKey = photoKey,
          mentionedUserIds = mentionedIds,
          mentionsAll = localEntity.mentionsAll,
        ),
      )
      val enrichedEntity = serverDto.copy(
        senderName = serverDto.senderName.takeIf { it.isNotBlank() && it != "Partner" }
          ?: localEntity.senderName,
      ).toEntity(json).copy(
        referencedEntryJson = localEntity.referencedEntryJson,
        localPhotoPath = localEntity.localPhotoPath,
      )
      chatDao.promoteLocalMessage(localId = localEntity.id, serverMessage = enrichedEntity)
      enrichedEntity.toDomain(json)
    }
    if (result is AppResult.Error) {
      chatDao.upsertMessage(localEntity.copy(isPendingLocal = false, isFailedLocal = true))
    }
    return result
  }

  override suspend fun markMessagesRead(
    projectId: String,
    lastReadMessageId: String,
  ): AppResult<Unit> = safeCall(json) {
    remoteDataSource.markMessagesRead(
      projectId = projectId,
      request = MarkMessagesReadRequest(lastReadMessageId = lastReadMessageId),
    )
    chatDao.markInboxProjectRead(projectId)
  }

  override suspend fun markMessagesDelivered(
    projectId: String,
    lastDeliveredMessageId: String,
  ): AppResult<Unit> = safeCall(json) {
    remoteDataSource.markMessagesDelivered(
      projectId = projectId,
      request = MarkMessagesDeliveredRequest(lastDeliveredMessageId = lastDeliveredMessageId),
    )
  }
}
