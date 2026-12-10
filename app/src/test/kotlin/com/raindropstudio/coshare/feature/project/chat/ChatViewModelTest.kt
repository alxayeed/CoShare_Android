package com.raindropstudio.coshare.feature.project.chat

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import com.raindropstudio.coshare.feature.ledger.FakeLedgerAuthRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerProjectRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerRepo
import com.raindropstudio.coshare.feature.ledger.sampleLedgerEntry
import com.raindropstudio.coshare.feature.ledger.sampleProjectDetails
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

  private val dispatcher = UnconfinedTestDispatcher()
  private val checkPermission = CheckPermissionUseCase()

  @Before
  fun setUp() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private class FakeChatRepository(
    initialMessages: List<ChatMessage> = emptyList(),
  ) : ChatRepository {
    val messagesFlow = MutableStateFlow(initialMessages)
    var sentContent: String? = null
    var sentReferencedEntryId: String? = null
    val markedReadIds = mutableListOf<String>()

    override fun observeMessages(projectId: String): Flow<List<ChatMessage>> = messagesFlow

    override fun observeRealtimeSignals(projectId: String): Flow<Unit> = emptyFlow()

    override suspend fun refreshMessages(
      projectId: String,
      afterMessageId: String?,
      limit: Int,
    ): AppResult<List<ChatMessage>> = AppResult.Success(messagesFlow.value)

    override suspend fun sendMessage(
      projectId: String,
      content: String,
      referencedEntryId: String?,
      actorUserId: String,
      actorName: String,
      referencedEntry: ReferencedEntrySummary?,
      photoPath: String?,
    ): AppResult<ChatMessage> {
      sentContent = content
      sentReferencedEntryId = referencedEntryId
      val message = ChatMessage(
        id = "msg-new-${messagesFlow.value.size + 1}",
        projectId = projectId,
        senderId = actorUserId,
        senderName = actorName,
        messageType = ChatMessageType.TEXT,
        content = content,
        referencedEntryId = referencedEntryId,
        referencedEntry = referencedEntry,
        createdAt = Instant.parse("2026-12-06T12:15:00Z"),
      )
      messagesFlow.update { it + message }
      return AppResult.Success(message)
    }

    override suspend fun retryFailedMessage(
      projectId: String,
      localMessageId: String,
    ): AppResult<ChatMessage> = AppResult.Success(messagesFlow.value.last())

    override suspend fun markMessagesRead(
      projectId: String,
      lastReadMessageId: String,
    ): AppResult<Unit> {
      markedReadIds += lastReadMessageId
      return AppResult.Success(Unit)
    }

    override suspend fun markMessagesDelivered(
      projectId: String,
      lastDeliveredMessageId: String,
    ): AppResult<Unit> = AppResult.Success(Unit)
  }

  private fun sampleMessages(): List<ChatMessage> = listOf(
    ChatMessage(
      id = "m-evt-1",
      projectId = "p-1",
      senderId = "u-2",
      senderName = "Rahim Uddin",
      messageType = ChatMessageType.LEDGER_EVENT,
      content = "paid Urea Fertilizer",
      referencedEntryId = "e-1",
      referencedEntry = ReferencedEntrySummary(
        id = "e-1",
        entryType = LedgerEntryType.EXPENSE,
        description = "Urea Fertilizer & Transport Receipt",
        amount = BigDecimal("1200.00"),
      ),
      createdAt = Instant.parse("2026-12-06T10:00:00Z"),
    ),
    ChatMessage(
      id = "m-txt-1",
      projectId = "p-1",
      senderId = "u-1",
      senderName = "Tanvir Rahman",
      messageType = ChatMessageType.TEXT,
      content = "Receipt looks good!",
      createdAt = Instant.parse("2026-12-06T10:05:00Z"),
    ),
  )

  @Test
  fun timeline_includesDateSeparatorLedgerEventsWithTimeAndClickableEntry_andProjectHeaderMeta() = runTest {
    val chatRepo = FakeChatRepository(sampleMessages())

    val viewModel = ChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
    )

    val state = viewModel.uiState.value
    assertEquals("Bogra Agro Batch 01", state.projectName)
    assertEquals(2, state.memberCount)
    assertTrue(state.items.any { it is ChatTimelineItem.DateSeparator })
    val eventItem = state.items.filterIsInstance<ChatTimelineItem.LedgerEventPill>().single()
    assertEquals("Rahim", eventItem.actorName)
    assertEquals("Urea Fertilizer & Transport Receipt", eventItem.summary)
    assertEquals("e-1", eventItem.entryId)
    assertTrue(eventItem.timeLabel.isNotBlank())
    assertTrue(state.items.any { it is ChatTimelineItem.MessageItem })

    val events = mutableListOf<ChatEvent>()
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }
    viewModel.onAction(ChatAction.ClickEntry("e-1"))
    assertEquals(listOf(ChatEvent.NavigateToEntryDetail("p-1", "e-1")), events)
    job.cancel()
  }

  @Test
  fun unreadMessages_areOthersMessagesNotYetReadByMe() {
    val others = sampleMessages()[0] // from u-2
    val mine = sampleMessages()[1].copy(senderId = "u-1")
    val alreadyRead = others.copy(readBy = listOf(com.raindropstudio.coshare.domain.model.ChatReader("u-1", "Me")))
    assertTrue(others.isUnreadFor("u-1"))
    assertTrue(!mine.isUnreadFor("u-1"))
    assertTrue(!alreadyRead.isUnreadFor("u-1"))
    assertTrue(!others.copy(isPendingLocal = true).isUnreadFor("u-1"))
  }

  @Test
  fun sendMessage_trimsClearsComposer_passesReferencedEntryId_andMarksRead() = runTest {
    val chatRepo = FakeChatRepository(sampleMessages())

    val viewModel = ChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
    )

    // Opening the chat does not mark anything read; the screen does that once the newest message is visible.
    assertTrue(chatRepo.markedReadIds.isEmpty())
    viewModel.onAction(ChatAction.MarkVisibleRead)
    assertTrue(chatRepo.markedReadIds.contains("m-txt-1"))

    val entryOption = viewModel.uiState.value.recentEntries.first()
    viewModel.onAction(ChatAction.SelectAttachment(entryOption))
    viewModel.onAction(ChatAction.UpdateComposer("  Settling this tonight  "))
    viewModel.onAction(ChatAction.SendMessage)

    assertEquals("Settling this tonight", chatRepo.sentContent)
    assertEquals(entryOption.id, chatRepo.sentReferencedEntryId)
    assertEquals("", viewModel.uiState.value.composerText)
    assertNull(viewModel.uiState.value.selectedAttachment)
    viewModel.onAction(ChatAction.MarkVisibleRead)
    assertTrue(chatRepo.markedReadIds.last().startsWith("msg-new-"))
  }

  @Test
  fun initialReferencedEntryId_preAttachesEntryInComposer_andRespectsChatPermission() = runTest {
    val entry = sampleLedgerEntry(id = "e-discuss").copy(description = "Dairy Shed Nails")
    val ledgerRepo = FakeLedgerRepo().apply {
      cachedFeedFlow.value = listOf(entry)
    }
    val projectRepo = FakeLedgerProjectRepo(
      details = sampleProjectDetails(
        myUserId = "u-1",
        isOrganizer = false,
        permissions = emptySet(), // missing CHAT_SEND
      ),
    )

    val viewModel = ChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = "e-discuss",
      chatRepository = FakeChatRepository(sampleMessages()),
      projectRepository = projectRepo,
      ledgerRepository = ledgerRepo,
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
    )

    assertNotNull(viewModel.uiState.value.selectedAttachment)
    assertEquals("e-discuss", viewModel.uiState.value.selectedAttachment?.id)
    assertEquals("Dairy Shed Nails", viewModel.uiState.value.selectedAttachment?.title)
    assertFalse(viewModel.uiState.value.canSend)

    // Grant CHAT_SEND dynamically -> composer unlocks
    projectRepo.detailsFlow.value = sampleProjectDetails(
      myUserId = "u-1",
      isOrganizer = false,
      permissions = setOf(ProjectPermissionKey.CHAT_SEND),
    )
    assertTrue(viewModel.uiState.value.canSend)
  }
}
