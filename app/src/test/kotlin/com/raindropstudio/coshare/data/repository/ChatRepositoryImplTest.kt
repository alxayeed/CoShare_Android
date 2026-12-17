package com.raindropstudio.coshare.data.repository

import com.raindropstudio.coshare.core.media.ReceiptFileStorage
import com.raindropstudio.coshare.core.media.StoredReceiptPhoto
import com.raindropstudio.coshare.data.local.db.dao.ChatDao
import com.raindropstudio.coshare.data.local.db.entity.ChatInboxEntity
import com.raindropstudio.coshare.data.local.db.entity.ChatMessageEntity
import com.raindropstudio.coshare.data.remote.dto.ChatInboxItemDto
import com.raindropstudio.coshare.data.remote.dto.ChatMessageDto
import com.raindropstudio.coshare.data.remote.dto.ChatReactionGroupDto
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesDeliveredRequest
import com.raindropstudio.coshare.data.remote.dto.MarkMessagesReadRequest
import com.raindropstudio.coshare.data.remote.dto.SendChatMessageRequest
import com.raindropstudio.coshare.data.remote.dto.ToggleBookmarkResponseDto
import com.raindropstudio.coshare.data.remote.dto.TogglePinResponseDto
import com.raindropstudio.coshare.data.remote.dto.ToggleReactionResponseDto
import com.raindropstudio.coshare.data.remote.source.ChatRealtimeEvent
import com.raindropstudio.coshare.data.remote.source.ChatRealtimeSource
import com.raindropstudio.coshare.data.remote.source.ChatRemoteDataSource
import com.raindropstudio.coshare.domain.model.AppError
import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatDeliveryStatus
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import java.io.IOException
import java.math.BigDecimal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatRepositoryImplTest {

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private class FakeChatDao : ChatDao {
    private val items = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    private val inboxItems = MutableStateFlow<List<ChatInboxEntity>>(emptyList())

    override fun observeChatInbox(): Flow<List<ChatInboxEntity>> =
      inboxItems.map { list ->
        list.filter { it.lastMessageId.isNotBlank() }
          .sortedWith(compareByDescending<ChatInboxEntity> { it.lastCreatedAtIso }.thenByDescending { it.lastMessageId })
      }

    override suspend fun upsertInboxItems(items: List<ChatInboxEntity>) {
      val map = inboxItems.value.associateBy { it.projectId }.toMutableMap()
      items.forEach { map[it.projectId] = it }
      inboxItems.value = map.values.toList()
    }

    override suspend fun clearChatInbox() {
      inboxItems.value = emptyList()
    }

    override suspend fun markInboxProjectRead(projectId: String) {
      inboxItems.value = inboxItems.value.map {
        if (it.projectId == projectId) it.copy(unreadCount = 0, unreadMentionCount = 0) else it
      }
    }

    override fun observeMessages(projectId: String): Flow<List<ChatMessageEntity>> =
      items.map { list ->
        list.filter { it.projectId == projectId }
          .sortedWith(compareBy<ChatMessageEntity> { it.createdAtIso }.thenBy { it.id })
      }

    override suspend fun getMessageById(id: String): ChatMessageEntity? =
      items.value.firstOrNull { it.id == id }

    override suspend fun getLatestSyncedMessageId(projectId: String): String? =
      items.value.filter { it.projectId == projectId && !it.isPendingLocal && !it.isFailedLocal }
        .maxWithOrNull(compareBy<ChatMessageEntity> { it.createdAtIso }.thenBy { it.id })
        ?.id

    override suspend fun upsertMessages(messages: List<ChatMessageEntity>) {
      val map = items.value.associateBy { it.id }.toMutableMap()
      messages.forEach { map[it.id] = it }
      items.value = map.values.toList()
    }

    override suspend fun upsertMessage(message: ChatMessageEntity) {
      upsertMessages(listOf(message))
    }

    override suspend fun deleteMessageById(id: String) {
      items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun clearSyncedMessages(projectId: String) {
      items.value = items.value.filterNot { it.projectId == projectId && !it.isPendingLocal && !it.isFailedLocal }
    }

    override suspend fun updateBookmark(messageId: String, isBookmarked: Boolean) {
      items.value = items.value.map { if (it.id == messageId) it.copy(isBookmarked = isBookmarked) else it }
    }

    override suspend fun updatePin(messageId: String, pinnedAtIso: String?, pinnedBy: String?, pinnedByName: String?) {
      items.value = items.value.map {
        if (it.id == messageId) it.copy(pinnedAtIso = pinnedAtIso, pinnedBy = pinnedBy, pinnedByName = pinnedByName) else it
      }
    }

    override suspend fun updateReactions(messageId: String, reactionsJson: String) {
      items.value = items.value.map { if (it.id == messageId) it.copy(reactionsJson = reactionsJson) else it }
    }
  }

  private class FakeChatRemoteDataSource : ChatRemoteDataSource {
    var inboxToReturn: List<ChatInboxItemDto> = emptyList()
    var messagesToReturn: List<ChatMessageDto> = emptyList()
    var lastAfterId: String? = null
    var sendResponse: (() -> ChatMessageDto)? = null
    var lastSendRequest: SendChatMessageRequest? = null
    var lastReadRequest: MarkMessagesReadRequest? = null
    val deliveredRequests = mutableListOf<MarkMessagesDeliveredRequest>()
    val uploadedKeys = mutableListOf<String>()

    override suspend fun getChatInbox(): List<ChatInboxItemDto> = inboxToReturn

    override suspend fun getMessages(
      projectId: String,
      afterMessageId: String?,
      limit: Int,
    ): List<ChatMessageDto> {
      lastAfterId = afterMessageId
      return messagesToReturn
    }

    override suspend fun sendMessage(
      projectId: String,
      request: SendChatMessageRequest,
    ): ChatMessageDto {
      lastSendRequest = request
      return sendResponse?.invoke() ?: ChatMessageDto(
        id = "msg-srv-1",
        projectId = projectId,
        senderId = "u-1",
        senderName = "Tanvir Rahman",
        messageType = "text",
        content = request.content,
        referencedEntryId = request.referencedEntryId,
        createdAt = "2026-12-06T12:00:00Z",
      )
    }

    override suspend fun markMessagesRead(projectId: String, request: MarkMessagesReadRequest) {
      lastReadRequest = request
    }

    override suspend fun markMessagesDelivered(
      projectId: String,
      request: MarkMessagesDeliveredRequest,
    ) {
      deliveredRequests += request
    }

    override suspend fun uploadPhoto(projectId: String, objectKey: String, bytes: ByteArray): String {
      uploadedKeys += objectKey
      return objectKey
    }

    override suspend fun uploadFile(
      projectId: String,
      objectKey: String,
      bytes: ByteArray,
      mimeType: String,
    ): String {
      uploadedKeys += objectKey
      return objectKey
    }

    override suspend fun toggleBookmark(projectId: String, messageId: String): ToggleBookmarkResponseDto =
      ToggleBookmarkResponseDto(messageId = messageId, isBookmarked = true)

    override suspend fun togglePin(projectId: String, messageId: String): TogglePinResponseDto =
      TogglePinResponseDto(messageId = messageId, isPinned = true)

    var toggleReactionHandler: (suspend (String, String, String) -> ToggleReactionResponseDto)? = null

    override suspend fun toggleReaction(projectId: String, messageId: String, emoji: String): ToggleReactionResponseDto =
      toggleReactionHandler?.invoke(projectId, messageId, emoji)
        ?: ToggleReactionResponseDto(messageId = messageId, reactions = emptyList())
  }

  private val fakeStorage = object : ReceiptFileStorage {
    override fun createCameraCaptureFile(): java.io.File = java.io.File("capture.jpg")
    override suspend fun persistCompressedFromUri(uri: android.net.Uri): StoredReceiptPhoto? = null
    override suspend fun readPhotoBytes(filePath: String): ByteArray? = byteArrayOf(1, 2, 3)
    override suspend fun deleteIfExists(filePath: String?) = Unit
  }

  private val fakeRealtime = object : ChatRealtimeSource {
    override fun observeProjectChatEvents(projectId: String): Flow<Unit> = emptyFlow()
    override fun observeProjectChatStream(projectId: String): Flow<ChatRealtimeEvent> = emptyFlow()
  }

  @Test
  fun sendMessage_promotesOptimisticMessageOnSuccessAndMarksFailedOnNetworkError() = runTest {
    val dao = FakeChatDao()
    val remote = FakeChatRemoteDataSource()
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    val ref = ReferencedEntrySummary("e-1", LedgerEntryType.EXPENSE, "Urea", BigDecimal("1200.00"))
    val ok = repo.sendMessage(
      projectId = "p-1",
      content = "Check receipt",
      referencedEntryId = "e-1",
      actorUserId = "u-1",
      actorName = "Tanvir Rahman",
      referencedEntry = ref,
    )
    assertTrue(ok is AppResult.Success)
    assertEquals("Check receipt", remote.lastSendRequest?.content)
    assertEquals("e-1", remote.lastSendRequest?.referencedEntryId)

    val cachedAfterSuccess = repo.observeMessages("p-1").first()
    assertEquals(1, cachedAfterSuccess.size)
    assertEquals("msg-srv-1", cachedAfterSuccess.single().id)
    assertEquals("Urea", cachedAfterSuccess.single().referencedEntry?.description)

    // Network failure marks local message FAILED and retry promotes it
    var failOnce = true
    remote.sendResponse = {
      if (failOnce) {
        failOnce = false
        throw IOException("Offline")
      }
      ChatMessageDto(
        id = "msg-srv-2",
        projectId = "p-1",
        senderId = "u-1",
        senderName = "Tanvir Rahman",
        content = "Retry msg",
        createdAt = "2026-12-06T12:05:00Z",
      )
    }

    val failed = repo.sendMessage(
      projectId = "p-1",
      content = "Retry msg",
      referencedEntryId = null,
      actorUserId = "u-1",
      actorName = "Tanvir Rahman",
      referencedEntry = null,
    )
    assertTrue(failed is AppResult.Error)
    assertEquals(AppError.NetworkUnavailable, (failed as AppResult.Error).error)

    val withFailed = repo.observeMessages("p-1").first()
    val failedMsg = withFailed.first { it.content == "Retry msg" }
    assertEquals(ChatDeliveryStatus.FAILED, failedMsg.deliveryStatus)

    val retried = repo.retryFailedMessage("p-1", failedMsg.id)
    assertTrue(retried is AppResult.Success)
    val finalMessages = repo.observeMessages("p-1").first()
    assertTrue(finalMessages.any { it.id == "msg-srv-2" && !it.isFailedLocal })
  }

  @Test
  fun refreshMessages_fullAndIncrementalAndMarkRead() = runTest {
    val dao = FakeChatDao()
    val remote = FakeChatRemoteDataSource().apply {
      messagesToReturn = listOf(
        ChatMessageDto(
          id = "msg-1",
          projectId = "p-1",
          senderId = "u-2",
          senderName = "Rahim Uddin",
          content = "First",
          createdAt = "2026-12-06T10:00:00Z",
        ),
      )
    }
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    assertTrue(repo.refreshMessages("p-1", afterMessageId = null) is AppResult.Success)
    assertEquals(1, repo.observeMessages("p-1").first().size)

    remote.messagesToReturn = listOf(
      ChatMessageDto(
        id = "msg-2",
        projectId = "p-1",
        senderId = "u-2",
        senderName = "Rahim Uddin",
        content = "Second",
        createdAt = "2026-12-06T10:05:00Z",
      ),
    )
    assertTrue(repo.refreshMessages("p-1", afterMessageId = "msg-1") is AppResult.Success)
    assertEquals("msg-1", remote.lastAfterId)
    assertEquals(2, repo.observeMessages("p-1").first().size)

    assertTrue(repo.markMessagesRead("p-1", "msg-2") is AppResult.Success)
    assertEquals("msg-2", remote.lastReadRequest?.lastReadMessageId)
  }

  @Test
  fun refreshMessages_acknowledgesDeliveryOncePerNewestMessage() = runTest {
    val dao = FakeChatDao()
    val remote = FakeChatRemoteDataSource().apply {
      messagesToReturn = listOf(
        ChatMessageDto("msg-1", "p-1", "u-2", content = "A", createdAt = "2026-12-06T10:00:00Z"),
        ChatMessageDto("msg-2", "p-1", "u-2", content = "B", createdAt = "2026-12-06T10:05:00Z"),
      )
    }
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    repo.refreshMessages("p-1")
    repo.refreshMessages("p-1")
    assertEquals(listOf("msg-2"), remote.deliveredRequests.map { it.lastDeliveredMessageId })

    remote.messagesToReturn = remote.messagesToReturn + ChatMessageDto(
      "msg-3", "p-1", "u-2", content = "C", createdAt = "2026-12-06T10:10:00Z",
    )
    repo.refreshMessages("p-1")
    assertEquals(listOf("msg-2", "msg-3"), remote.deliveredRequests.map { it.lastDeliveredMessageId })
  }

  @Test
  fun sendMessage_withPhoto_uploadsThenSendsPhotoKey() = runTest {
    val dao = FakeChatDao()
    val remote = FakeChatRemoteDataSource()
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    val result = repo.sendMessage(
      projectId = "p-1",
      content = "",
      actorUserId = "u-1",
      actorName = "Tanvir Rahman",
      photoPath = "/tmp/photo.jpg",
    )

    assertTrue(result is AppResult.Success)
    assertEquals(1, remote.uploadedKeys.size)
    assertTrue(remote.uploadedKeys.single().startsWith("chat/"))
    assertEquals(remote.uploadedKeys.single(), remote.lastSendRequest?.photoKey)
  }

  @Test
  fun sendMessage_passesMentionedUserIdsAndMentionsAllToRemote() = runTest {
    val dao = FakeChatDao()
    val remote = FakeChatRemoteDataSource()
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    val result = repo.sendMessage(
      projectId = "p-1",
      content = "@Rahim Uddin and @All please review",
      actorUserId = "u-1",
      actorName = "Tanvir Rahman",
      mentionedUserIds = listOf("u-2"),
      mentionsAll = true,
    )

    assertTrue(result is AppResult.Success)
    assertEquals(listOf("u-2"), remote.lastSendRequest?.mentionedUserIds)
    assertEquals(true, remote.lastSendRequest?.mentionsAll)
  }

  @Test
  fun refreshChatInbox_filtersEmptyAndMarkMessagesReadClearsUnreadCounts() = runTest {
    val dao = FakeChatDao()
    val remote = FakeChatRemoteDataSource().apply {
      inboxToReturn = listOf(
        ChatInboxItemDto(
          projectId = "p-1",
          projectName = "Active Project",
          lastMessageId = "msg-1",
          lastSenderId = "u-2",
          lastSenderName = "Rahim",
          lastMessageType = "text",
          lastContent = "Hello",
          lastCreatedAt = "2026-12-12T10:00:00Z",
          unreadCount = 3,
          unreadMentionCount = 1,
        ),
        ChatInboxItemDto(
          projectId = "p-empty",
          projectName = "Empty Project",
          lastMessageId = "",
          lastSenderId = "",
          lastSenderName = "",
          lastMessageType = "text",
          lastContent = "",
          lastCreatedAt = "2026-12-12T09:00:00Z",
          unreadCount = 0,
          unreadMentionCount = 0,
        ),
      )
    }
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    val result = repo.refreshChatInbox()
    assertTrue(result is AppResult.Success)
    val cached = repo.observeChatInbox().first()
    assertEquals(listOf("p-1"), cached.map { it.projectId })
    assertEquals(3, cached.single().unreadCount)
    assertEquals(1, cached.single().unreadMentionCount)

    repo.markMessagesRead("p-1", "msg-1")
    val afterRead = repo.observeChatInbox().first()
    assertEquals(0, afterRead.single().unreadCount)
    assertEquals(0, afterRead.single().unreadMentionCount)
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  @Test
  fun toggleReaction_updatesRoomOptimisticallyBeforeRemoteCompletes_andReconciles() = runTest {
    val dao = FakeChatDao()
    val gate = CompletableDeferred<ToggleReactionResponseDto>()
    val remote = FakeChatRemoteDataSource().apply {
      toggleReactionHandler = { _, _, _ -> gate.await() }
    }
    val initialReactions = listOf(
      ChatReactionGroupDto(emoji = "🎉", count = 2, userIds = listOf("u-2", "u-3"), reactedByMe = false),
      ChatReactionGroupDto(emoji = "👍", count = 1, userIds = listOf("u-1"), reactedByMe = true),
    )
    dao.upsertMessage(
      ChatMessageEntity(
        id = "msg-1",
        projectId = "p-1",
        senderId = "u-2",
        senderName = "Rahim",
        senderAvatarUrl = null,
        messageType = "text",
        content = "Hello",
        referencedEntryId = null,
        referencedEntryJson = null,
        readByJson = "[]",
        reactionsJson = json.encodeToString(initialReactions),
        createdAtIso = "2026-12-17T10:00:00Z",
      ),
    )
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    // Launch toggle while remote is suspended on gate
    val deferred = async { repo.toggleReaction("p-1", "msg-1", "🎉") }
    advanceUntilIdle()

    // Room reflects optimistic switch immediately: 🎉 (2 -> 3, reactedByMe = true) and previous 👍 removed
    val optimisticMsg = repo.observeMessages("p-1").first().single()
    val party = optimisticMsg.reactions.first { it.emoji == "🎉" }
    assertEquals(3, party.count)
    assertTrue(party.reactedByMe)
    assertTrue(optimisticMsg.reactions.none { it.emoji == "👍" })

    // Reconcile with authoritative single-reaction server response
    val serverReactions = listOf(
      ChatReactionGroupDto(emoji = "🎉", count = 3, userIds = listOf("u-1", "u-2", "u-3"), reactedByMe = true),
    )
    gate.complete(ToggleReactionResponseDto(messageId = "msg-1", reactions = serverReactions))
    val res = deferred.await()
    assertTrue(res is AppResult.Success)
    val finalReactions = repo.observeMessages("p-1").first().single().reactions
    assertEquals(1, finalReactions.count { it.reactedByMe })
    assertEquals(3, finalReactions.first { it.emoji == "🎉" }.count)
  }

  @Test
  fun toggleReaction_withLegacyServerReturningTwoMyReactions_cleansUpPreviousReaction() = runTest {
    val dao = FakeChatDao()
    val calls = mutableListOf<String>()
    val remote = FakeChatRemoteDataSource().apply {
      toggleReactionHandler = { _, _, emoji ->
        calls += emoji
        if (emoji == "🎉" && calls.size == 1) {
          ToggleReactionResponseDto(
            messageId = "msg-1",
            reactions = listOf(
              ChatReactionGroupDto(emoji = "👍", count = 1, userIds = listOf("u-1"), reactedByMe = true),
              ChatReactionGroupDto(emoji = "🎉", count = 1, userIds = listOf("u-1"), reactedByMe = true),
            ),
          )
        } else {
          ToggleReactionResponseDto(
            messageId = "msg-1",
            reactions = listOf(
              ChatReactionGroupDto(emoji = "🎉", count = 1, userIds = listOf("u-1"), reactedByMe = true),
            ),
          )
        }
      }
    }
    dao.upsertMessage(
      ChatMessageEntity(
        id = "msg-1",
        projectId = "p-1",
        senderId = "u-2",
        senderName = "Rahim",
        senderAvatarUrl = null,
        messageType = "text",
        content = "Hello",
        referencedEntryId = null,
        referencedEntryJson = null,
        readByJson = "[]",
        reactionsJson = json.encodeToString(
          listOf(ChatReactionGroupDto(emoji = "👍", count = 1, userIds = listOf("u-1"), reactedByMe = true)),
        ),
        createdAtIso = "2026-12-17T10:00:00Z",
      ),
    )
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    val result = repo.toggleReaction("p-1", "msg-1", "🎉")
    assertTrue(result is AppResult.Success)
    assertEquals(listOf("🎉", "👍"), calls)
    val finalReactions = repo.observeMessages("p-1").first().single().reactions
    assertEquals(1, finalReactions.size)
    assertEquals("🎉", finalReactions.single().emoji)
  }

  @Test
  fun toggleReaction_rollsBackOptimisticChangeWhenRemoteFails() = runTest {
    val dao = FakeChatDao()
    val remote = FakeChatRemoteDataSource().apply {
      toggleReactionHandler = { _, _, _ -> throw IOException("Offline") }
    }
    val initialReactions = listOf(
      ChatReactionGroupDto(emoji = "👍", count = 1, userIds = listOf("u-1"), reactedByMe = true),
    )
    dao.upsertMessage(
      ChatMessageEntity(
        id = "msg-1",
        projectId = "p-1",
        senderId = "u-2",
        senderName = "Rahim",
        senderAvatarUrl = null,
        messageType = "text",
        content = "Hello",
        referencedEntryId = null,
        referencedEntryJson = null,
        readByJson = "[]",
        reactionsJson = json.encodeToString(initialReactions),
        createdAtIso = "2026-12-17T10:00:00Z",
      ),
    )
    val repo = ChatRepositoryImpl(dao, remote, fakeRealtime, fakeStorage, json)

    val result = repo.toggleReaction("p-1", "msg-1", "👍")
    assertTrue(result is AppResult.Error)
    assertEquals(AppError.NetworkUnavailable, (result as AppResult.Error).error)

    // Rolled back cleanly to original reactions
    val restored = repo.observeMessages("p-1").first().single().reactions
    assertEquals(1, restored.size)
    assertEquals("👍", restored.single().emoji)
    assertEquals(1, restored.single().count)
    assertTrue(restored.single().reactedByMe)
  }
}
