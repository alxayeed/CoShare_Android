package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import com.raindropstudio.coshare.data.remote.dto.ChatMessageDto
import com.raindropstudio.coshare.data.remote.dto.ChatReaderDto
import com.raindropstudio.coshare.data.remote.dto.ReferencedEntryDto
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatReader
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import java.time.Instant
import kotlinx.serialization.json.Json

fun ReferencedEntryDto.toDomain(): ReferencedEntrySummary = ReferencedEntrySummary(
  id = id,
  entryType = LedgerEntryType.fromWire(entryType),
  description = description,
  amount = MoneyFormatter.parseOrZero(amount),
)

fun ReferencedEntrySummary.toDto(): ReferencedEntryDto = ReferencedEntryDto(
  id = id,
  entryType = entryType.wireValue,
  description = description,
  amount = amount.toPlainString(),
)

fun ChatReaderDto.toDomain(): ChatReader = ChatReader(
  userId = userId,
  fullName = fullName,
  avatarUrl = avatarUrl,
)

fun ChatMessageDto.toDomain(): ChatMessage = ChatMessage(
  id = id,
  projectId = projectId,
  senderId = senderId,
  senderName = senderName,
  senderAvatarUrl = senderAvatarUrl,
  messageType = ChatMessageType.fromWire(messageType),
  content = content,
  referencedEntryId = referencedEntryId,
  referencedEntry = referencedEntry?.toDomain(),
  readBy = readBy.map { it.toDomain() },
  deliveredTo = deliveredTo.map { it.toDomain() },
  recipientCount = recipientCount,
  photoKey = photoKey,
  mentionedUserIds = mentionedUserIds,
  mentionsAll = mentionsAll,
  createdAt = parseInstantOrNull(createdAt) ?: Instant.EPOCH,
  isPendingLocal = false,
  isFailedLocal = false,
)

fun ChatMessageDto.toEntity(json: Json): ChatMessageEntity = ChatMessageEntity(
  id = id,
  projectId = projectId,
  senderId = senderId,
  senderName = senderName,
  senderAvatarUrl = senderAvatarUrl,
  messageType = messageType,
  content = content,
  referencedEntryId = referencedEntryId,
  referencedEntryJson = referencedEntry?.let { json.encodeToString(it) },
  readByJson = json.encodeToString(readBy),
  deliveredToJson = json.encodeToString(deliveredTo),
  recipientCount = recipientCount,
  photoKey = photoKey,
  mentionedUserIdsJson = json.encodeToString(mentionedUserIds),
  mentionsAll = mentionsAll,
  createdAtIso = createdAt,
  isPendingLocal = false,
  isFailedLocal = false,
)

fun ChatMessageEntity.toDomain(json: Json): ChatMessage {
  val referenced = referencedEntryJson?.let { raw ->
    runCatching { json.decodeFromString<ReferencedEntryDto>(raw) }.getOrNull()?.toDomain()
  }
  val readers = runCatching { json.decodeFromString<List<ChatReaderDto>>(readByJson) }
    .getOrDefault(emptyList())
    .map { it.toDomain() }
  val delivered = runCatching { json.decodeFromString<List<ChatReaderDto>>(deliveredToJson) }
    .getOrDefault(emptyList())
    .map { it.toDomain() }
  val mentionedIds = runCatching { json.decodeFromString<List<String>>(mentionedUserIdsJson) }
    .getOrDefault(emptyList())
  return ChatMessage(
    id = id,
    projectId = projectId,
    senderId = senderId,
    senderName = senderName,
    senderAvatarUrl = senderAvatarUrl,
    messageType = ChatMessageType.fromWire(messageType),
    content = content,
    referencedEntryId = referencedEntryId,
    referencedEntry = referenced,
    readBy = readers,
    deliveredTo = delivered,
    recipientCount = recipientCount,
    photoKey = photoKey,
    localPhotoPath = localPhotoPath,
    mentionedUserIds = mentionedIds,
    mentionsAll = mentionsAll,
    createdAt = parseInstantOrNull(createdAtIso) ?: Instant.EPOCH,
    isPendingLocal = isPendingLocal,
    isFailedLocal = isFailedLocal,
  )
}
