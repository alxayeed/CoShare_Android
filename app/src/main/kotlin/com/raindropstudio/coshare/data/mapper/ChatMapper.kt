package com.raindropstudio.coshare.data.mapper

import com.raindropstudio.coshare.data.local.db.entity.ChatInboxEntity
import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import com.raindropstudio.coshare.data.remote.dto.ChatAttachmentDto
import com.raindropstudio.coshare.data.remote.dto.ChatInboxItemDto
import com.raindropstudio.coshare.data.remote.dto.ChatMessageDto
import com.raindropstudio.coshare.data.remote.dto.ChatReactionGroupDto
import com.raindropstudio.coshare.data.remote.dto.ChatReaderDto
import com.raindropstudio.coshare.data.remote.dto.ChatReplySummaryDto
import com.raindropstudio.coshare.data.remote.dto.ReferencedEntryDto
import com.raindropstudio.coshare.domain.model.ChatAttachment
import com.raindropstudio.coshare.domain.model.ChatAttachmentKind
import com.raindropstudio.coshare.domain.model.ChatInboxItem
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatReactionGroup
import com.raindropstudio.coshare.domain.model.ChatReader
import com.raindropstudio.coshare.domain.model.ChatReplySummary
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.MoneyFormatter
import com.raindropstudio.coshare.domain.model.ProjectStatus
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

fun ChatReplySummaryDto.toDomain(): ChatReplySummary = ChatReplySummary(
  id = id,
  senderId = senderId,
  senderName = senderName,
  content = content,
  hasPhoto = hasPhoto,
  attachmentName = attachmentName,
)

fun ChatReplySummary.toDto(): ChatReplySummaryDto = ChatReplySummaryDto(
  id = id,
  senderId = senderId,
  senderName = senderName,
  content = content,
  hasPhoto = hasPhoto,
  attachmentName = attachmentName,
)

fun ChatAttachmentDto.toDomain(): ChatAttachment = ChatAttachment(
  kind = ChatAttachmentKind.fromWire(kind),
  key = key,
  name = name?.takeIf { it.isNotBlank() } ?: key.substringAfterLast('/').ifBlank {
    if (ChatAttachmentKind.fromWire(kind) == ChatAttachmentKind.IMAGE) "Photo" else "Document"
  },
  mime = mime,
  size = size,
  localPath = localPath,
)

fun ChatReactionGroupDto.toDomain(): ChatReactionGroup = ChatReactionGroup(
  emoji = emoji,
  count = count,
  userIds = userIds,
  reactedByMe = reactedByMe,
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
  attachment = attachmentKey?.takeIf { it.isNotBlank() }?.let { key ->
    ChatAttachment(
      kind = ChatAttachmentKind.FILE,
      key = key,
      name = attachmentName?.takeIf { it.isNotBlank() } ?: key.substringAfterLast('/'),
      mime = attachmentMime,
      size = attachmentSize,
    )
  },
  attachments = attachments.map { it.toDomain() },
  replyToMessageId = replyToMessageId,
  replyTo = replyTo?.toDomain(),
  pinnedAt = pinnedAt?.let { parseInstantOrNull(it) },
  pinnedBy = pinnedBy,
  pinnedByName = pinnedByName,
  isBookmarked = isBookmarked,
  reactions = reactions.map { it.toDomain() },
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
  attachmentKey = attachmentKey,
  attachmentName = attachmentName,
  attachmentMime = attachmentMime,
  attachmentSize = attachmentSize,
  attachmentsJson = json.encodeToString(attachments),
  replyToMessageId = replyToMessageId,
  replyToJson = replyTo?.let { json.encodeToString(it) },
  pinnedAtIso = pinnedAt,
  pinnedBy = pinnedBy,
  pinnedByName = pinnedByName,
  isBookmarked = isBookmarked,
  reactionsJson = json.encodeToString(reactions),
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
  val reply = replyToJson?.let { raw ->
    runCatching { json.decodeFromString<ChatReplySummaryDto>(raw) }.getOrNull()?.toDomain()
  }
  val reactionGroups = runCatching { json.decodeFromString<List<ChatReactionGroupDto>>(reactionsJson) }
    .getOrDefault(emptyList())
    .map { it.toDomain() }
  val parsedAttachments = runCatching { json.decodeFromString<List<ChatAttachmentDto>>(attachmentsJson) }
    .getOrDefault(emptyList())
    .map { it.toDomain() }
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
    attachment = attachmentKey?.takeIf { it.isNotBlank() }?.let { key ->
      ChatAttachment(
        key = key,
        name = attachmentName?.takeIf { it.isNotBlank() } ?: key.substringAfterLast('/'),
        mime = attachmentMime,
        size = attachmentSize,
      )
    } ?: attachmentName?.takeIf { it.isNotBlank() && !localAttachmentPath.isNullOrBlank() }?.let { name ->
      ChatAttachment(
        key = "",
        name = name,
        mime = attachmentMime,
        size = attachmentSize,
      )
    },
    localAttachmentPath = localAttachmentPath,
    attachments = parsedAttachments,
    replyToMessageId = replyToMessageId,
    replyTo = reply,
    pinnedAt = pinnedAtIso?.let { parseInstantOrNull(it) },
    pinnedBy = pinnedBy,
    pinnedByName = pinnedByName,
    isBookmarked = isBookmarked,
    reactions = reactionGroups,
    mentionedUserIds = mentionedIds,
    mentionsAll = mentionsAll,
    createdAt = parseInstantOrNull(createdAtIso) ?: Instant.EPOCH,
    isPendingLocal = isPendingLocal,
    isFailedLocal = isFailedLocal,
  )
}

fun ChatInboxItemDto.toDomain(): ChatInboxItem = ChatInboxItem(
  projectId = projectId,
  projectName = projectName,
  colorHex = colorHex,
  coverPhotoKey = coverPhotoKey,
  projectStatus = if (projectStatus.equals("archived", ignoreCase = true)) {
    ProjectStatus.ARCHIVED
  } else {
    ProjectStatus.ACTIVE
  },
  memberCount = memberCount,
  lastMessageId = lastMessageId,
  lastSenderId = lastSenderId,
  lastSenderName = lastSenderName,
  lastMessageType = ChatMessageType.fromWire(lastMessageType),
  lastContent = lastContent,
  lastHasPhoto = lastHasPhoto,
  lastAttachmentName = lastAttachmentName,
  lastMentionedMe = lastMentionedMe,
  lastCreatedAt = parseInstantOrNull(lastCreatedAt) ?: Instant.EPOCH,
  unreadCount = unreadCount.coerceAtLeast(0),
  unreadMentionCount = unreadMentionCount.coerceAtLeast(0),
)

fun ChatInboxItemDto.toEntity(): ChatInboxEntity = ChatInboxEntity(
  projectId = projectId,
  projectName = projectName,
  colorHex = colorHex,
  coverPhotoKey = coverPhotoKey,
  projectStatus = projectStatus,
  memberCount = memberCount,
  lastMessageId = lastMessageId,
  lastSenderId = lastSenderId,
  lastSenderName = lastSenderName,
  lastMessageType = lastMessageType,
  lastContent = lastContent,
  lastHasPhoto = lastHasPhoto,
  lastAttachmentName = lastAttachmentName,
  lastMentionedMe = lastMentionedMe,
  lastCreatedAtIso = lastCreatedAt,
  unreadCount = unreadCount.coerceAtLeast(0),
  unreadMentionCount = unreadMentionCount.coerceAtLeast(0),
)

fun ChatInboxEntity.toDomain(): ChatInboxItem = ChatInboxItem(
  projectId = projectId,
  projectName = projectName,
  colorHex = colorHex,
  coverPhotoKey = coverPhotoKey,
  projectStatus = if (projectStatus.equals("archived", ignoreCase = true)) {
    ProjectStatus.ARCHIVED
  } else {
    ProjectStatus.ACTIVE
  },
  memberCount = memberCount,
  lastMessageId = lastMessageId,
  lastSenderId = lastSenderId,
  lastSenderName = lastSenderName,
  lastMessageType = ChatMessageType.fromWire(lastMessageType),
  lastContent = lastContent,
  lastHasPhoto = lastHasPhoto,
  lastAttachmentName = lastAttachmentName,
  lastMentionedMe = lastMentionedMe,
  lastCreatedAt = parseInstantOrNull(lastCreatedAtIso) ?: Instant.EPOCH,
  unreadCount = unreadCount.coerceAtLeast(0),
  unreadMentionCount = unreadMentionCount.coerceAtLeast(0),
)
