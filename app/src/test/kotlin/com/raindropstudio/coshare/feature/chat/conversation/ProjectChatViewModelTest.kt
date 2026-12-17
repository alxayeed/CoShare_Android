package com.raindropstudio.coshare.feature.chat.conversation

import com.raindropstudio.coshare.domain.model.AppResult
import com.raindropstudio.coshare.domain.model.ChatAttachment
import com.raindropstudio.coshare.domain.model.ChatAttachmentKind
import com.raindropstudio.coshare.domain.model.ChatMessage
import com.raindropstudio.coshare.domain.model.ChatMessageType
import com.raindropstudio.coshare.domain.model.ChatReplySummary
import com.raindropstudio.coshare.domain.model.LedgerEntryType
import com.raindropstudio.coshare.domain.model.ProjectPermissionKey
import com.raindropstudio.coshare.domain.model.ReferencedEntrySummary
import com.raindropstudio.coshare.domain.repository.ChatRepository
import com.raindropstudio.coshare.domain.usecase.CheckPermissionUseCase
import com.raindropstudio.coshare.feature.ledger.FakeLedgerAuthRepo
import com.raindropstudio.coshare.feature.ledger.FakeLedgerPreferencesRepo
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
class ProjectChatViewModelTest {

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
    var sentMentionedUserIds: List<String> = emptyList()
    var sentMentionsAll: Boolean = false
    val markedReadIds = mutableListOf<String>()

    override fun observeChatInbox(): Flow<List<com.raindropstudio.coshare.domain.model.ChatInboxItem>> =
      emptyFlow()

    override suspend fun refreshChatInbox() =
      AppResult.Success(emptyList<com.raindropstudio.coshare.domain.model.ChatInboxItem>())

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
      mentionedUserIds: List<String>,
      mentionsAll: Boolean,
      replyToMessageId: String?,
      replyTo: ChatReplySummary?,
      attachmentPath: String?,
      attachmentName: String?,
      attachmentMime: String?,
      attachmentSize: Long?,
    ): AppResult<ChatMessage> {
      sentContent = content
      sentReferencedEntryId = referencedEntryId
      sentMentionedUserIds = mentionedUserIds
      sentMentionsAll = mentionsAll
      val message = ChatMessage(
        id = "msg-new-${messagesFlow.value.size + 1}",
        projectId = projectId,
        senderId = actorUserId,
        senderName = actorName,
        messageType = ChatMessageType.TEXT,
        content = content,
        referencedEntryId = referencedEntryId,
        referencedEntry = referencedEntry,
        mentionedUserIds = mentionedUserIds,
        mentionsAll = mentionsAll,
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

    val viewModel = ProjectChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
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

    val events = mutableListOf<ProjectChatEvent>()
    val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
      viewModel.events.collect { events += it }
    }
    viewModel.onAction(ProjectChatAction.ClickEntry("e-1"))
    assertEquals(listOf(ProjectChatEvent.NavigateToEntryDetail("p-1", "e-1")), events)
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

    val viewModel = ProjectChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    // Opening the chat does not mark anything read; the screen does that once the newest message is visible.
    assertTrue(chatRepo.markedReadIds.isEmpty())
    viewModel.onAction(ProjectChatAction.MarkVisibleRead)
    assertTrue(chatRepo.markedReadIds.contains("m-txt-1"))

    val entryOption = viewModel.uiState.value.recentEntries.first()
    viewModel.onAction(ProjectChatAction.SelectAttachment(entryOption))
    viewModel.onAction(ProjectChatAction.UpdateComposer("  Settling this tonight  "))
    viewModel.onAction(ProjectChatAction.SendMessage)

    assertEquals("Settling this tonight", chatRepo.sentContent)
    assertEquals(entryOption.id, chatRepo.sentReferencedEntryId)
    assertEquals("", viewModel.uiState.value.composerText)
    assertNull(viewModel.uiState.value.selectedAttachment)
    viewModel.onAction(ProjectChatAction.MarkVisibleRead)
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

    val viewModel = ProjectChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = "e-discuss",
      chatRepository = FakeChatRepository(sampleMessages()),
      projectRepository = projectRepo,
      ledgerRepository = ledgerRepo,
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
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

  @Test
  fun mentionAutocomplete_excludesSelf_includesAll_andResolvesMentionsOnSend() = runTest {
    val chatRepo = FakeChatRepository(sampleMessages())
    val details = sampleProjectDetails(myUserId = "u-1").copy(
      members = listOf(
        com.raindropstudio.coshare.domain.model.ProjectMember(
          memberId = "pm-1",
          userId = "u-1",
          fullName = "Tanvir Rahman",
          email = "tanvir@example.com",
          avatarUrl = null,
          roleId = "r-1",
          roleName = "Organizer",
          status = com.raindropstudio.coshare.domain.model.MembershipStatus.ACTIVE,
          joinedAt = Instant.parse("2026-12-01T00:00:00Z"),
        ),
        com.raindropstudio.coshare.domain.model.ProjectMember(
          memberId = "pm-2",
          userId = "u-2",
          fullName = "Rahim Uddin",
          email = "rahim@example.com",
          avatarUrl = null,
          roleId = "r-2",
          roleName = "Partner",
          status = com.raindropstudio.coshare.domain.model.MembershipStatus.ACTIVE,
          joinedAt = Instant.parse("2026-12-01T00:00:00Z"),
        ),
      ),
    )

    val viewModel = ProjectChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(details = details),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(listOf("Rahim Uddin"), viewModel.uiState.value.mentionHighlightNames)
    viewModel.onAction(ProjectChatAction.UpdateComposer("@", 1))
    val suggestions = viewModel.uiState.value.mentionSuggestions
    assertEquals(2, suggestions.size)
    assertTrue(suggestions[0] is ChatMentionSuggestionUi.All)
    val rahimOption = suggestions[1] as ChatMentionSuggestionUi.Member
    assertEquals("u-2", rahimOption.userId)
    assertFalse(suggestions.filterIsInstance<ChatMentionSuggestionUi.Member>().any { it.userId == "u-1" })

    viewModel.onAction(ProjectChatAction.SelectMention(rahimOption))
    assertEquals("@Rahim Uddin ", viewModel.uiState.value.composerText)
    assertTrue(viewModel.uiState.value.mentionSuggestions.isEmpty())

    viewModel.onAction(ProjectChatAction.UpdateComposer("@Rahim Uddin check @al", 22))
    assertTrue(viewModel.uiState.value.mentionSuggestions.single() is ChatMentionSuggestionUi.All)
    viewModel.onAction(ProjectChatAction.SelectMention(viewModel.uiState.value.mentionSuggestions.single()))
    assertEquals("@Rahim Uddin check @All ", viewModel.uiState.value.composerText)

    viewModel.onAction(ProjectChatAction.SendMessage)
    assertEquals(listOf("u-2"), chatRepo.sentMentionedUserIds)
    assertTrue(chatRepo.sentMentionsAll)
  }

  @Test
  fun unreadMentionMessageIds_tracksUnreadMentionsAndClearsWhenRead() = runTest {
    val unreadMention = ChatMessage(
      id = "m-mention-1",
      projectId = "p-1",
      senderId = "u-2",
      senderName = "Rahim Uddin",
      messageType = ChatMessageType.TEXT,
      content = "@Tanvir Rahman please check",
      mentionedUserIds = listOf("u-1"),
      createdAt = Instant.parse("2026-12-06T12:00:00Z"),
    )
    val chatRepo = FakeChatRepository(listOf(unreadMention))
    val viewModel = ProjectChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = chatRepo,
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    assertEquals(listOf("m-mention-1"), viewModel.uiState.value.unreadMentionMessageIds)
    val msgItem = viewModel.uiState.value.items.filterIsInstance<ChatTimelineItem.MessageItem>().single()
    assertTrue(msgItem.mentionsMe)
    assertTrue(msgItem.isUnreadMentionForMe)

    // Once read receipt lands, unreadMentionMessageIds clears.
    chatRepo.messagesFlow.value = listOf(
      unreadMention.copy(
        readBy = listOf(com.raindropstudio.coshare.domain.model.ChatReader("u-1", "Tanvir Rahman")),
      ),
    )
    assertTrue(viewModel.uiState.value.unreadMentionMessageIds.isEmpty())
  }

  @Test
  fun search_matchesAcrossTextDocsPhotosAndLinks_andDropdownTogglesOnSelectionAndStep() = runTest {
    val messages = listOf(
      ChatMessage(
        id = "m-text",
        projectId = "p-1",
        senderId = "u-1",
        senderName = "Tanvir Rahman",
        messageType = ChatMessageType.TEXT,
        content = "Round #2 deposit confirmed",
        createdAt = Instant.parse("2026-12-06T09:00:00Z"),
      ),
      ChatMessage(
        id = "m-docs",
        projectId = "p-1",
        senderId = "u-2",
        senderName = "Rahim Uddin",
        messageType = ChatMessageType.TEXT,
        content = "Attached two files",
        attachments = listOf(
          ChatAttachment(kind = ChatAttachmentKind.FILE, key = "k-1", name = "Fertilizer_Invoice.pdf", size = 4096),
          ChatAttachment(kind = ChatAttachmentKind.FILE, key = "k-2", name = "Batch_Schedule.xlsx", size = 2048),
        ),
        createdAt = Instant.parse("2026-12-06T10:00:00Z"),
      ),
      ChatMessage(
        id = "m-img",
        projectId = "p-1",
        senderId = "u-2",
        senderName = "Rahim Uddin",
        messageType = ChatMessageType.TEXT,
        content = "Receipt slip uploaded",
        attachments = listOf(
          ChatAttachment(kind = ChatAttachmentKind.IMAGE, key = "img-k", name = "slip.jpg"),
        ),
        createdAt = Instant.parse("2026-12-06T11:00:00Z"),
      ),
      ChatMessage(
        id = "m-link",
        projectId = "p-1",
        senderId = "u-1",
        senderName = "Tanvir Rahman",
        messageType = ChatMessageType.TEXT,
        content = "Check rates at https://agro-rates.example.com/q4",
        createdAt = Instant.parse("2026-12-06T12:00:00Z"),
      ),
    )
    val viewModel = ProjectChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = FakeChatRepository(messages),
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    viewModel.onAction(ProjectChatAction.ToggleSearch(true))
    assertFalse(viewModel.uiState.value.isSearchDropdownOpen)

    viewModel.onAction(ProjectChatAction.UpdateSearchQuery("schedule"))
    var state = viewModel.uiState.value
    assertTrue(state.isSearchDropdownOpen)
    assertEquals(1, state.searchMatches.size)
    assertEquals("m-docs", state.searchMatches.single().messageId)
    assertEquals(ChatSearchMatchKind.DOC, state.searchMatches.single().kind)
    assertEquals("Batch_Schedule.xlsx", state.searchMatches.single().title)

    viewModel.onAction(ProjectChatAction.SelectSearchMatch(0))
    state = viewModel.uiState.value
    assertFalse(state.isSearchDropdownOpen)
    assertEquals("m-docs", state.searchJumpTargetId)
    assertEquals(1, state.searchJumpNonce)

    viewModel.onAction(ProjectChatAction.UpdateSearchQuery("photo"))
    state = viewModel.uiState.value
    assertTrue(state.isSearchDropdownOpen)
    assertEquals(ChatSearchMatchKind.IMAGE, state.searchMatches.single().kind)
    assertEquals("m-img", state.searchMatches.single().messageId)

    viewModel.onAction(ProjectChatAction.UpdateSearchQuery("link"))
    state = viewModel.uiState.value
    assertEquals(ChatSearchMatchKind.LINK, state.searchMatches.single().kind)
    assertEquals("agro-rates.example.com", state.searchMatches.single().title)
    assertEquals("m-link", state.searchMatches.single().messageId)

    viewModel.onAction(ProjectChatAction.UpdateSearchQuery("r"))
    assertTrue(viewModel.uiState.value.searchMatches.size >= 2)
    val prevNonce = viewModel.uiState.value.searchJumpNonce
    viewModel.onAction(ProjectChatAction.PrevSearchMatch)
    assertFalse(viewModel.uiState.value.isSearchDropdownOpen)
    assertEquals(prevNonce + 1, viewModel.uiState.value.searchJumpNonce)
  }

  @Test
  fun mediaHubPhotosAndDocs_preserveRealMessageIdWithUniqueItemKeys() = runTest {
    val multiMsg = ChatMessage(
      id = "m-multi",
      projectId = "p-1",
      senderId = "u-1",
      senderName = "Tanvir Rahman",
      messageType = ChatMessageType.TEXT,
      content = "Photos and docs",
      attachments = listOf(
        ChatAttachment(kind = ChatAttachmentKind.IMAGE, key = "img-1", name = "one.jpg"),
        ChatAttachment(kind = ChatAttachmentKind.IMAGE, key = "img-2", name = "two.jpg"),
        ChatAttachment(kind = ChatAttachmentKind.FILE, key = "doc-1", name = "one.pdf", size = 100),
        ChatAttachment(kind = ChatAttachmentKind.FILE, key = "doc-2", name = "two.pdf", size = 200),
      ),
      createdAt = Instant.parse("2026-12-06T12:00:00Z"),
    )
    val viewModel = ProjectChatViewModel(
      projectId = "p-1",
      initialReferencedEntryId = null,
      chatRepository = FakeChatRepository(listOf(multiMsg)),
      projectRepository = FakeLedgerProjectRepo(),
      ledgerRepository = FakeLedgerRepo(),
      authRepository = FakeLedgerAuthRepo(),
      checkPermissionUseCase = checkPermission,
      preferencesRepository = FakeLedgerPreferencesRepo(),
    )

    val state = viewModel.uiState.value
    assertEquals(2, state.mediaHubPhotos.size)
    assertTrue(state.mediaHubPhotos.all { it.messageId == "m-multi" })
    assertEquals(2, state.mediaHubPhotos.map { it.itemKey }.distinct().size)

    assertEquals(2, state.mediaHubDocs.size)
    assertTrue(state.mediaHubDocs.all { it.messageId == "m-multi" })
    assertEquals(2, state.mediaHubDocs.map { it.itemKey }.distinct().size)
  }
}
