package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.data.local.db.dao.ChatDao
import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import com.raindropstudio.coshare.data.mapper.toDomain
import com.raindropstudio.coshare.data.mapper.toDto
import com.raindropstudio.coshare.data.mapper.toEntity
import com.raindropstudio.coshare.data.remote.dto.ChatAttachmentDto
import com.raindropstudio.coshare.data.remote.dto.ChatReactionGroupDto
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesDeliveredRequest
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesReadRequest
import com.raindropstudio.coshare.data.remote.dto.SendChatMessageRequest
import com.raindropstudio.coshare.data.remote.safeCall
import com.raindropstudio.coshare.data.remote.source.ChatRealtimeEvent
import com.raindropstudio.coshare.data.remote.source.ChatRealtimeSource
import com.raindropstudio.coshare.data.remote.source.ChatRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatAttachmentLimits
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatLocalFileUpload
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatReactionGroup
import com.raindropstudio.coshare.domain.model.ChatReplySummary
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.repository.ChatRepository
import java.io.File
import java.time.Instant
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
  private val reactionMutexes = ConcurrentHashMap<String, Mutex>()
  private val reactionVersions = ConcurrentHashMap<String, AtomicLong>()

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

  override fun observeRealtimeStream(projectId: String): Flow<ChatRealtimeEvent> =
    realtimeSource.observeProjectChatStream(projectId)

  override fun sendTyping(projectId: String, userId: String, userName: String, isTyping: Boolean) {
    realtimeSource.sendTyping(projectId, userId, userName, isTyping)
  }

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
    replyToMessageId: String?,
    replyTo: ChatReplySummary?,
    attachmentPath: String?,
    attachmentName: String?,
    attachmentMime: String?,
    attachmentSize: Long?,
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
      attachmentName = attachmentName,
      attachmentMime = attachmentMime,
      attachmentSize = attachmentSize,
      localAttachmentPath = attachmentPath,
      replyToMessageId = replyToMessageId,
      replyToJson = replyTo?.toDto()?.let { json.encodeToString(it) },
      mentionedUserIdsJson = json.encodeToString(mentionedUserIds),
      mentionsAll = mentionsAll,
    )
    chatDao.upsertMessage(optimistic)

    return dispatchLocalMessage(
      projectId = projectId,
      localEntity = optimistic,
    )
  }

  override suspend fun sendMessageWithAttachments(
    projectId: String,
    content: String,
    referencedEntryId: String?,
    actorUserId: String,
    actorName: String,
    referencedEntry: ReferencedEntrySummary?,
    photoPaths: List<String>,
    localFiles: List<ChatLocalFileUpload>,
    mentionedUserIds: List<String>,
    mentionsAll: Boolean,
    replyToMessageId: String?,
    replyTo: ChatReplySummary?,
  ): AppResult<ChatMessage> {
    val trimmed = content.trim()
    val clampedPhotos = photoPaths.take(ChatAttachmentLimits.MAX_IMAGES)
    val clampedFiles = localFiles.take(ChatAttachmentLimits.MAX_FILES)
    val localId = "local:${UUID.randomUUID()}"
    val optimisticAttachments = buildList {
      clampedPhotos.forEach { path ->
        add(
          ChatAttachmentDto(
            kind = "image",
            key = "",
            name = "Photo",
            mime = "image/jpeg",
            localPath = path,
          ),
        )
      }
      clampedFiles.forEach { file ->
        add(
          ChatAttachmentDto(
            kind = "file",
            key = "",
            name = file.name,
            mime = file.mime,
            size = file.sizeBytes,
            localPath = file.filePath,
          ),
        )
      }
    }
    val firstFile = clampedFiles.firstOrNull()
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
      localPhotoPath = clampedPhotos.firstOrNull(),
      attachmentName = firstFile?.name,
      attachmentMime = firstFile?.mime,
      attachmentSize = firstFile?.sizeBytes,
      localAttachmentPath = firstFile?.filePath,
      attachmentsJson = json.encodeToString(optimisticAttachments),
      replyToMessageId = replyToMessageId,
      replyToJson = replyTo?.toDto()?.let { json.encodeToString(it) },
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
      val localAttachmentDtos = runCatching {
        json.decodeFromString<List<ChatAttachmentDto>>(localEntity.attachmentsJson)
      }.getOrDefault(emptyList())

      val uploadedAttachments = mutableListOf<ChatAttachmentDto>()
      if (localAttachmentDtos.isNotEmpty()) {
        for (item in localAttachmentDtos) {
          if (item.key.isNotBlank()) {
            uploadedAttachments += item.copy(localPath = null)
          } else if (item.kind.equals("image", ignoreCase = true) && !item.localPath.isNullOrBlank()) {
            val bytes = receiptFileStorage.readPhotoBytes(item.localPath)
              ?: throw IllegalStateException("Photo file not found")
            val key = remoteDataSource.uploadPhoto(
              projectId = projectId,
              objectKey = "chat/${UUID.randomUUID()}.jpg",
              bytes = bytes,
            )
            uploadedAttachments += item.copy(key = key, localPath = null)
          } else if (!item.localPath.isNullOrBlank()) {
            val file = File(item.localPath)
            if (!file.exists()) throw IllegalStateException("Attachment file not found")
            val ext = item.name
              ?.substringAfterLast('.', "")
              ?.lowercase()
              ?.filter { it.isLetterOrDigit() }
              ?.takeIf { it.isNotBlank() }
              ?: "bin"
            val key = remoteDataSource.uploadFile(
              projectId = projectId,
              objectKey = "chat/docs/${UUID.randomUUID()}.$ext",
              bytes = file.readBytes(),
              mimeType = item.mime ?: "application/octet-stream",
            )
            uploadedAttachments += item.copy(key = key, localPath = null)
          }
        }
      } else {
        // Legacy single-attachment path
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
        if (photoKey != null) {
          uploadedAttachments += ChatAttachmentDto(kind = "image", key = photoKey, name = "Photo", mime = "image/jpeg")
        }
        val attachmentKey = when {
          !localEntity.attachmentKey.isNullOrBlank() -> localEntity.attachmentKey
          !localEntity.localAttachmentPath.isNullOrBlank() -> {
            val file = File(localEntity.localAttachmentPath)
            if (!file.exists()) throw IllegalStateException("Attachment file not found")
            val ext = localEntity.attachmentName
              ?.substringAfterLast('.', "")
              ?.lowercase()
              ?.filter { it.isLetterOrDigit() }
              ?.takeIf { it.isNotBlank() }
              ?: "bin"
            remoteDataSource.uploadFile(
              projectId = projectId,
              objectKey = "chat/docs/${UUID.randomUUID()}.$ext",
              bytes = file.readBytes(),
              mimeType = localEntity.attachmentMime ?: "application/octet-stream",
            )
          }
          else -> null
        }
        if (attachmentKey != null) {
          uploadedAttachments += ChatAttachmentDto(
            kind = "file",
            key = attachmentKey,
            name = localEntity.attachmentName,
            mime = localEntity.attachmentMime,
            size = localEntity.attachmentSize,
          )
        }
      }

      val firstImage = uploadedAttachments.firstOrNull { it.kind.equals("image", ignoreCase = true) }
      val firstFile = uploadedAttachments.firstOrNull { !it.kind.equals("image", ignoreCase = true) }

      val mentionedIds = runCatching {
        json.decodeFromString<List<String>>(localEntity.mentionedUserIdsJson)
      }.getOrDefault(emptyList())
      val serverDto = remoteDataSource.sendMessage(
        projectId = projectId,
        request = SendChatMessageRequest(
          content = localEntity.content,
          referencedEntryId = localEntity.referencedEntryId,
          photoKey = firstImage?.key,
          mentionedUserIds = mentionedIds,
          mentionsAll = localEntity.mentionsAll,
          replyToMessageId = localEntity.replyToMessageId,
          attachmentKey = firstFile?.key,
          attachmentName = firstFile?.name,
          attachmentMime = firstFile?.mime,
          attachmentSize = firstFile?.size,
          attachments = uploadedAttachments,
        ),
      )
      // Preserve local paths on image attachments for instant rendering without refetch flicker
      val mergedAttachments = if (serverDto.attachments.isNotEmpty() && localAttachmentDtos.isNotEmpty()) {
        serverDto.attachments.mapIndexed { idx, srv ->
          val localPath = localAttachmentDtos.getOrNull(idx)?.localPath
          if (localPath != null) srv.copy(localPath = localPath) else srv
        }
      } else {
        serverDto.attachments
      }
      val enrichedEntity = serverDto.copy(
        senderName = serverDto.senderName.takeIf { it.isNotBlank() && it != "Partner" }
          ?: localEntity.senderName,
        attachments = mergedAttachments,
      ).toEntity(json).copy(
        referencedEntryJson = localEntity.referencedEntryJson,
        localPhotoPath = localEntity.localPhotoPath,
        localAttachmentPath = localEntity.localAttachmentPath,
        replyToJson = serverDto.replyTo?.let { json.encodeToString(it) } ?: localEntity.replyToJson,
      )
      chatDao.promoteLocalMessage(localId = localEntity.id, serverMessage = enrichedEntity)
      localAttachmentDtos
        .filter { !it.kind.equals("image", ignoreCase = true) && !it.localPath.isNullOrBlank() }
        .forEach { runCatching { File(it.localPath!!).delete() } }
      localEntity.localAttachmentPath?.let { path -> runCatching { File(path).delete() } }
      enrichedEntity.toDomain(json)
    }
    if (result is AppResult.Error) {
      chatDao.upsertMessage(localEntity.copy(isPendingLocal = false, isFailedLocal = true))
    }
    return result
  }

  override suspend fun toggleBookmark(
    projectId: String,
    messageId: String,
  ): AppResult<Boolean> = safeCall(json) {
    val res = remoteDataSource.toggleBookmark(projectId, messageId)
    chatDao.updateBookmark(messageId, res.isBookmarked)
    res.isBookmarked
  }

  override suspend fun togglePin(
    projectId: String,
    messageId: String,
  ): AppResult<Boolean> = safeCall(json) {
    val res = remoteDataSource.togglePin(projectId, messageId)
    chatDao.updatePin(
      messageId = messageId,
      pinnedAtIso = res.pinnedAt,
      pinnedBy = res.pinnedBy,
      pinnedByName = res.pinnedByName,
    )
    res.isPinned
  }

  override suspend fun toggleReaction(
    projectId: String,
    messageId: String,
    emoji: String,
  ): AppResult<List<ChatReactionGroup>> {
    val existingEntity = chatDao.getMessageById(messageId)
    val previousReactionsJson = existingEntity?.reactionsJson ?: "[]"
    val version = reactionVersions.computeIfAbsent(messageId) { AtomicLong(0L) }.incrementAndGet()

    if (existingEntity != null) {
      val currentReactions = runCatching {
        json.decodeFromString<List<ChatReactionGroupDto>>(previousReactionsJson)
      }.getOrDefault(emptyList())
      val optimistic = applyOptimisticReactionToggle(currentReactions, emoji)
      chatDao.updateReactions(messageId, json.encodeToString(optimistic))
    }

    val trimmed = emoji.trim()
    val mutex = reactionMutexes.computeIfAbsent(messageId) { Mutex() }
    return safeCall(json) {
      mutex.withLock {
        try {
          var res = remoteDataSource.toggleReaction(projectId, messageId, trimmed)
          val staleEmojis = res.reactions
            .filter { it.reactedByMe && it.emoji != trimmed }
            .map { it.emoji }
          for (stale in staleEmojis) {
            res = remoteDataSource.toggleReaction(projectId, messageId, stale)
          }
          if (reactionVersions[messageId]?.get() == version) {
            chatDao.updateReactions(messageId, json.encodeToString(res.reactions))
          }
          res.reactions.map { it.toDomain() }
        } catch (ce: CancellationException) {
          throw ce
        } catch (t: Throwable) {
          if (existingEntity != null && reactionVersions[messageId]?.get() == version) {
            chatDao.updateReactions(messageId, previousReactionsJson)
          }
          throw t
        }
      }
    }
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

internal fun applyOptimisticReactionToggle(
  current: List<ChatReactionGroupDto>,
  emoji: String,
): List<ChatReactionGroupDto> {
  val trimmed = emoji.trim()
  if (trimmed.isEmpty()) return current
  val alreadyReactedSame = current.any { it.emoji == trimmed && it.reactedByMe }
  if (alreadyReactedSame) {
    return current.mapNotNull { group ->
      if (group.emoji == trimmed) {
        val nextCount = group.count - 1
        if (nextCount <= 0) null else group.copy(count = nextCount, reactedByMe = false)
      } else {
        group
      }
    }
  }

  // Enforce at most one reaction per user per message: remove any previous reaction by me first.
  val withoutMyPrevious = current.mapNotNull { group ->
    if (group.reactedByMe && group.emoji != trimmed) {
      val nextCount = group.count - 1
      if (nextCount <= 0) null else group.copy(count = nextCount, reactedByMe = false)
    } else {
      group
    }
  }.toMutableList()

  val targetIdx = withoutMyPrevious.indexOfFirst { it.emoji == trimmed }
  if (targetIdx < 0) {
    withoutMyPrevious += ChatReactionGroupDto(
      emoji = trimmed,
      count = 1,
      userIds = emptyList(),
      reactedByMe = true,
    )
  } else {
    val existing = withoutMyPrevious[targetIdx]
    withoutMyPrevious[targetIdx] = existing.copy(count = existing.count + 1, reactedByMe = true)
  }
  return withoutMyPrevious
}
